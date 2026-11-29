package com.ltl.runclub.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.ltl.runclub.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {
    private String username;
    /** 数据库列 credential，存 BCrypt 哈希 */
    @JsonIgnore
    private String credential;
    private String nickname;
    private String avatar;
    private String phone;
    private Integer gender;
    private Integer status;
    private Integer tokenVersion;
}
