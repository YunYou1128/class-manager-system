package com.campus.student.affair.dto;

import lombok.Data;

/**
 * 事务列表查询条件，全部可选。
 */
@Data
public class AffairQuery {

    /** 标题或内容模糊搜 */
    private String keyword;

    /** NOTICE / ACTIVITY / DUTY / OTHER */
    private String type;

    /** PUBLISHED / CLOSED */
    private String status;

    private Long clazzId;
}
