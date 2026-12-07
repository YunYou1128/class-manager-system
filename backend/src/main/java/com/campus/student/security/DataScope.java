package com.campus.student.security;

import lombok.Getter;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 当前用户一次请求内的数据范围。
 *
 * 语义：可见集合 = {selfId} ∪ clazzIds 下的学生 ∪ dormIds 下的学生；all 为 true 时不受限。
 * 合并规则是并集（取最宽），不是交集 —— 兼多职的人应该看到更多而不是更少。
 */
@Getter
public class DataScope {

    private final boolean all;
    private final Long selfId;
    private final Set<Long> clazzIds;
    private final Set<Long> dormIds;

    public DataScope(boolean all, Long selfId, Set<Long> clazzIds, Set<Long> dormIds) {
        this.all = all;
        this.selfId = selfId;
        this.clazzIds = clazzIds == null ? Set.of() : clazzIds;
        this.dormIds = dormIds == null ? Set.of() : dormIds;
    }

    public static DataScope all() {
        return new DataScope(true, null, Set.of(), Set.of());
    }

    public static DataScope self(Long selfId) {
        return new DataScope(false, selfId, Set.of(), Set.of());
    }

    /** 没有任何范围（既非 all，也无本人无班级无宿舍） */
    public boolean isEmpty() {
        return !all && selfId == null && clazzIds.isEmpty() && dormIds.isEmpty();
    }

    /** 供 /api/auth/me 展示，前端用来提示「你当前能看哪些数据」 */
    public String describe() {
        if (all) return "全部数据";
        StringBuilder sb = new StringBuilder();
        if (!clazzIds.isEmpty()) sb.append(clazzIds.size()).append(" 个班级");
        if (!dormIds.isEmpty()) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append(dormIds.size()).append(" 个宿舍");
        }
        if (selfId != null) {
            if (sb.length() > 0) sb.append(" + ");
            sb.append("本人");
        }
        return sb.length() == 0 ? "无可见范围" : sb.toString();
    }

    /** 用于日志与调试 */
    public Set<Long> clazzIdsCopy() {
        return new LinkedHashSet<>(clazzIds);
    }
}
