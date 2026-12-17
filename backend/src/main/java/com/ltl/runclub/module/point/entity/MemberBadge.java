package com.ltl.runclub.module.point.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 成员勋章
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("member_badge")
public class MemberBadge extends BaseEntity {
    private Long clubId;
    private Long userId;
    private Long badgeId;
    private LocalDateTime grantTime;
}
