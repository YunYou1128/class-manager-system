package com.campus.student.common;

import lombok.Getter;

/**
 * 业务异常。由 GlobalExceptionHandler 统一转成 R + 对应 HTTP 状态码。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static BizException notFound(String what) {
        return new BizException(ErrorCode.NOT_FOUND, what + "不存在或已删除");
    }

    /** 下级仍有数据，不允许删除 */
    public static BizException hasChildren(String message) {
        return new BizException(ErrorCode.HAS_CHILDREN, message);
    }

    public static BizException duplicate(String message) {
        return new BizException(ErrorCode.DUPLICATE, message);
    }

    public static BizException badRequest(String message) {
        return new BizException(ErrorCode.PARAM_INVALID, message);
    }
}
