package com.campus.student.student.controller;

import com.campus.student.common.PageResult;
import com.campus.student.common.R;
import com.campus.student.security.RequirePermission;
import com.campus.student.student.dto.MyContactForm;
import com.campus.student.student.dto.ChangeForm;
import com.campus.student.student.dto.ImportResultVO;
import com.campus.student.student.dto.StudentForm;
import com.campus.student.student.dto.StudentQuery;
import com.campus.student.student.dto.StudentVO;
import com.campus.student.student.service.ChangeService;
import com.campus.student.student.service.StudentExcelService;
import com.campus.student.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 学生档案接口。
 *
 * 数据范围不在这里判：列表由 XML 的 scopeFilter 下推，
 * 单条由 StudentService.assertCanAccess 判定。
 */
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final ChangeService changeService;
    private final StudentExcelService excelService;

    /** 学籍异动登记（转专业/转班/调宿/休学复学/退学毕业等） */
    @PostMapping("/{id}/changes")
    @RequirePermission("change:record")
    public R<Long> recordChange(@PathVariable Long id, @Valid @RequestBody ChangeForm form) {
        return R.ok(changeService.record(id, form));
    }

    @GetMapping
    @RequirePermission("student:read")
    public R<PageResult<StudentVO>> page(
            @ModelAttribute StudentQuery query,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {
        return R.ok(studentService.page(query, page, pageSize));
    }

    @GetMapping("/{id}")
    @RequirePermission("student:read")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(studentService.detail(id));
    }

    // ---------------- 我的档案（学生本人） ----------------
    // 注意：「/me」是字面量，优先级高于「/{id}」，不会被当成 id 解析

    @GetMapping("/me")
    @RequirePermission("student:read")
    public R<StudentVO> myProfile() {
        return R.ok(studentService.myProfile());
    }

    @PutMapping("/me")
    @RequirePermission("student:update")
    public R<Void> updateMyContact(@Valid @RequestBody MyContactForm form) {
        studentService.updateMyContact(form);
        return R.ok();
    }

    // ---------------- Excel ----------------
    // 注意：/export、/import-template 都是字面量路径，优先于 /{id} 匹配

    @GetMapping("/export")
    @RequirePermission("student:export")
    public void export(@ModelAttribute StudentQuery query,
                       jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        excelService.export(query, response);
    }

    @GetMapping("/import-template")
    @RequirePermission("student:import")
    public void importTemplate(jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        excelService.template(response);
    }

    @PostMapping("/import")
    @RequirePermission("student:import")
    public R<ImportResultVO> importExcel(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        return R.ok(excelService.importExcel(file));
    }

    @PostMapping
    @RequirePermission("student:create")
    public R<Long> create(@Valid @RequestBody StudentForm form) {
        form.setId(null);
        return R.ok(studentService.create(form));
    }

    @PutMapping("/{id}")
    @RequirePermission("student:update")
    public R<Long> update(@PathVariable Long id, @Valid @RequestBody StudentForm form) {
        form.setId(id);
        return R.ok(studentService.update(id, form));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("student:delete")
    public R<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return R.ok();
    }
}
