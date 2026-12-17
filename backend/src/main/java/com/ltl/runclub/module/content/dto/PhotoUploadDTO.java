package com.ltl.runclub.module.content.dto;

import lombok.Data;

/**
 * 上传照片入参（简化：直接传图片 url）
 */
@Data
public class PhotoUploadDTO {
    /** 图片地址，非空 */
    private String url;
}
