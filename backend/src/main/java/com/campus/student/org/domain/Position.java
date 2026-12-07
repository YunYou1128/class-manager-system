package com.campus.student.org.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 职务字典（10 个：9 个班级级 + 1 个宿舍级）。
 *
 * 注意：启用标记字段是 `enabled`，不是 `status`。
 */
@Data
@TableName("position")
public class Position {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;
    private String name;

    /** 1=班级级（管全班） 2=宿舍级（只管本宿舍） */
    private Integer scopeType;

    private Integer sort;
    private Integer enabled;
    private String remark;
}
