package com.campus.student.security;

import com.campus.student.system.mapper.AuthMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 计算当前用户的数据范围：角色范围 ∪ 在任职务范围。
 *
 *   管理员      → all
 *   辅导员      → clazz.head_teacher_id 反查到的班级（可多个）
 *   班级级职务  → 该职务绑定的 clazzId
 *   宿舍级职务  → 该职务绑定的 dormId
 *   学生        → 本人
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScopeResolver {

    private final AuthMapper authMapper;

    public DataScope resolve(LoginUser user) {
        if (user == null) {
            return new DataScope(false, null, Set.of(), Set.of());
        }
        if (user.hasRole("admin")) {
            return DataScope.all();
        }

        Set<Long> clazzIds = new LinkedHashSet<>();
        Set<Long> dormIds = new LinkedHashSet<>();

        // ① 辅导员：所带班级
        if (user.hasRole("counselor")) {
            clazzIds.addAll(authMapper.findHeadTeacherClazzIds(user.getId()));
        }

        // ② 任职：只算在任（end_date IS NULL）
        if (user.getStudentId() != null) {
            List<PositionScope> scopes = authMapper.findActivePositionScopes(user.getStudentId());
            for (PositionScope s : scopes) {
                if (s.getScopeType() != null && s.getScopeType() == 1 && s.getClazzId() != null) {
                    clazzIds.add(s.getClazzId());
                } else if (s.getScopeType() != null && s.getScopeType() == 2 && s.getDormId() != null) {
                    dormIds.add(s.getDormId());
                }
            }
        }

        // ③ 兜底：什么范围都没有的学生 → 只能看自己
        Long selfId = user.getStudentId();

        DataScope scope = new DataScope(false, selfId, clazzIds, dormIds);
        log.debug("用户 {} 数据范围: {}", user.getUsername(), scope.describe());
        return scope;
    }

    /** 便捷方法：从 SecurityContext 取当前用户 */
    public static LoginUser current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof LoginUser lu)) {
            return null;
        }
        return lu;
    }
}
