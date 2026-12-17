package com.ltl.runclub.module.fee.dto;

import lombok.Data;

/**
 * 新增收费项目
 */
@Data
public class FeeItemCreateDTO {
    private String itemName;
    /** 1会费 2活动报名费 3其他 */
    private Integer itemType;
}
