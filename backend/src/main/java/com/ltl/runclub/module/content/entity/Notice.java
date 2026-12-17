package com.ltl.runclub.module.content.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 跑团公告
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("notice")
public class Notice extends BaseEntity {
    private Long clubId;
    private String title;
    /** 富文本内容（MEDIUMTEXT） */
    private String content;
    private String cover;
    /** 是否置顶 0否 1是 */
    private Integer topFlag;
    /** 可见范围 1本团 2公开 */
    private Integer visible;
    /** 状态 1已发布 0已撤回 */
    private Integer status;
    private LocalDateTime publishTime;
    private Long createBy;
}
