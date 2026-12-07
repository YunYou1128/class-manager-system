package com.campus.student.security;

import com.campus.student.common.ErrorCode;
import com.campus.student.common.R;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CSRF 防护：Origin / Referer 校验。
 *
 * 为什么不用 Spring Security 的 CSRF Token：
 *   本项目是 SPA + 服务端 Session，启用 token 方案要求前端在每次状态变更前
 *   先取一次 token、并在所有 POST/PUT/DELETE 上带 X-XSRF-TOKEN 头；
 *   一旦某个请求漏带（例如登录本身、或 token 过期后重试），就会 403，
 *   而这种失败很隐蔽。收益与风险不划算。
 *
 * 采用 Origin 校验的理由（OWASP 推荐的现代做法）：
 *   ① 浏览器对跨站 POST 一定发送 Origin 头，服务端只要拒绝陌生 Origin 即可；
 *   ② 同源请求天然通过，前端零改动；
 *   ③ 配合 server.servlet.session.cookie.same-site=Lax，形成双重防线。
 *
 * 注意：没有 Origin/Referer 的请求（curl、Postman、服务端调用）放行 ——
 *   这类请求不携带浏览器 Cookie，不构成 CSRF 场景。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class CsrfOriginFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    private final ObjectMapper objectMapper;
    /** 受信任的额外前端来源（开发期 Vite 与后端不同端口，必须显式列出） */
    private final Set<String> allowedOrigins;

    public CsrfOriginFilter(ObjectMapper objectMapper,
                            @Value("${app.security.allowed-origins:}") String allowedOrigins) {
        this.objectMapper = objectMapper;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (SAFE_METHODS.contains(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String origin = request.getHeader("Origin");
        if (origin == null || origin.isBlank()) {
            origin = request.getHeader("Referer");
        }
        if (origin == null || origin.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        if (isTrusted(origin, request)) {
            chain.doFilter(request, response);
            return;
        }

        log.warn("拒绝跨站 {} {} —— Origin: {}", request.getMethod(), request.getRequestURI(), origin);
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(
                R.fail(ErrorCode.FORBIDDEN, "跨站请求被拒绝（Origin 校验未通过）")));
    }

    private boolean isTrusted(String origin, HttpServletRequest request) {
        if (allowedOrigins.contains(stripTrailingSlash(origin))) {
            return true;
        }
        try {
            URI uri = URI.create(origin);
            String host = uri.getHost();
            if (host == null) {
                return false;
            }
            int port = uri.getPort() == -1 ? defaultPort(uri.getScheme()) : uri.getPort();
            return host.equalsIgnoreCase(request.getServerName()) && port == request.getServerPort();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static int defaultPort(String scheme) {
        return "https".equalsIgnoreCase(scheme) ? 443 : 80;
    }

    private static String stripTrailingSlash(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
