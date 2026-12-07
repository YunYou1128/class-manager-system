package com.campus.student.student.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.student.common.IdCount;
import com.campus.student.security.DataScope;
import com.campus.student.student.domain.Student;
import com.campus.student.student.dto.StudentChangeVO;
import com.campus.student.student.dto.StudentQuery;
import com.campus.student.student.dto.StudentVO;
import com.campus.student.student.dto.RecycleStudentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StudentMapper extends BaseMapper<Student> {

    /** 列表（带数据范围）。SQL 见 resources/mapper/StudentMapper.xml */
    IPage<StudentVO> selectVoPage(IPage<StudentVO> page,
                                  @Param("q") StudentQuery q,
                                  @Param("scope") DataScope scope);

    /** 详情（不含范围判定，Service 里单独校验） */
    StudentVO selectVoById(@Param("id") Long id);

    /** 导出用：不分页，筛选与范围条件与列表共用同一批 SQL 片段 */
    List<StudentVO> selectVoList(@Param("q") StudentQuery q, @Param("scope") DataScope scope);

    /** 回收站列表（已软删除的学生） */
    IPage<RecycleStudentVO> selectDeletedPage(IPage<RecycleStudentVO> page,
                                             @Param("keyword") String keyword);

    /** 某学生当前在任职务名称（如「班长」「舍长」） */
    @Select("""
            SELECT p.name
            FROM student_position sp
            JOIN position p ON p.id = sp.position_id
            WHERE sp.student_id = #{studentId}
              AND sp.end_date IS NULL
            ORDER BY p.scope_type, p.sort
            """)
    List<String> findActivePositionNames(@Param("studentId") Long studentId);

    /** 学籍异动时间轴 */
    @Select("""
            SELECT sc.id, sc.change_type, sc.effective_date, sc.reason, sc.remark,
                   sc.created_at, u.real_name AS operator_name
            FROM student_change sc
            LEFT JOIN sys_user u ON u.id = sc.operator_id
            WHERE sc.student_id = #{studentId}
            ORDER BY sc.effective_date DESC, sc.id DESC
            """)
    List<StudentChangeVO> findChanges(@Param("studentId") Long studentId);

    /** 批量统计各班人数（只算未删除） */
    @Select("""
            <script>
            SELECT clazz_id AS id, COUNT(*) AS cnt
            FROM student
            WHERE deleted_at = '1970-01-01 00:00:00.000'
              AND clazz_id IN
              <foreach collection="ids" item="cid" open="(" separator="," close=")">#{cid}</foreach>
            GROUP BY clazz_id
            </script>
            """)
    List<IdCount> countByClazzIds(@Param("ids") List<Long> ids);

    /** 批量统计各宿舍入住人数 */
    @Select("""
            <script>
            SELECT dorm_id AS id, COUNT(*) AS cnt
            FROM student
            WHERE deleted_at = '1970-01-01 00:00:00.000'
              AND dorm_id IN
              <foreach collection="ids" item="did" open="(" separator="," close=")">#{did}</foreach>
            GROUP BY dorm_id
            </script>
            """)
    List<IdCount> countByDormIds(@Param("ids") List<Long> ids);

    /** 全量按班级统计（组织树用） */
    @Select("""
            SELECT clazz_id AS id, COUNT(*) AS cnt
            FROM student
            WHERE deleted_at = '1970-01-01 00:00:00.000' AND clazz_id IS NOT NULL
            GROUP BY clazz_id
            """)
    List<IdCount> countAllByClazz();

    /** 全量按宿舍统计（组织树用） */
    @Select("""
            SELECT dorm_id AS id, COUNT(*) AS cnt
            FROM student
            WHERE deleted_at = '1970-01-01 00:00:00.000' AND dorm_id IS NOT NULL
            GROUP BY dorm_id
            """)
    List<IdCount> countAllByDorm();
}
