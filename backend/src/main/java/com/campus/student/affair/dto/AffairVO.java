package com.campus.student.affair.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 事务展示对象（对应实验要求的 JSON 结构）。
 * Controller 只返回 VO，不返回 domain —— 避免把 deleted_at 这类内部字段暴露出去。
 */
@Data
public class AffairVO {

    private Long id;
    private String title;
    private String description;
    private String type;

    /** 发布人 id 与姓名（姓名由 SQL join sys_user 得到） */
    private Long publisherId;
    private String publisherName;

    /** 归属班级 id 与名称 */
    private Long clazzId;
    private String clazzName;

    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
