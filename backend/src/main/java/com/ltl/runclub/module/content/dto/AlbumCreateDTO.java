package com.ltl.runclub.module.content.dto;

import lombok.Data;

/**
 * 创建活动相册入参
 */
@Data
public class AlbumCreateDTO {
    private String title;
    private String intro;
    private String cover;
    /** 是否可见 0不可见 1可见 */
    private Integer visible;
}
