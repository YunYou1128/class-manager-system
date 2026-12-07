package com.campus.student.student.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学生「修改本人联系方式」的专用入参。
 *
 * 为什么单独建一个 DTO，而不复用 StudentForm：
 *   复用 StudentForm 时，学生只要在请求体里塞 status / clazzId 就可能在字段权限校验里
 *   产生争议；用独立 DTO 则**结构上就不接收**这些字段，越权无从谈起。
 *   这是「用类型约束代替运行时判断」的典型做法。
 */
@Data
public class MyContactForm {

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 100, message = "邮箱最多 100 个字符")
    private String email;

    @Size(max = 255, message = "家庭住址最多 255 个字符")
    private String address;

    @Size(max = 50, message = "紧急联系人最多 50 个字符")
    private String emergencyName;

    @Size(max = 20, message = "关系最多 20 个字符")
    private String emergencyRelation;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$|^0\\d{2,3}-?\\d{7,8}$", message = "紧急联系人电话格式不正确")
    private String emergencyPhone;
}
