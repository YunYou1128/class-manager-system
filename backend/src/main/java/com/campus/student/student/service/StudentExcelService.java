package com.campus.student.student.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.student.common.BizException;
import com.campus.student.common.Constants;
import com.campus.student.common.util.IdCardUtil;
import com.campus.student.org.domain.Clazz;
import com.campus.student.org.domain.Major;
import com.campus.student.org.mapper.ClazzMapper;
import com.campus.student.org.mapper.MajorMapper;
import com.campus.student.security.DataScope;
import com.campus.student.security.LoginUser;
import com.campus.student.security.ScopeContext;
import com.campus.student.security.ScopeResolver;
import com.campus.student.student.domain.Student;
import com.campus.student.student.dto.ImportResultVO;
import com.campus.student.student.dto.StudentExcelRow;
import com.campus.student.student.dto.StudentQuery;
import com.campus.student.student.dto.StudentVO;
import com.campus.student.student.mapper.StudentMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 学生档案 Excel 导出 / 模板 / 导入。
 *
 * 两条硬约束：
 *   ① 导出必须与列表用同一套筛选 + 数据范围条件（共用 listFilter / scopeFilter），
 *      否则会出现「列表看不到，导出却导出来了」的越权。
 *   ② 导出文件一律脱敏（身份证、手机）。列表页都可能被截图，何况一个可以转发的附件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudentExcelService {

    private final StudentMapper studentMapper;
    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;

    private static final LocalDateTime ND = Constants.NOT_DELETED;

    private static final String[] STATUS_LABEL = {
            "", "在读", "休学", "保留学籍", "转学", "退学", "毕业", "结业"
    };

    // =================================================================
    // 导出
    // =================================================================

    public void export(StudentQuery q, HttpServletResponse response) throws IOException {
        DataScope scope = ScopeContext.get();
        if (scope == null) {
            scope = new DataScope(false, null, Set.of(), Set.of());
        }
        List<StudentVO> list = (!scope.isAll() && scope.isEmpty())
                ? List.of()
                : studentMapper.selectVoList(q, scope);

        List<String> heads = List.of(
                "学号", "姓名", "性别", "身份证号(脱敏)", "民族", "政治面貌",
                "学院", "专业", "班级", "宿舍", "学籍状态",
                "入学日期", "预计毕业", "手机号(脱敏)", "邮箱", "生源地",
                "紧急联系人", "关系", "紧急电话");

        List<List<Object>> rows = new ArrayList<>(list.size());
        for (StudentVO v : list) {
            List<Object> row = new ArrayList<>(heads.size());
            row.add(v.getStudentNo());
            row.add(v.getName());
            row.add(genderLabel(v.getGender()));
            row.add(IdCardUtil.mask(v.getIdCard()));          // 一律脱敏
            row.add(v.getNation());
            row.add(v.getPolitics());
            row.add(v.getCollegeName());
            row.add(v.getMajorName());
            row.add(v.getClazzName() == null ? "" : v.getClazzName());
            row.add(v.getDormName() == null ? "" : v.getDormName());
            row.add(statusLabel(v.getStatus()));
            row.add(v.getEnrollDate() == null ? "" : v.getEnrollDate().toString());
            row.add(v.getExpectGradDate() == null ? "" : v.getExpectGradDate().toString());
            row.add(IdCardUtil.maskPhone(v.getPhone()));      // 一律脱敏
            row.add(v.getEmail());
            row.add(v.getSourcePlace());
            row.add(v.getEmergencyName());
            row.add(v.getEmergencyRelation());
            row.add(v.getEmergencyPhone());
            rows.add(row);
        }
        writeWorkbook(response, "学生档案", heads, rows);
        log.info("导出学生档案 {} 条（用户 {}）", rows.size(), currentUsername());
    }

    // =================================================================
    // 模板
    // =================================================================

    public void template(HttpServletResponse response) throws IOException {
        List<String> heads = List.of(
                "学号", "姓名", "性别", "身份证号", "民族", "政治面貌",
                "专业编码", "班级名称", "入学日期", "手机号");

        List<List<Object>> rows = new ArrayList<>();
        List<Object> demo = new ArrayList<>();
        demo.add("2024010201");
        demo.add("示例学生");
        demo.add("男");
        demo.add("110101200508151234");
        demo.add("汉族");
        demo.add("共青团员");
        demo.add("SE");
        demo.add("软件工程2401班");
        demo.add("2024-09-01");
        demo.add("13800001111");
        rows.add(demo);

        writeWorkbook(response, "导入模板", heads, rows);
    }

    // =================================================================
    // 导入
    // =================================================================

    @Transactional
    public ImportResultVO importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请选择要导入的文件");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !(filename.toLowerCase().endsWith(".xlsx") || filename.toLowerCase().endsWith(".xls"))) {
            throw BizException.badRequest("只支持 .xlsx / .xls 文件");
        }

        List<StudentExcelRow> rows;
        try (InputStream in = file.getInputStream()) {
            RowCollector collector = new RowCollector();
            EasyExcel.read(in, StudentExcelRow.class, collector).sheet().doRead();
            rows = collector.getRows();
        } catch (Exception e) {
            throw BizException.badRequest("文件解析失败，请使用系统提供的模板：" + e.getMessage());
        }

        if (rows.isEmpty()) {
            throw BizException.badRequest("文件中没有数据行（表头不算）");
        }

        ImportResultVO result = new ImportResultVO();
        result.setTotal(rows.size());

        // 一次性把专业与班级读进内存做查找表，避免逐行查库
        Map<String, Major> majorByCode = new HashMap<>();
        majorMapper.selectList(Wrappers.<Major>lambdaQuery().eq(Major::getDeletedAt, ND))
                .forEach(m -> majorByCode.put(m.getCode().toUpperCase(), m));

        Map<String, Clazz> clazzByKey = new HashMap<>();
        clazzMapper.selectList(Wrappers.<Clazz>lambdaQuery().eq(Clazz::getDeletedAt, ND))
                .forEach(c -> clazzByKey.put(c.getMajorId() + "|" + c.getName(), c));

        Set<String> seenNoInFile = new HashSet<>();
        Set<String> seenIdInFile = new HashSet<>();
        List<Student> toInsert = new ArrayList<>();
        Long operator = currentUserId();

        for (StudentExcelRow r : rows) {
            int rowNo = r.getRowNum() == null ? 0 : r.getRowNum();

            // 学号
            String no = trim(r.getStudentNo());
            if (!StringUtils.hasText(no)) {
                result.addError(rowNo, "学号不能为空");
                continue;
            }
            if (!seenNoInFile.add(no)) {
                result.addError(rowNo, "学号在文件内重复：" + no);
                continue;
            }
            if (studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                    .eq(Student::getStudentNo, no)
                    .eq(Student::getDeletedAt, ND)) > 0) {
                result.addError(rowNo, "学号已存在：" + no);
                continue;
            }

            // 姓名
            String name = trim(r.getName());
            if (!StringUtils.hasText(name)) {
                result.addError(rowNo, "姓名不能为空");
                continue;
            }

            // 性别 + 身份证
            Integer gender = parseGender(r.getGender());
            String idCard = trim(r.getIdCard());
            if (StringUtils.hasText(idCard)) {
                idCard = idCard.toUpperCase();
                if (!IdCardUtil.isValid(idCard)) {
                    result.addError(rowNo, "身份证号不合法（需 18 位且校验位正确）：" + idCard);
                    continue;
                }
                if (!seenIdInFile.add(idCard)) {
                    result.addError(rowNo, "身份证号在文件内重复：" + idCard);
                    continue;
                }
                if (studentMapper.selectCount(Wrappers.<Student>lambdaQuery()
                        .eq(Student::getIdCard, idCard)
                        .eq(Student::getDeletedAt, ND)) > 0) {
                    result.addError(rowNo, "身份证号已存在档案：" + idCard);
                    continue;
                }
                if (gender == null || gender == 0) {
                    gender = IdCardUtil.parseGender(idCard);
                }
            } else {
                idCard = null;
            }

            // 专业
            String majorCode = trim(r.getMajorCode());
            if (!StringUtils.hasText(majorCode)) {
                result.addError(rowNo, "专业编码不能为空");
                continue;
            }
            Major major = majorByCode.get(majorCode.toUpperCase());
            if (major == null) {
                result.addError(rowNo, "专业编码不存在：" + majorCode);
                continue;
            }

            // 班级（可空）
            Long clazzId = null;
            String clazzName = trim(r.getClazzName());
            if (StringUtils.hasText(clazzName)) {
                Clazz c = clazzByKey.get(major.getId() + "|" + clazzName);
                if (c == null) {
                    result.addError(rowNo, "班级「" + clazzName + "」不属于专业 " + majorCode);
                    continue;
                }
                clazzId = c.getId();
            }

            // 入学日期
            LocalDate enrollDate = parseDate(r.getEnrollDate());
            if (enrollDate == null) {
                result.addError(rowNo, "入学日期缺失或格式不正确（应为 2024-09-01）");
                continue;
            }

            // 手机
            String phone = trim(r.getPhone());
            if (StringUtils.hasText(phone) && !phone.matches("^1[3-9]\\d{9}$")) {
                result.addError(rowNo, "手机号格式不正确：" + phone);
                continue;
            }

            Student s = new Student();
            s.setStudentNo(no);
            s.setName(name);
            s.setGender(gender == null ? 0 : gender);
            s.setIdCard(idCard);
            s.setBirthday(idCard == null ? null : IdCardUtil.parseBirthday(idCard));
            s.setNation(StringUtils.hasText(trim(r.getNation())) ? trim(r.getNation()) : "汉族");
            s.setPolitics(trim(r.getPolitics()));
            s.setMajorId(major.getId());
            s.setClazzId(clazzId);
            s.setEnrollDate(enrollDate);
            s.setStatus(1);
            s.setPhone(StringUtils.hasText(phone) ? phone : null);
            s.setCreatedBy(operator);
            s.setDeletedAt(null);
            toInsert.add(s);
        }

        // 有任何错误 → 整批不入库
        if (result.hasError()) {
            log.warn("导入被拒绝：{} 行中 {} 行有错误，未写入任何数据", result.getTotal(), result.getErrors().size());
            return result;
        }

        for (Student s : toInsert) {
            studentMapper.insert(s);
        }
        result.setInserted(toInsert.size());
        log.info("导入学生档案成功 {} 条（用户 {}）", toInsert.size(), currentUsername());
        return result;
    }

    // =================================================================
    // 内部工具
    // =================================================================

    /** EasyExcel 逐行收集器；顺便记录 Excel 行号用于错误定位 */
    private static class RowCollector extends AnalysisEventListener<StudentExcelRow> {

        private final List<StudentExcelRow> rows = new ArrayList<>();

        @Override
        public void invoke(StudentExcelRow data, AnalysisContext context) {
            // getRowIndex() 是 sheet 内的 0 基行号（表头占 0），+1 后与 Excel 里看到的行号一致
            data.setRowNum(context.readRowHolder().getRowIndex() + 1);
            rows.add(data);
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
            // 无需处理
        }

        public List<StudentExcelRow> getRows() {
            return rows;
        }
    }

    private void writeWorkbook(HttpServletResponse response, String sheetName,
                               List<String> heads, List<List<Object>> rows) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String fileName = URLEncoder.encode(sheetName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + fileName + ".xlsx");

        List<List<String>> head = new ArrayList<>(heads.size());
        for (String h : heads) {
            List<String> col = new ArrayList<>(1);
            col.add(h);
            head.add(col);
        }
        EasyExcel.write(response.getOutputStream()).head(head).sheet(sheetName).doWrite(rows);
    }

    private String genderLabel(Integer g) {
        if (g == null) return "";
        return switch (g) {
            case 1 -> "男";
            case 2 -> "女";
            default -> "";
        };
    }

    private String statusLabel(Integer s) {
        if (s == null || s < 1 || s >= STATUS_LABEL.length) return "";
        return STATUS_LABEL[s];
    }

    private Integer parseGender(String s) {
        String v = trim(s);
        if (!StringUtils.hasText(v)) return null;
        if (v.equals("男")) return 1;
        if (v.equals("女")) return 2;
        return 0;
    }

    /** 兼容 2024-09-01、2024/9/1、2024.9.1 */
    private LocalDate parseDate(String s) {
        String v = trim(s);
        if (!StringUtils.hasText(v)) return null;
        v = v.replace('/', '-').replace('.', '-');
        String[] p = v.split("-");
        if (p.length != 3) return null;
        try {
            return LocalDate.of(Integer.parseInt(p[0].trim()),
                    Integer.parseInt(p[1].trim()),
                    Integer.parseInt(p[2].trim()));
        } catch (Exception e) {
            return null;
        }
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }

    private String currentUsername() {
        LoginUser u = ScopeResolver.current();
        return u == null ? "anonymous" : u.getUsername();
    }

    private Long currentUserId() {
        LoginUser u = ScopeResolver.current();
        return u == null ? null : u.getId();
    }
}
