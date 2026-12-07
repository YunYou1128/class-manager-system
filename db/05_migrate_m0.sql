-- =====================================================================
--  迁移脚本：v1.2(29 表，班级管理) → M0 目标结构(17 表，高校学生信息管理)
--  文件: db/05_migrate_m0.sql
--  前置: 已备份（backups/before_migration_*.sql）
--  执行: Navicat 里以 root 连接 → 新建查询 → 全选执行
--        或 mysql -u root -p < 05_migrate_m0.sql
--
--  做什么:
--    1. 删除已废弃模块的 17 张表（考勤/成绩/德育/通知/活动/班费/座位/值日/监护人…）
--    2. 新建 5 张表: college / major / dorm / position / student_position
--    3. student_class 重建为 student_change（学籍异动）
--    4. 改 clazz（加 major_id、expect_grad_date）
--    5. 改 student（加身份证相关字段已在、加紧急联系人/生源地/预计毕业/宿舍外键；删 dorm 字符串）
--    6. 重建权限点（22 个）与 4 个角色，清理已删模块的权限
--    7. 重建数据字典（6 组）
--    8. 灌入 10 个职务 + 一套师范大学演示数据（学院/专业/班级/宿舍/8 学生/任职）
--
--  ⚠ 会清空演示数据（原来的 6 名学生、考试、成绩等）。真实数据不会被创建，
--    因为库里目前只有 v1.2 阶段灌的演示数据。
-- =====================================================================

USE class_manager;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 删除废弃模块的表
--    注意: class_position / student_position(旧) 必须先于 position 处理
-- ---------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS guardian;          -- 监护人 → 改为 student 内三个紧急联系人字段
DROP TABLE IF EXISTS attendance;        -- 考勤模块整体删除
DROP TABLE IF EXISTS leave_request;     -- 请假模块整体删除
DROP TABLE IF EXISTS score;             -- 成绩模块整体删除
DROP TABLE IF EXISTS exam_subject;
DROP TABLE IF EXISTS exam;
DROP TABLE IF EXISTS reward_punish;     -- 德育模块整体删除
DROP TABLE IF EXISTS growth_record;
DROP TABLE IF EXISTS notice_read;       -- 通知模块整体删除
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS activity_sign;     -- 活动模块整体删除
DROP TABLE IF EXISTS activity;
DROP TABLE IF EXISTS fee_record;        -- 班费删除
DROP TABLE IF EXISTS seat;              -- 座位删除
DROP TABLE IF EXISTS duty;              -- 值日删除
DROP TABLE IF EXISTS class_position;    -- 职务字典重建为 position
DROP TABLE IF EXISTS student_position;  -- 任职表重建（带 scope 语义）
DROP TABLE IF EXISTS student_class;     -- 重建为 student_change

