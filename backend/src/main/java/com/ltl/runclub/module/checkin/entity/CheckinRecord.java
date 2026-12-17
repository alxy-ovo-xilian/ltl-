package com.ltl.runclub.module.checkin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("checkin_record")
public class CheckinRecord extends BaseEntity {
    private Long activityId;
    private Long userId;
    private Long signupId;
    private LocalDateTime checkinTime;
    /** 0未签到 1正常 2迟到 3异常待复核 4无效 */
    private Integer status;
    /** 1扫码 2补签 */
    private Integer source;
    private BigDecimal longitude;
    private BigDecimal latitude;
    /** 距集合点(米) */
    private Integer distance;
    private String deviceId;
    private String remark;
    private Long operatorId;
}
