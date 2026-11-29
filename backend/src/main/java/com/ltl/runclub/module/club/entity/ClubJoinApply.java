package com.ltl.runclub.module.club.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club_join_apply")
public class ClubJoinApply extends BaseEntity {
    private Long clubId;
    private Long userId;
    private String applyRemark;
    /** 0待审核 1通过 2拒绝 3已取消 */
    private Integer status;
    private String auditRemark;
    private Long auditorId;
    private LocalDateTime auditTime;
}
