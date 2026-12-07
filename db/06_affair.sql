-- ============================================================
-- 06_affair.sql
-- 实验二「班级事务管理系统」· 步骤 01 数据库设计
-- 目标库：MySQL 8.0.43 / class_manager / utf8mb4_0900_ai_ci
-- 说明：affair 为本次实验新增的业务表，其余 17 张表为既有系统
-- ============================================================

SET NAMES utf8mb4;

-- 幂等重建：首次执行时表不存在，DROP 无副作用，便于反复验证
DROP TABLE IF EXISTS `affair`;

CREATE TABLE `affair` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键，自增',
  `title`        VARCHAR(100)    NOT NULL                COMMENT '事务标题，非空',
  `description`  TEXT                                    COMMENT '详细内容',
  `type`         VARCHAR(30)     NOT NULL                COMMENT '类型：NOTICE 通知 / ACTIVITY 活动 / DUTY 值日 / OTHER 其他',
  `publisher_id` BIGINT UNSIGNED NOT NULL                COMMENT '发布人，外键 -> sys_user.id',
  `clazz_id`     BIGINT UNSIGNED DEFAULT NULL            COMMENT '归属班级，外键 -> clazz.id；NULL 表示面向全学院',
  `status`       VARCHAR(20)     NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED 已发布 / CLOSED 已结束',
  `created_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发布时间',
  `updated_at`   DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
  `deleted_at`   DATETIME(3)     NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '软删除时间，1970 表示未删除',
  PRIMARY KEY (`id`),
  KEY `idx_clazz_created` (`clazz_id`, `created_at`),
  KEY `idx_publisher` (`publisher_id`),
  KEY `idx_type` (`type`),
  CONSTRAINT `fk_affair_publisher` FOREIGN KEY (`publisher_id`) REFERENCES `sys_user` (`id`),
  CONSTRAINT `fk_affair_clazz`     FOREIGN KEY (`clazz_id`)     REFERENCES `clazz` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='班级事务';

-- ------------------------------------------------------------
-- 测试数据：3 条，覆盖三种类型、两个班级、两个发布人
-- 发布人取自现库真实用户：5 李老师（辅导员）、8 赵嘉怡（团支书）、10 陈思远（舍长）
-- ------------------------------------------------------------
INSERT INTO `affair`
  (`title`, `description`, `type`, `publisher_id`, `clazz_id`, `status`, `created_at`) VALUES
  ('校运会报名开始', '本周五前完成田径项目报名，每人限报两项，名单交至体育委员。', 'ACTIVITY', 8, 1, 'PUBLISHED', NOW() - INTERVAL 3 DAY),
  ('期末复习资料共享', '高数、离散数学的复习提纲已上传至班级群文件，请自行下载。', 'NOTICE',   5, 1, 'PUBLISHED', NOW() - INTERVAL 2 DAY),
  ('第 15 周宿舍值日安排', '本周由 412 宿舍负责公共区域打扫，每日两次，请相互提醒。', 'DUTY',    10, 2, 'PUBLISHED', NOW() - INTERVAL 1 DAY);

-- ------------------------------------------------------------
-- 验证一：数据是否落库，并关联出发布人姓名与班级名称
-- ------------------------------------------------------------
SELECT a.id, a.title, a.type, a.status,
       u.real_name AS publisher, c.name AS clazz, a.created_at
FROM `affair` a
JOIN `sys_user` u ON u.id = a.publisher_id
LEFT JOIN `clazz` c ON c.id = a.clazz_id
WHERE a.deleted_at = '1970-01-01 00:00:00.000'
ORDER BY a.created_at DESC;

-- ------------------------------------------------------------
-- 验证二：外键引用完整性（预期报错 1452，证明约束生效）
-- 单独执行，不要与上面的语句一起跑
-- ------------------------------------------------------------
-- INSERT INTO `affair` (`title`, `type`, `publisher_id`) VALUES ('非法发布人', 'NOTICE', 99999);
