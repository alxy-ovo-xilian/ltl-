package com.ltl.runclub.module.fee.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 发起支付
 */
@Data
public class PayDTO {
    private BigDecimal amount;
    /** 客户端幂等键（可选），缺省则内部生成 */
    private String orderNo;
    private String remark;
}
