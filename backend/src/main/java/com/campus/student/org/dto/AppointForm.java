package com.campus.student.org.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 任命职务入参。
 *
 * 注意这里**没有** clazzId / dormId —— 归属由服务端按职务的 scopeType
 * 从学生当前的班级/宿舍推导，前端传不了，也不可能传错。
 */
@Data
public class AppointForm {

    @NotNull(message = "请选择职务")
    private Long positionId;

    @NotNull(message = "请选择任职开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;
}
