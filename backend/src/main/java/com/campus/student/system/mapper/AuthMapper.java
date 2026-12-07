package com.campus.student.system.mapper;

import com.campus.student.security.PositionScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 认证与授权查询。全部只读。
 *
 * 用注解 SQL 而不是给 role/permission 建实体，是因为这些数据只在这里用，
 * 建 4 个实体 + 4 个 Mapper 换不来任何好处。
 */
@Mapper
public interface AuthMapper {

    @Select("""
            SELECT r.code
            FROM user_role ur
            JOIN role r ON r.id = ur.role_id
            WHERE ur.user_id = #{userId}
            """)
    List<String> findRoleCodes(@Param("userId") Long userId);

    @Select("""
            SELECT DISTINCT p.code
            FROM user_role ur
            JOIN role_permission rp ON rp.role_id = ur.role_id
            JOIN permission p ON p.id = rp.permission_id
            WHERE ur.user_id = #{userId}
            """)
    List<String> findPermCodes(@Param("userId") Long userId);

    /** 某个角色拥有的全部权限点（用于「有职务即具备班委角色」的权限合并） */
    @Select("""
            SELECT p.code
            FROM role r
            JOIN role_permission rp ON rp.role_id = r.id
            JOIN permission p ON p.id = rp.permission_id
            WHERE r.code = #{roleCode}
            """)
    List<String> findPermCodesByRole(@Param("roleCode") String roleCode);

    /** 辅导员所带班级：clazz.head_teacher_id = 当前用户 */
    @Select("""
            SELECT id FROM clazz
            WHERE head_teacher_id = #{userId}
              AND deleted_at = '1970-01-01 00:00:00.000'
            """)
    List<Long> findHeadTeacherClazzIds(@Param("userId") Long userId);

    /** 某学生当前在任的全部职务范围 */
    @Select("""
            SELECT p.scope_type AS scopeType, sp.clazz_id AS clazzId, sp.dorm_id AS dormId
            FROM student_position sp
            JOIN position p ON p.id = sp.position_id
            WHERE sp.student_id = #{studentId}
              AND sp.end_date IS NULL
            """)
    List<PositionScope> findActivePositionScopes(@Param("studentId") Long studentId);
}
