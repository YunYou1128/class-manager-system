package com.campus.student.student.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学籍异动记录。
 *
 * 一条记录同时保存「异动前」与「异动后」的归属，
 * 这样将来要回溯"他什么时候从哪个班转来的"不需要再拼时间线。
 */
@Data
@TableName("student_change")
public class StudentChange {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    /** 1转专业 2转班 3调宿 4休学 5复学 6退学 7转学 8毕业 9结业 10保留学籍 */
    private Integer changeType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate effectiveDate;

    private String reason;

    private Long fromMajorId;
    private Long toMajorId;
    private Long fromClazzId;
    private Long toClazzId;
    private Long fromDormId;
    private Long toDormId;

    /** 经办人 sys_user.id */
    private Long operatorId;

    private String remark;
    private LocalDateTime createdAt;
}
