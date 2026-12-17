package com.ltl.runclub.module.fee.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付订单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pay_order")
public class PayOrder extends BaseEntity {
    private String orderNo;
    private Long billId;
    private Long userId;
    private BigDecimal amount;
    /** 1模拟 2微信 3支付宝 4线下 */
    private Integer payChannel;
    /** 0待支付 1已支付 2已关闭 3退款中 4已退款 */
    private Integer status;
    private LocalDateTime payTime;
    private String outTradeNo;
    private Long operatorId;
    private String remark;
}
