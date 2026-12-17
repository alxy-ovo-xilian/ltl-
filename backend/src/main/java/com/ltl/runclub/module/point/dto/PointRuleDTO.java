package com.ltl.runclub.module.point.dto;

import lombok.Data;

/**
 * 配置/修改积分规则入参
 */
@Data
public class PointRuleDTO {
    /** 规则编码 SIGNUP/CHECKIN/STREAK/MANUAL */
    private String ruleCode;
    private String ruleName;
    /** 分值(可正负) */
    private Integer points;
    /** 每日上限 */
    private Integer dailyLimit;
    /** 单次上限 */
    private Integer singleLimit;
}
