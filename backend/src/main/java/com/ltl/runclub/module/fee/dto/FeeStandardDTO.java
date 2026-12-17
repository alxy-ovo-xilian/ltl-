package com.ltl.runclub.module.fee.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 设置收费标准
 */
@Data
public class FeeStandardDTO {
    private BigDecimal amount;
    /** 1月 2季 3年 */
    private Integer period;
    /** 1全团 2分组 3成员 */
    private Integer applyScope;
    private String applyRef;
    private LocalDateTime effectTime;
}
