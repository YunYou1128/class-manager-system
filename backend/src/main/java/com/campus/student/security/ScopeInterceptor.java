package com.campus.student.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 每个进入 Controller 的请求，算一次数据范围并放进 ThreadLocal。
 * 请求结束（含异常）一定 clear。
 */
@Component
@RequiredArgsConstructor
public class ScopeInterceptor implements HandlerInterceptor {

    private final ScopeResolver scopeResolver;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        LoginUser user = ScopeResolver.current();
        if (user != null) {
            ScopeContext.set(scopeResolver.resolve(user));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        ScopeContext.clear();
    }
}
