package com.campus.student.student.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 学籍异动登记入参。
 * toXxxId 按异动类型按需填写（转专业填 toMajorId，转班填 toClazzId，调宿填 toDormId）。
 */
@Data
public class ChangeForm {

    /** 1转专业 2转班 3调宿 4休学 5复学 6退学 7转学 8毕业 9结业 10保留学籍 */
    @NotNull(message = "请选择异动类型")
    private Integer changeType;

    @NotNull(message = "请选择生效日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate effectiveDate;

    @Size(max = 500, message = "异动原因最多 500 个字符")
    private String reason;

    /** 转专业：转入专业 */
    private Long toMajorId;

    /** 转专业时可选的转入班级；转班时必填 */
    private Long toClazzId;

    /** 调宿：转入宿舍 */
    private Long toDormId;

    @Size(max = 255, message = "备注最多 255 个字符")
    private String remark;
}
