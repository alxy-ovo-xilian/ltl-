package com.ltl.runclub.module.stats.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 看板趋势点：单日新增活动数 / 新增签到数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendPointVO {
    /** 日期 yyyy-MM-dd */
    private String date;
    /** 当日新增活动数 */
    private Long activityCount;
    /** 当日新增签到数 */
    private Long checkinCount;
}
