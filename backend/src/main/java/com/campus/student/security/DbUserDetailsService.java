package com.campus.student.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.student.common.Constants;
import com.campus.student.system.domain.SysUser;
import com.campus.student.system.mapper.AuthMapper;
import com.campus.student.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/**
 * 从数据库加载登录用户及其角色/权限点。
 */
@Service
@RequiredArgsConstructor
public class DbUserDetailsService implements UserDetailsService {

    private final SysUserMapper sysUserMapper;
    private final AuthMapper authMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser u = sysUserMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username)
                .eq(SysUser::getDeletedAt, Constants.NOT_DELETED)
                .last("LIMIT 1"));

        if (u == null) {
            throw new UsernameNotFoundException("账号不存在");
        }
        if (u.getStatus() == null || u.getStatus() != 1) {
            throw new UsernameNotFoundException("账号已停用");
        }

        Set<String> roles = new HashSet<>(authMapper.findRoleCodes(u.getId()));
        Set<String> perms = new HashSet<>(authMapper.findPermCodes(u.getId()));

        // 「有职务即具备班委角色」
        //
        // 为什么要在这里动态补角色，而不是任命时往 user_role 里插一行：
        //   职务是长期的、会换届的；如果靠改表同步，某天漏同步一次，
        //   这个人就会突然变成"没有权限的班长"，排查起来非常费劲。
        //   放在登录时按「是否有在任职务」推导，永远不会漏。
        if (u.getStudentId() != null
                && !authMapper.findActivePositionScopes(u.getStudentId()).isEmpty()) {
            if (roles.add("committee")) {
                perms.addAll(authMapper.findPermCodesByRole("committee"));
            }
        }

        return new LoginUser(
                u.getId(), u.getUsername(), u.getPasswordHash(), u.getRealName(),
                u.getUserType(), u.getStudentId(), u.getClazzId(), roles, perms);
    }
}
