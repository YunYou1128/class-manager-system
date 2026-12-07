-- =====================================================================
--  班级管理信息系统 · 应用数据库账号
--  文件: db/04_app_user.sql
--  前置: 已执行 01_schema.sql / 02_seed.sql
--  用法: 以 root 身份执行（Navicat 里用 root 连接，或 mysql -u root -p < 本文件）
--
--  为什么要单独建账号？
--    应用不该用 root 连库。root 能 DROP 任意库、能读 mysql 系统库，
--    一旦应用被注入或配置泄露，损失是整台 MySQL 而不只是本项目。
--    本账号权限被限制在 class_manager 一个库内。
--
--  注意: 下面这条密码是初始化时随机生成的，正式部署请换成你自己的强密码，
--        并把它写进 .env.local（已加 .gitignore，不会进版本库）。
-- =====================================================================

-- 限定 localhost，避免从其他机器连进来
CREATE USER IF NOT EXISTS 'cm_app'@'localhost'
  IDENTIFIED BY 'Cm7lT5k9WjfVNKzl#9';

-- 业务读写 + 表结构变更（Prisma 迁移需要）+ 备份需要的权限
-- 全部限制在 class_manager 库内
GRANT SELECT, INSERT, UPDATE, DELETE,
      CREATE, ALTER, DROP, INDEX, REFERENCES,
      CREATE TEMPORARY TABLES, LOCK TABLES,
      SHOW VIEW, EXECUTE
  ON class_manager.* TO 'cm_app'@'localhost';

FLUSH PRIVILEGES;

-- ---------------------------------------------------------------------
-- 验证：确认权限只落在 class_manager
-- ---------------------------------------------------------------------
SHOW GRANTS FOR 'cm_app'@'localhost';

-- 预期输出类似：
--   GRANT USAGE ON *.* TO `cm_app`@`localhost`
--   GRANT SELECT, INSERT, ... ON `class_manager`.* TO `cm_app`@`localhost`
-- 关键：第二条必须是 class_manager.*，不能是 *.*
