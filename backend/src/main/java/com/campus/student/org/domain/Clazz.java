package com.campus.student.org.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 班级
 */
@Data
@TableName("clazz")
public class Clazz {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "所属专业不能为空")
    private Long majorId;

    @NotBlank(message = "班级名称不能为空")
    @Size(max = 50, message = "班级名称最多 50 个字符")
    private String name;

    @NotBlank(message = "年级不能为空")
    @Size(max = 20, message = "年级最多 20 个字符")
    private String grade;

    @NotNull(message = "入学年份不能为空")
    private Integer enrollYear;

    /** 预计毕业年月 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectGradDate;

    /** 辅导员（sys_user.id） */
    private Long headTeacherId;

    @Size(max = 50, message = "教室最多 50 个字符")
    private String room;

    private Integer status;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private String majorName;

    @TableField(exist = false)
    private String collegeName;

    @TableField(exist = false)
    private String headTeacherName;

    @TableField(exist = false)
    private Integer studentCount;
}
