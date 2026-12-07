package com.campus.student.student.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学生档案（M1 仅用于统计与后续模块的基础，字段已与表对齐，M4 完善业务）。
 *
 * ⚠ 注意：本实体含 id_card（身份证），**不允许直接作为接口出参**。
 *   M4 学生档案必须走 StudentVO 并做脱敏，见 v3.0 §2.1。
 */
@Data
@TableName("student")
public class Student {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String studentNo;
    private String name;
    private Integer gender;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthday;

    private String idCard;
    private String nation;
    private String politics;

    private Long majorId;
    private String nativePlace;
    private String address;
    private String sourcePlace;
    private String phone;
    private String email;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate enrollDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate expectGradDate;

    private Integer status;
    private String photoUrl;

    private Long clazzId;
    private Long dormId;

    private Long createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    private String emergencyName;
    private String emergencyRelation;
    private String emergencyPhone;
    private String remark;
    private Long updatedBy;
}
