package com.ltl.runclub.module.point.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 积分规则
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("point_rule")
public class PointRule extends BaseEntity {
    private Long clubId;
    /** 规则编码 SIGNUP/CHECKIN/STREAK/MANUAL */
    private String ruleCode;
    private String ruleName;
    /** 分值(可正负) */
    private Integer points;
    /** 每日上限 */
    private Integer dailyLimit;
    /** 单次上限 */
    private Integer singleLimit;
    /** 规则版本 */
    private String version;
    /** 生效时间 */
    private LocalDateTime effectTime;
}
