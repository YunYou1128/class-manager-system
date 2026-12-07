package com.campus.student.system.controller;

import com.campus.student.common.BizException;
import com.campus.student.common.ErrorCode;
import com.campus.student.common.R;
import com.campus.student.security.DataScope;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeResolver;
import com.campus.student.system.dto.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 认证接口：登录 / 退出 / 当前用户。
 *
 * 采用服务端 Session（Cookie），不放 token 到 localStorage ——
 * 避免 XSS 拿到 token 后长期可用。
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final ScopeResolver scopeResolver;

    @PostMapping("/login")
    public R<Map<String, Object>> login(@Valid @RequestBody LoginRequest req,
                                        HttpServletRequest request,
                                        HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));

        // 手动写入 context 并落 session（Spring Security 6 不再自动保存）
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        securityContextRepository.saveContext(ctx, request, response);

        return R.ok(userInfo((LoginUser) auth.getPrincipal()));
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return R.ok();
    }

    @GetMapping("/me")
    public R<Map<String, Object>> me() {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(ErrorCode.NOT_LOGIN, "未登录或会话已过期");
        }
        return R.ok(userInfo(user));
    }

    private Map<String, Object> userInfo(LoginUser user) {
        DataScope scope = scopeResolver.resolve(user);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("userType", user.getUserType());
        m.put("studentId", user.getStudentId());
        m.put("clazzId", user.getClazzId());
        m.put("roles", user.getRoles());
        m.put("perms", user.getPerms());

        Map<String, Object> s = new LinkedHashMap<>();
        s.put("all", scope.isAll());
        s.put("selfId", scope.getSelfId());
        s.put("clazzIds", scope.getClazzIds());
        s.put("dormIds", scope.getDormIds());
        s.put("describe", scope.describe());
        m.put("scope", s);

        m.put("roleList", List.copyOf(user.getRoles()));
        return m;
    }
}
