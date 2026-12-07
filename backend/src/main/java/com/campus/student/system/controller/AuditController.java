package com.campus.student.system.controller;

import com.campus.student.common.PageResult;
import com.campus.student.common.R;
import com.campus.student.security.RequirePermission;
import com.campus.student.system.domain.AuditLog;
import com.campus.student.system.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 操作日志查询。仅管理员（system:audit）。
 */
@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @RequirePermission("system:audit")
    public R<PageResult<AuditLog>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Integer result,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(auditService.page(keyword, action, result, startDate, endDate, page, pageSize));
    }

    @GetMapping("/actions")
    @RequirePermission("system:audit")
    public R<List<String>> actions() {
        return R.ok(auditService.recentActions());
    }
}