-- 清空演示数据（后续重新灌入大学场景数据）
TRUNCATE TABLE student;
TRUNCATE TABLE clazz;
TRUNCATE TABLE role_permission;
TRUNCATE TABLE user_role;
TRUNCATE TABLE role;
TRUNCATE TABLE permission;
TRUNCATE TABLE dict_item;
TRUNCATE TABLE dict;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 2. 新建: 学院 / 专业
-- ---------------------------------------------------------------------
CREATE TABLE college (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code        VARCHAR(20)  NOT NULL COMMENT '学院编码, 如 CST',
  name        VARCHAR(100) NOT NULL COMMENT '学院名称',
  leader      VARCHAR(50)  NULL     COMMENT '负责人',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  remark      VARCHAR(255) NULL,
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at  DATETIME(3)  NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_college_code (code, deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学院';

CREATE TABLE major (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  college_id     BIGINT UNSIGNED NOT NULL,
  code           VARCHAR(20)  NOT NULL COMMENT '专业编码, 如 SE',
  name           VARCHAR(100) NOT NULL COMMENT '专业名称',
  edu_level      TINYINT      NOT NULL DEFAULT 1 COMMENT '1本科 2专科 3专升本 4研究生',
  duration_years TINYINT      NOT NULL DEFAULT 4 COMMENT '学制年数',
  status         TINYINT      NOT NULL DEFAULT 1,
  remark         VARCHAR(255) NULL,
  created_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at     DATETIME(3)  NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_major_code (college_id, code, deleted_at),
  KEY idx_college (college_id, status),
  CONSTRAINT fk_major_college FOREIGN KEY (college_id) REFERENCES college (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='专业';

-- ---------------------------------------------------------------------
-- 3. 新建: 宿舍 / 职务字典 / 任职记录 / 学籍异动
-- ---------------------------------------------------------------------
CREATE TABLE dorm (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  building    VARCHAR(50)  NOT NULL COMMENT '楼栋, 如 紫荆3号楼',
  room_no     VARCHAR(20)  NOT NULL COMMENT '房号, 如 412',
  capacity    TINYINT      NOT NULL DEFAULT 4 COMMENT '床位数',
  gender      TINYINT      NOT NULL DEFAULT 0 COMMENT '0混住 1男 2女',
  clazz_id    BIGINT UNSIGNED NULL COMMENT '主归属班级; 可空以支持混合宿舍',
  status      TINYINT      NOT NULL DEFAULT 1,
  created_at  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  deleted_at  DATETIME(3)  NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dorm (building, room_no, deleted_at),
  KEY idx_clazz (clazz_id),
  CONSTRAINT fk_dorm_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='宿舍';

CREATE TABLE position (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code       VARCHAR(30) NOT NULL COMMENT 'monitor / secretary / dorm_head …',
  name       VARCHAR(30) NOT NULL,
  scope_type TINYINT     NOT NULL COMMENT '1=班级级(管全班) 2=宿舍级(只管本宿舍)',
  sort       SMALLINT    NOT NULL DEFAULT 0,
  enabled    TINYINT     NOT NULL DEFAULT 1,
  remark     VARCHAR(255) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_position_code (code),
  KEY idx_scope (scope_type, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='职务字典';

CREATE TABLE student_position (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id   BIGINT UNSIGNED NOT NULL,
  position_id  BIGINT UNSIGNED NOT NULL,
  clazz_id     BIGINT UNSIGNED NULL COMMENT '班级级职务必填',
  dorm_id      BIGINT UNSIGNED NULL COMMENT '宿舍级职务必填',
  start_date   DATE         NOT NULL,
  end_date     DATE         NULL COMMENT 'NULL = 在任',
  appointed_by BIGINT UNSIGNED NULL COMMENT '任命人 sys_user.id',
  remark       VARCHAR(255) NULL,
  created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student_active (student_id, end_date),
  KEY idx_clazz_active (clazz_id, end_date),
  KEY idx_dorm_active (dorm_id, end_date),
  CONSTRAINT fk_sp_student  FOREIGN KEY (student_id)  REFERENCES student (id),
  CONSTRAINT fk_sp_position FOREIGN KEY (position_id) REFERENCES position (id),
  CONSTRAINT fk_sp_clazz    FOREIGN KEY (clazz_id)    REFERENCES clazz (id),
  CONSTRAINT fk_sp_dorm     FOREIGN KEY (dorm_id)     REFERENCES dorm (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生任职记录';

CREATE TABLE student_change (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id      BIGINT UNSIGNED NOT NULL,
  change_type     TINYINT      NOT NULL COMMENT '1转专业 2转班 3调宿 4休学 5复学 6退学 7转学 8毕业 9结业 10保留学籍',
  effective_date  DATE         NOT NULL COMMENT '生效日期',
  reason          VARCHAR(500) NULL,
  from_major_id   BIGINT UNSIGNED NULL,
  to_major_id     BIGINT UNSIGNED NULL,
  from_clazz_id   BIGINT UNSIGNED NULL,
  to_clazz_id     BIGINT UNSIGNED NULL,
  from_dorm_id    BIGINT UNSIGNED NULL,
  to_dorm_id      BIGINT UNSIGNED NULL,
  operator_id     BIGINT UNSIGNED NULL COMMENT '经办人',
  remark          VARCHAR(255) NULL,
  created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student_date (student_id, effective_date),
  KEY idx_type_date (change_type, effective_date),
  CONSTRAINT fk_change_student FOREIGN KEY (student_id) REFERENCES student (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学籍异动记录';

-- ---------------------------------------------------------------------
-- 4. 改 clazz: 挂专业、加预计毕业年月
-- ---------------------------------------------------------------------
ALTER TABLE clazz
  ADD COLUMN major_id BIGINT UNSIGNED NOT NULL COMMENT '所属专业' AFTER id,
  ADD COLUMN expect_grad_date DATE NULL COMMENT '预计毕业年月' AFTER enroll_year,
  ADD KEY idx_major (major_id, status),
  ADD CONSTRAINT fk_clazz_major FOREIGN KEY (major_id) REFERENCES major (id);

-- ---------------------------------------------------------------------
-- 5. 改 student: 挂专业/宿舍，去字符串 dorm，补联系与学籍字段
--    clazz_id 改为可空（大类招生未分班）
-- ---------------------------------------------------------------------
ALTER TABLE student
  DROP COLUMN dorm,
  ADD COLUMN major_id BIGINT UNSIGNED NOT NULL COMMENT '所属专业' AFTER politics,
  MODIFY COLUMN clazz_id BIGINT UNSIGNED NULL COMMENT '班级; NULL=大类招生未分班',
  ADD COLUMN dorm_id BIGINT UNSIGNED NULL COMMENT '宿舍; NULL=走读/待分配' AFTER clazz_id,
  ADD COLUMN email VARCHAR(100) NULL AFTER phone,
  ADD COLUMN source_place VARCHAR(100) NULL COMMENT '生源地' AFTER address,
  ADD COLUMN expect_grad_date DATE NULL COMMENT '预计毕业年月' AFTER enroll_date,
  ADD COLUMN emergency_name VARCHAR(50) NULL COMMENT '紧急联系人姓名',
  ADD COLUMN emergency_relation VARCHAR(20) NULL COMMENT '紧急联系人关系',
  ADD COLUMN emergency_phone VARCHAR(20) NULL COMMENT '紧急联系人电话(不脱敏)',
  ADD COLUMN updated_by BIGINT UNSIGNED NULL COMMENT '最后修改人',
  ADD KEY idx_major_clazz (major_id, clazz_id, status, deleted_at),
  ADD KEY idx_clazz_dorm (clazz_id, dorm_id, status, deleted_at),
  ADD CONSTRAINT fk_stu_major FOREIGN KEY (major_id) REFERENCES major (id),
  ADD CONSTRAINT fk_stu_dorm  FOREIGN KEY (dorm_id)  REFERENCES dorm (id);

-- ---------------------------------------------------------------------
-- 6. 改 sys_user: 辅导员可绑定专业范围（可选）
-- ---------------------------------------------------------------------
ALTER TABLE sys_user
  ADD COLUMN major_id BIGINT UNSIGNED NULL COMMENT '归属专业(可选)' AFTER student_id,
  ADD KEY idx_major (major_id);

-- =====================================================================
-- 7. 权限点（22 个，按新模块重划）
-- =====================================================================
INSERT INTO permission (code, name, module, sort) VALUES
  ('org:college:read',   '查看学院',       'org',      10),
  ('org:college:manage', '管理学院',       'org',      20),
  ('org:major:read',     '查看专业',       'org',      30),
  ('org:major:manage',   '管理专业',       'org',      40),
  ('org:clazz:read',     '查看班级',       'org',      50),
  ('org:clazz:manage',   '管理班级',       'org',      60),
  ('org:dorm:read',      '查看宿舍',       'org',      70),
  ('org:dorm:manage',    '管理宿舍/调宿',  'org',      80),

  ('student:read',       '查看学生',       'student',  10),
  ('student:create',     '新增学生',       'student',  20),
  ('student:update',     '编辑学生',       'student',  30),
  ('student:delete',     '删除学生',       'student',  40),
  ('student:import',     '批量导入',       'student',  50),
  ('student:export',     '导出数据',       'student',  60),
  ('student:sensitive',  '查看身份证明文', 'student',  70),

  ('change:read',        '查看学籍异动',   'change',   10),
  ('change:record',      '录入学籍异动',   'change',   20),

  ('position:read',      '查看职务任职',   'position', 10),
  ('position:assign',    '任命职务',       'position', 20),
  ('position:revoke',    '免去职务',       'position', 30),

  ('system:manage',      '系统设置/字典',  'system',   10),
  ('system:audit',       '查看操作日志',   'system',   20);

-- =====================================================================
-- 8. 角色（4 个，取消家长）
-- =====================================================================
INSERT INTO role (code, name, data_scope, remark) VALUES
  ('admin',     '教务管理员', 1, '全院/全校，可看身份证明文'),
  ('counselor', '辅导员',     3, '所带班级'),
  ('committee', '班委/舍长',  3, '由任职决定: 班级级管全班, 宿舍级管本宿舍'),
  ('student',   '学生',       4, '仅本人');

-- 管理员: 全部
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r CROSS JOIN permission p WHERE r.code = 'admin';

-- 辅导员: 除系统配置外的全部业务权限
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'org:college:read','org:major:read','org:clazz:read','org:clazz:manage',
  'org:dorm:read','org:dorm:manage',
  'student:read','student:create','student:update','student:delete',
  'student:import','student:export',
  'change:read','change:record',
  'position:read','position:assign','position:revoke'
) WHERE r.code = 'counselor';

-- 班委/舍长: 只读为主 + 可改联系方式(字段级控制), 不能任命
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'org:college:read','org:major:read','org:clazz:read','org:dorm:read',
  'student:read','student:update','student:export',
  'change:read','position:read'
) WHERE r.code = 'committee';

-- 学生: 仅本人
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN (
  'org:clazz:read','org:dorm:read',
  'student:read','student:update','student:export',
  'position:read'
) WHERE r.code = 'student';

-- =====================================================================
-- 9. 数据字典
-- =====================================================================
INSERT INTO dict (code, name) VALUES
  ('gender','性别'), ('student_status','学籍状态'), ('edu_level','培养层次'),
  ('politics','政治面貌'), ('change_type','异动类型'), ('emergency_relation','紧急联系人关系');

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '0' v,'未知' l,0 s UNION ALL SELECT '1','男',1 UNION ALL SELECT '2','女',2
) t WHERE d.code='gender';

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '1' v,'在读' l,1 s UNION ALL SELECT '2','休学',2 UNION ALL SELECT '3','保留学籍',3
  UNION ALL SELECT '4','转学',4 UNION ALL SELECT '5','退学',5
  UNION ALL SELECT '6','毕业',6 UNION ALL SELECT '7','结业',7
) t WHERE d.code='student_status';

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '1' v,'本科' l,1 s UNION ALL SELECT '2','专科',2
  UNION ALL SELECT '3','专升本',3 UNION ALL SELECT '4','研究生',4
) t WHERE d.code='edu_level';

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '群众' v,'群众' l,1 s UNION ALL SELECT '共青团员','共青团员',2
  UNION ALL SELECT '中共预备党员','中共预备党员',3 UNION ALL SELECT '中共党员','中共党员',4
) t WHERE d.code='politics';

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '1' v,'转专业' l,1 s UNION ALL SELECT '2','转班',2 UNION ALL SELECT '3','调宿',3
  UNION ALL SELECT '4','休学',4 UNION ALL SELECT '5','复学',5 UNION ALL SELECT '6','退学',6
  UNION ALL SELECT '7','转学',7 UNION ALL SELECT '8','毕业',8 UNION ALL SELECT '9','结业',9
  UNION ALL SELECT '10','保留学籍',10
) t WHERE d.code='change_type';

INSERT INTO dict_item (dict_id, value, label, sort)
SELECT d.id, t.v, t.l, t.s FROM dict d JOIN (
  SELECT '父亲' v,'父亲' l,1 s UNION ALL SELECT '母亲','母亲',2
  UNION ALL SELECT '配偶','配偶',3 UNION ALL SELECT '兄弟姐妹','兄弟姐妹',4
  UNION ALL SELECT '其他','其他',5
) t WHERE d.code='emergency_relation';

-- =====================================================================
-- 10. 职务字典（10 个：9 班级级 + 1 宿舍级）
-- =====================================================================
INSERT INTO position (code, name, scope_type, sort) VALUES
  ('monitor',        '班长',     1, 10),
  ('secretary',      '团支书',   1, 20),
  ('vice_monitor',   '副班长',   1, 30),
  ('vice_secretary', '副团支书', 1, 40),
  ('study',          '学习委员', 1, 50),
  ('life',           '生活委员', 1, 60),
  ('culture',        '文宣委员', 1, 70),
  ('psych',          '心理委员', 1, 80),
  ('organization',   '组织委员', 1, 90),
  ('dorm_head',      '舍长',     2, 10);

-- =====================================================================
-- 11. 演示数据
-- =====================================================================

-- 学院 / 专业
INSERT INTO college (code, name, leader) VALUES ('CST', '计算机与人工智能学院', '王院长');
SET @college := (SELECT id FROM college WHERE code='CST');

INSERT INTO major (college_id, code, name, edu_level, duration_years) VALUES
  (@college, 'SE', '软件工程', 1, 4),
  (@college, 'CS', '计算机科学与技术', 1, 4);
SET @major_se := (SELECT id FROM major WHERE code='SE');
SET @major_cs := (SELECT id FROM major WHERE code='CS');

-- 班级
INSERT INTO clazz (major_id, name, grade, enroll_year, expect_grad_date, room) VALUES
  (@major_se, '软件工程2401班', '2024', 2024, '2028-06-30', '教学楼A-305'),
  (@major_se, '软件工程2402班', '2024', 2024, '2028-06-30', '教学楼A-306');
SET @c2401 := (SELECT id FROM clazz WHERE name='软件工程2401班');
SET @c2402 := (SELECT id FROM clazz WHERE name='软件工程2402班');

-- 宿舍（415 故意混住两个班，用于验证"舍长可看别班舍友"）
INSERT INTO dorm (building, room_no, capacity, gender, clazz_id) VALUES
  ('紫荆3号楼', '412', 4, 1, @c2401),
  ('紫荆3号楼', '415', 4, 2, @c2401),
  ('紫荆3号楼', '418', 4, 1, @c2402);
SET @d412 := (SELECT id FROM dorm WHERE room_no='412');
SET @d415 := (SELECT id FROM dorm WHERE room_no='415');
SET @d418 := (SELECT id FROM dorm WHERE room_no='418');

-- 学生（8 名）
INSERT INTO student
  (student_no, name, gender, birthday, id_card, nation, politics, major_id, clazz_id, dorm_id,
   enroll_date, expect_grad_date, status, phone, source_place, emergency_name, emergency_relation, emergency_phone)
VALUES
  ('2024010101','张明轩',1,'2006-03-12','330106200603120011','汉族','共青团员',@major_se,@c2401,@d412,
   '2024-09-01','2028-06-30',1,'13800001111','浙江杭州','张建国','父亲','13900001111'),
  ('2024010102','陈思远',1,'2006-07-25','330106200607250022','汉族','共青团员',@major_se,@c2401,@d412,
   '2024-09-01','2028-06-30',1,'13800002222','浙江宁波','陈立','父亲','13900002222'),
  ('2024010103','王小舟',1,'2006-11-08','330106200611080033','汉族','群众',     @major_se,@c2401,@d412,
   '2024-09-01','2028-06-30',1,'13800003333','安徽合肥','王海','父亲','13900003333'),
  ('2024010104','赵嘉怡',2,'2006-01-19','330106200601190044','满族','共青团员',@major_se,@c2401,@d415,
   '2024-09-01','2028-06-30',1,'13800004444','辽宁沈阳','赵国强','父亲','13900004444'),
  ('2024010105','周子涵',2,'2006-05-30','330106200605300055','汉族','群众',     @major_se,@c2401,@d415,
   '2024-09-01','2028-06-30',1,'13800005555','浙江温州','周敏','母亲','13900005555'),
  -- 2402 班女生住进 415（混合宿舍）
  ('2024020106','李雨桐',2,'2006-09-14','330106200609140066','汉族','共青团员',@major_se,@c2402,@d415,
   '2024-09-01','2028-06-30',1,'13800006666','江苏南京','李伟','父亲','13900006666'),
  ('2024020107','孙浩然',1,'2006-04-02','330106200604020077','汉族','共青团员',@major_se,@c2402,@d418,
   '2024-09-01','2028-06-30',1,'13800007777','山东济南','孙志强','父亲','13900007777'),
  -- 大类招生未分班的学生：有专业、无班级、无宿舍
  ('2024020108','吴嘉铭',1,'2006-12-21','330106200612210088','汉族','群众',     @major_cs,NULL,   NULL,
   '2024-09-01','2028-06-30',1,'13800008888','福建厦门','吴建平','父亲','13900008888');

-- 系统账号（密码占位 '!'，M2 做认证时再生成哈希）
-- 注意: admin 可能在 v1.2 阶段已存在 → 用 INSERT IGNORE 避免唯一键冲突
INSERT IGNORE INTO sys_user (username, password_hash, real_name, user_type, clazz_id, status, must_change_pwd) VALUES
  ('admin',      '!', '教务管理员', 1, NULL,   1, 1),
  ('counselor1', '!', '李老师',     2, @c2401, 1, 1),
  ('counselor2', '!', '张老师',     2, @c2402, 1, 1);
UPDATE sys_user SET deleted_at = '1970-01-01 00:00:00.000' WHERE username='admin';

INSERT INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r
  ON (u.username='admin' AND r.code='admin')
  OR (u.username IN ('counselor1','counselor2') AND r.code='counselor');

-- 辅导员绑定班级（数据范围来源）
UPDATE clazz SET head_teacher_id = (SELECT id FROM sys_user WHERE username='counselor1') WHERE id=@c2401;
UPDATE clazz SET head_teacher_id = (SELECT id FROM sys_user WHERE username='counselor2') WHERE id=@c2402;

-- 学生账号（赵嘉怡、张明轩各一个，用于验证"仅本人"范围）
INSERT INTO sys_user (username, password_hash, real_name, user_type, student_id, clazz_id, status) VALUES
  ('s2024010104', '!', '赵嘉怡', 3, (SELECT id FROM student WHERE student_no='2024010104'), @c2401, 1),
  ('s2024010101', '!', '张明轩', 3, (SELECT id FROM student WHERE student_no='2024010101'), @c2401, 1);
INSERT INTO user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN role r ON r.code='student'
WHERE u.username IN ('s2024010104','s2024010101');

-- 任职（重点：赵嘉怡 同时是团支书(班级级) + 415舍长(宿舍级)，用于验证范围并集）
INSERT INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, @c2401, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '开学选举'
FROM student s JOIN position p ON p.code='monitor'
WHERE s.student_no='2024010101';

INSERT INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, @c2401, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '开学选举'
FROM student s JOIN position p ON p.code='secretary'
WHERE s.student_no='2024010104';

INSERT INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, NULL, @d412, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '宿舍推选'
FROM student s JOIN position p ON p.code='dorm_head'
WHERE s.student_no='2024010101';

INSERT INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, NULL, @d415, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor1'), '宿舍推选'
FROM student s JOIN position p ON p.code='dorm_head'
WHERE s.student_no='2024010104';

INSERT INTO student_position (student_id, position_id, clazz_id, dorm_id, start_date, appointed_by, remark)
SELECT s.id, p.id, @c2402, NULL, '2024-09-10',
       (SELECT id FROM sys_user WHERE username='counselor2'), '开学选举'
FROM student s JOIN position p ON p.code='monitor'
WHERE s.student_no='2024020107';

-- =====================================================================
-- 12. 迁移结果自检
-- =====================================================================
SELECT '表数量(应为17)' AS 检查项, COUNT(*) AS 值
FROM information_schema.TABLES WHERE TABLE_SCHEMA='class_manager' AND TABLE_TYPE='BASE TABLE'
UNION ALL SELECT '外键数量', COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA='class_manager' AND CONSTRAINT_TYPE='FOREIGN KEY'
UNION ALL SELECT '非utf8mb4表', COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA='class_manager' AND TABLE_COLLATION NOT LIKE 'utf8mb4%'
UNION ALL SELECT '角色', COUNT(*) FROM role
UNION ALL SELECT '权限点', COUNT(*) FROM permission
UNION ALL SELECT '权限映射', COUNT(*) FROM role_permission
UNION ALL SELECT '字典项', COUNT(*) FROM dict_item
UNION ALL SELECT '职务', COUNT(*) FROM position
UNION ALL SELECT '学院', COUNT(*) FROM college
UNION ALL SELECT '专业', COUNT(*) FROM major
UNION ALL SELECT '班级', COUNT(*) FROM clazz
UNION ALL SELECT '宿舍', COUNT(*) FROM dorm
UNION ALL SELECT '学生', COUNT(*) FROM student
UNION ALL SELECT '账号', COUNT(*) FROM sys_user
UNION ALL SELECT '任职', COUNT(*) FROM student_position;
