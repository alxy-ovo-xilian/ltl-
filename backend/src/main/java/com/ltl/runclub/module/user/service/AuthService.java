package com.ltl.runclub.module.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.auth.JwtUtil;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.module.user.dto.LoginDTO;
import com.ltl.runclub.module.user.dto.RegisterDTO;
import com.ltl.runclub.module.user.entity.SysRole;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.entity.SysUserRole;
import com.ltl.runclub.module.user.mapper.SysRoleMapper;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import com.ltl.runclub.module.user.mapper.SysUserRoleMapper;
import com.ltl.runclub.module.user.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证服务：登录校验 + 签发 JWT
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder credentialEncoder = new BCryptPasswordEncoder();

    public LoginVO login(LoginDTO dto) {
        SysUser user = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        if (!credentialEncoder.matches(dto.getCredential(), user.getCredential())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        List<String> roles = userRoleMapper.selectRoleCodesByUserId(user.getId());
        Integer tv = user.getTokenVersion() == null ? 0 : user.getTokenVersion();
        Map<String, Object> extra = new HashMap<>();
        extra.put("roles", roles);
        extra.put("tokenVersion", tv);
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), extra);

        return LoginVO.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpireSeconds())
                .userInfo(LoginVO.UserInfoVO.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .nickname(user.getNickname())
                        .avatar(user.getAvatar())
                        .phone(user.getPhone())
                        .roles(roles)
                        .build())
                .build();
    }

    /**
     * 注册：仅开放「跑团团长 CAPTAIN」与「普通跑友 RUNNER」两种角色；
     * 管理员(ADMIN)、跑团管理员(CLUB_ADMIN)不允许自助注册。
     * 用户名、手机号唯一校验，密码 BCrypt 加密后入库。
     */
    @Transactional
    public Long register(RegisterDTO dto) {
        String username = dto.getUsername() == null ? null : dto.getUsername().trim();
        String phone = StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null;

        // 用户名唯一
        Long usernameCount = userMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (usernameCount != null && usernameCount > 0) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }
        // 手机号唯一（可选填）
        if (phone != null) {
            Long phoneCount = userMapper.selectCount(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, phone));
            if (phoneCount != null && phoneCount > 0) {
                throw new BusinessException(ErrorCode.PHONE_EXISTS);
            }
        }

        // 角色：缺省 RUNNER，仅允许 CAPTAIN / RUNNER
        String roleCode = StringUtils.hasText(dto.getRoleCode())
                ? dto.getRoleCode().trim().toUpperCase() : "RUNNER";
        if (!"CAPTAIN".equals(roleCode) && !"RUNNER".equals(roleCode)) {
            throw new BusinessException(ErrorCode.ROLE_NOT_ALLOWED);
        }
        SysRole role = roleMapper.selectOne(
                Wrappers.<SysRole>lambdaQuery().eq(SysRole::getRoleCode, roleCode));
        if (role == null) {
            throw new BusinessException(ErrorCode.ROLE_NOT_ALLOWED);
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setCredential(credentialEncoder.encode(dto.getCredential()));
        user.setPlainCredential(dto.getCredential());
        user.setNickname(StringUtils.hasText(dto.getNickname()) ? dto.getNickname().trim() : username);
        user.setPhone(phone);
        user.setGender(0);
        user.setStatus(1);
        user.setTokenVersion(0);
        userMapper.insert(user);

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRoleMapper.insert(userRole);

        return user.getId();
    }

    /**
     * 管理员重置用户密码：BCrypt 加密后更新，同时留档明文，tokenVersion+1 使旧令牌失效
     */
    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 64) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "密码长度需在 6-64 位之间");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        user.setCredential(credentialEncoder.encode(newPassword));
        user.setPlainCredential(newPassword);
        user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
        userMapper.updateById(user);
    }
}
