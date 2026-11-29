package com.ltl.runclub.module.user.service;

import com.ltl.runclub.common.auth.TokenVersionChecker;
import com.ltl.runclub.module.user.entity.SysUser;
import com.ltl.runclub.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 令牌版本校验实现：查用户当前 token_version，用户不存在/注销返回 null
 */
@Service
@RequiredArgsConstructor
public class UserTokenVersionChecker implements TokenVersionChecker {

    private final SysUserMapper userMapper;

    @Override
    public Integer currentVersion(Long userId) {
        SysUser u = userMapper.selectById(userId);
        if (u == null || (u.getStatus() != null && u.getStatus() == 2)) {
            return null;
        }
        return u.getTokenVersion() == null ? 0 : u.getTokenVersion();
    }
}
