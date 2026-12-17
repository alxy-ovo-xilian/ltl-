package com.ltl.runclub.module.stats.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 活动明细下钻：单个报名者的报名与签到状态
 */
@Data
public class SignupDetailVO {

    /** 报名记录 id */
    private Long signupId;
    /** 报名用户 id */
    private Long userId;
    /** 用户昵称 */
    private String nickname;
    /** 用户名 */
    private String username;
    /** 报名分组名称 */
    private String groupName;
    /** 报名状态 0已取消 1已报名 2已签到 3缺席 4活动取消 */
    private Integer signupStatus;
    /** 签到状态 0未签到 1正常 2迟到 3异常待复核 4无效；无记录时为 null */
    private Integer checkinStatus;
    /** 签到时间 */
    private LocalDateTime checkinTime;
    /** 签到来源 1扫码 2补签；无记录时为 null */
    private Integer checkinSource;
}
