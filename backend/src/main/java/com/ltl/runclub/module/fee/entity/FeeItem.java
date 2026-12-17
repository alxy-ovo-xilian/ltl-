package com.ltl.runclub.module.fee.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 收费项目
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fee_item")
public class FeeItem extends BaseEntity {
    private Long clubId;
    private String itemName;
    /** 1会费 2活动报名费 3其他 */
    private Integer itemType;
}
