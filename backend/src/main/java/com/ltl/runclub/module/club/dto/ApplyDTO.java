package com.ltl.runclub.module.club.dto;

import lombok.Data;

@Data
public class ApplyDTO {
    private String applyRemark;
    /** 邀请码入团时使用 */
    private String inviteCode;
}
