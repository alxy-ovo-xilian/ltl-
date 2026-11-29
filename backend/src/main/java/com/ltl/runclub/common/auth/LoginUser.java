package com.ltl.runclub.common.auth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 当前登录用户上下文（由拦截器解析后放入 ThreadLocal）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser implements Serializable {
    private Long userId;
    private String username;
    /** 平台角色编码：ADMIN / CAPTAIN / CLUB_ADMIN / RUNNER */
    private List<String> roles;
    /** token 版本号，用于禁用/改密后旧令牌失效 */
    private Integer tokenVersion;
    /** 当前跑团上下文（可选，来自请求头 X-Club-Id） */
    private Long currentClubId;
}
