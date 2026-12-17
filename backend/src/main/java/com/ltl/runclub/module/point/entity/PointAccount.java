package com.ltl.runclub.module.point.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分账户（汇总余额）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("point_account")
public class PointAccount extends BaseEntity {
    private Long clubId;
    private Long userId;
    /** 累计积分(等级依据) */
    private Integer totalPoint;
    /** 当前可用余额 */
    private Integer balance;
    /** 乐观锁 */
    @Version
    private Integer version;
}
