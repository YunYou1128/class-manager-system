package com.campus.student.org.controller;

import com.campus.student.common.R;
import com.campus.student.org.domain.Position;
import com.campus.student.org.dto.AppointForm;
import com.campus.student.org.dto.PositionRecordVO;
import com.campus.student.org.service.PositionService;
import com.campus.student.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 职务接口。
 *
 * 权限划分：
 *   position:read   查看职务字典与某人任职（班委、学生也有）
 *   position:assign 任命（仅管理员 / 辅导员）
 *   position:revoke 免职（仅管理员 / 辅导员）
 * 班委没有 assign/revoke —— 这是"防止自我提权"的关键，不要为了省事下放。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PositionController {

    private final PositionService positionService;

    @GetMapping("/positions")
    @RequirePermission("position:read")
    public R<List<Position>> listPositions() {
        return R.ok(positionService.listEnabled());
    }

    @GetMapping("/students/{id}/positions")
    @RequirePermission("position:read")
    public R<List<PositionRecordVO>> listRecords(@PathVariable Long id) {
        return R.ok(positionService.listRecords(id));
    }

    @PostMapping("/students/{id}/positions")
    @RequirePermission("position:assign")
    public R<Long> appoint(@PathVariable Long id, @Valid @RequestBody AppointForm form) {
        return R.ok(positionService.appoint(id, form));
    }

    @DeleteMapping("/students/{id}/positions/{recordId}")
    @RequirePermission("position:revoke")
    public R<Void> dismiss(@PathVariable Long id, @PathVariable Long recordId) {
        positionService.dismiss(id, recordId);
        return R.ok();
    }
}
