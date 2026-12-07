package com.campus.student.common;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 连通性自检接口。M0 阶段用来验证「应用能起 + 能连库 + 数据在」。
 * M2 做认证后本接口保留，但需限制为仅管理员可访问。
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PingController {

    private final JdbcTemplate jdbc;

    @GetMapping("/ping")
    public R<Map<String, Object>> ping() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("app", "student-info");
        data.put("time", LocalDateTime.now().toString());
        data.put("javaVersion", System.getProperty("java.version"));

        try {
            data.put("dbTableCount", jdbc.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.TABLES " +
                    "WHERE TABLE_SCHEMA = 'class_manager' AND TABLE_TYPE = 'BASE TABLE'", Integer.class));
            data.put("dbStudentCount", jdbc.queryForObject(
                    "SELECT COUNT(*) FROM student WHERE deleted_at = '1970-01-01 00:00:00.000'", Integer.class));
            data.put("dbPositionCount", jdbc.queryForObject(
                    "SELECT COUNT(*) FROM position", Integer.class));
            data.put("dbOk", true);
        } catch (Exception e) {
            data.put("dbOk", false);
            data.put("dbError", rootCause(e));
        }
        return R.ok(data);
    }

    /** 把异常链最内层的原因取出来，否则只看 "Failed to obtain JDBC Connection" 没法排查 */
    private String rootCause(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }
}
