package com.ltl.runclub.module.fee.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.club.service.ClubAccessService;
import com.ltl.runclub.module.fee.dto.FeeItemCreateDTO;
import com.ltl.runclub.module.fee.dto.FeeStandardDTO;
import com.ltl.runclub.module.fee.dto.OfflinePayDTO;
import com.ltl.runclub.module.fee.dto.PayDTO;
import com.ltl.runclub.module.fee.dto.RefundApplyDTO;
import com.ltl.runclub.module.fee.entity.FeeBill;
import com.ltl.runclub.module.fee.entity.FeeItem;
import com.ltl.runclub.module.fee.service.BillService;
import com.ltl.runclub.module.fee.service.FeeItemService;
import com.ltl.runclub.module.fee.service.PayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "费用管理")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FeeController {

    private final FeeItemService feeItemService;
    private final BillService billService;
    private final PayService payService;
    private final ClubAccessService clubAccessService;

    @Operation(summary = "收费项目列表")
    @GetMapping("/clubs/{clubId}/fee-items")
    public Result<List<FeeItem>> listItems(@PathVariable Long clubId) {
        clubAccessService.requireMember(clubId);
        return Result.ok(feeItemService.list(clubId));
    }

    @Operation(summary = "新增收费项目")
    @PostMapping("/clubs/{clubId}/fee-items")
    public Result<Long> createItem(@PathVariable Long clubId, @RequestBody FeeItemCreateDTO dto) {
        clubAccessService.requireManager(clubId);
        return Result.ok(feeItemService.create(clubId, dto));
    }

    @Operation(summary = "设置收费标准")
    @PostMapping("/fee-items/{id}/standards")
    public Result<Void> setStandards(@PathVariable Long id, @RequestBody List<FeeStandardDTO> standards) {
        clubAccessService.requireManager(feeItemService.getClubId(id));
        feeItemService.setStandards(id, standards);
        return Result.ok();
    }

    @Operation(summary = "批量生成会费应收")
    @PostMapping("/clubs/{clubId}/bills/generate")
    public Result<Integer> generateBills(@PathVariable Long clubId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(billService.generateMembershipBills(clubId));
    }

    @Operation(summary = "账单台账分页")
    @GetMapping("/clubs/{clubId}/bills")
    public Result<PageResult<FeeBill>> pageBills(
            @PathVariable Long clubId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long userId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(billService.pageBills(clubId, pageNum, pageSize, status, userId));
    }

    @Operation(summary = "我的账单")
    @GetMapping("/my/bills")
    public Result<PageResult<FeeBill>> myBills(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(billService.myBills(UserContext.requireUserId(), pageNum, pageSize));
    }

    @Operation(summary = "发起支付（模拟）")
    @PostMapping("/bills/{id}/pay")
    public Result<Long> pay(@PathVariable Long id, @RequestBody PayDTO dto) {
        return Result.ok(payService.pay(id, UserContext.requireUserId(),
                dto.getAmount(), dto.getOrderNo(), dto.getRemark()));
    }

    @Operation(summary = "线下收款登记")
    @PostMapping("/bills/{id}/offline-pay")
    public Result<Long> offlinePay(@PathVariable Long id, @RequestBody OfflinePayDTO dto) {
        clubAccessService.requireManager(billService.getOrThrow(id).getClubId());
        return Result.ok(payService.offlinePay(id, UserContext.requireUserId(),
                dto.getAmount(), dto.getRemark()));
    }

    @Operation(summary = "申请退费")
    @PostMapping("/bills/{id}/refund")
    public Result<Long> applyRefund(@PathVariable Long id, @RequestBody RefundApplyDTO dto) {
        return Result.ok(payService.applyRefund(id, UserContext.requireUserId(),
                dto.getAmount(), dto.getReason()));
    }

    @Operation(summary = "团长审核退费")
    @PutMapping("/refunds/{id}/audit")
    public Result<Void> auditRefund(@PathVariable Long id, @RequestParam boolean pass,
                                    @RequestParam(required = false) String remark) {
        clubAccessService.requireManager(payService.getRefundClubId(id));
        payService.auditRefund(id, pass, remark, UserContext.requireUserId());
        return Result.ok();
    }

    @Operation(summary = "欠费名单")
    @GetMapping("/clubs/{clubId}/arrears")
    public Result<List<FeeBill>> arrears(@PathVariable Long clubId) {
        clubAccessService.requireManager(clubId);
        return Result.ok(billService.arrears(clubId));
    }
}
