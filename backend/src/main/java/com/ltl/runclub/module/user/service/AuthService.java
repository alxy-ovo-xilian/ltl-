package com.ltl.runclub.module.user.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ltl.runclub.common.auth.JwtUtil;
import com.ltl.runclub.common.result.ErrorCode;
import com.ltl.runclub.common.exception.BusinessException;
import com.ltl.runclub.module.user.dto.LoginDTO;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import com.ltl.runclub.module.user.mapper.SysUserRoleMapper;
import com.ltl.runclub.module.user.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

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
}
