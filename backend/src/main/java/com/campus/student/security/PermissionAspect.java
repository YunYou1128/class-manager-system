package com.campus.student.security;

import com.campus.student.common.BizException;
import com.campus.student.common.ErrorCode;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * @RequirePermission 的校验实现。
 *
 * 未登录 → 40101；有登录但无该权限点 → 40302。
 */
@Aspect
@Component
public class PermissionAspect {

    @Before("@annotation(requirePermission)")
    public void check(JoinPoint jp, RequirePermission requirePermission) {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(ErrorCode.NOT_LOGIN, "未登录或会话已过期");
        }
        String need = requirePermission.value();
        if (!user.hasPerm(need)) {
            throw new BizException(40302, "无操作权限：" + need);
        }
    }
}
