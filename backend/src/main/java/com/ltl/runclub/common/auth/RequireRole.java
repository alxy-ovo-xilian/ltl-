package com.ltl.runclub.common.auth;

import java.lang.annotation.*;

/**
 * 权限注解：标注在 Controller 方法上，声明需要的平台角色。
 * 由 AuthInterceptor 校验。roles 为空表示仅需登录。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    /** 需要的角色，满足其一即可。ADMIN / CAPTAIN / CLUB_ADMIN / RUNNER */
    String[] value();
}
