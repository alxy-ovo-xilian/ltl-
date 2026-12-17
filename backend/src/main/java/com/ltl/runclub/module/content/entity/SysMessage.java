package com.ltl.runclub.module.content.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 站内消息
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_message")
public class SysMessage extends BaseEntity {
    private Long receiverId;
    private Long clubId;
    private String msgType;
    private String title;
    private String content;
    private Long bizId;
    /** 是否已读 0未读 1已读 */
    private Integer isRead;
    private LocalDateTime readTime;
}
