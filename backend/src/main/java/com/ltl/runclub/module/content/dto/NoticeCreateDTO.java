package com.ltl.runclub.module.content.dto;

import lombok.Data;

/**
 * 发布公告入参
 */
@Data
public class NoticeCreateDTO {
    private String title;
    private String content;
    private String cover;
    /** 是否置顶 0否 1是 */
    private Integer topFlag;
    /** 可见范围 1本团 2公开 */
    private Integer visible;
}
