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
 * 宿舍
 *
 * clazzId 可空 —— 支持混合宿舍（不同班/不同专业学生住一间）。
 * 舍长的数据范围因此按 dorm_id 判定，与班级无关。见 v2.1 §2.1。
 */
@Data
@TableName("dorm")
public class Dorm {

    @TableId(type = IdType.AUTO)
    private Long id;

    @NotBlank(message = "楼栋不能为空")
    @Size(max = 50, message = "楼栋最多 50 个字符")
    private String building;

    @NotBlank(message = "房号不能为空")
    @Size(max = 20, message = "房号最多 20 个字符")
    private String roomNo;

    @NotNull(message = "床位数不能为空")
    @Min(value = 1, message = "床位数至少 1")
    @Max(value = 20, message = "床位数最多 20")
    private Integer capacity;

    /** 0混住 1男 2女 */
    private Integer gender;

    /** 主归属班级，可空 */
    private Long clazzId;

    private Integer status;

    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private String clazzName;

    /** 已入住人数 */
    @TableField(exist = false)
    private Integer occupantCount;

    /** 在任舍长姓名 */
    @TableField(exist = false)
    private String headName;
}
