package com.ltl.runclub.module.fee.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 收费标准
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fee_standard")
public class FeeStandard extends BaseEntity {
    private Long itemId;
    private Long clubId;
    private BigDecimal amount;
    /** 1月 2季 3年 */
    private Integer period;
    /** 1全团 2分组 3成员 */
    private Integer applyScope;
    private String applyRef;
    private LocalDateTime effectTime;
}
