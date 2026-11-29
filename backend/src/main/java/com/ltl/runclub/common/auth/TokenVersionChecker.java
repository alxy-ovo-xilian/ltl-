package com.ltl.runclub.common.auth;

/**
 * 令牌版本校验接口：由 user 模块实现（查询用户当前 token_version）。
 * 拦截器通过此接口校验旧令牌是否失效，避免 auth 层直接依赖 user 模块 Mapper。
 */
public interface TokenVersionChecker {
    /**
     * @return 用户当前 token_version；用户不存在/注销返回 null
     */
    Integer currentVersion(Long userId);
}
