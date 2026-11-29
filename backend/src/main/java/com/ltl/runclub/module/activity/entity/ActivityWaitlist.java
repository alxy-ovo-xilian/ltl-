package com.ltl.runclub.module.activity.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("activity_waitlist")
public class ActivityWaitlist extends BaseEntity {
    private Long activityId;
    private Long userId;
    private Long groupId;
    private Integer seq;
    /** 0候补中 1已递补 2已取消 3手动录取 */
    private Integer status;
}
