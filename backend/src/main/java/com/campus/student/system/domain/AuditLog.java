package com.campus.student.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计日志。
 *
 * 设计取舍：**detail 里不存请求体**。
 * 学生表单里有身份证、手机号，把这些复制进日志表等于多开一处泄露面，
 * 而日志往往比业务表管得更松。detail 只放耗时、查询参数、错误信息。
 */
@Data
@TableName("audit_log")
public class AuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 冗余快照：账号改名或删除后，历史日志仍能显示当时的账号 */
    private String username;

    /** 如 student.create / position.assign */
    private String action;

    private String targetType;
    private Long targetId;

    /** JSON 字符串 */
    private String detail;

    private String ip;
    private String userAgent;

    /** 1成功 0失败 */
    private Integer result;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
