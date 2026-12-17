package com.ltl.runclub.module.content.vo;

import com.ltl.runclub.module.content.entity.Album;
import com.ltl.runclub.module.content.entity.AlbumPhoto;
import lombok.Data;

import java.util.List;

/**
 * 相册详情：相册 + 照片列表
 */
@Data
public class AlbumDetailVO {
    private Album album;
    private List<AlbumPhoto> photos;
}
