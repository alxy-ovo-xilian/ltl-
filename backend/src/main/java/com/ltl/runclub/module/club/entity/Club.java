package com.ltl.runclub.module.club.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club")
public class Club extends BaseEntity {
    private String name;
    private String logo;
    private String intro;
    private String city;
    private String usualPlace;
    private String contact;
    private Integer joinType;
    private String inviteCode;
    /** 入团是否需审核 0无需审核直接加入 1需要审核 */
    private Integer joinAudit;
    private Long ownerId;
    /** 入驻审核 0待审 1通过 2驳回 3已撤销 */
    private Integer auditStatus;
    private String auditReason;
}
