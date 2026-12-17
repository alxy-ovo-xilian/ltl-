package com.ltl.runclub.module.content.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 活动相册
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("album")
public class Album extends BaseEntity {
    private Long clubId;
    private Long activityId;
    private String title;
    private String intro;
    private String cover;
    /** 是否可见 0不可见 1可见 */
    private Integer visible;
    private Long createBy;
}
