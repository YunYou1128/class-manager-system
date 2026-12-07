package com.campus.student.org.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;

/**
 * 任职记录（学生详情页展示用）。
 */
@Data
public class PositionRecordVO {

    /** student_position.id，免职时用 */
    private Long id;

    private Long positionId;
    private String positionName;

    /** 1=班级级 2=宿舍级 */
    private Integer scopeType;

    /** 班级名 或 楼栋-房号 */
    private String scopeName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private String appointedByName;
    private String remark;

    /** endDate 为空即在任（由服务层填充，不来自 SQL） */
    private Boolean active;
}
