-- =====================================================================
--  班级管理信息系统 · 初始化数据
--  文件: db/02_seed.sql
--  前置: 先执行 db/01_schema.sql
--  用法: Navicat 新建查询 → 全选执行
--
--  内容:
--    1. 5 个角色 (管理员/班主任/班委/学生/家长)
--    2. 28 个权限点 + 角色权限映射
--    3. 7 组数据字典
--    4. 班级职务
--    5. 管理员账号 (密码需首次启动时生成, 见文件末尾说明)
--    6. 演示数据: 1 个班 + 6 名学生 + 1 次考试 + 部分考勤
--
--  幂等: 全部使用 INSERT IGNORE, 可重复执行不报错
-- =====================================================================

USE class_manager;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 角色
--    data_scope: 1=全部 2=本年级 3=本班 4=仅本人/子女
-- ---------------------------------------------------------------------
INSERT IGNORE INTO role (code, name, data_scope, remark) VALUES
  ('admin',     '系统管理员', 1, '可管理全部班级与系统设置'),
  ('teacher',   '班主任',     3, '只能看/改本班数据'),
  ('committee', '班委',       3, '本班部分数据只读或代录入'),
  ('student',   '学生',       4, '仅本人数据'),
  ('parent',    '家长',       4, '仅子女数据');

-- ---------------------------------------------------------------------
-- 2. 权限点
-- ---------------------------------------------------------------------
INSERT IGNORE INTO permission (code, name, module, sort) VALUES
  ('student:read',    '查看学生档案',   'student',    10),
  ('student:create',  '新增学生',       'student',    20),
  ('student:update',  '编辑学生',       'student',    30),
  ('student:delete',  '删除学生',       'student',    40),
  ('student:import',  '批量导入学生',   'student',    50),
  ('student:export',  '导出学生数据',   'student',    60),
  ('clazz:read',      '查看班级',       'clazz',      10),
  ('clazz:manage',    '管理班级',       'clazz',      20),
  ('attendance:read',   '查看考勤',     'attendance', 10),
  ('attendance:record', '考勤点名',     'attendance', 20),
  ('leave:read',      '查看请假',       'leave',      10),
  ('leave:apply',     '提交请假申请',   'leave',      20),
  ('leave:approve',   '审批请假',       'leave',      30),
  ('exam:read',       '查看考试',       'exam',       10),
  ('exam:manage',     '管理考试',       'exam',       20),
  ('score:read',      '查看成绩',       'exam',       30),
  ('score:record',    '录入成绩',       'exam',       40),
  ('reward:read',     '查看奖惩',       'reward',     10),
  ('reward:record',   '录入奖惩',       'reward',     20),
  ('fee:read',        '查看班费',       'fee',        10),
  ('fee:record',      '班费记账',       'fee',        20),
  ('notice:read',     '查看通知',       'notice',     10),
  ('notice:publish',  '发布通知',       'notice',     20),
  ('activity:read',   '查看活动',       'activity',   10),
  ('activity:manage', '管理活动',       'activity',   20),
  ('report:read',     '查看统计报表',   'report',     10),
  ('system:manage',   '系统设置',       'system',     10),
  ('system:audit',    '查看操作日志',   'system',     20);

-- ---------------------------------------------------------------------
-- 3. 角色权限映射
-- ---------------------------------------------------------------------

-- 管理员: 全部权限
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r CROSS JOIN permission p WHERE r.code = 'admin';

-- 班主任: 本班全量业务权限, 不含系统设置
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'student:read','student:create','student:update','student:delete',
  'student:import','student:export',
  'clazz:read',
  'attendance:read','attendance:record',
  'leave:read','leave:apply','leave:approve',
  'exam:read','exam:manage','score:read','score:record',
  'reward:read','reward:record',
  'fee:read','fee:record',
  'notice:read','notice:publish',
  'activity:read','activity:manage',
  'report:read'
) WHERE r.code = 'teacher';

-- 班委: 只读档案 + 可代点名 + 可发通知(需老师授权)
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'student:read','clazz:read',
  'attendance:read','attendance:record',
  'leave:read',
  'score:read','reward:read','fee:read',
  'notice:read','notice:publish',
  'activity:read','report:read'
) WHERE r.code = 'committee';

