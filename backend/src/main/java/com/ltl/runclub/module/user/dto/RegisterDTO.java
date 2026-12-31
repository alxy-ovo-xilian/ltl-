package com.ltl.runclub.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 注册请求
 * roleCode 可选：CAPTAIN(跑团团长) / RUNNER(普通跑友)；
 * 默认 RUNNER，管理员角色不允许自助注册。
 */
@Data
public class RegisterDTO {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度需在 3-50 之间")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6-64 之间")
    private String credential;

    @Size(max = 50, message = "昵称过长")
    private String nickname;

    @Size(max = 20, message = "手机号过长")
    private String phone;

    /** 注册角色编码，仅允许 CAPTAIN / RUNNER，缺省 RUNNER */
    private String roleCode;
}
