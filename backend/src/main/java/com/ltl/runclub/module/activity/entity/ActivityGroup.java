package com.ltl.runclub.module.activity.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_group")
public class ActivityGroup extends BaseEntity {
    private Long activityId;
    private Long groupId;
    private String groupName;
    private Integer quota;
    private Integer enrolledCount;
}