-- 学生: 仅本人数据
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'student:read','clazz:read',
  'attendance:read','leave:apply',
  'score:read','reward:read','fee:read',
  'notice:read','activity:read'
) WHERE r.code = 'student';

-- 家长: 仅子女数据
INSERT IGNORE INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'student:read','clazz:read',
  'attendance:read','leave:apply',
  'score:read','reward:read','fee:read','notice:read'
) WHERE r.code = 'parent';

-- ---------------------------------------------------------------------
-- 4. 数据字典
-- ---------------------------------------------------------------------
INSERT IGNORE INTO dict (code, name, remark) VALUES
  ('gender',             '性别',     NULL),
  ('student_status',     '学生状态', NULL),
  ('attendance_status',  '考勤状态', NULL),
  ('leave_type',         '请假类型', NULL),
  ('exam_type',          '考试类型', NULL),
  ('politics',           '政治面貌', NULL),
  ('growth_type',        '成长记录类型', NULL);

-- 性别
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '0' value, '未知' label, 0 sort UNION ALL
  SELECT '1', '男', 1 UNION ALL
  SELECT '2', '女', 2
) t WHERE d.code = 'gender';

-- 学生状态
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '1' value, '在读' label, 1 sort UNION ALL
  SELECT '2', '休学', 2 UNION ALL
  SELECT '3', '转出', 3 UNION ALL
  SELECT '4', '毕业', 4
) t WHERE d.code = 'student_status';

-- 考勤状态
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '1' value, '正常' label, 1 sort UNION ALL
  SELECT '2', '迟到', 2 UNION ALL
  SELECT '3', '早退', 3 UNION ALL
  SELECT '4', '事假', 4 UNION ALL
  SELECT '5', '病假', 5 UNION ALL
  SELECT '6', '旷课', 6
) t WHERE d.code = 'attendance_status';

-- 请假类型
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '1' value, '事假' label, 1 sort UNION ALL
  SELECT '2', '病假', 2 UNION ALL
  SELECT '3', '其他', 3
) t WHERE d.code = 'leave_type';

-- 考试类型
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '1' value, '周测' label, 1 sort UNION ALL
  SELECT '2', '月考', 2 UNION ALL
  SELECT '3', '期中考试', 3 UNION ALL
  SELECT '4', '期末考试', 4 UNION ALL
  SELECT '5', '其他', 5
) t WHERE d.code = 'exam_type';

-- 政治面貌
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '群众' value, '群众' label, 1 sort UNION ALL
  SELECT '共青团员', '共青团员', 2 UNION ALL
  SELECT '中共党员', '中共党员', 3 UNION ALL
  SELECT '其他', '其他', 4
) t WHERE d.code = 'politics';

-- 成长记录类型
INSERT IGNORE INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.value, t.label, t.sort FROM dict d JOIN (
  SELECT '1' value, '荣誉' label, 1 sort UNION ALL
  SELECT '2', '活动', 2 UNION ALL
  SELECT '3', '作品', 3 UNION ALL
  SELECT '4', '评语', 4
) t WHERE d.code = 'growth_type';

-- ---------------------------------------------------------------------
-- 5. 班级职务
-- ---------------------------------------------------------------------
INSERT IGNORE INTO class_position (name, level, sort) VALUES
  ('班长',     1, 10),
  ('团支书',   1, 20),
  ('副班长',   1, 30),
  ('学习委员', 2, 40),
  ('纪律委员', 2, 50),
  ('体育委员', 2, 60),
  ('生活委员', 2, 70),
  ('文艺委员', 2, 80),
  ('卫生委员', 2, 90);

-- ---------------------------------------------------------------------
-- 6. 管理员账号
--    password_hash 故意置为 '!' —— 这是一个非法哈希, 任何密码都无法通过校验。
--    原因: 不把明文/固定密码写进版本库。首次启动时由初始化脚本生成 argon2 哈希并写入。
--    若要手工登录测试, 执行:
--      UPDATE sys_user SET password_hash = '<你的哈希>' WHERE username = 'admin';
-- ---------------------------------------------------------------------
INSERT IGNORE INTO sys_user (username, password_hash, real_name, user_type, status, must_change_pwd)
VALUES ('admin', '!', '系统管理员', 1, 1, 1);

INSERT IGNORE INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r ON r.code = 'admin' WHERE u.username = 'admin';

-- ---------------------------------------------------------------------
-- 7. 演示数据（正式使用时执行 db/03_reset_demo.sql 可清理）
-- ---------------------------------------------------------------------

