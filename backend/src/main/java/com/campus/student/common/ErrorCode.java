package com.campus.student.common;

/**
 * 错误码。分段规则见技术落地方案 v3.0 §7：
 * 400xx 参数/校验 · 401xx 未认证 · 403xx 无权限 · 404xx 不存在 · 409xx 状态冲突 · 500xx 服务端异常
 */
public final class ErrorCode {

    private ErrorCode() {}

    public static final int PARAM_INVALID   = 40001;
    public static final int NOT_LOGIN       = 40101;
    public static final int FORBIDDEN       = 40301;
    public static final int NOT_FOUND       = 40401;
    public static final int HAS_CHILDREN    = 40901;
    public static final int DUPLICATE       = 40902;
    public static final int SERVER_ERROR    = 50001;
}
