package com.campus.student.student.service;

import com.campus.student.common.BizException;
import com.campus.student.common.Constants;
import com.campus.student.org.domain.Clazz;
import com.campus.student.org.domain.Dorm;
import com.campus.student.org.domain.Major;
import com.campus.student.org.mapper.ClazzMapper;
import com.campus.student.org.mapper.DormMapper;
import com.campus.student.org.mapper.MajorMapper;
import com.campus.student.org.mapper.StudentPositionMapper;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeResolver;
import com.campus.student.student.domain.Student;
import com.campus.student.student.domain.StudentChange;
import com.campus.student.student.dto.ChangeForm;
import com.campus.student.student.mapper.StudentChangeMapper;
import com.campus.student.student.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学籍异动。
 *
 * 一条异动要做三件事，缺一不可：
 *   ① 写 student_change（留痕，含异动前后归属）
 *   ② **联动结束职务**（否则权限会泄漏：退学了还能看全班）
 *   ③ 更新 student 当前归属/状态
 *
 * 第 ② 步是最容易漏的。职务是授权的来源，人走了/调班了/换宿舍了，
 * 原职务必须结束，否则 scope 里还留着他过去的班级。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChangeService {

    private final StudentMapper studentMapper;
    private final StudentChangeMapper changeMapper;
    private final StudentPositionMapper positionMapper;
    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;
    private final DormMapper dormMapper;
    private final StudentService studentService;

    private static final LocalDateTime ND = Constants.NOT_DELETED;

    // 异动类型
    private static final int T_MAJOR = 1;
    private static final int T_CLAZZ = 2;
    private static final int T_DORM = 3;
    private static final int T_SUSPEND = 4;
    private static final int T_RESUME = 5;
    private static final int T_QUIT = 6;
    private static final int T_TRANSFER_OUT = 7;
    private static final int T_GRADUATE = 8;
    private static final int T_COMPLETE = 9;
    private static final int T_KEEP = 10;

    @Transactional
    public Long record(Long studentId, ChangeForm f) {
        Student db = studentMapper.selectById(studentId);
        if (db == null || !ND.equals(db.getDeletedAt())) {
            throw BizException.notFound("学生");
        }
        // 能登记的前提是能看
        studentService.assertAccessible(db.getId(), db.getClazzId(), db.getDormId());

        int type = f.getChangeType();
        LocalDate eff = f.getEffectiveDate();
        if (eff == null) {
            throw BizException.badRequest("请选择生效日期");
        }
        // 异动是对「已发生事实」的登记：未来的事情到期再登记，
        // 否则 status 会立刻变，而实际人还在校，数据与事实不符。
        if (eff.isAfter(LocalDate.now())) {
            throw BizException.badRequest("生效日期不能晚于今天；未来的变动请到期后再登记");
        }

        // 状态守卫：已离校的人不能再改归属；已经退学/毕业的也不该再"退"一次
        int cur = db.getStatus() == null ? 1 : db.getStatus();
        if ((type == T_MAJOR || type == T_CLAZZ || type == T_DORM) && cur != 1) {
            throw BizException.badRequest(
                    "该学生当前是「" + statusLabel(cur) + "」状态，只有在读学生才能办理转专业/转班/调宿");
        }
        if (type == T_QUIT || type == T_TRANSFER_OUT || type == T_GRADUATE
                || type == T_COMPLETE || type == T_KEEP) {
            if (cur == 4 || cur == 5 || cur == 6 || cur == 7) {
                throw BizException.badRequest(
                        "该学生已是「" + statusLabel(cur) + "」状态，不能重复办理");
            }
        }

        StudentChange rec = new StudentChange();        rec.setStudentId(studentId);
        rec.setChangeType(type);
        rec.setEffectiveDate(eff);
        rec.setReason(f.getReason());
        rec.setRemark(f.getRemark());
        rec.setFromMajorId(db.getMajorId());
        rec.setFromClazzId(db.getClazzId());
        rec.setFromDormId(db.getDormId());
        rec.setOperatorId(currentUserId());

        boolean endAllPositions = false;
        Integer endScopeType = null;   // 1=班级级 2=宿舍级

        switch (type) {
            case T_MAJOR -> {
                if (f.getToMajorId() == null) {
                    throw BizException.badRequest("请选择转入专业");
                }
                if (f.getToMajorId().equals(db.getMajorId())) {
                    throw BizException.badRequest("转入专业与当前专业相同");
                }
                Major m = majorMapper.selectById(f.getToMajorId());
                if (m == null || !ND.equals(m.getDeletedAt())) {
                    throw BizException.notFound("专业");
                }
                if (f.getToClazzId() != null) {
                    Clazz c = clazzMapper.selectById(f.getToClazzId());
                    if (c == null || !ND.equals(c.getDeletedAt())) {
                        throw BizException.notFound("班级");
                    }
                    if (!c.getMajorId().equals(f.getToMajorId())) {
                        throw BizException.badRequest("所选班级不属于转入专业");
                    }
                }
                db.setMajorId(f.getToMajorId());
                db.setClazzId(f.getToClazzId());   // 未指定则回到「未分班」
                rec.setToMajorId(f.getToMajorId());
                rec.setToClazzId(f.getToClazzId());
                endScopeType = Constants.SCOPE_CLASS;   // 专业/班级变了，班级职务必须结束
            }
            case T_CLAZZ -> {
                if (f.getToClazzId() == null) {
                    throw BizException.badRequest("请选择转入班级");
                }
                if (f.getToClazzId().equals(db.getClazzId())) {
                    throw BizException.badRequest("转入班级与当前班级相同");
                }
                Clazz c = clazzMapper.selectById(f.getToClazzId());
                if (c == null || !ND.equals(c.getDeletedAt())) {
                    throw BizException.notFound("班级");
                }
                if (!c.getMajorId().equals(db.getMajorId())) {
                    throw BizException.badRequest("转班不能跨专业，请先办理转专业");
                }
                db.setClazzId(f.getToClazzId());
                rec.setToClazzId(f.getToClazzId());
                endScopeType = Constants.SCOPE_CLASS;
            }
            case T_DORM -> {
                if (f.getToDormId() == null) {
                    throw BizException.badRequest("请选择转入宿舍");
                }
                if (f.getToDormId().equals(db.getDormId())) {
                    throw BizException.badRequest("转入宿舍与当前宿舍相同");
                }
                Dorm d = dormMapper.selectById(f.getToDormId());
                if (d == null || !ND.equals(d.getDeletedAt())) {
                    throw BizException.notFound("宿舍");
                }
                db.setDormId(f.getToDormId());
                rec.setToDormId(f.getToDormId());
                endScopeType = Constants.SCOPE_DORM;
            }
            case T_SUSPEND -> {
                if (db.getStatus() == null || db.getStatus() != 1) {
                    throw BizException.badRequest("只有在读状态可以办理休学");
                }
                db.setStatus(2);
            }
            case T_RESUME -> {
                if (db.getStatus() == null || (db.getStatus() != 2 && db.getStatus() != 3)) {
                    throw BizException.badRequest("只有休学或保留学籍状态可以复学");
                }
                db.setStatus(1);
            }
            case T_QUIT -> {
                db.setStatus(5);
                endAllPositions = true;
            }
            case T_TRANSFER_OUT -> {
                db.setStatus(4);
                endAllPositions = true;
            }
            case T_GRADUATE -> {
                db.setStatus(6);
                endAllPositions = true;
            }
            case T_COMPLETE -> {
                db.setStatus(7);
                endAllPositions = true;
            }
            case T_KEEP -> db.setStatus(3);
            default -> throw BizException.badRequest("未知的异动类型：" + type);
        }

        // ② 联动结束职务
        int ended = 0;
        if (endAllPositions) {
            ended = positionMapper.endActivePositions(studentId, eff, null);
        } else if (endScopeType != null) {
            ended = positionMapper.endActivePositions(studentId, eff, endScopeType);
        }
        if (ended > 0) {
            log.info("学籍异动（type={}）结束了学生 {} 的 {} 条在任职务", type, studentId, ended);
        }

        // ③ 更新当前归属
        db.setUpdatedBy(currentUserId());
        studentMapper.updateById(db);

        // ① 留痕
        changeMapper.insert(rec);
        return rec.getId();
    }

    private Long currentUserId() {
        LoginUser u = ScopeResolver.current();
        return u == null ? null : u.getId();
    }

    private static String statusLabel(int status) {
        return switch (status) {
            case 1 -> "在读";
            case 2 -> "休学";
            case 3 -> "保留学籍";
            case 4 -> "转学";
            case 5 -> "退学";
            case 6 -> "毕业";
            case 7 -> "结业";
            default -> "未知";
        };
    }
}
