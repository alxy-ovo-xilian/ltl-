package com.ltl.runclub.module.point.vo;

import lombok.Data;

/**
 * 排行榜条目：成员积分 + 昵称
 */
@Data
public class RankingVO {
    private Long userId;
    private Long clubId;
    private Integer balance;
    private Integer totalPoint;
    /** 用户昵称 */
    private String nickname;
    /** 排名(从1开始) */
    private Integer rank;
}
