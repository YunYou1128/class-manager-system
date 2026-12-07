package com.campus.student.org.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 职务任职记录。
 *
 * clazzId / dormId 二选一，由职务的 scopeType 决定，**不由前端传**：
 *   班级级 → 取学生当前 clazz_id
 *   宿舍级 → 取学生当前 dorm_id
 * 这样任命时不会出现"任命了班长但绑到别的班"这种脏数据。
 */
@Data
@TableName("student_position")
public class StudentPosition {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;
    private Long positionId;

    private Long clazzId;
    private Long dormId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /** null = 在任 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Long appointedBy;
    private String remark;
    private LocalDateTime createdAt;
}
