package com.ltl.runclub.module.stats.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成员统计 VO：单个成员的参与 / 签到 / 出勤情况
 */
@Data
public class MemberStatVO {

    /** 成员用户 id */
    private Long userId;
    /** 用户昵称 */
    private String nickname;
    /** 用户名 */
    private String username;
    /** 用户头像 */
    private String avatar;
    /** 团内身份 1团长 2管理员 3普通成员 */
    private Integer clubRole;

    /** 参与活动次数（已报名且活动已结束） */
    private Long joinedCount;
    /** 有效签到次数（正常 + 迟到，含补签） */
    private Long checkinCount;
    /** 出勤率（%）= 有效签到次数 / 参与活动次数，分母为 0 时为 0 */
    private BigDecimal attendanceRate;
    /** 最近参与（签到）时间 */
    private LocalDateTime lastCheckinTime;
}
