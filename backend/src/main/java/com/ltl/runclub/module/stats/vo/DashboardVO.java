package com.ltl.runclub.module.stats.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 平台看板 VO：全局概况 + 近 7 天趋势
 */
@Data
public class DashboardVO {

    /** 注册用户数 */
    private Long userCount;
    /** 跑团数 */
    private Long clubCount;
    /** 活动数 */
    private Long activityCount;
    /** 整体签到率（%）= 有效签到总数 / 有效报名总数 */
    private BigDecimal totalCheckinRate;
    /** 近 7 天活动与签到趋势 */
    private List<TrendPointVO> trend;
}
