package com.campus.student.org.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 专业
 */
@Data
@TableName("major")
public class Major {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotNull(message = "所属学院不能为空")
    private Long collegeId;

    @NotBlank(message = "专业编码不能为空")
    @Size(max = 20, message = "专业编码最多 20 个字符")
    private String code;

    @NotBlank(message = "专业名称不能为空")
    @Size(max = 100, message = "专业名称最多 100 个字符")
    private String name;

    /** 1本科 2专科 3专升本 4研究生 */
    @NotNull(message = "培养层次不能为空")
    private Integer eduLevel;

    /** 学制年数 */
    @NotNull(message = "学制不能为空")
    @Min(value = 1, message = "学制至少 1 年")
    @Max(value = 10, message = "学制最多 10 年")
    private Integer durationYears;

    private Integer status;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private String collegeName;

    @TableField(exist = false)
    private Integer clazzCount;
}
