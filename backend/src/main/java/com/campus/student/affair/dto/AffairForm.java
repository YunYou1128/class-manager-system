package com.campus.student.affair.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 事务新增 / 修改表单。
 *
 * ⚠ 这里**故意不定义 publisherId**。
 * 发布人必须由服务端从登录会话推导（见 AffairService#create），
 * 前端即使往请求体里塞 publisherId 也会被 Jackson 忽略。
 * 这是「参数校验必须在后端做」的结构性保证，比在代码里判断更可靠。
 */
@Data
public class AffairForm {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过 100 个字符")
    private String title;

    @Size(max = 5000, message = "内容不能超过 5000 个字符")
    private String description;

    @NotBlank(message = "类型不能为空")
    @Pattern(regexp = "NOTICE|ACTIVITY|DUTY|OTHER",
             message = "类型只能是 NOTICE / ACTIVITY / DUTY / OTHER")
    private String type;

    /** 归属班级；不传则取当前用户所在班级 */
    private Long clazzId;

    /** 不传默认 PUBLISHED */
    @Pattern(regexp = "PUBLISHED|CLOSED", message = "状态只能是 PUBLISHED 或 CLOSED")
    private String status;
}
