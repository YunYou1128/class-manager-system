package com.campus.student.system.aspect;

import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeResolver;
import com.campus.student.system.domain.AuditLog;
import com.campus.student.system.service.AuditService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 写操作审计。
 *
 * 只记录"会改数据"的请求（POST / PUT / PATCH / DELETE），查询不记 ——
 * 否则日志量会被列表翻页淹没，真正要看的东西反而找不到。
 *
 * 失败也记（result=0）。原因：出事时最想知道的往往是"谁在什么时候尝试失败过"，
 * 比如有人反复试别人的学号想改数据。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    /** 请求参数里出现这些字样一律不记 */
    private static final Pattern SENSITIVE_KEY =
            Pattern.compile("(idcard|id_card|phone|password|pwd|token|secret)", Pattern.CASE_INSENSITIVE);

    /** 方法 + URL 模板 → 语义化动作名 */
    private static final Map<String, String> ACTIONS = buildActions();

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    @Around("execution(* com.campus.student..controller..*(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        HttpServletRequest request = currentRequest();
        if (request == null || !WRITE_METHODS.contains(request.getMethod())) {
            return pjp.proceed();
        }

        long start = System.currentTimeMillis();
        Throwable error = null;
        try {
            return pjp.proceed();
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            try {
                save(request, System.currentTimeMillis() - start, error);
            } catch (Exception e) {
                // 审计失败绝不能影响业务响应
                log.warn("审计日志记录异常：{}", e.getMessage());
            }
        }
    }

    // =================================================================

    private void save(HttpServletRequest request, long durationMs, Throwable error) {
        String pattern = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern == null) {
            pattern = request.getRequestURI();
        }
        String method = request.getMethod();
        String key = method + " " + pattern;

        AuditLog row = new AuditLog();
        row.setAction(truncate(ACTIONS.getOrDefault(key, key), 80));
        row.setTargetType(truncate(firstSegment(pattern), 50));
        row.setTargetId(resolveTargetId(request));
        row.setIp(truncate(clientIp(request), 45));
        row.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
        row.setResult(error == null ? 1 : 0);

        LoginUser user = ScopeResolver.current();
        if (user != null) {
            row.setUserId(user.getId());
            row.setUsername(user.getUsername());
        }

        row.setDetail(buildDetail(request, durationMs, error));

        auditService.record(row);
    }

    private String buildDetail(HttpServletRequest request, long durationMs, Throwable error) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("durationMs", durationMs);

        Map<String, String[]> params = request.getParameterMap();
        if (!params.isEmpty()) {
            Map<String, Object> safe = new LinkedHashMap<>();
            params.forEach((k, v) -> {
                if (SENSITIVE_KEY.matcher(k).find()) {
                    safe.put(k, "***");
                } else if (v != null && v.length == 1) {
                    safe.put(k, truncate(v[0], 200));
                } else if (v != null) {
                    safe.put(k, truncate(String.join(",", v), 200));
                }
            });
            detail.put("params", safe);
        }

        if (error != null) {
            detail.put("error", truncate(error.getMessage(), 500));
        }

        try {
            return objectMapper.writeValueAsString(detail);
        } catch (Exception e) {
            return "{\"durationMs\":" + durationMs + "}";
        }
    }

    @SuppressWarnings("unchecked")
    private Long resolveTargetId(HttpServletRequest request) {
        Object attr = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(attr instanceof Map<?, ?> vars)) {
            return null;
        }
        for (String key : new String[]{"id", "recordId"}) {
            Object v = ((Map<String, String>) vars).get(key);
            if (v != null) {
                try {
                    return Long.valueOf(String.valueOf(v));
                } catch (NumberFormatException ignored) {
                    // 非数字（例如 /students/me）→ 不算目标 id
                }
            }
        }
        return null;
    }

    private static String firstSegment(String pattern) {
        int i = pattern.indexOf("/api/");
        String rest = i >= 0 ? pattern.substring(i + 5) : pattern;
        int slash = rest.indexOf('/');
        return slash > 0 ? rest.substring(0, slash) : rest;
    }

    private static String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String real = request.getHeader("X-Real-IP");
        if (real != null && !real.isBlank()) {
            return real;
        }
        return request.getRemoteAddr();
    }

    private static HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static Map<String, String> buildActions() {
        Map<String, String> m = new HashMap<>();
        // 认证
        m.put("POST /api/auth/login", "auth.login");
        m.put("POST /api/auth/logout", "auth.logout");
        // 学生
        m.put("POST /api/students", "student.create");
        m.put("PUT /api/students/{id}", "student.update");
        m.put("DELETE /api/students/{id}", "student.delete");
        m.put("PUT /api/students/me", "student.update_self");
        m.put("POST /api/students/{id}/changes", "student.change");
        m.put("POST /api/students/import", "student.import");
        // 职务
        m.put("POST /api/students/{id}/positions", "position.assign");
        m.put("DELETE /api/students/{id}/positions/{recordId}", "position.revoke");
        // 回收站
        m.put("POST /api/recycle/students/{id}/restore", "recycle.restore");
        m.put("DELETE /api/recycle/students/{id}", "recycle.purge");
        // 组织架构（注意 clazzes 的语义名是 clazz，不能简单去个 s）
        String[][] orgRes = {
                {"colleges", "college"}, {"majors", "major"},
                {"clazzes", "clazz"}, {"dorms", "dorm"}
        };
        for (String[] pair : orgRes) {
            String res = pair[0];
            String name = pair[1];
            m.put("POST /api/" + res, "org." + name + ".create");
            m.put("PUT /api/" + res + "/{id}", "org." + name + ".update");
            m.put("DELETE /api/" + res + "/{id}", "org." + name + ".delete");
        }
        return Map.copyOf(m);
    }
}
