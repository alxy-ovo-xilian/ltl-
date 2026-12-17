package com.ltl.runclub.module.checkin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("checkin_log")
public class CheckinLog extends BaseEntity {
    private Long activityId;
    private Long userId;
    private String tokenDigest;
    /** 1成功 2迟到 3未报名 4窗口未开始 5窗口已结束 6重复签到 7定位异常 */
    private Integer result;
    private String resultMsg;
    private String ip;
    private String deviceId;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer distance;
}
