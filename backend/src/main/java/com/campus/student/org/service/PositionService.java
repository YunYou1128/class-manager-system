package com.campus.student.org.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.student.common.BizException;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeResolver;
import com.campus.student.org.domain.Position;
import com.campus.student.org.domain.StudentPosition;
import com.campus.student.org.dto.AppointForm;
import com.campus.student.org.dto.PositionRecordVO;
import com.campus.student.org.mapper.PositionMapper;
import com.campus.student.org.mapper.StudentPositionMapper;
import com.campus.student.student.domain.Student;
import com.campus.student.student.mapper.StudentMapper;
import com.campus.student.student.service.StudentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 职务任命 / 免职。
 *
 * 关键约束（v2.1 §3.3）：
 *   ① 只有管理员与辅导员能任命/免职 —— 班委**没有**这个权限，防止自我提权
 *   ② 辅导员只能任命本班学生（用数据范围校验，不另写一套判断）
 *   ③ **一个宿舍只允许一个在任舍长** —— 用 SELECT ... FOR UPDATE 保证并发安全
 *   ④ 归属（班级/宿舍）由服务端按 scopeType 推导，不接受前端传值
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PositionService {

    private final PositionMapper positionMapper;
    private final StudentPositionMapper spMapper;
    private final StudentMapper studentMapper;
    private final StudentService studentService;

    private static final int SCOPE_CLASS = 1;
    private static final int SCOPE_DORM = 2;

    // =================================================================

    public List<Position> listEnabled() {
        return positionMapper.selectList(Wrappers.<Position>lambdaQuery()
                .eq(Position::getEnabled, 1)
                .orderByAsc(Position::getScopeType)
                .orderByAsc(Position::getSort));
    }

    public List<PositionRecordVO> listRecords(Long studentId) {
        Student s = loadStudent(studentId);
        studentService.assertAccessible(s.getId(), s.getClazzId(), s.getDormId());
        List<PositionRecordVO> list = spMapper.listRecords(studentId);
        list.forEach(v -> v.setActive(v.getEndDate() == null));
        return list;
    }

    /**
     * 任命。
     */
    @Transactional
    public Long appoint(Long studentId, AppointForm form) {
        Student s = loadStudent(studentId);
        // 范围校验：辅导员只能操作本班学生；管理员不受限
        studentService.assertAccessible(s.getId(), s.getClazzId(), s.getDormId());

        if (s.getStatus() == null || s.getStatus() != 1) {
            throw BizException.badRequest("该学生当前不在读，不能任命职务");
        }

        Position p = positionMapper.selectById(form.getPositionId());
        if (p == null || p.getEnabled() == null || p.getEnabled() != 1) {
            throw BizException.notFound("职务");
        }
        if (form.getStartDate() == null || form.getStartDate().isAfter(LocalDate.now())) {
            throw BizException.badRequest("任职开始日期不能晚于今天");
        }

        StudentPosition sp = new StudentPosition();
        sp.setStudentId(studentId);
        sp.setPositionId(p.getId());
        sp.setStartDate(form.getStartDate());
        sp.setAppointedBy(currentUserId());
        sp.setRemark(form.getRemark());

        if (p.getScopeType() != null && p.getScopeType() == SCOPE_CLASS) {
            if (s.getClazzId() == null) {
                throw BizException.badRequest("该学生尚未分班，无法任命班级级职务");
            }
            sp.setClazzId(s.getClazzId());
        } else if (p.getScopeType() != null && p.getScopeType() == SCOPE_DORM) {
            if (s.getDormId() == null) {
                throw BizException.badRequest("该学生没有宿舍，无法任命宿舍级职务");
            }
            // 先锁住该宿舍的在任宿舍级职务，再判断 —— 防止并发任命出两个舍长
            List<Long> active = spMapper.lockActiveDormPositions(s.getDormId());
            if (!active.isEmpty()) {
                throw BizException.hasChildren("该宿舍已有在任舍长，请先免去原舍长再任命");
            }
            sp.setDormId(s.getDormId());
        } else {
            throw BizException.badRequest("职务作用范围配置不正确");
        }

        // 同一学生同一职务不允许重复在任
        if (!spMapper.lockActiveSamePosition(studentId, p.getId()).isEmpty()) {
            throw BizException.hasChildren("该学生已担任「" + p.getName() + "」，无需重复任命");
        }

        spMapper.insert(sp);
        log.info("任命职务：学生 {} → {}（范围 {}），操作人 {}",
                studentId, p.getName(),
                p.getScopeType() == SCOPE_CLASS ? "班级 " + s.getClazzId() : "宿舍 " + s.getDormId(),
                currentUsername());
        return sp.getId();
    }

    /**
     * 免职。只写 end_date，不删除记录 —— 任职是历史。
     */
    @Transactional
    public void dismiss(Long studentId, Long recordId) {
        Student s = loadStudent(studentId);
        studentService.assertAccessible(s.getId(), s.getClazzId(), s.getDormId());

        StudentPosition sp = spMapper.selectById(recordId);
        if (sp == null || !sp.getStudentId().equals(studentId)) {
            throw BizException.notFound("任职记录");
        }
        if (sp.getEndDate() != null) {
            throw BizException.hasChildren("该任职已结束，无需重复免职");
        }
        LocalDate today = LocalDate.now();
        // 兜底：开始日期在未来时，结束日期不早于开始日期
        sp.setEndDate(sp.getStartDate() != null && sp.getStartDate().isAfter(today) ? sp.getStartDate() : today);
        spMapper.updateById(sp);
        log.info("免去职务记录 {}（学生 {}），操作人 {}", recordId, studentId, currentUsername());
    }

    // =================================================================

    private Student loadStudent(Long studentId) {
        Student s = studentMapper.selectById(studentId);
        if (s == null || !com.campus.student.common.Constants.NOT_DELETED.equals(s.getDeletedAt())) {
            throw BizException.notFound("学生");
        }
        return s;
    }

    private Long currentUserId() {
        LoginUser u = ScopeResolver.current();
        return u == null ? null : u.getId();
    }

    private String currentUsername() {
        LoginUser u = ScopeResolver.current();
        return u == null ? "anonymous" : u.getUsername();
    }
}
