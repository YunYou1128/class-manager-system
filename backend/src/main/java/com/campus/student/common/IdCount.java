package com.campus.student.common;

import lombok.Data;

/**
 * 通用「ID + 计数」结果，用于批量统计避免 N+1 查询。
 */
@Data
public class IdCount {
    private Long id;
    private Long cnt;
}
