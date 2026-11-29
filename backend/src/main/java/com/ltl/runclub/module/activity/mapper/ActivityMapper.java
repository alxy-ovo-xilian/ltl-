package com.ltl.runclub.module.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ltl.runclub.module.activity.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {

    /**
     * 原子占名额：仅当 enrolled_count < quota 时 +1（防超卖，条件更新）
     * @return 影响行数：1 成功，0 名额已满
     */
    @Update("UPDATE activity SET enrolled_count = enrolled_count + 1 " +
            "WHERE id = #{id} AND deleted = 0 AND enrolled_count < quota")
    int tryOccupySeat(@Param("id") Long id);

    /**
     * 释放名额：enrolled_count - 1（不小于0）
     */
    @Update("UPDATE activity SET enrolled_count = enrolled_count - 1 " +
            "WHERE id = #{id} AND deleted = 0 AND enrolled_count > 0")
    int releaseSeat(@Param("id") Long id);

    /** 状态自动流转（定时任务）：按时间推进 */
    @Update("UPDATE activity SET status = 3 WHERE deleted = 0 AND status = 2 AND sign_deadline <= NOW()")
    int advanceToSignupClosed();

    @Update("UPDATE activity SET status = 4 WHERE deleted = 0 AND status = 3 AND start_time <= NOW()")
    int advanceToInProgress();

    @Update("UPDATE activity SET status = 5 WHERE deleted = 0 AND status = 4 AND end_time <= NOW()")
    int advanceToFinished();
}
