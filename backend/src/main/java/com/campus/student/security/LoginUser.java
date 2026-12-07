package com.campus.student.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * 登录态用户。同时承载 RBAC 的两种信息：
 *   roles  —— 角色（admin / counselor / committee / student）
 *   perms  —— 权限点（org:college:manage、student:read …）
 *
 * 注意：数据范围不在这里，它由 ScopeResolver 按「角色 ∪ 在任职务」在每次请求时计算。
 */
@Getter
public class LoginUser implements UserDetails {

    private final Long id;
    private final String username;
    private final String password;
    private final String realName;
    private final Integer userType;
    private final Long studentId;
    private final Long clazzId;
    private final Set<String> roles;
    private final Set<String> perms;

    public LoginUser(Long id, String username, String password, String realName,
                     Integer userType, Long studentId, Long clazzId,
                     Set<String> roles, Set<String> perms) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.realName = realName;
        this.userType = userType;
        this.studentId = studentId;
        this.clazzId = clazzId;
        this.roles = roles == null ? Set.of() : roles;
        this.perms = perms == null ? Set.of() : perms;
    }

    public boolean hasRole(String code) {
        return roles.contains(code);
    }

    public boolean hasPerm(String code) {
        return perms.contains(code);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> list = new ArrayList<>();
        roles.forEach(r -> list.add(new SimpleGrantedAuthority("ROLE_" + r)));
        perms.forEach(p -> list.add(new SimpleGrantedAuthority(p)));
        return list;
    }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
