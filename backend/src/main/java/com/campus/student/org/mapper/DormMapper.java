package com.campus.student.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.student.org.domain.Dorm;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DormMapper extends BaseMapper<Dorm> {

    /**
     * 取某宿舍当前在任舍长姓名。
     * 只认 scope_type = 2（宿舍级）且 end_date 为空（在任）的任职记录。
     */
    @Select("""
            SELECT s.name
            FROM student_position sp
            JOIN position p ON p.id = sp.position_id
            JOIN student  s ON s.id = sp.student_id
            WHERE p.scope_type = 2
              AND sp.dorm_id = #{dormId}
              AND sp.end_date IS NULL
              AND s.deleted_at = '1970-01-01 00:00:00.000'
            ORDER BY sp.start_date DESC
            LIMIT 1
            """)
    String findHeadName(@Param("dormId") Long dormId);
}
