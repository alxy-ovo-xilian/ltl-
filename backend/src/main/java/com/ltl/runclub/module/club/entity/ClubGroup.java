package com.ltl.runclub.module.club.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("club_group")
public class ClubGroup extends BaseEntity {
    private Long clubId;
    private String groupName;
    private Integer paceMin;
    private Integer paceMax;
}
