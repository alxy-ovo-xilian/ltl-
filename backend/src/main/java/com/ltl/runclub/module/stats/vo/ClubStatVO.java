package com.ltl.runclub.module.stats.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 跑团统计 VO：整体概览
 */
@Data
public class ClubStatVO {

    /** 活动总数（不含已删除） */
    private Long activityCount;
    /** 平均签到率（%），各活动签到率平均，无活动时为 0 */
    private BigDecimal avgCheckinRate;
    /** 活跃成员数（状态正常的成员） */
    private Long activeMemberCount;
    /** 费用应收总额（fee_bill.amount 汇总） */
    private BigDecimal feeReceivable;
    /** 费用实收总额（fee_bill.paid_amount 汇总） */
    private BigDecimal feePaid;
}
