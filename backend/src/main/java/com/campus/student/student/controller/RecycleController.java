package com.campus.student.student.controller;

import com.campus.student.common.PageResult;
import com.campus.student.common.R;
import com.campus.student.security.RequirePermission;
import com.campus.student.student.dto.RecycleStudentVO;
import com.campus.student.student.service.RecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生档案回收站。
 *
 * 三个权限点只授给了管理员：
 *   recycle:read    查看
 *   recycle:restore 恢复
 *   recycle:purge   彻底删除（不可逆）
 */
@RestController
@RequestMapping("/api/recycle/students")
@RequiredArgsConstructor
public class RecycleController {

    private final RecycleService recycleService;

    @GetMapping
    @RequirePermission("recycle:read")
    public R<PageResult<RecycleStudentVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(recycleService.page(keyword, page, pageSize));
    }

    /** 恢复。返回的 warnings 是需要提示用户的（如"原班级已删除，已置为未分班"） */
    @PostMapping("/{id}/restore")
    @RequirePermission("recycle:restore")
    public R<List<String>> restore(@PathVariable Long id) {
        return R.ok(recycleService.restore(id));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("recycle:purge")
    public R<Void> purge(@PathVariable Long id) {
        recycleService.purge(id);
        return R.ok();
    }
}
