package com.campus.student.common;

import java.time.LocalDateTime;

/**
 * 全局常量。
 *
 * 关于软删除：本项目的 deleted_at 是 NOT NULL + 哨兵值（1970-01-01），
 * 不是 NULL。原因见技术落地方案 v3.0 §6 第 5 条：
 * MySQL 唯一索引对 NULL 不判重，用 NULL 会让 (code, deleted_at) 唯一约束失效。
 */
public final class Constants {

    private Constants() {}

    /** 未删除标记值 */
    public static final LocalDateTime NOT_DELETED = LocalDateTime.of(1970, 1, 1, 0, 0, 0, 0);

    /** 职务作用范围：班级级（管全班） */
    public static final int SCOPE_CLASS = 1;

    /** 职务作用范围：宿舍级（只管本宿舍） */
    public static final int SCOPE_DORM = 2;
}
