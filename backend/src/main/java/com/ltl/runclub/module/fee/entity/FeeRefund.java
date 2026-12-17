package com.ltl.runclub.module.fee.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退费申请
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fee_refund")
public class FeeRefund extends BaseEntity {
    private Long billId;
    private Long orderId;
    private Long userId;
    private BigDecimal amount;
    private String reason;
    /** 0申请中 1已通过 2已驳回 3已退 */
    private Integer status;
    private Long auditorId;
    private LocalDateTime auditTime;
}
