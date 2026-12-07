-- =====================================================================
--  班级管理信息系统 · 数据库结构 (MySQL 8.0.43)
--  文件: db/01_schema.sql
--  用法: Navicat 里连上本机 MySQL → 新建查询 → 全选执行
--        或在命令行: mysql -u root -p < 01_schema.sql
--
--  设计约定（详见技术方案 §4.4）:
--    1. 表名/字段名 全小写下划线, 表名单数
--    2. 主键 BIGINT UNSIGNED AUTO_INCREMENT (不用 UUID, 避免聚簇索引页分裂)
--    3. 字符集 utf8mb4 / utf8mb4_0900_ai_ci, 库表连接三处一致
--    4. 金额与分数用 DECIMAL, 不用 FLOAT/DOUBLE
--    5. 枚举用 TINYINT + dict 字典表, 不用 MySQL 原生 ENUM
--    6. 时间统一 DATETIME(3), 全局按 Asia/Shanghai 存
--    7. 软删除 deleted_at NOT NULL DEFAULT '1970-01-01 00:00:00.000'
--       (哨兵值而非 NULL —— MySQL 唯一索引对 NULL 不判重, 用 NULL 会让唯一约束失效)
--    8. 避开保留字: date->attend_date, order->sort_order, desc->description
--
--  注意: 只操作 class_manager 库, 不会动你已有的任何数据库。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS class_manager
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE class_manager;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================================
-- 一、组织与账号
-- =====================================================================

