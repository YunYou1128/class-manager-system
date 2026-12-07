package com.campus.student.student.dto;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * Excel 导入行模型。列名即模板表头，顺序需与模板一致。
 *
 * 全部用 String 接收，日期/性别等由服务层解析 ——
 * 让 Excel 里的 "2024/9/1"、"2024-09-01" 都有机会被正确识别，
 * 而不是在 EasyExcel 转换阶段就抛出难以理解的异常。
 */
@Data
public class StudentExcelRow {

    @ExcelProperty("学号")
    private String studentNo;

    @ExcelProperty("姓名")
    private String name;

    /** 男 / 女 / 留空（留空且身份证合法则由身份证推导） */
    @ExcelProperty("性别")
    private String gender;

    @ExcelProperty("身份证号")
    private String idCard;

    @ExcelProperty("民族")
    private String nation;

    @ExcelProperty("政治面貌")
    private String politics;

    /** 专业编码，如 SE */
    @ExcelProperty("专业编码")
    private String majorCode;

    /** 班级名称，如 软件工程2401班；留空表示大类招生未分班 */
    @ExcelProperty("班级名称")
    private String clazzName;

    /** 支持 2024-09-01 / 2024/9/1 */
    @ExcelProperty("入学日期")
    private String enrollDate;

    @ExcelProperty("手机号")
    private String phone;

    /** Excel 中的行号（从 1 开始，含表头），仅用于错误定位，不参与读写 */
    @ExcelIgnore
    private Integer rowNum;
}
