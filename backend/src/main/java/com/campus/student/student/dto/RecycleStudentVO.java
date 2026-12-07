package com.campus.student.student.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 回收站里的学生。
 *
 * 注意：**不做脱敏** —— 能进回收站的只有管理员（recycle:* 权限只授给了 admin），
 * 而恢复数据需要辨认"是哪一个人"，脱敏会让人无法判断。
 */
@Data
public class RecycleStudentVO {

    private Long id;
    private String studentNo;
    private String name;
    private Integer gender;

    private String collegeName;
    private String majorName;
    private String clazzName;
    private String dormName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime deletedAt;

    /** 最后操作人（删除时写入 updated_by） */
    private String lastOperatorName;
}
