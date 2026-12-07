package com.campus.student.student.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学生列表/详情出参。
 *
 * ⚠ 这是唯一的对外出口。`student` 实体含 id_card，绝不直接返回给前端。
 *   脱敏在 StudentService 里按权限完成（列表：手机与身份证都脱敏；详情：按权限决定）。
 */
@Data
public class StudentVO {

    private Long id;
    private String studentNo;
    private String name;
    private Integer gender;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthday;

    private String nation;
    private String politics;

    /** 脱敏后的身份证（无 student:sensitive 权限时） */
    private String idCard;
    /** 是否已填写身份证（前端用来显示「未采集」） */
    private Boolean hasIdCard;

    private String phone;
    private String email;
    private String address;
    private String sourcePlace;
    private String nativePlace;

    private String emergencyName;
    private String emergencyRelation;
    private String emergencyPhone;

    private String collegeName;
    private String majorName;
    private String clazzName;
    private String dormName;

    private Long collegeId;
    private Long majorId;
    private Long clazzId;
    private Long dormId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate enrollDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectGradDate;

    private Integer status;

    /**
     * 在任职务（如「班长 / 舍长」）。
     * 注意 student 表没有这个字段 —— 它由 student_position 关联查出，仅在详情接口填充。
     */
    private String positionText;

    private String photoUrl;
    private String remark;
}
