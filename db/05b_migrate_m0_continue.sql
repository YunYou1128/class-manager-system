-- =====================================================================
--  迁移补跑：05_migrate_m0.sql 在 admin 账号已存在处中断（唯一键冲突）
--  本脚本执行剩余步骤：账号绑定 / 辅导员归属 / 任职记录
--  文件: db/05b_migrate_m0_continue.sql
-- =====================================================================

USE class_manager;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 修正已有 admin 账号（旧库遗留，密码占位 '!'）
-- ---------------------------------------------------------------------
UPDATE sys_user
SET real_name = '教务管理员', user_type = 1, must_change_pwd = 1, status = 1
WHERE username = 'admin';

-- ---------------------------------------------------------------------
-- 2. 辅导员账号
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_user (username, password_hash, real_name, user_type, clazz_id, status, must_change_pwd) VALUES
  ('counselor1', '!', '李老师', 2, (SELECT id FROM clazz WHERE name='软件工程2401班'), 1, 1),
  ('counselor2', '!', '张老师', 2, (SELECT id FROM clazz WHERE name='软件工程2402班'), 1, 1);

-- ---------------------------------------------------------------------
-- 3. 学生账号
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_user (username, password_hash, real_name, user_type, student_id, clazz_id, status)
SELECT CONCAT('s', student_no), '!', name, 3, id, clazz_id, 1
FROM student WHERE student_no IN ('2024010104','2024010101');

-- ---------------------------------------------------------------------
-- 4. 账号 → 角色
-- ---------------------------------------------------------------------
INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r ON r.code = 'admin'
WHERE u.username = 'admin';

INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r ON r.code = 'counselor'
WHERE u.username IN ('counselor1','counselor2');

INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r ON r.code = 'student'
WHERE u.username LIKE 's2024%';

-- ---------------------------------------------------------------------
-- 5. 辅导员绑定班级（数据范围来源之一）
-- ---------------------------------------------------------------------
UPDATE clazz SET head_teacher_id = (SELECT id FROM sys_user WHERE username='counselor1')
WHERE name = '软件工程2401班';
UPDATE clazz SET head_teacher_id = (SELECT id FROM sys_user WHERE username='counselor2')
WHERE name = '软件工程2402班';

-- ---------------------------------------------------------------------
-- 6. 任职记录
--    重点: 赵嘉怡 = 团支书(班级级 2401) + 415舍长(宿舍级) → 用于验证范围并集
--          张明轩 = 班长(班级级 2401) + 412舍长(宿舍级)
--          415 宿舍混住 2401 与 2402 两个班 → 用于验证"舍长可看别班舍友"
-- ---------------------------------------------------------------------

-- 张明轩: 2401 班长
INSERT IGNORE INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, c.id, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '开学选举'
FROM student s
JOIN position p ON p.code = 'monitor'
JOIN clazz c ON c.name = '软件工程2401班'
WHERE s.student_no = '2024010101';

-- 赵嘉怡: 2401 团支书
INSERT IGNORE INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, c.id, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '开学选举'
FROM student s
JOIN position p ON p.code = 'secretary'
JOIN clazz c ON c.name = '软件工程2401班'
WHERE s.student_no = '2024010104';

-- 孙浩然: 2402 班长
INSERT IGNORE INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, c.id, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor2'), '开学选举'
FROM student s
JOIN position p ON p.code = 'monitor'
JOIN clazz c ON c.name = '软件工程2402班'
WHERE s.student_no = '2024020107';

-- 张明轩: 412 舍长
INSERT IGNORE INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, NULL, d.id, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '宿舍推选'
FROM student s
JOIN position p ON p.code = 'dorm_head'
JOIN dorm d ON d.room_no = '412'
WHERE s.student_no = '2024010101';

-- 赵嘉怡: 415 舍长
INSERT IGNORE INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, NULL, d.id, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '宿舍推选'
FROM student s
JOIN position p ON p.code = 'dorm_head'
JOIN dorm d ON d.room_no = '415'
WHERE s.student_no = '2024010104';

-- ---------------------------------------------------------------------
-- 7. 最终校验
-- ---------------------------------------------------------------------
SELECT '表数量(应17)' AS 检查项, COUNT(*) AS 值
FROM information_schema.TABLES WHERE TABLE_SCHEMA='class_manager' AND TABLE_TYPE='BASE TABLE'
UNION ALL SELECT '外键数', COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA='class_manager' AND CONSTRAINT_TYPE='FOREIGN KEY'
UNION ALL SELECT '非utf8mb4表', COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA='class_manager' AND TABLE_COLLATION NOT LIKE 'utf8mb4%'
UNION ALL SELECT '角色', COUNT(*) FROM role
UNION ALL SELECT '权限点', COUNT(*) FROM permission
UNION ALL SELECT '权限映射', COUNT(*) FROM role_permission
UNION ALL SELECT '字典项', COUNT(*) FROM dict_item
UNION ALL SELECT '职务', COUNT(*) FROM position
UNION ALL SELECT '学生', COUNT(*) FROM student
UNION ALL SELECT '账号', COUNT(*) FROM sys_user
UNION ALL SELECT '用户角色', COUNT(*) FROM user_role
UNION ALL SELECT '任职(在任)', COUNT(*) FROM student_position WHERE end_date IS NULL;
