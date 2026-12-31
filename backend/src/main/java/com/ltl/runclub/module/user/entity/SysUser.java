package com.ltl.runclub.module.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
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
    /** 明文密码（注册时留档，仅管理员查看；老账号为空） */
    @TableField("plain_credential")
    private String plainCredential;
    private String nickname;
    private String avatar;
    private String phone;
    private Integer gender;
    private Integer status;
    private Integer tokenVersion;
}
