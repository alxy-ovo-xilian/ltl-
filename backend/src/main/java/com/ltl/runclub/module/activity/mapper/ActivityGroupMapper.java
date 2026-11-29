package com.ltl.runclub.module.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ltl.runclub.module.activity.entity.ActivityGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ActivityGroupMapper extends BaseMapper<ActivityGroup> {

    /** 分组名额原子占位 */
    @Update("UPDATE activity_group SET enrolled_count = enrolled_count + 1 " +
            "WHERE id = #{id} AND deleted = 0 AND enrolled_count < quota")
    int tryOccupySeat(@Param("id") Long id);

    @Update("UPDATE activity_group SET enrolled_count = enrolled_count - 1 " +
            "WHERE id = #{id} AND deleted = 0 AND enrolled_count > 0")
    int releaseSeat(@Param("id") Long id);
}
