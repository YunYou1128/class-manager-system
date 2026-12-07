package com.campus.student.affair.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级事务实体，对应 affair 表。
 *
 * 约定与库内其他表一致：
 *   时间字段用 LocalDateTime（DB 为 DATETIME(3)）
 *   软删除用哨兵值 1970-01-01，不是 NULL —— 所以不能靠 MP 的 @TableLogic，条件手写在 SQL 里
 *   created_at / updated_at / deleted_at 交给数据库默认值，insert 时不赋值
 */
@Data
@TableName("affair")
public class Affair {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String description;

    /** NOTICE 通知 / ACTIVITY 活动 / DUTY 值日 / OTHER 其他 */
    private String type;

    /** 发布人，sys_user.id */
    private Long publisherId;

    /** 归属班级，clazz.id；NULL 表示面向全学院 */
    private Long clazzId;

    /** PUBLISHED 已发布 / CLOSED 已结束 */
    private String status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 1970-01-01T00:00 表示未删除 */
    private LocalDateTime deletedAt;
}
