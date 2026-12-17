package com.ltl.runclub.module.point.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分流水（事实来源）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("point_log")
public class PointLog extends BaseEntity {
    private Long clubId;
    private Long userId;
    private Long ruleId;
    /** 业务类型 SIGNUP/CHECKIN/STREAK/MANUAL */
    private String bizType;
    /** 业务编号(报名id/签到id等) */
    private Long bizId;
    /** 变动值(正为收入 负为支出) */
    private Integer changeValue;
    /** 变动后余额 */
    private Integer balanceAfter;
    /** 来源 1自动 2手动 3补签 4系统冲正 */
    private Integer source;
    /** 幂等键 用户+规则+业务类型+业务编号 */
    private String idempotentKey;
    private Long operatorId;
    private String remark;
}