-- 演示班级
INSERT IGNORE INTO clazz (name, grade, enroll_year, room, status)
VALUES ('高一(3)班', '2026', 2026, '教学楼A-305', 1);

SET @clazz_id := (SELECT id FROM clazz WHERE name = '高一(3)班' AND enroll_year = 2026 LIMIT 1);

-- 演示学生
INSERT IGNORE INTO student
  (student_no, name, gender, birthday, nation, politics, native_place, phone, dorm, enroll_date, status, clazz_id)
VALUES
  ('20260301', '张明轩', 1, '2010-03-12', '汉族', '共青团员', '浙江杭州', '13800001111', '3号楼-412', '2026-09-01', 1, @clazz_id),
  ('20260302', '李雨桐', 2, '2010-07-25', '汉族', '共青团员', '江苏南京', '13800002222', '3号楼-415', '2026-09-01', 1, @clazz_id),
  ('20260303', '王小舟', 1, '2010-11-08', '汉族', '群众',     '浙江宁波', '13800003333', NULL,          '2026-09-01', 1, @clazz_id),
  ('20260304', '陈思远', 1, '2010-01-19', '汉族', '群众',     '安徽合肥', '13800004444', '3号楼-412', '2026-09-01', 1, @clazz_id),
  ('20260305', '赵嘉怡', 2, '2010-05-30', '满族', '共青团员', '辽宁沈阳', '13800005555', '3号楼-415', '2026-09-01', 1, @clazz_id),
  ('20260306', '周子涵', 2, '2010-09-14', '汉族', '群众',     '浙江温州', '13800006666', NULL,          '2026-09-01', 1, @clazz_id);

-- 演示监护人（每个学生一位家长）
-- 用变量做存在性判断，避免 INSERT...SELECT 里引用目标表（MySQL 会报 1093）
SET @cnt_guardian := (SELECT COUNT(*) FROM guardian);
INSERT IGNORE INTO guardian (student_id, name, relation, phone, is_primary)
SELECT s.id, CONCAT(s.name, '家长'), '父亲', CONCAT('139', RIGHT(s.student_no, 8)), 1
FROM student s
WHERE s.clazz_id = @clazz_id
  AND @cnt_guardian = 0;

-- 演示班级归属
SET @cnt_sc := (SELECT COUNT(*) FROM student_class);
INSERT IGNORE INTO student_class (student_id, clazz_id, start_date, reason)
SELECT s.id, @clazz_id, '2026-09-01', '入学'
FROM student s
WHERE s.clazz_id = @clazz_id
  AND @cnt_sc = 0;

-- 演示考试
INSERT IGNORE INTO exam (clazz_id, name, exam_type, exam_date, term, locked)
VALUES (@clazz_id, '2026学年第一学期月考(一)', 2, '2026-10-15', '2026-1', 0);

SET @exam_id := (SELECT id FROM exam WHERE clazz_id = @clazz_id AND name = '2026学年第一学期月考(一)' LIMIT 1);

INSERT IGNORE INTO exam_subject (exam_id, name, full_mark, pass_mark, sort) VALUES
  (@exam_id, '语文', 150.00, 90.00, 10),
  (@exam_id, '数学', 150.00, 90.00, 20),
  (@exam_id, '英语', 150.00, 90.00, 30);

-- 演示成绩
INSERT IGNORE INTO score (exam_subject_id, student_id, score) VALUES
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260301'), 128.50),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='数学'), (SELECT id FROM student WHERE student_no='20260301'), 141.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='英语'), (SELECT id FROM student WHERE student_no='20260301'), 119.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260302'), 135.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='数学'), (SELECT id FROM student WHERE student_no='20260302'), 122.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='英语'), (SELECT id FROM student WHERE student_no='20260302'), 133.50),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260303'), 102.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='数学'), (SELECT id FROM student WHERE student_no='20260303'), 98.50),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='英语'), (SELECT id FROM student WHERE student_no='20260303'), 88.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260304'), 117.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='数学'), (SELECT id FROM student WHERE student_no='20260304'), 136.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='英语'), (SELECT id FROM student WHERE student_no='20260304'), 109.50),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260305'), 143.00),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='数学'), (SELECT id FROM student WHERE student_no='20260305'), 128.50),
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='英语'), (SELECT id FROM student WHERE student_no='20260305'), 141.00),
  -- 20260306 故意留空, 用于测试「缺考/未录入」的展示
  ((SELECT id FROM exam_subject WHERE exam_id=@exam_id AND name='语文'), (SELECT id FROM student WHERE student_no='20260306'), NULL);

