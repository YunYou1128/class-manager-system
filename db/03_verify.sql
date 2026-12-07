-- =====================================================================
--  高校学生信息管理系统 · 结构自检（M0 版，17 张表）
--  文件: db/03_verify.sql
--  用途: 在 Navicat 里执行，逐块看结果。只读，不修改任何数据。
--  说明: 本文件已按 M0 迁移后的新结构重写（旧版针对已删除的考勤/成绩表）
-- =====================================================================

USE class_manager;

-- ---------------------------------------------------------------------
-- 1. 表数量：应为 17
-- ---------------------------------------------------------------------
SELECT COUNT(*) AS 表数量_应为17
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'class_manager' AND TABLE_TYPE = 'BASE TABLE';

-- ---------------------------------------------------------------------
-- 2. 表清单（确认该删的删了、该建的建了）
--    ⚠ "约行数" 取自 InnoDB 统计信息，可能有滞后（刚灌完数据不准）。
--      精确行数看第 7 段。
-- ---------------------------------------------------------------------
SELECT TABLE_NAME AS 表名, TABLE_ROWS AS 约行数, TABLE_COLLATION AS 排序规则
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'class_manager' AND TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

-- ---------------------------------------------------------------------
-- 3. 残留检查：这些表应该都不存在（空结果 = 正确）
-- ---------------------------------------------------------------------
SELECT TABLE_NAME AS 不应存在的表
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'class_manager'
  AND TABLE_NAME IN ('guardian','attendance','leave_request','exam','exam_subject','score',
                     'reward_punish','growth_record','notice','notice_read','fee_record',
                     'seat','duty','class_position','activity','activity_sign','student_class');

-- ---------------------------------------------------------------------
-- 4. 字符集：应全部 utf8mb4（空结果 = 正确）
-- ---------------------------------------------------------------------
SELECT TABLE_NAME AS 非utf8mb4表, TABLE_COLLATION
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = 'class_manager'
  AND TABLE_TYPE = 'BASE TABLE'
  AND TABLE_COLLATION NOT LIKE 'utf8mb4%';

-- ---------------------------------------------------------------------
-- 5. 外键：应为 19 个
-- ---------------------------------------------------------------------
SELECT COUNT(*) AS 外键数量, COUNT(DISTINCT TABLE_NAME) AS 涉及表数
FROM information_schema.TABLE_CONSTRAINTS
WHERE CONSTRAINT_SCHEMA = 'class_manager' AND CONSTRAINT_TYPE = 'FOREIGN KEY';

-- ---------------------------------------------------------------------
-- 6. 关键列类型校验
--    期望：student.id_card 可空 / student.clazz_id 可空 / student.major_id NOT NULL
--          student.dorm_id 可空 / deleted_at NOT NULL 且默认哨兵值
-- ---------------------------------------------------------------------
SELECT TABLE_NAME AS 表名, COLUMN_NAME AS 列名, COLUMN_TYPE AS 类型,
       IS_NULLABLE AS 可空, COLUMN_DEFAULT AS 默认值
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'class_manager'
  AND (
    (TABLE_NAME = 'student' AND COLUMN_NAME IN
      ('id_card','major_id','clazz_id','dorm_id','deleted_at','emergency_phone'))
    OR (TABLE_NAME = 'dorm' AND COLUMN_NAME = 'clazz_id')
    OR (TABLE_NAME = 'position' AND COLUMN_NAME = 'scope_type')
  )
ORDER BY TABLE_NAME, ORDINAL_POSITION;

-- ---------------------------------------------------------------------
-- 7. 数据量校验
-- ---------------------------------------------------------------------
SELECT '学院' AS 项目, COUNT(*) AS 数量, '1' AS 期望 FROM college
UNION ALL SELECT '专业',     COUNT(*), '2'  FROM major
UNION ALL SELECT '班级',     COUNT(*), '2'  FROM clazz
UNION ALL SELECT '宿舍',     COUNT(*), '3'  FROM dorm
UNION ALL SELECT '学生',     COUNT(*), '8'  FROM student
UNION ALL SELECT '账号',     COUNT(*), '5'  FROM sys_user
UNION ALL SELECT '角色',     COUNT(*), '4'  FROM role
UNION ALL SELECT '权限点',   COUNT(*), '22' FROM permission
UNION ALL SELECT '权限映射', COUNT(*), '54' FROM role_permission
UNION ALL SELECT '字典项',   COUNT(*), '33' FROM dict_item
UNION ALL SELECT '职务',     COUNT(*), '10' FROM position
UNION ALL SELECT '任职',     COUNT(*), '5'  FROM student_position;

