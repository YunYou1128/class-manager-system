package com.campus.student.security;

/**
 * 当前请求的数据范围，放在 ThreadLocal。
 *
 * ⚠ 必须在 afterCompletion 里 clear()，否则 Tomcat 线程复用会把
 *   上一个用户的权限带给下一个用户 —— 这类 bug 极难复现，但一出就是越权。
 */
public final class ScopeContext {

    private static final ThreadLocal<DataScope> HOLDER = new ThreadLocal<>();

    private ScopeContext() {}

    public static void set(DataScope scope) {
        HOLDER.set(scope);
    }

    public static DataScope get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
