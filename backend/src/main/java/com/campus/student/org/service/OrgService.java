package com.campus.student.org.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.common.BizException;
import com.campus.student.common.Constants;
import com.campus.student.common.IdCount;
import com.campus.student.common.OptionVO;
import com.campus.student.common.PageResult;
import com.campus.student.org.domain.Clazz;
import com.campus.student.org.domain.College;
import com.campus.student.org.domain.Dorm;
import com.campus.student.org.domain.Major;
import com.campus.student.org.dto.TreeNode;
import com.campus.student.org.mapper.ClazzMapper;
import com.campus.student.org.mapper.CollegeMapper;
import com.campus.student.org.mapper.DormMapper;
import com.campus.student.org.mapper.MajorMapper;
import com.campus.student.security.DataScope;
import com.campus.student.security.ScopeContext;
import com.campus.student.student.domain.Student;
import com.campus.student.student.mapper.StudentMapper;
import com.campus.student.system.domain.SysUser;
import com.campus.student.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 组织架构业务：学院 / 专业 / 班级 / 宿舍 + 组织树。
 *
 * 所有删除都是软删除（写 deleted_at），且删除前做「下级占用校验」——
 * 不做级联删除，避免删学院把整院学生档案带走（见 v2.1 §3.4）。
 */
@Service
@RequiredArgsConstructor
public class OrgService {

    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;
    private final DormMapper dormMapper;
    private final StudentMapper studentMapper;
    private final SysUserMapper sysUserMapper;

    private static final LocalDateTime ND = Constants.NOT_DELETED;

    // =================================================================
    // 学院
    // =================================================================

    public PageResult<College> collegePage(String keyword, long page, long size) {
        LambdaQueryWrapper<College> w = Wrappers.<College>lambdaQuery()
                .eq(College::getDeletedAt, ND)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(College::getName, keyword).or().like(College::getCode, keyword))
                .orderByAsc(College::getId);

