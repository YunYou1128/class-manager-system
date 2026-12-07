package com.campus.student.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 功能权限校验注解。
 *
 * 只回答「这个角色有没有这个操作权」，不回答「能看到哪几条数据」——
 * 后者由 ScopeContext 负责。两者必须同时成立才放行。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /** 权限点编码，如 org:college:manage / student:read */
    String value();
}
