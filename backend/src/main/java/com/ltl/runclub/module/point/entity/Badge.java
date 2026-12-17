package com.ltl.runclub.module.point.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 勋章
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("badge")
public class Badge extends BaseEntity {
    private Long clubId;
    private String badgeName;
    private String icon;
    /** 获得条件描述 */
    private String conditionDesc;
    /** 条件类型 FIRST_CHECKIN/STREAK5/MONTHLY_FULL等 */
    private String conditionType;
}
