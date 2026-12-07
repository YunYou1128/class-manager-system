package com.campus.student.student.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学籍异动记录（详情页时间轴用）。
 */
@Data
public class StudentChangeVO {

    private Long id;

    /** 1转专业 2转班 3调宿 4休学 5复学 6退学 7转学 8毕业 9结业 10保留学籍 */
    private Integer changeType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate effectiveDate;

    private String reason;
    private String remark;
    private String operatorName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm")
    private LocalDateTime createdAt;
}