        Page<College> p = collegeMapper.selectPage(new Page<>(page, size), w);
        fillMajorCount(p.getRecords());
        return PageResult.of(p);
    }

    public List<College> collegeOptions() {
        return collegeMapper.selectList(Wrappers.<College>lambdaQuery()
                .eq(College::getDeletedAt, ND)
                .eq(College::getStatus, 1)
                .orderByAsc(College::getCode));
    }

    public Long collegeSave(College form) {
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getId() == null) {
            form.setDeletedAt(null);          // 交给数据库默认值（哨兵）
            form.setCreatedAt(null);
            form.setUpdatedAt(null);
            collegeMapper.insert(form);
        } else {
            collegeOrThrow(form.getId());
            form.setDeletedAt(null);          // 不覆盖
            collegeMapper.updateById(form);
        }
        return form.getId();
    }

    public void collegeDelete(Long id) {
        collegeOrThrow(id);
        long used = majorMapper.selectCount(Wrappers.<Major>lambdaQuery()
                .eq(Major::getCollegeId, id)
                .eq(Major::getDeletedAt, ND));
        if (used > 0) {
            throw BizException.hasChildren("该学院下还有 " + used + " 个专业，请先删除或调整专业归属");
        }
        softDeleteCollege(id);
    }

    private College collegeOrThrow(Long id) {
        College c = collegeMapper.selectById(id);
        if (c == null || !ND.equals(c.getDeletedAt())) {
            throw BizException.notFound("学院");
        }
        return c;
    }

    private void softDeleteCollege(Long id) {
        collegeMapper.update(null, Wrappers.<College>lambdaUpdate()
                .set(College::getDeletedAt, LocalDateTime.now())
                .eq(College::getId, id));
    }

    private void fillMajorCount(List<College> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(College::getId).toList();
        Map<Long, Long> cnt = toMap(majorMapper.countByCollegeIds(ids));
        list.forEach(c -> c.setMajorCount(cnt.getOrDefault(c.getId(), 0L).intValue()));
    }

    // =================================================================
    // 专业
    // =================================================================

    public PageResult<Major> majorPage(Long collegeId, String keyword, long page, long size) {
        LambdaQueryWrapper<Major> w = Wrappers.<Major>lambdaQuery()
                .eq(Major::getDeletedAt, ND)
                .eq(collegeId != null, Major::getCollegeId, collegeId)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(Major::getName, keyword).or().like(Major::getCode, keyword))
                .orderByAsc(Major::getCollegeId).orderByAsc(Major::getId);

        Page<Major> p = majorMapper.selectPage(new Page<>(page, size), w);
        fillMajorExtra(p.getRecords());
        return PageResult.of(p);
    }

    public List<Major> majorOptions(Long collegeId) {
        return majorMapper.selectList(Wrappers.<Major>lambdaQuery()
                .eq(Major::getDeletedAt, ND)
                .eq(Major::getStatus, 1)
                .eq(collegeId != null, Major::getCollegeId, collegeId)
                .orderByAsc(Major::getCode));
    }

    public Long majorSave(Major form) {
        collegeOrThrow(form.getCollegeId());
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getId() == null) {
            form.setDeletedAt(null);
            form.setCreatedAt(null);
            form.setUpdatedAt(null);
            majorMapper.insert(form);
        } else {
            majorOrThrow(form.getId());
            form.setDeletedAt(null);
            majorMapper.updateById(form);
        }
        return form.getId();
    }

    public void majorDelete(Long id) {
        majorOrThrow(id);
        long used = clazzMapper.selectCount(Wrappers.<Clazz>lambdaQuery()
                .eq(Clazz::getMajorId, id)
                .eq(Clazz::getDeletedAt, ND));
        if (used > 0) {
            throw BizException.hasChildren("该专业下还有 " + used + " 个班级，请先删除或调整班级归属");
        }
        majorMapper.update(null, Wrappers.<Major>lambdaUpdate()
                .set(Major::getDeletedAt, LocalDateTime.now())
                .eq(Major::getId, id));
    }

    private Major majorOrThrow(Long id) {
        Major m = majorMapper.selectById(id);
        if (m == null || !ND.equals(m.getDeletedAt())) {
            throw BizException.notFound("专业");
        }
        return m;
    }

    private void fillMajorExtra(List<Major> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(Major::getId).toList();
        List<Long> collegeIds = list.stream().map(Major::getCollegeId).distinct().toList();

        Map<Long, String> collegeNames = collegeMapper.selectBatchIds(collegeIds).stream()
                .collect(Collectors.toMap(College::getId, College::getName));
        Map<Long, Long> clazzCnt = toMap(clazzMapper.countByMajorIds(ids));

        list.forEach(m -> {
            m.setCollegeName(collegeNames.get(m.getCollegeId()));
            m.setClazzCount(clazzCnt.getOrDefault(m.getId(), 0L).intValue());
        });
    }

    // =================================================================
    // 班级
    // =================================================================

    public PageResult<Clazz> clazzPage(Long majorId, Long collegeId, String keyword, long page, long size) {
        List<Long> majorIdsOfCollege = null;
        if (collegeId != null && majorId == null) {
            majorIdsOfCollege = majorMapper.selectList(Wrappers.<Major>lambdaQuery()
                            .eq(Major::getCollegeId, collegeId)
                            .eq(Major::getDeletedAt, ND))
                    .stream().map(Major::getId).toList();
            if (majorIdsOfCollege.isEmpty()) {
                return PageResult.of(new ArrayList<>(), page, size, 0);
            }
        }

        LambdaQueryWrapper<Clazz> w = Wrappers.<Clazz>lambdaQuery()
                .eq(Clazz::getDeletedAt, ND)
                .eq(majorId != null, Clazz::getMajorId, majorId)
                .in(majorIdsOfCollege != null, Clazz::getMajorId, majorIdsOfCollege)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(Clazz::getName, keyword).or().like(Clazz::getGrade, keyword))
                .orderByAsc(Clazz::getMajorId).orderByAsc(Clazz::getId);

        // 数据范围：非全量用户只能看自己范围内的班级
        DataScope scope = ScopeContext.get();
        if (scope != null && !scope.isAll()) {
            Set<Long> allowed = scope.getClazzIds();
            if (allowed.isEmpty()) {
                return PageResult.of(new ArrayList<>(), page, size, 0);
            }
            w.in(Clazz::getId, allowed);
        }

        Page<Clazz> p = clazzMapper.selectPage(new Page<>(page, size), w);
        fillClazzExtra(p.getRecords());
        return PageResult.of(p);
    }

    public List<Clazz> clazzOptions(Long majorId) {
        return clazzMapper.selectList(Wrappers.<Clazz>lambdaQuery()
                .eq(Clazz::getDeletedAt, ND)
                .eq(Clazz::getStatus, 1)
                .eq(majorId != null, Clazz::getMajorId, majorId)
                .orderByAsc(Clazz::getName));
    }

    public Long clazzSave(Clazz form) {
        majorOrThrow(form.getMajorId());
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getId() == null) {
            form.setDeletedAt(null);
            form.setCreatedAt(null);
            form.setUpdatedAt(null);
            clazzMapper.insert(form);
        } else {
            clazzOrThrow(form.getId());
            form.setDeletedAt(null);
            clazzMapper.updateById(form);
        }
        return form.getId();
    }

    public void clazzDelete(Long id) {
        clazzOrThrow(id);
        long used = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                .eq(Student::getClazzId, id)
                .eq(Student::getDeletedAt, ND));
        if (used > 0) {
            throw BizException.hasChildren("该班级下还有 " + used + " 名学生，请先转班或删除学生档案");
        }
        clazzMapper.update(null, Wrappers.<Clazz>lambdaUpdate()
                .set(Clazz::getDeletedAt, LocalDateTime.now())
                .eq(Clazz::getId, id));
    }

    private Clazz clazzOrThrow(Long id) {
        Clazz c = clazzMapper.selectById(id);
        if (c == null || !ND.equals(c.getDeletedAt())) {
            throw BizException.notFound("班级");
        }
        return c;
    }

    private void fillClazzExtra(List<Clazz> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(Clazz::getId).toList();
        List<Long> majorIds = list.stream().map(Clazz::getMajorId).distinct().toList();
        List<Long> teacherIds = list.stream().map(Clazz::getHeadTeacherId)
                .filter(java.util.Objects::nonNull).distinct().toList();

        Map<Long, Major> majorMap = majorMapper.selectBatchIds(majorIds).stream()
                .collect(Collectors.toMap(Major::getId, Function.identity()));

        List<Long> collegeIds = majorMap.values().stream()
                .map(Major::getCollegeId).distinct().toList();
        Map<Long, String> collegeNames = collegeIds.isEmpty() ? Map.of()
                : collegeMapper.selectBatchIds(collegeIds).stream()
                    .collect(Collectors.toMap(College::getId, College::getName));

        Map<Long, String> teacherNames = teacherIds.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(teacherIds).stream()
                    .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));

        Map<Long, Long> stuCnt = toMap(studentMapper.countByClazzIds(ids));

        list.forEach(c -> {
            Major m = majorMap.get(c.getMajorId());
            c.setMajorName(m == null ? null : m.getName());
            c.setCollegeName(m == null ? null : collegeNames.get(m.getCollegeId()));
            c.setHeadTeacherName(c.getHeadTeacherId() == null ? null
                    : teacherNames.get(c.getHeadTeacherId()));
            c.setStudentCount(stuCnt.getOrDefault(c.getId(), 0L).intValue());
        });
    }

    // =================================================================
    // 宿舍
    // =================================================================

    public PageResult<Dorm> dormPage(String keyword, Integer gender, Long clazzId, long page, long size) {
        LambdaQueryWrapper<Dorm> w = Wrappers.<Dorm>lambdaQuery()
                .eq(Dorm::getDeletedAt, ND)
                .eq(gender != null, Dorm::getGender, gender)
                .eq(clazzId != null, Dorm::getClazzId, clazzId)
                .and(StringUtils.hasText(keyword), q -> q
                        .like(Dorm::getBuilding, keyword).or().like(Dorm::getRoomNo, keyword))
                .orderByAsc(Dorm::getBuilding).orderByAsc(Dorm::getRoomNo);

        // 数据范围：辅导员按「班级归属」看宿舍，舍长按「宿舍」看宿舍
        DataScope scope = ScopeContext.get();
        if (scope != null && !scope.isAll()) {
            Set<Long> clazzIds = scope.getClazzIds();
            Set<Long> dormIds = scope.getDormIds();
            if (clazzIds.isEmpty() && dormIds.isEmpty()) {
                return PageResult.of(new ArrayList<>(), page, size, 0);
            }
            w.and(q -> {
                boolean first = true;
                if (!clazzIds.isEmpty()) {
                    q.in(Dorm::getClazzId, clazzIds);
                    first = false;
                }
                if (!dormIds.isEmpty()) {
                    if (!first) {
                        q.or();
                    }
                    q.in(Dorm::getId, dormIds);
                }
            });
        }

        Page<Dorm> p = dormMapper.selectPage(new Page<>(page, size), w);
        fillDormExtra(p.getRecords());
        return PageResult.of(p);
    }

    public List<Dorm> dormOptions(Long clazzId) {
        return dormMapper.selectList(Wrappers.<Dorm>lambdaQuery()
                .eq(Dorm::getDeletedAt, ND)
                .eq(Dorm::getStatus, 1)
                .eq(clazzId != null, Dorm::getClazzId, clazzId)
                .orderByAsc(Dorm::getBuilding).orderByAsc(Dorm::getRoomNo));
    }

    public Long dormSave(Dorm form) {
        if (form.getClazzId() != null) {
            clazzOrThrow(form.getClazzId());
        }
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getGender() == null) {
            form.setGender(0);
        }
        if (form.getId() == null) {
            form.setDeletedAt(null);
            form.setCreatedAt(null);
            dormMapper.insert(form);
        } else {
            dormOrThrow(form.getId());
            form.setDeletedAt(null);
            dormMapper.updateById(form);
        }
        return form.getId();
    }

    public void dormDelete(Long id) {
        dormOrThrow(id);
        long used = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                .eq(Student::getDormId, id)
                .eq(Student::getDeletedAt, ND));
        if (used > 0) {
            throw BizException.hasChildren("该宿舍还有 " + used + " 名学生入住，请先调宿或清空再删除");
        }
        dormMapper.update(null, Wrappers.<Dorm>lambdaUpdate()
                .set(Dorm::getDeletedAt, LocalDateTime.now())
                .eq(Dorm::getId, id));
    }

    private Dorm dormOrThrow(Long id) {
        Dorm d = dormMapper.selectById(id);
        if (d == null || !ND.equals(d.getDeletedAt())) {
            throw BizException.notFound("宿舍");
        }
        return d;
    }

    private void fillDormExtra(List<Dorm> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> ids = list.stream().map(Dorm::getId).toList();
        List<Long> clazzIds = list.stream().map(Dorm::getClazzId)
                .filter(java.util.Objects::nonNull).distinct().toList();

        Map<Long, String> clazzNames = clazzIds.isEmpty() ? Map.of()
                : clazzMapper.selectBatchIds(clazzIds).stream()
                    .collect(Collectors.toMap(Clazz::getId, Clazz::getName));
        Map<Long, Long> occ = toMap(studentMapper.countByDormIds(ids));

        list.forEach(d -> {
            d.setClazzName(d.getClazzId() == null ? null : clazzNames.get(d.getClazzId()));
            d.setOccupantCount(occ.getOrDefault(d.getId(), 0L).intValue());
            d.setHeadName(dormMapper.findHeadName(d.getId()));
        });
    }

    // =================================================================
    // 组织树
    // =================================================================

    /**
     * 一次查全部明细在内存里拼树。
     * 组织数据量小（学院<20、专业<200、班级<2000），比递归查询更简单也更快。
     */
    public Map<String, Object> tree() {
        List<College> colleges = collegeMapper.selectList(Wrappers.<College>lambdaQuery()
                .eq(College::getDeletedAt, ND).orderByAsc(College::getCode));
        List<Major> majors = majorMapper.selectList(Wrappers.<Major>lambdaQuery()
                .eq(Major::getDeletedAt, ND).orderByAsc(Major::getId));
        List<Clazz> clazzes = clazzMapper.selectList(Wrappers.<Clazz>lambdaQuery()
                .eq(Clazz::getDeletedAt, ND).orderByAsc(Clazz::getId));

        // 树也受数据范围约束：否则班委能通过人数反推全校规模
        DataScope scope = ScopeContext.get();
        if (scope != null && !scope.isAll()) {
            Set<Long> allowedClazz = scope.getClazzIds();
            clazzes = clazzes.stream()
                    .filter(c -> allowedClazz.contains(c.getId()))
                    .toList();
        }
        final List<Clazz> clazzList = clazzes;

        Map<Long, Long> clazzStu = toMap(studentMapper.countAllByClazz());

        Map<Long, List<Clazz>> clazzByMajor = clazzList.stream()
                .collect(Collectors.groupingBy(Clazz::getMajorId));
        Map<Long, List<Major>> majorByCollege = majors.stream()
                .collect(Collectors.groupingBy(Major::getCollegeId));

        List<TreeNode> collegeNodes = new ArrayList<>();
        for (College c : colleges) {
            TreeNode cn = new TreeNode(c.getId(), c.getName(), "college");
            for (Major m : majorByCollege.getOrDefault(c.getId(), List.of())) {
                TreeNode mn = new TreeNode(m.getId(), m.getName(), "major");
                for (Clazz z : clazzByMajor.getOrDefault(m.getId(), List.of())) {
                    mn.getChildren().add(new TreeNode(
                            z.getId(), z.getName(), "clazz",
                            clazzStu.getOrDefault(z.getId(), 0L).intValue()));
                }
                cn.getChildren().add(mn);
            }
            collegeNodes.add(cn);
        }

        // 宿舍树：楼栋 → 房间
        List<Dorm> dorms = dormMapper.selectList(Wrappers.<Dorm>lambdaQuery()
                .eq(Dorm::getDeletedAt, ND)
                .orderByAsc(Dorm::getBuilding).orderByAsc(Dorm::getRoomNo));

        if (scope != null && !scope.isAll()) {
            Set<Long> cIds = scope.getClazzIds();
            Set<Long> dIds = scope.getDormIds();
            dorms = dorms.stream()
                    .filter(d -> dIds.contains(d.getId())
                            || (d.getClazzId() != null && cIds.contains(d.getClazzId())))
                    .toList();
        }

        Map<Long, Long> dormOcc = toMap(studentMapper.countAllByDorm());

        Map<String, List<Dorm>> byBuilding = new LinkedHashMap<>();
        dorms.forEach(d -> byBuilding.computeIfAbsent(d.getBuilding(), k -> new ArrayList<>()).add(d));

        List<TreeNode> buildingNodes = new ArrayList<>();
        byBuilding.forEach((building, list) -> {
            TreeNode bn = new TreeNode(null, building, "building");
            for (Dorm d : list) {
                bn.getChildren().add(new TreeNode(
                        d.getId(), d.getRoomNo(), "dorm",
                        dormOcc.getOrDefault(d.getId(), 0L).intValue()));
            }
            buildingNodes.add(bn);
        });

        Map<String, Object> result = new HashMap<>();
        result.put("colleges", collegeNodes);
        result.put("dorms", buildingNodes);
        return result;
    }

    public List<OptionVO> teacherOptions() {
        return sysUserMapper.listTeachers();
    }

    // =================================================================

    private static Map<Long, Long> toMap(List<IdCount> list) {
        if (list == null || list.isEmpty()) return Map.of();
        return list.stream().collect(Collectors.toMap(
                IdCount::getId, ic -> ic.getCnt() == null ? 0L : ic.getCnt()));
    }
}
