package com.campus.student.student.dto;

import lombok.Data;

/**
 * 学生列表查询条件。
 * 数据范围不在这里传 —— 由 ScopeContext 从服务端算，前端传什么都不算数。
 */
@Data
public class StudentQuery {

    /** 学号 / 姓名 / 手机 模糊搜 */
    private String keyword;

    private Long collegeId;
    private Long majorId;
    private Long clazzId;
    private Long dormId;

    /** 学籍状态：1在读 2休学 3保留学籍 4转学 5退学 6毕业 7结业 */
    private Integer status;

    /** 1男 2女 0未知 */
    private Integer gender;
}
