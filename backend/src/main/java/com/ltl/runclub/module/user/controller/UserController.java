package com.ltl.runclub.module.user.controller;

import com.ltl.runclub.common.auth.RequireRole;
import com.ltl.runclub.common.result.PageResult;
import com.ltl.runclub.common.result.Result;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import com.ltl.runclub.module.user.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理（仅平台管理员，验证 403 权限控制）
 */
@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final SysUserMapper userMapper;
    private final AuthService authService;

    @Operation(summary = "用户分页查询")
    @RequireRole("ADMIN")
    @GetMapping
    public Result<PageResult<SysUser>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String username) {
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        var wrapper = Wrappers.<SysUser>lambdaQuery().orderByDesc(SysUser::getId);
        if (username != null && !username.isBlank()) {
            wrapper.like(SysUser::getUsername, username);
        }
        // 查询层不取密码列（实体密码字段已 @JsonIgnore，双重保险）
        wrapper.select(SysUser.class, info -> !"credential".equals(info.getProperty()));
        Page<SysUser> result = userMapper.selectPage(page, wrapper);
        List<SysUser> list = result.getRecords();
        return Result.ok(PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list));
    }

    @Operation(summary = "重置用户密码（管理员）")
    @RequireRole("ADMIN")
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @RequestParam String newPassword) {
        authService.resetPassword(id, newPassword);
        return Result.ok();
    }
}
