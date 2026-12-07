package com.campus.student.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.student.common.OptionVO;
import com.campus.student.system.domain.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 教师下拉列表（用于选辅导员）。
     * 只选 id 与 real_name —— password_hash 绝不能出现在任何出参里。
     */
    @Select("""
            SELECT id, real_name AS label
            FROM sys_user
            WHERE user_type = 2 AND status = 1
              AND deleted_at = '1970-01-01 00:00:00.000'
            ORDER BY id
            """)
    List<OptionVO> listTeachers();
}
