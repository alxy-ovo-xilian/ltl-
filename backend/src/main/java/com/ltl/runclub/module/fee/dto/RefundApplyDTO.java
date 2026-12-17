package com.ltl.runclub.module.fee.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 申请退费
 */
@Data
public class RefundApplyDTO {
    private BigDecimal amount;
    private String reason;
}
