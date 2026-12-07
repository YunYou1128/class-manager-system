package com.campus.student.security;

import lombok.Data;

/**
 * 一条在任任职的作用范围。
 * scopeType = 1 时看 clazzId，= 2 时看 dormId（对应 position.scope_type）。
 */
@Data
public class PositionScope {
    private Integer scopeType;
    private Long clazzId;
    private Long dormId;
}
