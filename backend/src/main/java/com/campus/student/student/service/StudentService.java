package com.campus.student.student.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.common.BizException;
import com.campus.student.common.Constants;
import com.campus.student.common.PageResult;
import com.campus.student.common.util.IdCardUtil;
import com.campus.student.org.domain.Clazz;
import com.campus.student.org.domain.Dorm;
import com.campus.student.org.mapper.ClazzMapper;
import com.campus.student.org.mapper.DormMapper;
import com.campus.student.security.DataScope;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeContext;
import com.campus.student.security.ScopeResolver;
import com.campus.student.student.domain.Student;
import com.campus.student.student.dto.MyContactForm;
import com.campus.student.student.dto.StudentForm;
import com.campus.student.student.dto.StudentQuery;
import com.campus.student.student.dto.StudentVO;
import com.campus.student.student.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 学生档案业务。
 *
 * 三层校验都在这里落地：
 *   ① 功能权限 —— 由 Controller 的 @RequirePermission 拦（student:read / update / delete）
 *   ② 数据范围 —— 列表下推到 SQL（scopeFilter），单条用 canAccess 判定
 *   ③ 字段权限 —— 班委/学生只能改联系方式类字段
 */
@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentMapper studentMapper;
    private final ClazzMapper clazzMapper;
    private final DormMapper dormMapper;
    private final ScopeResolver scopeResolver;

    private static final LocalDateTime ND = Constants.NOT_DELETED;

    // =================================================================
    // 查询
    // =================================================================

    public PageResult<StudentVO> page(StudentQuery q, long page, long size) {
        DataScope scope = ScopeContext.get();
        if (scope == null) {
            scope = new DataScope(false, null, java.util.Set.of(), java.util.Set.of());
        }
        // 范围为空时直接返回空页，不必查库
        if (!scope.isAll() && scope.isEmpty()) {
            return PageResult.of(List.of(), page, size, 0);
        }

        IPage<StudentVO> p = studentMapper.selectVoPage(new Page<>(page, size), q, scope);
        p.getRecords().forEach(vo -> mask(vo, false));
        return PageResult.of(p);
    }

    public Map<String, Object> detail(Long id) {
        StudentVO vo = studentMapper.selectVoById(id);
        if (vo == null) {
            throw BizException.notFound("学生");
        }
        assertCanAccess(vo);
        mask(vo, true);

        List<String> positions = studentMapper.findActivePositionNames(id);
        vo.setPositionText(positions.isEmpty() ? null : String.join(" / ", positions));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("student", vo);
        m.put("changes", studentMapper.findChanges(id));
        return m;
    }

    /**
     * 单条记录的范围判定。
     * 必须按 id 查库取真实归属，绝不信任前端传来的班级/宿舍参数。
     */
    private void assertCanAccess(StudentVO vo) {
        assertAccessible(vo.getId(), vo.getClazzId(), vo.getDormId());
    }

    /** 供其它服务（如学籍异动）复用的范围判定 */
    public void assertAccessible(Long studentId, Long clazzId, Long dormId) {
        DataScope scope = ScopeContext.get();
        if (scope == null || scope.isAll()) {
            return;
        }
        boolean ok = (scope.getSelfId() != null && scope.getSelfId().equals(studentId))
                || (clazzId != null && scope.getClazzIds().contains(clazzId))
                || (dormId != null && scope.getDormIds().contains(dormId));
        if (!ok) {
            throw new BizException(40301, "无权访问该学生");
        }
    }

    // =================================================================
    // 写
    // =================================================================

    @Transactional
    public Long create(StudentForm form) {
        validateAndFill(form, null);

        Student s = new Student();
        copy(form, s);
        s.setCreatedBy(currentUserId());
        s.setDeletedAt(null);          // 交给数据库哨兵默认值
        s.setIdCard(blankToNull(s.getIdCard()));
        studentMapper.insert(s);
        return s.getId();
    }

    @Transactional
    public Long update(Long id, StudentForm form) {
        Student db = studentMapper.selectById(id);
        if (db == null || !ND.equals(db.getDeletedAt())) {
            throw BizException.notFound("学生");
        }
        // 范围校验：能改的前提是能看
        StudentVO vo = new StudentVO();
        vo.setId(db.getId());
        vo.setClazzId(db.getClazzId());
        vo.setDormId(db.getDormId());
        assertCanAccess(vo);

        // 防护（必须在字段权限校验之前）：
        // 无 student:sensitive 权限的人看到的是脱敏值（含 *），
        // 若前端把脱敏串回填再提交，视为「不修改」而不是「改成新身份证」。
        if (form.getIdCard() != null && form.getIdCard().contains("*")) {
            form.setIdCard(null);
        }

        assertFieldPermission(form, db);
        validateAndFill(form, id);

        copy(form, db);
        db.setIdCard(blankToNull(db.getIdCard()));
        db.setUpdatedBy(currentUserId());
        studentMapper.updateById(db);
        return id;
    }

    @Transactional
    public void delete(Long id) {
        Student db = studentMapper.selectById(id);
        if (db == null || !ND.equals(db.getDeletedAt())) {
            throw BizException.notFound("学生");
        }
        StudentVO vo = new StudentVO();
        vo.setId(db.getId());
        vo.setClazzId(db.getClazzId());
        vo.setDormId(db.getDormId());
        assertCanAccess(vo);

        studentMapper.update(null, Wrappers.<Student>lambdaUpdate()
                .set(Student::getDeletedAt, LocalDateTime.now())
                .set(Student::getUpdatedBy, currentUserId())
                .eq(Student::getId, id));
    }

    /**
     * 字段权限：非「管理员 / 辅导员」只能改联系方式类字段。
     * 班委能看全班，但不该能改别人的学籍与身份信息。
     */
    private void assertFieldPermission(StudentForm form, Student db) {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(40101, "未登录");
        }
        if (user.hasRole("admin") || user.hasRole("counselor")) {
            return;
        }
        if (isChanged(form.getStudentNo(), db.getStudentNo())
                || isChanged(form.getName(), db.getName())
                || isChanged(form.getIdCard(), db.getIdCard())
                || isChanged(form.getMajorId(), db.getMajorId())
                || isChanged(form.getClazzId(), db.getClazzId())
                || isChanged(form.getDormId(), db.getDormId())
                || isChanged(form.getStatus(), db.getStatus())
                || isChanged(form.getEnrollDate(), db.getEnrollDate())) {
            throw new BizException(40303, "当前身份仅可修改联系方式与紧急联系人");
        }
    }

    /**
     * 判断某字段是否被「改动」。
     *
     * 语义：表单未传（null）= 不修改，不算变更。
     * 否则班委只改手机号时，因为没传身份证就会被判成「把身份证改成空」而误拦。
     * 清空字段的需求由辅导员/管理员处理（他们不走这条校验）。
     */
    private boolean isChanged(Object formValue, Object dbValue) {
        if (formValue == null) {
            return false;
        }
        return !Objects.equals(formValue, dbValue);
    }

    /**
     * 校验 + 补全：
     *   - 学号/身份证唯一性
     *   - 身份证 18 位校验位
     *   - 生日/性别为空时用身份证推导
     *   - 班级必须属于所选专业；宿舍必须存在
     */
    private void validateAndFill(StudentForm form, Long excludeId) {
        // 学号唯一
        long sameNo = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                .eq(Student::getStudentNo, form.getStudentNo().trim())
                .eq(Student::getDeletedAt, ND)
                .ne(excludeId != null, Student::getId, excludeId));
        if (sameNo > 0) {
            throw BizException.duplicate("学号「" + form.getStudentNo() + "」已存在");
        }

        String idCard = blankToNull(form.getIdCard());
        if (idCard != null) {
            idCard = idCard.trim().toUpperCase();
            if (!IdCardUtil.isValid(idCard)) {
                throw BizException.badRequest("身份证号不合法（需 18 位且校验位正确）");
            }
            form.setIdCard(idCard);
            long sameId = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                    .eq(Student::getIdCard, idCard)
                    .eq(Student::getDeletedAt, ND)
                    .ne(excludeId != null, Student::getId, excludeId));
            if (sameId > 0) {
                throw BizException.duplicate("该身份证号已存在档案");
            }
            // 从身份证补生日/性别（用户填了就不覆盖）
            if (form.getBirthday() == null) {
                form.setBirthday(IdCardUtil.parseBirthday(idCard));
            }
            if (form.getGender() == null || form.getGender() == 0) {
                form.setGender(IdCardUtil.parseGender(idCard));
            }
        }

        if (form.getGender() == null) {
            form.setGender(0);
        }
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (!StringUtils.hasText(form.getNation())) {
            form.setNation("汉族");
        }

        // 班级必须属于所选专业
        if (form.getClazzId() != null) {
            Clazz c = clazzMapper.selectById(form.getClazzId());
            if (c == null || !ND.equals(c.getDeletedAt())) {
                throw BizException.notFound("班级");
            }
            if (!c.getMajorId().equals(form.getMajorId())) {
                throw BizException.badRequest("所选班级不属于该专业");
            }
        }

        // 宿舍必须存在
        if (form.getDormId() != null) {
            Dorm d = dormMapper.selectById(form.getDormId());
            if (d == null || !ND.equals(d.getDeletedAt())) {
                throw BizException.notFound("宿舍");
            }
        }
    }

    private void copy(StudentForm f, Student s) {
        s.setStudentNo(f.getStudentNo() == null ? null : f.getStudentNo().trim());
        s.setName(f.getName());
        s.setGender(f.getGender());
        s.setBirthday(f.getBirthday());
        s.setIdCard(f.getIdCard());
        s.setNation(f.getNation());
        s.setPolitics(f.getPolitics());
        s.setMajorId(f.getMajorId());
        s.setClazzId(f.getClazzId());
        s.setDormId(f.getDormId());
        s.setEnrollDate(f.getEnrollDate());
        s.setExpectGradDate(f.getExpectGradDate());
        s.setStatus(f.getStatus());
        s.setPhone(f.getPhone());
        s.setEmail(f.getEmail());
        s.setAddress(f.getAddress());
        s.setSourcePlace(f.getSourcePlace());
        s.setNativePlace(f.getNativePlace());
        s.setEmergencyName(f.getEmergencyName());
        s.setEmergencyRelation(f.getEmergencyRelation());
        s.setEmergencyPhone(f.getEmergencyPhone());
        s.setPhotoUrl(f.getPhotoUrl());
        s.setRemark(f.getRemark());
    }

    // =================================================================
    // 我的档案（学生本人视角）
    // =================================================================

    /**
     * 取当前登录账号绑定的学生档案。
     *
     * 与 detail() 的区别：本人看自己的身份证**不脱敏**（自己的证件自己当然能看），
     * 列表的脱敏规则不适用于这个接口。
     */
    public StudentVO myProfile() {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(40101, "未登录或会话已过期");
        }
        if (user.getStudentId() == null) {
            throw new BizException(40301, "当前账号未绑定学生档案（教职工请使用学生档案列表）");
        }
        StudentVO vo = studentMapper.selectVoById(user.getStudentId());
        if (vo == null) {
            throw BizException.notFound("学生档案");
        }
        vo.setHasIdCard(StringUtils.hasText(vo.getIdCard()));

        List<String> positions = studentMapper.findActivePositionNames(vo.getId());
        vo.setPositionText(positions.isEmpty() ? null : String.join(" / ", positions));
        return vo;
    }

    /**
     * 学生本人修改联系方式。
     * 只写这 6 个字段，其他字段即使请求体里带了也不会被处理（DTO 层面就收不到）。
     */
    @Transactional
    public void updateMyContact(MyContactForm form) {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(40101, "未登录或会话已过期");
        }
        if (user.getStudentId() == null) {
            throw new BizException(40301, "当前账号未绑定学生档案");
        }
        studentMapper.update(null, Wrappers.<Student>lambdaUpdate()
                .set(Student::getPhone, blankToNull(form.getPhone()))
                .set(Student::getEmail, blankToNull(form.getEmail()))
                .set(Student::getAddress, blankToNull(form.getAddress()))
                .set(Student::getEmergencyName, blankToNull(form.getEmergencyName()))
                .set(Student::getEmergencyRelation, blankToNull(form.getEmergencyRelation()))
                .set(Student::getEmergencyPhone, blankToNull(form.getEmergencyPhone()))
                .set(Student::getUpdatedBy, user.getId())
                .eq(Student::getId, user.getStudentId())
                .eq(Student::getDeletedAt, ND));
    }

    // =================================================================
    // 脱敏
    // =================================================================

    /**
     * @param detail true=详情（身份证按敏感权限决定是否明文，手机明文）
     *               false=列表（身份证与手机**一律**脱敏，即使管理员也一样）
     *
     * 列表不返回完整身份证是刻意的：列表是最容易被截图、被导出、被翻拍的界面。
     */
    private void mask(StudentVO vo, boolean detail) {
        String rawId = vo.getIdCard();
        vo.setHasIdCard(StringUtils.hasText(rawId));

        if (!detail) {
            if (StringUtils.hasText(rawId)) {
                vo.setIdCard(IdCardUtil.mask(rawId));
            }
            if (vo.getPhone() != null) {
                vo.setPhone(IdCardUtil.maskPhone(vo.getPhone()));
            }
            return;
        }

        if (StringUtils.hasText(rawId) && !hasSensitivePerm()) {
            vo.setIdCard(IdCardUtil.mask(rawId));
        }
    }

    private boolean hasSensitivePerm() {
        LoginUser user = ScopeResolver.current();
        return user != null && user.hasPerm("student:sensitive");
    }

    private Long currentUserId() {
        LoginUser user = ScopeResolver.current();
        return user == null ? null : user.getId();
    }

    private static String blankToNull(String s) {
        return StringUtils.hasText(s) ? s.trim() : null;
    }
}
