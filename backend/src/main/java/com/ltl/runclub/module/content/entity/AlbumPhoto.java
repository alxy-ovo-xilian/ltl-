package com.ltl.runclub.module.content.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 相册照片
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("album_photo")
public class AlbumPhoto extends BaseEntity {
    private Long albumId;
    private Long clubId;
    private String url;
    private Integer sort;
    private Long uploaderId;
}
