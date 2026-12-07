package com.campus.student.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统账号（M1 仅用于取辅导员姓名，M2 扩展认证相关字段使用）。
 * 注意 password_hash 绝不作为接口出参。
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;
    private String passwordHash;
    private String realName;

    /** 1管理员 2教师 3学生 */
    private Integer userType;

    private Long studentId;
    private Long majorId;
    private Long clazzId;
    private String phone;
    private String avatarUrl;
    private Integer status;
    private Integer mustChangePwd;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;
}
