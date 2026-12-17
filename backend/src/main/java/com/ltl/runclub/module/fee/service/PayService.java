package com.ltl.runclub.module.fee.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.exception.ForbiddenException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.module.fee.entity.FeeBill;
import com.ltl.runclub.module.fee.entity.FeeRefund;
import com.ltl.runclub.module.fee.entity.PayOrder;
import com.ltl.runclub.module.fee.mapper.FeeBillMapper;
import com.ltl.runclub.module.fee.mapper.FeeRefundMapper;
import com.ltl.runclub.module.fee.mapper.PayOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 支付 / 线下收款 / 退费申请与审核
 */
@Service
@RequiredArgsConstructor
public class PayService {

    private final FeeBillMapper feeBillMapper;
    private final PayOrderMapper payOrderMapper;
    private final FeeRefundMapper feeRefundMapper;
    private final BillService billService;

    /** 发起支付（模拟支付 pay_channel=1） */
    @Transactional
    public Long pay(Long billId, Long userId, BigDecimal amount, String clientOrderNo, String remark) {
        return doPay(billId, userId, amount, 1, null, clientOrderNo, remark);
    }

    /** 线下收款登记（pay_channel=4，记录 operator_id） */
    @Transactional
    public Long offlinePay(Long billId, Long operatorId, BigDecimal amount, String remark) {
        FeeBill bill = billService.getOrThrow(billId);
        return doPay(billId, bill.getUserId(), amount, 4, operatorId, null, remark);
    }

    /**
     * 核心支付流程：
     * 1) 校验金额（0 < amount <= 待缴）
     * 2) 幂等：相同 order_no 不重复入账
     * 3) 生成 pay_order(status=1)，累计 bill.paid_amount，缴清则 status=2 否则 1
     */
    @Transactional
    public Long doPay(Long billId, Long userId, BigDecimal amount, Integer payChannel,
                      Long operatorId, String clientOrderNo, String remark) {
        FeeBill bill = billService.getOrThrow(billId);
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "支付金额必须大于0");
        }
        BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
        BigDecimal remaining = bill.getAmount().subtract(paid);
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessException(ErrorCode.PAY_AMOUNT_MISMATCH, "支付金额超过待缴金额");
        }

        String orderNo = (clientOrderNo == null || clientOrderNo.isBlank())
                ? genOrderNo() : clientOrderNo;

        // 幂等：相同订单号已存在则直接返回，不重复入账
        PayOrder existed = payOrderMapper.selectOne(Wrappers.<PayOrder>lambdaQuery()
                .eq(PayOrder::getOrderNo, orderNo));
        if (existed != null) {
            return existed.getId();
        }

        PayOrder order = new PayOrder();
        order.setOrderNo(orderNo);
        order.setBillId(billId);
        order.setUserId(userId);
        order.setAmount(amount);
        order.setPayChannel(payChannel);
        order.setStatus(1);
        order.setPayTime(LocalDateTime.now());
        order.setOperatorId(operatorId);
        order.setRemark(remark);
        try {
            payOrderMapper.insert(order);
        } catch (DuplicateKeyException e) {
            // 并发下唯一索引 uk_order_no 拦截，返回已存在订单
            PayOrder dup = payOrderMapper.selectOne(Wrappers.<PayOrder>lambdaQuery()
                    .eq(PayOrder::getOrderNo, orderNo));
            return dup == null ? null : dup.getId();
        }

        // 累计实收 + 账单状态
        BigDecimal newPaid = paid.add(amount);
        bill.setPaidAmount(newPaid);
        if (newPaid.compareTo(bill.getAmount()) >= 0) {
            bill.setStatus(2); // 已缴
        } else {
            bill.setStatus(1); // 部分缴纳
        }
        feeBillMapper.updateById(bill);
        return order.getId();
    }

    /** 申请退费（status=0 申请中），校验不超过实收 */
    @Transactional
    public Long applyRefund(Long billId, Long userId, BigDecimal amount, String reason) {
        FeeBill bill = billService.getOrThrow(billId);
        if (!userId.equals(bill.getUserId())) {
            throw new ForbiddenException("仅本人可申请退费");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "退费金额必须大于0");
        }
        BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
        if (amount.compareTo(paid) > 0) {
            throw new BusinessException(ErrorCode.REFUND_EXCEED);
        }
        FeeRefund refund = new FeeRefund();
        refund.setBillId(billId);
        refund.setUserId(userId);
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setStatus(0);
        feeRefundMapper.insert(refund);
        return refund.getId();
    }

    /** 团长审核退费：通过后 status=3 已退，并扣减 bill.paid_amount */
    @Transactional
    public void auditRefund(Long refundId, boolean pass, String remark, Long auditorId) {
        FeeRefund refund = feeRefundMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND, "退费申请不存在");
        }
        if (refund.getStatus() != 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该退费申请已处理");
        }
        refund.setAuditorId(auditorId);
        refund.setAuditTime(LocalDateTime.now());
        if (pass) {
            refund.setStatus(3); // 已退
            refund.setReason(remark == null ? refund.getReason() : remark);
            feeRefundMapper.updateById(refund);
            // 扣减实收
            FeeBill bill = billService.getOrThrow(refund.getBillId());
            BigDecimal paid = bill.getPaidAmount() == null ? BigDecimal.ZERO : bill.getPaidAmount();
            BigDecimal newPaid = paid.subtract(refund.getAmount());
            if (newPaid.compareTo(BigDecimal.ZERO) < 0) {
                newPaid = BigDecimal.ZERO;
            }
            bill.setPaidAmount(newPaid);
            if (newPaid.compareTo(BigDecimal.ZERO) == 0) {
                bill.setStatus(3); // 已退
            } else if (newPaid.compareTo(bill.getAmount()) < 0) {
                bill.setStatus(1); // 部分缴纳
            }
            feeBillMapper.updateById(bill);
        } else {
            refund.setStatus(2); // 已驳回
            refund.setReason(remark);
            feeRefundMapper.updateById(refund);
        }
    }

    /** 获取退费申请所属跑团，用于控制器鉴权 */
    public Long getRefundClubId(Long refundId) {
        FeeRefund refund = feeRefundMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND, "退费申请不存在");
        }
        FeeBill bill = billService.getOrThrow(refund.getBillId());
        return bill.getClubId();
    }

    private String genOrderNo() {
        return System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
