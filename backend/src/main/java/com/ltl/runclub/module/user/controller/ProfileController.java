package com.ltl.runclub.module.user.controller;

import com.ltl.runclub.common.auth.UserContext;
import com.ltl.runclub.common.result.Result;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import com.ltl.runclub.module.user.mapper.SysUserRoleMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人中心（需登录，验证 JWT 鉴权闭环）
 */
@Tag(name = "个人中心")
@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;

    @Operation(summary = "获取当前登录用户信息")
    @GetMapping
    public Result<Map<String, Object>> profile() {
        Long userId = UserContext.requireUserId();
        SysUser u = userMapper.selectById(userId);
        List<String> roles = userRoleMapper.selectRoleCodesByUserId(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("id", u.getId());
        data.put("username", u.getUsername());
        data.put("nickname", u.getNickname());
        data.put("avatar", u.getAvatar());
        data.put("phone", u.getPhone());
        data.put("gender", u.getGender());
        data.put("status", u.getStatus());
        data.put("roles", roles);
        return Result.ok(data);
    }
}
