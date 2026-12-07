package com.campus.student.security;

import com.campus.student.common.ErrorCode;
import com.campus.student.common.R;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 安全配置：只做「认证」，不做「授权」。
 *
 * 为什么不把权限交给 @PreAuthorize：
 *   它能表达「有没有 student:read 这个权限点」，但表达不了
 *   「只能看本宿舍的学生」。数据范围必须自己算（ScopeResolver + ScopeContext），
 *   权限点用自定义 @RequirePermission + AOP。见 v3.0 §4.1。
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt：不可逆加盐哈希。绝不存明文 / MD5。
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    /** 会话仓库：登录成功后手动把 SecurityContext 写进 session */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // CSRF：不用 Spring Security 的 token 机制，改用 Origin 校验（见 CsrfOriginFilter）
            //   + session cookie 的 SameSite=Lax（见 application.yml）。
            //   两者叠加后，跨站伪造请求既拿不到 Cookie、也会被 Origin 校验拦下。
            //   保留 disable() 是为了关闭 token 机制本身，并不代表"没有 CSRF 防护"。
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/login", "/api/ping", "/api/health").permitAll()
                .anyRequest().authenticated())

            // 未登录 / 无权限都返回 JSON，而不是重定向到登录页
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) ->
                        writeJson(res, HttpStatus.UNAUTHORIZED, ErrorCode.NOT_LOGIN, "未登录或会话已过期"))
                .accessDeniedHandler((req, res, ex) ->
                        writeJson(res, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "无访问权限")))

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .logout(logout -> logout.disable())
            .sessionManagement(s -> s
                .sessionFixation(fix -> fix.migrateSession()));

        return http.build();
    }

    private void writeJson(HttpServletResponse res, HttpStatus status, int code, String msg) throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write(objectMapper.writeValueAsString(R.fail(code, msg)));
    }
}
