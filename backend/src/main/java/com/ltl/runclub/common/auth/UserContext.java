package com.ltl.runclub.common.auth;

import com.ltl.runclub.common.exception.ForbiddenException;
import com.ltl.runclub.common.exception.UnauthorizedException;

/**
 * 登录用户上下文（ThreadLocal）
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> CTX = new ThreadLocal<>();

    public static void set(LoginUser user) {
        CTX.set(user);
    }

    public static LoginUser get() {
        return CTX.get();
    }

    public static LoginUser require() {
        LoginUser u = CTX.get();
        if (u == null) {
            throw new UnauthorizedException("未登录");
        }
        return u;
    }

    public static Long requireUserId() {
        return require().getUserId();
    }

    public static void clear() {
        CTX.remove();
    }

    /** 校验是否平台管理员，否则抛 403 */
    public static void requireAdmin() {
        LoginUser u = require();
        if (u.getRoles() == null || !u.getRoles().contains("ADMIN")) {
            throw new ForbiddenException("需要平台管理员权限");
        }
    }
}
