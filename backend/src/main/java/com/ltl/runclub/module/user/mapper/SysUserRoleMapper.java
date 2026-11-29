package com.ltl.runclub.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ltl.runclub.module.user.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /** 查询用户拥有的平台角色编码 */
    @Select("SELECT r.role_code FROM sys_user_role ur " +
            "JOIN sys_role r ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND ur.deleted = 0 AND r.deleted = 0")
    List<String> selectRoleCodesByUserId(Long userId);
}
