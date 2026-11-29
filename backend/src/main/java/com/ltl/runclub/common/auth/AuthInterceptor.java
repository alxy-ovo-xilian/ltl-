package com.ltl.runclub.common.auth;

import com.ltl.runclub.common.exception.ForbiddenException;
import com.ltl.runclub.common.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.List;

/**
 * 登录 & 权限拦截器
 * - 解析 Authorization: Bearer <token>
 * - 校验签名/过期（失败→401）
 * - 校验 tokenVersion 与用户当前版本一致（禁用/改密后旧令牌失效→401）
 * - 校验 @RequireRole（失败→403）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final TokenVersionChecker tokenVersionChecker;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        // 公开接口放行由 AuthConfig 排除路径控制，此处只处理需登录的
        String auth = request.getHeader("Authorization");
        if (!StringUtils.hasText(auth) || !auth.startsWith("Bearer ")) {
            throw new UnauthorizedException("未登录");
        }
        String token = auth.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.parse(token);
        } catch (Exception e) {
            throw new UnauthorizedException("登录已过期，请重新登录");
        }
        Long userId = Long.valueOf(claims.getSubject());
        Integer tokenVersion = claims.get("tokenVersion", Integer.class);
        // 校验令牌版本（禁用/改密/角色变更后旧令牌失效）
        Integer current = tokenVersionChecker.currentVersion(userId);
        if (current == null) {
            throw new UnauthorizedException("用户不存在或已注销");
        }
        if (tokenVersion != null && !tokenVersion.equals(current)) {
            throw new UnauthorizedException("登录已失效，请重新登录");
        }

        @SuppressWarnings("unchecked")
        List<String> roles = (List<String>) claims.get("roles");
        LoginUser user = new LoginUser();
        user.setUserId(userId);
        user.setUsername(claims.get("username", String.class));
        user.setRoles(roles);
        user.setTokenVersion(tokenVersion);
        String clubIdHeader = request.getHeader("X-Club-Id");
        if (StringUtils.hasText(clubIdHeader)) {
            try { user.setCurrentClubId(Long.valueOf(clubIdHeader)); } catch (NumberFormatException ignored) {}
        }
        UserContext.set(user);

        // 权限校验
        RequireRole requireRole = hm.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = hm.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && requireRole.value().length > 0) {
            boolean has = roles != null && Arrays.stream(requireRole.value()).anyMatch(roles::contains);
            if (!has) {
                throw new ForbiddenException("无权限访问");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
