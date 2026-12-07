package com.campus.student.affair.controller;

import com.campus.student.affair.dto.AffairForm;
import com.campus.student.affair.dto.AffairQuery;
import com.campus.student.affair.dto.AffairVO;
import com.campus.student.affair.service.AffairService;
import com.campus.student.common.PageResult;
import com.campus.student.common.R;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 班级事务 RESTful 接口。
 *
 *   GET    /api/affairs        列表（分页 + 关键字/类型/状态/班级筛选）  200
 *   GET    /api/affairs/{id}   单条                                    200 / 404
 *   POST   /api/affairs        新增                                    201 / 400
 *   PUT    /api/affairs/{id}   修改                                    200 / 400 / 403 / 404
 *   DELETE /api/affairs/{id}   删除（软删除）                          204 / 403 / 404
 *
 * 状态码是本实验的硬要求：POST 用 201、DELETE 用 204，
 * 而不是一律 200 —— 让客户端无需解析 body 就能判断结果类型。
 */
@RestController
@RequestMapping("/api/affairs")
@RequiredArgsConstructor
public class AffairController {

    private final AffairService affairService;

    @GetMapping
    public R<PageResult<AffairVO>> list(@RequestParam(defaultValue = "1") long page,
                                        @RequestParam(defaultValue = "10") long size,
                                        AffairQuery q) {
        return R.ok(affairService.page(page, size, q));
    }

    @GetMapping("/{id}")
    public R<AffairVO> detail(@PathVariable Long id) {
        return R.ok(affairService.detail(id));
    }

    @PostMapping
    public ResponseEntity<R<Long>> create(@Valid @RequestBody AffairForm form) {
        Long id = affairService.create(form);
        return ResponseEntity.status(HttpStatus.CREATED).body(R.ok(id));
    }

    @PutMapping("/{id}")
    public R<AffairVO> update(@PathVariable Long id, @Valid @RequestBody AffairForm form) {
        affairService.update(id, form);
        return R.ok(affairService.detail(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        affairService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
