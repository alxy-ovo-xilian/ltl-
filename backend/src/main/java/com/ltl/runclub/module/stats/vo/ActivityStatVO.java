package com.ltl.runclub.module.stats.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 活动统计 VO：单个活动的报名 / 签到 / 出勤概览
 */
@Data
public class ActivityStatVO {

    /** 活动 id */
    private Long activityId;
    /** 活动标题 */
    private String title;
    /** 活动开始时间 */
    private LocalDateTime startTime;
    /** 活动状态 0草稿 1待审核 2报名中 3报名截止 4进行中 5已结束 6已取消 7审核驳回 */
    private Integer status;

    /** 报名数（有效报名，不含已取消/活动取消/候补） */
    private Long signupCount;
    /** 有效签到数（正常 + 迟到，含补签） */
    private Long checkinCount;
    /** 迟到数 */
    private Long lateCount;
    /** 缺席数（报名有效、活动已结束、无有效签到） */
    private Long absentCount;
    /** 签到率（%）= 有效签到 / 有效报名，分母为 0 时为 0 */
    private BigDecimal checkinRate;
}
