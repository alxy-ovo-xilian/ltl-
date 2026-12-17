package com.ltl.runclub.module.fee.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 费用账单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fee_bill")
public class FeeBill extends BaseEntity {
    private Long clubId;
    private Long itemId;
    private Long activityId;
    private Long signupId;
    private Long userId;
    /** 周期标识，如 yyyy-MM */
    private String periodKey;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    /** 0待缴 1部分缴纳 2已缴 3已退 4已关闭 5逾期 */
    private Integer status;
}