-- 演示考勤（两天，其中一条迟到一条病假）
INSERT IGNORE INTO attendance (student_id, clazz_id, attend_date, status, remark) VALUES
  ((SELECT id FROM student WHERE student_no='20260301'), @clazz_id, '2026-10-26', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260302'), @clazz_id, '2026-10-26', 2, '迟到10分钟'),
  ((SELECT id FROM student WHERE student_no='20260303'), @clazz_id, '2026-10-26', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260304'), @clazz_id, '2026-10-26', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260305'), @clazz_id, '2026-10-26', 5, '感冒发烧, 已请假'),
  ((SELECT id FROM student WHERE student_no='20260306'), @clazz_id, '2026-10-26', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260301'), @clazz_id, '2026-10-27', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260302'), @clazz_id, '2026-10-27', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260303'), @clazz_id, '2026-10-27', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260304'), @clazz_id, '2026-10-27', 1, NULL),
  ((SELECT id FROM student WHERE student_no='20260305'), @clazz_id, '2026-10-27', 5, '继续病假'),
  ((SELECT id FROM student WHERE student_no='20260306'), @clazz_id, '2026-10-27', 1, NULL);

-- 演示班费
SET @cnt_fee := (SELECT COUNT(*) FROM fee_record);
INSERT IGNORE INTO fee_record (clazz_id, fee_type, amount, purpose, occurred_on, handler, created_by)
SELECT @clazz_id, t.fee_type, t.amount, t.purpose, t.occurred_on, t.handler,
       (SELECT id FROM sys_user WHERE username = 'admin')
FROM (
  SELECT 1 AS fee_type, 1200.00 AS amount, '开学收班费(40人×30元)' AS purpose, '2026-09-05' AS occurred_on, '生活委员' AS handler
  UNION ALL SELECT 2, 156.00, '购买粉笔、板擦、纸巾', '2026-09-12', '生活委员'
  UNION ALL SELECT 2, 420.00, '运动会班服补贴',       '2026-10-08', '体育委员'
) t
WHERE @cnt_fee = 0;

-- 演示通知
SET @cnt_notice := (SELECT COUNT(*) FROM notice);
INSERT IGNORE INTO notice (clazz_id, title, content, scope, pinned, created_by)
SELECT @clazz_id, '关于本周五家长会的通知',
       '本周五下午 15:00 在教室召开家长会, 请各位家长准时参加。如无法到场请提前在系统提交请假。',
       1, 1, (SELECT id FROM sys_user WHERE username = 'admin')
WHERE @cnt_notice = 0;

-- =====================================================================
-- 校验: 执行下面几句可确认数据是否正确落地
-- =====================================================================
SELECT '角色' AS 表, COUNT(*) AS 行数 FROM role
UNION ALL SELECT '权限点',       COUNT(*) FROM permission
UNION ALL SELECT '角色权限映射', COUNT(*) FROM role_permission
UNION ALL SELECT '字典项',       COUNT(*) FROM dict_item
UNION ALL SELECT '班级',         COUNT(*) FROM clazz
UNION ALL SELECT '学生',         COUNT(*) FROM student
UNION ALL SELECT '监护人',       COUNT(*) FROM guardian
UNION ALL SELECT '考试',         COUNT(*) FROM exam
UNION ALL SELECT '成绩',         COUNT(*) FROM score
UNION ALL SELECT '考勤',         COUNT(*) FROM attendance;

-- =====================================================================
-- 关于管理员密码
-- =====================================================================
-- password_hash 目前是 '!', 无法登录, 这是有意为之。
-- 三种处理方式:
--   A. 推荐: 等项目骨架建好后运行 `npm run init:admin` 生成 argon2 哈希
--   B. 临时手工: 用任意 bcrypt 工具生成 admin123 的哈希后执行
--      UPDATE sys_user SET password_hash='<哈希>', must_change_pwd=1 WHERE username='admin';
--   C. 开发期直接放开: 项目里开启 DEV_NO_AUTH 环境变量跳过登录校验(不要带到生产)
-- =====================================================================
