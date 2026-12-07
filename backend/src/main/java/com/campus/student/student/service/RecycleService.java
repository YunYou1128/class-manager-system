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
import com.campus.student.org.domain.StudentPosition;
import com.campus.student.org.mapper.ClazzMapper;
import com.campus.student.org.mapper.DormMapper;
import com.campus.student.org.mapper.StudentPositionMapper;
import com.campus.student.student.domain.Student;
import com.campus.student.student.domain.StudentChange;
import com.campus.student.student.dto.RecycleStudentVO;
import com.campus.student.student.mapper.StudentChangeMapper;
import com.campus.student.student.mapper.StudentMapper;
import com.campus.student.system.domain.SysUser;
import com.campus.student.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生档案回收站。
 *
 * 只给管理员用（recycle:read / restore / purge 三个权限点只授给了 admin）。
 * 理由：回收站看到的是已被删除的完整档案，属于管理级功能；
 * 辅导员如需恢复，应由管理员操作。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecycleService {

    private final StudentMapper studentMapper;
    private final StudentPositionMapper positionMapper;
    private final StudentChangeMapper changeMapper;
    private final SysUserMapper sysUserMapper;
    private final ClazzMapper clazzMapper;
    private final DormMapper dormMapper;

    private static final LocalDateTime ND = Constants.NOT_DELETED;

    // =================================================================

    public PageResult<RecycleStudentVO> page(String keyword, long page, long size) {
        IPage<RecycleStudentVO> p = studentMapper.selectDeletedPage(new Page<>(page, size), keyword);
        return PageResult.of(p);
    }

    /**
     * 恢复。
     *
     * 恢复不是简单地把 deleted_at 改回去 —— 必须处理两类冲突：
     *   ① 学号/身份证 已被别的学生占用（唯一索引会直接报错，得先给出人能看懂的原因）
     *   ② 原班级/宿舍 已被删除（保留原 id 会指向不存在的班级，置空并告知）
     *
     * @return 需要提示用户的警告（例如"原班级已删除，已置为未分班"）
     */
    @Transactional
    public List<String> restore(Long id) {
        Student s = loadFromRecycle(id);
        List<String> warnings = new ArrayList<>();

        // ① 学号冲突
        long noDup = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                .eq(Student::getStudentNo, s.getStudentNo())
                .eq(Student::getDeletedAt, ND));
        if (noDup > 0) {
            throw BizException.hasChildren("学号「" + s.getStudentNo() + "」已被其他学生占用，无法恢复");
        }

        // ① 身份证冲突
        if (s.getIdCard() != null && !s.getIdCard().isBlank()) {
            long idDup = studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                    .eq(Student::getIdCard, s.getIdCard())
                    .eq(Student::getDeletedAt, ND));
            if (idDup > 0) {
                throw BizException.hasChildren(
                        "身份证 " + IdCardUtil.mask(s.getIdCard()) + " 已被其他学生占用，无法恢复");
            }
        }

        // ② 班级是否还在
        if (s.getClazzId() != null) {
            Clazz c = clazzMapper.selectById(s.getClazzId());
            if (c == null || !ND.equals(c.getDeletedAt())) {
                s.setClazzId(null);
                warnings.add("原班级已被删除，恢复后该学生为「未分班」，请重新分配班级");
            }
        }

        // ② 宿舍是否还在
        if (s.getDormId() != null) {
            Dorm d = dormMapper.selectById(s.getDormId());
            if (d == null || !ND.equals(d.getDeletedAt())) {
                s.setDormId(null);
                warnings.add("原宿舍已被删除，恢复后该学生为「无宿舍」，请重新安排住宿");
            }
        }

        s.setDeletedAt(ND);
        studentMapper.updateById(s);
        log.info("恢复学生档案：{} {}（id={}）", s.getStudentNo(), s.getName(), id);
        return warnings;
    }

    /**
     * 彻底删除（物理删除，不可恢复）。
     *
     * 有三张表通过外键引用 student（student_position / student_change / sys_user）。
     * 前两张是学生的从属数据，随档案一起删；
     * **sys_user 不删** —— 有登录账号说明这个人是"有身份的人"，贸然删账号会让人登不上系统，
     * 这里直接拒绝，要求先处理账号。
     */
    @Transactional
    public void purge(Long id) {
        Student s = loadFromRecycle(id);

        long accounts = sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStudentId, id));
        if (accounts > 0) {
            throw BizException.hasChildren(
                    "该学生仍绑定 " + accounts + " 个登录账号，请先在账号管理中处理后再彻底删除");
        }

        positionMapper.delete(Wrappers.<StudentPosition>lambdaQuery()
                .eq(StudentPosition::getStudentId, id));
        changeMapper.delete(Wrappers.<StudentChange>lambdaQuery()
                .eq(StudentChange::getStudentId, id));
        studentMapper.deleteById(id);

        log.warn("彻底删除学生档案：{} {}（id={}）", s.getStudentNo(), s.getName(), id);
    }

    // =================================================================

    private Student loadFromRecycle(Long id) {
        Student s = studentMapper.selectById(id);
        if (s == null) {
            throw BizException.notFound("学生");
        }
        if (ND.equals(s.getDeletedAt())) {
            throw BizException.badRequest("该学生不在回收站中（未被删除）");
        }
        return s;
    }
}
