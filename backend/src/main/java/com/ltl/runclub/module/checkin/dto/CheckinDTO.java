package com.ltl.runclub.module.checkin.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 扫码签到入参（需 JWT 登录，跑友身份从 UserContext 取，不信任客户端传入）。
 * token 为活动签到令牌，非 JWT。
 */
@Data
public class CheckinDTO {
    private String token;
    private Long activityId;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String deviceId;
}
