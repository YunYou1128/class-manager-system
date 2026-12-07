package com.campus.student.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.student.common.PageResult;
import com.campus.student.system.domain.AuditLog;
import com.campus.student.system.mapper.AuditLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogMapper auditLogMapper;

    /**
     * 写一条审计日志。
     *
     * REQUIRES_NEW 的理由：业务失败时整个事务会回滚，
     * 而"失败的操作"恰恰最需要留痕。独立事务保证日志不会被业务回滚带走。
     * 同时吞掉异常 —— 日志写失败不能反过来让业务请求失败。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AuditLog row) {
        try {
            auditLogMapper.insert(row);
        } catch (Exception e) {
            log.warn("写审计日志失败（不影响业务）：action={}, err={}", row.getAction(), e.getMessage());
        }
    }

    public PageResult<AuditLog> page(String keyword, String action, Integer result,
                                     LocalDate startDate, LocalDate endDate,
                                     long page, long size) {
        LambdaQueryWrapper<AuditLog> w = Wrappers.<AuditLog>lambdaQuery()
                .and(StringUtils.hasText(keyword), q -> q
                        .like(AuditLog::getUsername, keyword)
                        .or().like(AuditLog::getAction, keyword)
                        .or().like(AuditLog::getTargetType, keyword))
                .eq(StringUtils.hasText(action), AuditLog::getAction, action)
                .eq(result != null, AuditLog::getResult, result)
                .ge(startDate != null, AuditLog::getCreatedAt,
                        startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, AuditLog::getCreatedAt,
                        endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .orderByDesc(AuditLog::getId);

        IPage<AuditLog> p = auditLogMapper.selectPage(new Page<>(page, size), w);
        return PageResult.of(p);
    }

    /** 供前端筛选下拉使用的动作清单（近期出现过的） */
    public List<String> recentActions() {
        return auditLogMapper.selectList(Wrappers.<AuditLog>lambdaQuery()
                        .select(AuditLog::getAction)
                        .orderByDesc(AuditLog::getId)
                        .last("LIMIT 500"))
                .stream()
                .map(AuditLog::getAction)
                .filter(a -> a != null && !a.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    /** 保留 90 天，更早的清理掉（可选调用） */
    @Transactional
    public int purgeOlderThan(int days) {
        LocalDateTime before = LocalDateTime.now().minusDays(days);
        return auditLogMapper.delete(Wrappers.<AuditLog>lambdaQuery()
                .lt(AuditLog::getCreatedAt, before));
    }
}
