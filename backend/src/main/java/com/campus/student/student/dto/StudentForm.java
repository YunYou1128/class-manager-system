package com.campus.student.student.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学生新增/编辑入参。
 *
 * 身份证、学号这类需要跨行校验的规则放在 Service，
 * 这里只做「单字段格式」层面的 @Valid 校验。
 */
@Data
public class StudentForm {

    private Long id;

    @NotBlank(message = "学号不能为空")
    @Size(max = 20, message = "学号最多 20 个字符")
    private String studentNo;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名最多 50 个字符")
    private String name;

    /** 1男 2女 0未知；为空时尝试用身份证推导 */
    private Integer gender;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthday;

    /** 可空；填了必须过 18 位校验位（Service 里校验） */
    @Size(max = 18, message = "身份证号应为 18 位")
    private String idCard;

    @Size(max = 20, message = "民族最多 20 个字符")
    private String nation;

    @Size(max = 20, message = "政治面貌最多 20 个字符")
    private String politics;

    @NotNull(message = "所属专业不能为空")
    private Long majorId;

    /** 可空：大类招生未分班 */
    private Long clazzId;

    /** 可空：走读 / 待分配 */
    private Long dormId;

    @NotNull(message = "入学日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate enrollDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectGradDate;

    /** 1在读 2休学 3保留学籍 4转学 5退学 6毕业 7结业 */
    private Integer status;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 100, message = "邮箱最多 100 个字符")
    private String email;

    @Size(max = 255, message = "地址最多 255 个字符")
    private String address;

    @Size(max = 100, message = "生源地最多 100 个字符")
    private String sourcePlace;

    @Size(max = 100, message = "籍贯最多 100 个字符")
    private String nativePlace;

    @Size(max = 50, message = "紧急联系人最多 50 个字符")
    private String emergencyName;

    @Size(max = 20, message = "关系最多 20 个字符")
    private String emergencyRelation;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$|^0\\d{2,3}-?\\d{7,8}$", message = "紧急联系人电话格式不正确")
    private String emergencyPhone;

    @Size(max = 255, message = "照片地址过长")
    private String photoUrl;

    @Size(max = 500, message = "备注最多 500 个字符")
    private String remark;
}
