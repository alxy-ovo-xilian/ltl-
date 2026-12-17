package com.ltl.runclub.module.point.dto;

import lombok.Data;

/**
 * 内部自动发分入参（供 M3 报名 / M4 签到成功后调用）
 */
@Data
public class AwardDTO {
    private Long clubId;
    private Long userId;
    /** 业务类型 SIGNUP / CHECKIN */
    private String bizType;
    /** 业务编号(报名id/签到id等) */
    private Long bizId;
    /** 发放分值(正数) */
    private Integer changeValue;
}
