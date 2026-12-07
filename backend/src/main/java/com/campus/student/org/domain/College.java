package com.campus.student.org.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学院
 *
 * 说明：组织类实体没有敏感字段，M1 直接复用实体作为入参与出参。
 * 学生档案不同——那里含身份证，必须走 VO（见 v3.0 §2.1）。
 */
@Data
@TableName("college")
public class College {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "学院编码不能为空")
    @Size(max = 20, message = "学院编码最多 20 个字符")
    private String code;

    @NotBlank(message = "学院名称不能为空")
    @Size(max = 100, message = "学院名称最多 100 个字符")
    private String name;

    @Size(max = 50, message = "负责人最多 50 个字符")
    private String leader;

    private Integer status;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    /** 下级专业数量（非表字段） */
    @TableField(exist = false)
    private Integer majorCount;
}
