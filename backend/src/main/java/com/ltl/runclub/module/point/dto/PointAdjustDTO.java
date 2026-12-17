package com.ltl.runclub.module.point.dto;

import lombok.Data;

/**
 * 团长手动加减分入参
 */
@Data
public class PointAdjustDTO {
    /** 目标成员 userId */
    private Long userId;
    /** 变动值(正为加分 负为减分) */
    private Integer changeValue;
    /** 原因(必填) */
    private String remark;
}
