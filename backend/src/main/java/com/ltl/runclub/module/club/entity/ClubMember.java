package com.ltl.runclub.module.club.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club_member")
public class ClubMember extends BaseEntity {
    private Long clubId;
    private Long userId;
    /** 团内身份 1团长 2管理员 3普通成员 */
    private Integer clubRole;
    private Long groupId;
    /** 成员状态 1正常 0已退出 2已移除 */
    private Integer status;
    private LocalDateTime joinTime;
    // 档案
    private LocalDate birthday;
    private Integer runAge;
    private String bestHalf;
    private String bestFull;
    private String emergencyName;
    private String emergencyPhone;
}
