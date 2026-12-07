package com.campus.student.org.controller;

import com.campus.student.common.OptionVO;
import com.campus.student.common.PageResult;
import com.campus.student.common.R;
import com.campus.student.org.domain.Clazz;
import com.campus.student.org.domain.College;
import com.campus.student.org.domain.Dorm;
import com.campus.student.org.domain.Major;
import com.campus.student.org.service.OrgService;
import com.campus.student.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 组织架构接口：学院 / 专业 / 班级 / 宿舍。
 *
 * 权限分两级：
 *   :read   —— 能看（班委、辅导员、管理员都有）
 *   :manage —— 能改（辅导员与管理员的差别在这里）
 * 数据范围（能看哪几个班/宿舍）不在这里判，由 OrgService 从 ScopeContext 取。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrgController {

    private final OrgService orgService;

    // ---------------- 学院 ----------------

    @GetMapping("/colleges")
    @RequirePermission("org:college:read")
    public R<PageResult<College>> collegePage(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(orgService.collegePage(keyword, page, pageSize));
    }

    @GetMapping("/colleges/options")
    @RequirePermission("org:college:read")
    public R<List<College>> collegeOptions() {
        return R.ok(orgService.collegeOptions());
    }

    @PostMapping("/colleges")
    @RequirePermission("org:college:manage")
    public R<Long> collegeCreate(@Valid @RequestBody College form) {
        form.setId(null);
        return R.ok(orgService.collegeSave(form));
    }

    @PutMapping("/colleges/{id}")
    @RequirePermission("org:college:manage")
    public R<Long> collegeUpdate(@PathVariable Long id, @Valid @RequestBody College form) {
        form.setId(id);
        return R.ok(orgService.collegeSave(form));
    }

    @DeleteMapping("/colleges/{id}")
    @RequirePermission("org:college:manage")
    public R<Void> collegeDelete(@PathVariable Long id) {
        orgService.collegeDelete(id);
        return R.ok();
    }

    // ---------------- 专业 ----------------

    @GetMapping("/majors")
    @RequirePermission("org:major:read")
    public R<PageResult<Major>> majorPage(
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(orgService.majorPage(collegeId, keyword, page, pageSize));
    }

    @GetMapping("/majors/options")
    @RequirePermission("org:major:read")
    public R<List<Major>> majorOptions(@RequestParam(required = false) Long collegeId) {
        return R.ok(orgService.majorOptions(collegeId));
    }

    @PostMapping("/majors")
    @RequirePermission("org:major:manage")
    public R<Long> majorCreate(@Valid @RequestBody Major form) {
        form.setId(null);
        return R.ok(orgService.majorSave(form));
    }

    @PutMapping("/majors/{id}")
    @RequirePermission("org:major:manage")
    public R<Long> majorUpdate(@PathVariable Long id, @Valid @RequestBody Major form) {
        form.setId(id);
        return R.ok(orgService.majorSave(form));
    }

    @DeleteMapping("/majors/{id}")
    @RequirePermission("org:major:manage")
    public R<Void> majorDelete(@PathVariable Long id) {
        orgService.majorDelete(id);
        return R.ok();
    }

    // ---------------- 班级 ----------------

    @GetMapping("/clazzes")
    @RequirePermission("org:clazz:read")
    public R<PageResult<Clazz>> clazzPage(
            @RequestParam(required = false) Long majorId,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(orgService.clazzPage(majorId, collegeId, keyword, page, pageSize));
    }

    @GetMapping("/clazzes/options")
    @RequirePermission("org:clazz:read")
    public R<List<Clazz>> clazzOptions(@RequestParam(required = false) Long majorId) {
        return R.ok(orgService.clazzOptions(majorId));
    }

    @PostMapping("/clazzes")
    @RequirePermission("org:clazz:manage")
    public R<Long> clazzCreate(@Valid @RequestBody Clazz form) {
        form.setId(null);
        return R.ok(orgService.clazzSave(form));
    }

    @PutMapping("/clazzes/{id}")
    @RequirePermission("org:clazz:manage")
    public R<Long> clazzUpdate(@PathVariable Long id, @Valid @RequestBody Clazz form) {
        form.setId(id);
        return R.ok(orgService.clazzSave(form));
    }

    @DeleteMapping("/clazzes/{id}")
    @RequirePermission("org:clazz:manage")
    public R<Void> clazzDelete(@PathVariable Long id) {
        orgService.clazzDelete(id);
        return R.ok();
    }

    // ---------------- 宿舍 ----------------

    @GetMapping("/dorms")
    @RequirePermission("org:dorm:read")
    public R<PageResult<Dorm>> dormPage(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer gender,
            @RequestParam(required = false) Long clazzId,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(orgService.dormPage(keyword, gender, clazzId, page, pageSize));
    }

    @GetMapping("/dorms/options")
    @RequirePermission("org:dorm:read")
    public R<List<Dorm>> dormOptions(@RequestParam(required = false) Long clazzId) {
        return R.ok(orgService.dormOptions(clazzId));
    }

    @PostMapping("/dorms")
    @RequirePermission("org:dorm:manage")
    public R<Long> dormCreate(@Valid @RequestBody Dorm form) {
        form.setId(null);
        return R.ok(orgService.dormSave(form));
    }

    @PutMapping("/dorms/{id}")
    @RequirePermission("org:dorm:manage")
    public R<Long> dormUpdate(@PathVariable Long id, @Valid @RequestBody Dorm form) {
        form.setId(id);
        return R.ok(orgService.dormSave(form));
    }

    @DeleteMapping("/dorms/{id}")
    @RequirePermission("org:dorm:manage")
    public R<Void> dormDelete(@PathVariable Long id) {
        orgService.dormDelete(id);
        return R.ok();
    }

    // ---------------- 组织树 / 下拉 ----------------

    @GetMapping("/org/tree")
    @RequirePermission("org:clazz:read")
    public R<Map<String, Object>> tree() {
        return R.ok(orgService.tree());
    }

    @GetMapping("/teachers")
    @RequirePermission("org:clazz:read")
    public R<List<OptionVO>> teachers() {
        return R.ok(orgService.teacherOptions());
    }
}
