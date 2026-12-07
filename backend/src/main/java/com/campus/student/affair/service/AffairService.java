package com.campus.student.affair.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.affair.domain.Affair;
import com.campus.student.affair.dto.AffairForm;
import com.campus.student.affair.dto.AffairQuery;
import com.campus.student.affair.dto.AffairVO;
import com.campus.student.affair.mapper.AffairMapper;
import com.campus.student.common.BizException;
import com.campus.student.common.ErrorCode;
import com.campus.student.common.PageResult;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 班级事务业务逻辑。
 *
 * 两条业务规则：
 *   1. 发布人只认登录会话，不接受前端传入（思考题 Q1 的落地方式）
 *   2. 只有发布人本人或管理员能改 / 删，其余人 403
 */
@Service
@RequiredArgsConstructor
public class AffairService {

    /** 软删除哨兵：deleted_at 等于该值表示未删除 */
    private static final LocalDateTime NOT_DELETED = LocalDateTime.of(1970, 1, 1, 0, 0, 0);

    /** 单页上限，防止 size=100000 把库拖垮 */
    private static final int MAX_PAGE_SIZE = 100;

    private final AffairMapper affairMapper;

    public PageResult<AffairVO> page(long page, long size, AffairQuery q) {
        long p = Math.max(page, 1);
        long s = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<AffairVO> mp = new Page<>(p, s);
        affairMapper.selectVoPage(mp, q);
        return PageResult.of(mp);
    }

    public AffairVO detail(Long id) {
        AffairVO vo = affairMapper.selectVoById(id);
        if (vo == null) {
            throw BizException.notFound("事务");
        }
        return vo;
    }

    @Transactional
    public Long create(AffairForm form) {
        LoginUser user = requireLogin();

        Affair a = new Affair();
        a.setTitle(form.getTitle().trim());
        a.setDescription(form.getDescription());
        a.setType(form.getType());
        // 发布人取自会话，请求体里的 publisherId 没有对应字段，传了也进不来
        a.setPublisherId(user.getId());
        // 未指定班级时落到发布人自己的班级；管理员没有班级则为 NULL（全院）
        a.setClazzId(form.getClazzId() != null ? form.getClazzId() : user.getClazzId());
        a.setStatus(form.getStatus() != null ? form.getStatus() : "PUBLISHED");

        affairMapper.insert(a);
        return a.getId();
    }

    @Transactional
    public void update(Long id, AffairForm form) {
        Affair exist = requireExisting(id);
        assertOwnerOrAdmin(exist);

        // 用 wrapper 显式 set 而不是 updateById：
        // MP 默认跳过 null 字段，PUT 全量更新时「把内容清空」会静默失效
        affairMapper.update(null, new LambdaUpdateWrapper<Affair>()
                .eq(Affair::getId, id)
                .eq(Affair::getDeletedAt, NOT_DELETED)
                .set(Affair::getTitle, form.getTitle().trim())
                .set(Affair::getDescription, form.getDescription())
                .set(Affair::getType, form.getType())
                .set(Affair::getClazzId, form.getClazzId())
                .set(Affair::getStatus, form.getStatus() != null ? form.getStatus() : exist.getStatus()));
    }

    @Transactional
    public void delete(Long id) {
        Affair exist = requireExisting(id);
        assertOwnerOrAdmin(exist);
        affairMapper.softDelete(id);
    }

    // ------------------------------------------------------------------

    /** 不存在或已软删除都按 404 处理，不暴露「曾经存在」 */
    private Affair requireExisting(Long id) {
        Affair a = affairMapper.selectById(id);
        if (a == null || !NOT_DELETED.equals(a.getDeletedAt())) {
            throw BizException.notFound("事务");
        }
        return a;
    }

    private void assertOwnerOrAdmin(Affair a) {
        LoginUser user = requireLogin();
        if (!user.hasRole("admin") && !user.getId().equals(a.getPublisherId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能修改或删除自己发布的事务");
        }
    }

    private LoginUser requireLogin() {
        LoginUser user = ScopeResolver.current();
        if (user == null) {
            throw new BizException(ErrorCode.NOT_LOGIN, "未登录或会话已过期");
        }
        return user;
    }
}
