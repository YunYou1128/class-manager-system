package com.campus.student.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.student.org.domain.StudentPosition;
import com.campus.student.org.dto.PositionRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * 任职记录读写。
 *
 * 替代了原先 student/mapper/StudentPositionMapper（那里只有一个结束职务的 @Update），
 * 合并到这里避免两个同名 Mapper 分散在两处。
 */
@Mapper
public interface StudentPositionMapper extends BaseMapper<StudentPosition> {

    /**
     * 锁住某宿舍当前所有在任宿舍级职务行。
     *
     * 用途：任命舍长前，必须保证"一个宿舍只有一个在任舍长"。
     * 只做 SELECT COUNT 是不够的 —— 两个并发请求可能同时读到 0 然后都插入。
     * FOR UPDATE 让第二个请求阻塞到第一个提交后再判，事务结束后自然看到真实结果。
     */
    @Select("""
            SELECT sp.id
            FROM student_position sp
            JOIN position p ON p.id = sp.position_id
            WHERE sp.dorm_id = #{dormId}
              AND sp.end_date IS NULL
              AND p.scope_type = 2
            FOR UPDATE
            """)
    List<Long> lockActiveDormPositions(@Param("dormId") Long dormId);

    /** 某学生在任的任职 id（用于判重：同一职务不能重复在任） */
    @Select("""
            SELECT sp.id
            FROM student_position sp
            WHERE sp.student_id = #{studentId}
              AND sp.position_id = #{positionId}
              AND sp.end_date IS NULL
            FOR UPDATE
            """)
    List<Long> lockActiveSamePosition(@Param("studentId") Long studentId,
                                      @Param("positionId") Long positionId);

    /** 某学生的全部任职记录（在任在前） */
    @Select("""
            SELECT sp.id, sp.position_id, p.name AS position_name, p.scope_type,
                   CASE WHEN p.scope_type = 1 THEN cz.name
                        ELSE CONCAT(dm.building, '-', dm.room_no) END AS scope_name,
                   sp.start_date, sp.end_date, sp.remark,
                   u.real_name AS appointed_by_name
            FROM student_position sp
            JOIN position p ON p.id = sp.position_id
            LEFT JOIN clazz cz ON cz.id = sp.clazz_id
            LEFT JOIN dorm dm ON dm.id = sp.dorm_id
            LEFT JOIN sys_user u ON u.id = sp.appointed_by
            WHERE sp.student_id = #{studentId}
            ORDER BY (sp.end_date IS NULL) DESC, sp.start_date DESC, sp.id DESC
            """)
    List<PositionRecordVO> listRecords(@Param("studentId") Long studentId);

    /**
     * 结束某学生的在任职务（学籍异动联动用）。
     *
     * @param scopeType null=全部职务；1=只结束班级级；2=只结束宿舍级
     */
    @Update("""
            <script>
            UPDATE student_position sp
            JOIN position p ON p.id = sp.position_id
            SET sp.end_date = GREATEST(#{date}, sp.start_date)
            WHERE sp.student_id = #{studentId}
              AND sp.end_date IS NULL
              <if test="scopeType != null">
                AND p.scope_type = #{scopeType}
              </if>
            </script>
            """)
    int endActivePositions(@Param("studentId") Long studentId,
                           @Param("date") LocalDate date,
                           @Param("scopeType") Integer scopeType);
}
