package com.ltl.runclub.module.checkin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("checkin_code")
public class CheckinCode extends BaseEntity {
    private Long activityId;
    private String codeToken;
    private String tokenHash;
    private LocalDateTime expireTime;
    /** 1有效 0失效 */
    private Integer status;
    private Long createBy;
}