-- 班级
CREATE TABLE IF NOT EXISTS clazz (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name            VARCHAR(50)     NOT NULL COMMENT '班级名, 如 高一(3)班',
  grade           VARCHAR(20)     NOT NULL COMMENT '年级标识, 如 2026',
  enroll_year     SMALLINT        NOT NULL COMMENT '入学年份',
  head_teacher_id BIGINT UNSIGNED NULL     COMMENT '班主任 sys_user.id (逻辑外键)',
  room            VARCHAR(50)     NULL     COMMENT '教室',
  status          TINYINT         NOT NULL DEFAULT 1 COMMENT '1在读 0已毕业',
  remark          VARCHAR(255)    NULL,
  created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at      DATETIME(3)     NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_clazz (name, enroll_year, deleted_at),
  KEY idx_grade (grade, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班级';

-- 学生档案（核心表）
CREATE TABLE IF NOT EXISTS student (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_no   VARCHAR(20)     NOT NULL COMMENT '学号',
  name         VARCHAR(50)     NOT NULL COMMENT '姓名',
  gender       TINYINT         NOT NULL DEFAULT 0 COMMENT '1男 2女 0未知',
  birthday     DATE            NULL,
  id_card      VARCHAR(18)     NULL     COMMENT '身份证号, 存储明文/展示脱敏',
  nation       VARCHAR(20)     NOT NULL DEFAULT '汉族',
  politics     VARCHAR(20)     NULL     COMMENT '政治面貌',
  native_place VARCHAR(100)    NULL     COMMENT '籍贯',
  address      VARCHAR(255)    NULL     COMMENT '家庭住址',
  phone        VARCHAR(20)     NULL     COMMENT '本人手机',
  dorm         VARCHAR(50)     NULL     COMMENT '宿舍; NULL 表示走读',
  enroll_date  DATE            NOT NULL COMMENT '入学日期',
  status       TINYINT         NOT NULL DEFAULT 1 COMMENT '1在读 2休学 3转出 4毕业',
  photo_url    VARCHAR(255)    NULL,
  clazz_id     BIGINT UNSIGNED NOT NULL,
  created_by   BIGINT UNSIGNED NULL,
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at   DATETIME(3)     NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_student_no (student_no, deleted_at) COMMENT '软删除后学号可复用',
  UNIQUE KEY uk_id_card    (id_card,     deleted_at),
  KEY idx_clazz_status (clazz_id, status, deleted_at),
  KEY idx_name (name),
  CONSTRAINT fk_student_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生档案';

-- 系统账号（表名用 sys_user 避开 MySQL 内置 user 的混淆）
CREATE TABLE IF NOT EXISTS sys_user (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)     NOT NULL COMMENT '登录名',
  password_hash VARCHAR(255)    NOT NULL COMMENT 'argon2id / bcrypt 哈希, 绝不存明文',
  real_name     VARCHAR(50)     NOT NULL,
  user_type     TINYINT         NOT NULL COMMENT '1管理员 2教师 3学生 4家长',
  student_id    BIGINT UNSIGNED NULL     COMMENT '学生/家长账号绑定学生',
  clazz_id      BIGINT UNSIGNED NULL     COMMENT '归属班级, 数据范围隔离依据',
  phone         VARCHAR(20)     NULL,
  avatar_url    VARCHAR(255)    NULL,
  status        TINYINT         NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  must_change_pwd TINYINT       NOT NULL DEFAULT 0 COMMENT '1=首次登录须改密',
  last_login_at DATETIME(3)     NULL,
  created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  deleted_at    DATETIME(3)     NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username, deleted_at),
  KEY idx_student (student_id),
  KEY idx_clazz (clazz_id),
  CONSTRAINT fk_user_student FOREIGN KEY (student_id) REFERENCES student (id),
  CONSTRAINT fk_user_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统账号';

-- 角色
CREATE TABLE IF NOT EXISTS role (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code        VARCHAR(50)     NOT NULL COMMENT 'admin / teacher / committee / student / parent',
  name        VARCHAR(50)     NOT NULL,
  data_scope  TINYINT         NOT NULL DEFAULT 3 COMMENT '1全部 2本年级 3本班 4仅本人/子女',
  remark      VARCHAR(255)    NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色';

-- 权限点
CREATE TABLE IF NOT EXISTS permission (
  id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code     VARCHAR(80)     NOT NULL COMMENT '如 student:update',
  name     VARCHAR(80)     NOT NULL,
  module   VARCHAR(50)     NOT NULL COMMENT '所属模块',
  sort     SMALLINT        NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_perm_code (code),
  KEY idx_module (module, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点';

CREATE TABLE IF NOT EXISTS user_role (
  user_id BIGINT UNSIGNED NOT NULL,
  role_id BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (user_id, role_id),
  KEY idx_role (role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES role (id)     ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色';

CREATE TABLE IF NOT EXISTS role_permission (
  role_id       BIGINT UNSIGNED NOT NULL,
  permission_id BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  KEY idx_perm (permission_id),
  CONSTRAINT fk_rp_role FOREIGN KEY (role_id)       REFERENCES role (id)       ON DELETE CASCADE,
  CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permission (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限';

-- =====================================================================
-- 二、班务
-- =====================================================================

-- 监护人（支持多监护人）
CREATE TABLE IF NOT EXISTS guardian (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id BIGINT UNSIGNED NOT NULL,
  name       VARCHAR(50)     NOT NULL,
  relation   VARCHAR(20)     NOT NULL COMMENT '父亲/母亲/祖父母/其他',
  phone      VARCHAR(20)     NOT NULL,
  workplace  VARCHAR(100)    NULL,
  is_primary TINYINT         NOT NULL DEFAULT 0 COMMENT '1主联系人',
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student (student_id),
  CONSTRAINT fk_guardian_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监护人';

-- 班级归属历史（转班/留级留痕，不覆盖历史）
CREATE TABLE IF NOT EXISTS student_class (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id BIGINT UNSIGNED NOT NULL,
  clazz_id   BIGINT UNSIGNED NOT NULL,
  start_date DATE            NOT NULL,
  end_date   DATE            NULL     COMMENT 'NULL=当前仍在此班',
  reason     VARCHAR(100)    NULL     COMMENT '转入/转出/留级',
  PRIMARY KEY (id),
  KEY idx_student (student_id, start_date),
  KEY idx_clazz (clazz_id),
  CONSTRAINT fk_sc_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE,
  CONSTRAINT fk_sc_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生班级归属历史';

-- 职务字典（班长/团支书/学习委员…）
CREATE TABLE IF NOT EXISTS class_position (
  id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name   VARCHAR(50)     NOT NULL,
  level  TINYINT         NOT NULL DEFAULT 2 COMMENT '1核心 2普通',
  sort   SMALLINT        NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_pos_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级职务';

-- 任职记录（一人多职、有任期）
CREATE TABLE IF NOT EXISTS student_position (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id  BIGINT UNSIGNED NOT NULL,
  position_id BIGINT UNSIGNED NOT NULL,
  start_date  DATE            NOT NULL,
  end_date    DATE            NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student (student_id),
  KEY idx_position (position_id),
  CONSTRAINT fk_sp_student  FOREIGN KEY (student_id)  REFERENCES student (id) ON DELETE CASCADE,
  CONSTRAINT fk_sp_position FOREIGN KEY (position_id) REFERENCES class_position (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生任职记录';

-- 座位表（可保存多套：日常/考场）
CREATE TABLE IF NOT EXISTS seat (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id   BIGINT UNSIGNED NOT NULL,
  plan_type  TINYINT         NOT NULL DEFAULT 1 COMMENT '1日常 2考场',
  row_no     SMALLINT        NOT NULL,
  col_no     SMALLINT        NOT NULL,
  student_id BIGINT UNSIGNED NULL,
  updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_seat (clazz_id, plan_type, row_no, col_no),
  KEY idx_student (student_id),
  CONSTRAINT fk_seat_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id) ON DELETE CASCADE,
  CONSTRAINT fk_seat_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='座位表';

-- 值日轮值
CREATE TABLE IF NOT EXISTS duty (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id   BIGINT UNSIGNED NOT NULL,
  duty_date  DATE            NOT NULL,
  student_id BIGINT UNSIGNED NOT NULL,
  task       VARCHAR(50)     NOT NULL DEFAULT '卫生' COMMENT '卫生/黑板/纪律',
  done       TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_duty (clazz_id, duty_date, student_id, task),
  KEY idx_date (duty_date),
  CONSTRAINT fk_duty_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id) ON DELETE CASCADE,
  CONSTRAINT fk_duty_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='值日安排';

-- =====================================================================
-- 三、考勤与请假
-- =====================================================================

CREATE TABLE IF NOT EXISTS attendance (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id  BIGINT UNSIGNED NOT NULL,
  clazz_id    BIGINT UNSIGNED NOT NULL COMMENT '冗余, 便于按班统计',
  attend_date DATE            NOT NULL COMMENT '考勤日期 (不用 date 做列名)',
  status      TINYINT         NOT NULL DEFAULT 1 COMMENT '1正常 2迟到 3早退 4事假 5病假 6旷课',
  remark      VARCHAR(255)    NULL,
  recorded_by BIGINT UNSIGNED NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_att (student_id, attend_date) COMMENT '一天一条, 天然幂等',
  KEY idx_date_status (attend_date, status),
  KEY idx_clazz_date (clazz_id, attend_date),
  CONSTRAINT fk_att_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE,
  CONSTRAINT fk_att_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤';

CREATE TABLE IF NOT EXISTS leave_request (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id     BIGINT UNSIGNED NOT NULL,
  clazz_id       BIGINT UNSIGNED NOT NULL,
  leave_type     TINYINT         NOT NULL COMMENT '1事假 2病假 3其他',
  start_time     DATETIME        NOT NULL,
  end_time       DATETIME        NOT NULL,
  reason         VARCHAR(500)    NOT NULL,
  applicant_id   BIGINT UNSIGNED NULL COMMENT '代申请时记录家长账号',
  status         TINYINT         NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2驳回 3撤销',
  approver_id    BIGINT UNSIGNED NULL,
  approve_remark VARCHAR(255)    NULL,
  approved_at    DATETIME(3)     NULL,
  created_at     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student (student_id, start_time),
  KEY idx_status (clazz_id, status),
  CONSTRAINT fk_leave_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE,
  CONSTRAINT fk_leave_clazz   FOREIGN KEY (clazz_id)   REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假申请';

-- =====================================================================
-- 四、成绩
-- =====================================================================

CREATE TABLE IF NOT EXISTS exam (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id   BIGINT UNSIGNED NOT NULL,
  name       VARCHAR(100)    NOT NULL COMMENT '如 2026学年第一学期期中考试',
  exam_type  TINYINT         NOT NULL DEFAULT 2 COMMENT '1周测 2月考 3期中 4期末 5其他',
  exam_date  DATE            NOT NULL,
  term       VARCHAR(20)     NOT NULL COMMENT '如 2026-1',
  locked     TINYINT         NOT NULL DEFAULT 0 COMMENT '1=成绩已锁定不可改',
  created_by BIGINT UNSIGNED NULL,
  created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam (clazz_id, name, term),
  KEY idx_date (exam_date),
  CONSTRAINT fk_exam_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试';

CREATE TABLE IF NOT EXISTS exam_subject (
  id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  exam_id   BIGINT UNSIGNED NOT NULL,
  name      VARCHAR(30)     NOT NULL COMMENT '语文/数学/英语…',
  full_mark DECIMAL(5,2)    NOT NULL DEFAULT 100.00 COMMENT '满分',
  pass_mark DECIMAL(5,2)    NULL     COMMENT '及格线, 默认 full_mark*0.6',
  sort      SMALLINT        NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_exam_subject (exam_id, name),
  CONSTRAINT fk_subject_exam FOREIGN KEY (exam_id) REFERENCES exam (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试科目';

CREATE TABLE IF NOT EXISTS score (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  exam_subject_id BIGINT UNSIGNED NOT NULL,
  student_id      BIGINT UNSIGNED NOT NULL,
  score           DECIMAL(5,2)    NULL COMMENT '缺考时 NULL',
  absent          TINYINT         NOT NULL DEFAULT 0 COMMENT '0正常 1缺考 2免考',
  class_rank      SMALLINT        NULL COMMENT '名次快照, 录入/改分后重算',
  updated_by      BIGINT UNSIGNED NULL,
  updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_score (exam_subject_id, student_id),
  KEY idx_student (student_id),
  CONSTRAINT fk_score_subject FOREIGN KEY (exam_subject_id) REFERENCES exam_subject (id) ON DELETE CASCADE,
  CONSTRAINT fk_score_student FOREIGN KEY (student_id)      REFERENCES student (id)      ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成绩';

-- =====================================================================
-- 五、德育与成长
-- =====================================================================

CREATE TABLE IF NOT EXISTS reward_punish (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id  BIGINT UNSIGNED NOT NULL,
  rp_type     TINYINT         NOT NULL COMMENT '1奖励 2惩罚',
  category    VARCHAR(50)     NOT NULL COMMENT '表扬/违纪/校级荣誉…',
  points      SMALLINT        NOT NULL DEFAULT 0 COMMENT '量化分值, 奖正惩负',
  reason      VARCHAR(500)    NOT NULL,
  occurred_at DATE            NOT NULL,
  created_by  BIGINT UNSIGNED NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student_date (student_id, occurred_at),
  KEY idx_type (rp_type, occurred_at),
  CONSTRAINT fk_rp_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='奖惩记录';

CREATE TABLE IF NOT EXISTS growth_record (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  student_id  BIGINT UNSIGNED NOT NULL,
  rec_type    TINYINT         NOT NULL DEFAULT 1 COMMENT '1荣誉 2活动 3作品 4评语',
  title       VARCHAR(100)    NOT NULL,
  content     TEXT            NULL,
  occurred_at DATE            NOT NULL,
  created_by  BIGINT UNSIGNED NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_student_date (student_id, occurred_at),
  CONSTRAINT fk_growth_student FOREIGN KEY (student_id) REFERENCES student (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成长档案';

-- =====================================================================
-- 六、通知与班费
-- =====================================================================

CREATE TABLE IF NOT EXISTS notice (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id    BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(200)    NOT NULL,
  content     MEDIUMTEXT      NOT NULL,
  scope       TINYINT         NOT NULL DEFAULT 1 COMMENT '1全班 2班委 3指定人',
  pinned      TINYINT         NOT NULL DEFAULT 0,
  need_receipt TINYINT        NOT NULL DEFAULT 1 COMMENT '1需要已读回执',
  created_by  BIGINT UNSIGNED NOT NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  deleted_at  DATETIME(3)     NOT NULL DEFAULT '1970-01-01 00:00:00.000',
  PRIMARY KEY (id),
  KEY idx_clazz_time (clazz_id, created_at),
  CONSTRAINT fk_notice_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知公告';

CREATE TABLE IF NOT EXISTS notice_read (
  notice_id BIGINT UNSIGNED NOT NULL,
  user_id   BIGINT UNSIGNED NOT NULL,
  read_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (notice_id, user_id),
  KEY idx_user (user_id),
  CONSTRAINT fk_nr_notice FOREIGN KEY (notice_id) REFERENCES notice (id)   ON DELETE CASCADE,
  CONSTRAINT fk_nr_user   FOREIGN KEY (user_id)   REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知已读回执';

CREATE TABLE IF NOT EXISTS fee_record (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id     BIGINT UNSIGNED NOT NULL,
  fee_type     TINYINT         NOT NULL COMMENT '1收入 2支出',
  amount       DECIMAL(10,2)   NOT NULL COMMENT '金额, 正数',
  purpose      VARCHAR(200)    NOT NULL COMMENT '用途/来源',
  occurred_on  DATE            NOT NULL,
  handler      VARCHAR(50)     NULL     COMMENT '经办人',
  balance_after DECIMAL(10,2)  NULL     COMMENT '记账后余额快照',
  created_by   BIGINT UNSIGNED NULL,
  created_at   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_clazz_date (clazz_id, occurred_on),
  CONSTRAINT fk_fee_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班费收支';

-- =====================================================================
-- 七、活动
-- =====================================================================

CREATE TABLE IF NOT EXISTS activity (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  clazz_id    BIGINT UNSIGNED NOT NULL,
  title       VARCHAR(200)    NOT NULL,
  act_type    TINYINT         NOT NULL DEFAULT 1 COMMENT '1班会 2文体 3志愿 4其他',
  start_time  DATETIME        NOT NULL,
  end_time    DATETIME        NULL,
  location    VARCHAR(100)    NULL,
  summary     TEXT            NULL,
  created_by  BIGINT UNSIGNED NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_clazz_time (clazz_id, start_time),
  CONSTRAINT fk_act_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='班级活动';

CREATE TABLE IF NOT EXISTS activity_sign (
  activity_id BIGINT UNSIGNED NOT NULL,
  student_id  BIGINT UNSIGNED NOT NULL,
  attended_at DATETIME(3)     NULL,
  PRIMARY KEY (activity_id, student_id),
  KEY idx_student (student_id),
  CONSTRAINT fk_as_activity FOREIGN KEY (activity_id) REFERENCES activity (id) ON DELETE CASCADE,
  CONSTRAINT fk_as_student  FOREIGN KEY (student_id)  REFERENCES student (id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动签到';

-- =====================================================================
-- 八、系统支撑（字典 / 日志 / 附件）
-- =====================================================================

CREATE TABLE IF NOT EXISTS dict (
  id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  code   VARCHAR(50)     NOT NULL COMMENT '如 gender / student_status',
  name   VARCHAR(50)     NOT NULL,
  remark VARCHAR(255)    NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据字典';

CREATE TABLE IF NOT EXISTS dict_item (
  id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  dict_id  BIGINT UNSIGNED NOT NULL,
  value    VARCHAR(50)     NOT NULL COMMENT '存储值',
  label    VARCHAR(50)     NOT NULL COMMENT '显示文本',
  sort     SMALLINT        NOT NULL DEFAULT 0,
  enabled  TINYINT         NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict_value (dict_id, value),
  CONSTRAINT fk_item_dict FOREIGN KEY (dict_id) REFERENCES dict (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项';

-- 操作日志（不建外键，避免用户删除时日志被级联清掉）
CREATE TABLE IF NOT EXISTS audit_log (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id     BIGINT UNSIGNED NULL,
  username    VARCHAR(50)     NULL COMMENT '冗余快照',
  action      VARCHAR(80)     NOT NULL COMMENT 'student.create / score.batch_update',
  target_type VARCHAR(50)     NULL,
  target_id   BIGINT UNSIGNED NULL,
  detail      JSON            NULL COMMENT '变更前后对比',
  ip          VARCHAR(45)     NULL,
  user_agent  VARCHAR(255)    NULL,
  result      TINYINT         NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_user_time (user_id, created_at),
  KEY idx_action_time (action, created_at),
  KEY idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';

-- 附件（多态挂载）
CREATE TABLE IF NOT EXISTS attachment (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  ref_type    VARCHAR(50)     NOT NULL COMMENT 'student / notice / fee_record …',
  ref_id      BIGINT UNSIGNED NOT NULL,
  file_name   VARCHAR(255)    NOT NULL COMMENT '原始文件名',
  file_path   VARCHAR(500)    NOT NULL COMMENT '相对路径或对象存储 key',
  file_size   INT UNSIGNED    NOT NULL DEFAULT 0,
  mime_type   VARCHAR(100)    NULL,
  uploaded_by BIGINT UNSIGNED NULL,
  created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_ref (ref_type, ref_id),
  KEY idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附件';

-- 补建 clazz → sys_user 的外键（两表互相依赖，放在最后避免建表顺序问题）
-- 用 information_schema 做存在性判断，保证脚本可重复执行
SET @fk_exists := (
  SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE()
    AND TABLE_NAME = 'clazz'
    AND CONSTRAINT_NAME = 'fk_clazz_head_teacher'
);
SET @ddl := IF(@fk_exists = 0,
  'ALTER TABLE clazz ADD CONSTRAINT fk_clazz_head_teacher FOREIGN KEY (head_teacher_id) REFERENCES sys_user (id)',
  'DO 0'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 执行完成。表数量: 29
-- 下一步: 执行 db/02_seed.sql 初始化角色/权限/字典/演示数据
-- =====================================================================