-- ---------------------------------------------------------------------
-- 8. 职务字典核对：应为 9 个班级级 + 1 个宿舍级
-- ---------------------------------------------------------------------
SELECT scope_type AS 范围类型,
       CASE scope_type WHEN 1 THEN '班级级(管全班)' WHEN 2 THEN '宿舍级(管本宿舍)' END AS 说明,
       COUNT(*) AS 数量,
       GROUP_CONCAT(name ORDER BY sort SEPARATOR ' / ') AS 职务
FROM position
GROUP BY scope_type;

-- ---------------------------------------------------------------------
-- 9. 任职清单（在任）
-- ---------------------------------------------------------------------
SELECT s.student_no AS 学号, s.name AS 姓名, p.name AS 职务,
       CASE p.scope_type WHEN 1 THEN CONCAT('班级级 · ', c.name)
                         ELSE CONCAT('宿舍级 · ', d.building, '-', d.room_no) END AS 管辖范围,
       sp.start_date AS 任职日期
FROM student_position sp
JOIN student  s ON s.id = sp.student_id
JOIN position p ON p.id = sp.position_id
LEFT JOIN clazz c ON c.id = sp.clazz_id
LEFT JOIN dorm  d ON d.id = sp.dorm_id
WHERE sp.end_date IS NULL
ORDER BY p.scope_type, s.student_no;

-- ---------------------------------------------------------------------
-- 10. 数据范围**并集**验证（核心业务规则）
--     赵嘉怡(2024010104)：团支书(2401 班) + 415 舍长
--     预期：看到 2401 班 5 人 + 415 宿舍的别班同学 1 人 = 6 人
--           看不到 418 宿舍的孙浩然、也看不到未分班的吴嘉铭
-- ---------------------------------------------------------------------
SELECT s.student_no AS 学号, s.name AS 姓名,
       IFNULL(c.name, '(未分班)') AS 班级,
       IFNULL(d.room_no, '(无宿舍)') AS 宿舍
FROM student s
LEFT JOIN clazz c ON c.id = s.clazz_id
LEFT JOIN dorm  d ON d.id = s.dorm_id
WHERE s.deleted_at = '1970-01-01 00:00:00.000'
  AND (
    s.clazz_id IN (SELECT sp.clazz_id FROM student_position sp
                   WHERE sp.student_id = (SELECT id FROM student WHERE student_no='2024010104')
                     AND sp.end_date IS NULL AND sp.clazz_id IS NOT NULL)
    OR
    s.dorm_id IN (SELECT sp.dorm_id FROM student_position sp
                  WHERE sp.student_id = (SELECT id FROM student WHERE student_no='2024010104')
                    AND sp.end_date IS NULL AND sp.dorm_id IS NOT NULL)
  )
ORDER BY c.name, s.student_no;

-- ---------------------------------------------------------------------
-- 11. 对照：只做舍长的张明轩(412) 应只看到 412 宿舍 3 人
--     用来确认"宿舍级范围不会扩大到全班"
-- ---------------------------------------------------------------------
SELECT s.student_no AS 学号, s.name AS 姓名, d.room_no AS 宿舍
FROM student s JOIN dorm d ON d.id = s.dorm_id
WHERE s.dorm_id IN (SELECT sp.dorm_id FROM student_position sp
                    JOIN position p ON p.id = sp.position_id
                    WHERE sp.student_id = (SELECT id FROM student WHERE student_no='2024010101')
                      AND p.scope_type = 2 AND sp.end_date IS NULL)
  AND s.deleted_at = '1970-01-01 00:00:00.000'
ORDER BY s.student_no;

-- ---------------------------------------------------------------------
-- 12. 索引检查：student 的三个关键索引应存在
-- ---------------------------------------------------------------------
SELECT TABLE_NAME AS 表名, INDEX_NAME AS 索引名,
       GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS 列组合,
       NON_UNIQUE AS 是否非唯一_0为唯一
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = 'class_manager' AND TABLE_NAME = 'student'
GROUP BY TABLE_NAME, INDEX_NAME, NON_UNIQUE
ORDER BY INDEX_NAME;

-- ---------------------------------------------------------------------
-- 13. 索引是否被使用（数据量小时可能全表扫描，属正常）
-- ---------------------------------------------------------------------
EXPLAIN SELECT id, student_no, name
FROM student
WHERE major_id = 1 AND clazz_id = 1 AND status = 1
  AND deleted_at = '1970-01-01 00:00:00.000'
ORDER BY id DESC
LIMIT 20;
