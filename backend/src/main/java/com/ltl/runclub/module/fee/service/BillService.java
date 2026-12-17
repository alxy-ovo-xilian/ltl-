package com.ltl.runclub.module.fee.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.module.club.entity.ClubMember;
import com.ltl.runclub.module.club.mapper.ClubMemberMapper;
import com.ltl.runclub.module.fee.entity.FeeBill;
import com.ltl.runclub.module.fee.entity.FeeItem;
import com.ltl.runclub.module.fee.entity.FeeStandard;
import com.ltl.runclub.module.fee.mapper.FeeBillMapper;
import com.ltl.runclub.module.fee.mapper.FeeItemMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 费用账单：批量生成应收 / 台账 / 我的账单 / 欠费名单
 */
@Service
@RequiredArgsConstructor
public class BillService {

    private static final DateTimeFormatter PERIOD_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final FeeBillMapper feeBillMapper;
    private final FeeItemMapper feeItemMapper;
    private final ClubMemberMapper clubMemberMapper;
    private final FeeItemService feeItemService;

    /**
     * 批量生成会费应收（按当前月份 period_key=yyyy-MM，给全体正常成员）。
     * 唯一约束 uk_period_bill(club_id,item_id,user_id,period_key,deleted) 防重复。
     */
    @Transactional
    public int generateMembershipBills(Long clubId) {
        // 定位会费收费项目（item_type=1）
        FeeItem item = feeItemMapper.selectOne(Wrappers.<FeeItem>lambdaQuery()
                .eq(FeeItem::getClubId, clubId)
                .eq(FeeItem::getItemType, 1)
                .orderByAsc(FeeItem::getId)
                .last("LIMIT 1"));
        if (item == null) {
            throw new BusinessException(ErrorCode.FEE_ITEM_NOT_FOUND, "未配置会费收费项目");
        }
        // 当前生效的全团收费标准
        FeeStandard standard = feeItemService.getActiveStandard(item.getId());
        if (standard == null) {
            throw new BusinessException(ErrorCode.FEE_STANDARD_NOT_FOUND, "会费项目未设置全团收费标准");
        }
        BigDecimal amount = standard.getAmount() == null ? BigDecimal.ZERO : standard.getAmount();
        String periodKey = LocalDate.now().format(PERIOD_FMT);

        // 全体正常成员
        List<ClubMember> members = clubMemberMapper.selectList(Wrappers.<ClubMember>lambdaQuery()
                .eq(ClubMember::getClubId, clubId)
                .eq(ClubMember::getStatus, 1));

        int created = 0;
        for (ClubMember m : members) {
            FeeBill bill = new FeeBill();
            bill.setClubId(clubId);
            bill.setItemId(item.getId());
            bill.setUserId(m.getUserId());
            bill.setPeriodKey(periodKey);
            bill.setAmount(amount);
            bill.setPaidAmount(BigDecimal.ZERO);
            bill.setStatus(0);
            try {
                feeBillMapper.insert(bill);
                created++;
            } catch (DuplicateKeyException e) {
                // 已存在该周期账单，跳过（幂等）
            }
        }
        return created;
    }

    /** 账单台账分页（团长，可按 status/userId 筛选） */
    public PageResult<FeeBill> pageBills(Long clubId, long pageNum, long pageSize, Integer status, Long userId) {
        Page<FeeBill> page = new Page<>(pageNum, pageSize);
        var w = Wrappers.<FeeBill>lambdaQuery()
                .eq(FeeBill::getClubId, clubId)
                .orderByDesc(FeeBill::getId);
        if (status != null) w.eq(FeeBill::getStatus, status);
        if (userId != null) w.eq(FeeBill::getUserId, userId);
        Page<FeeBill> r = feeBillMapper.selectPage(page, w);
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 我的账单 */
    public PageResult<FeeBill> myBills(Long userId, long pageNum, long pageSize) {
        Page<FeeBill> page = new Page<>(pageNum, pageSize);
        Page<FeeBill> r = feeBillMapper.selectPage(page,
                Wrappers.<FeeBill>lambdaQuery()
                        .eq(FeeBill::getUserId, userId)
                        .orderByDesc(FeeBill::getId));
        return PageResult.of(r.getTotal(), r.getCurrent(), r.getSize(), r.getRecords());
    }

    /** 欠费名单（status in 0,1,5） */
    public List<FeeBill> arrears(Long clubId) {
        return feeBillMapper.selectList(Wrappers.<FeeBill>lambdaQuery()
                .eq(FeeBill::getClubId, clubId)
                .in(FeeBill::getStatus, 0, 1, 5)
                .orderByAsc(FeeBill::getId));
    }

    /** 获取账单，不存在抛错 */
    public FeeBill getOrThrow(Long billId) {
        FeeBill bill = feeBillMapper.selectById(billId);
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        return bill;
    }
}
