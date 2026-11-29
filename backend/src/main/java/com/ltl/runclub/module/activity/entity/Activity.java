package com.ltl.runclub.module.activity.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity")
public class Activity extends BaseEntity {
    private Long clubId;
    private String typeCode;
    private String title;
    private String cover;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime signDeadline;
    private String placeName;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer quota;
    private Integer enrolledCount;
    private BigDecimal feeAmount;
    private String pointRuleVer;
    private Integer signWindowBefore;
    private Integer signWindowAfter;
    private String description;
    private String notice;
    /** 0草稿 1待审核 2报名中 3报名截止 4进行中 5已结束 6已取消 7审核驳回 */
    private Integer status;
    private String auditRemark;
    @Version
    private Integer version;
    private Long createBy;
}
