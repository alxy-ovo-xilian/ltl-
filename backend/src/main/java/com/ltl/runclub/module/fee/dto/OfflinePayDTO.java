package com.ltl.runclub.module.fee.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 线下收款登记
 */
@Data
public class OfflinePayDTO {
    private BigDecimal amount;
    private String remark;
}
