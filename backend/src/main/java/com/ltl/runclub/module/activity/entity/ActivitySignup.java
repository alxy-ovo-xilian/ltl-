package com.ltl.runclub.module.activity.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_signup")
public class ActivitySignup extends BaseEntity {
    private Long activityId;
    private Long clubId;
    private Long userId;
    private Long groupId;
    private String groupName;
    private String emergencyName;
    private String emergencyPhone;
    private Integer healthPromise;
    private BigDecimal feeAmount;
    private String pointRuleVer;
    /** 0已取消 1已报名 2已签到 3缺席 4活动取消 */
    private Integer status;
    /** 1自助报名 2代报名 */
    private Integer source;
}
