-- ============================================================
-- ClockCenter 智能时钟信息发布平台 - MySQL 建库脚本
-- 由 .NET (SQL Server) 移植为 RuoYi-Vue (Java + MyBatis + MySQL)
-- 库名：ry-vue（与若依主库共用，表名与若依 sys_ 前缀不冲突）
-- 说明：AppSecret / DeviceSecret 均存 SHA256(明文) 十六进制，不存明文
-- ============================================================

CREATE DATABASE IF NOT EXISTS `ry-vue` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `ry-vue`;

-- 1. 设备表（DeviceId = CLK-{区域码}-{类型码}-{6位序列号}）
DROP TABLE IF EXISTS `device`;
CREATE TABLE `device` (
    `id`                  bigint NOT NULL AUTO_INCREMENT,
    `device_id`           varchar(64) NOT NULL,
    `device_name`         varchar(100) NOT NULL,
    `device_type`         varchar(20) NOT NULL,
    `region`              varchar(20) NOT NULL,
    `device_secret`       varchar(64) NOT NULL COMMENT 'SHA256 哈希',
    `device_secret_plain` varchar(64) DEFAULT NULL COMMENT '明文密钥（设备列表展示）',
    `online`              tinyint(1) NOT NULL DEFAULT 0,
    `current_template_id` varchar(64) DEFAULT NULL,
    `prev_template_id`    varchar(64) DEFAULT NULL,
    `brightness`          int NOT NULL DEFAULT 100 COMMENT '亮度 0-100',
    `brightness_mode`     varchar(16) NOT NULL DEFAULT 'manual' COMMENT '亮度模式 auto/manual',
    `power_state`         varchar(16) NOT NULL DEFAULT 'on' COMMENT '电源状态 on/off/rebooting',
    `last_heartbeat`      datetime DEFAULT NULL,
    `status`              int NOT NULL DEFAULT 1,
    `remark`              varchar(200) DEFAULT NULL,
    `created_at`          datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`          datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_device_device_id` (`device_id`),
    KEY `ix_device_online` (`online`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备';

-- 3. 模板表
DROP TABLE IF EXISTS `clock_template`;
CREATE TABLE `clock_template` (
    `id`            bigint NOT NULL AUTO_INCREMENT,
    `template_id`   varchar(64) NOT NULL,
    `template_name` varchar(100) NOT NULL,
    `layout_json`   text NOT NULL,
    `version`       int NOT NULL DEFAULT 1,
    `status`        int NOT NULL DEFAULT 1,
    `remark`        varchar(200) DEFAULT NULL,
    `created_at`    datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_clock_template_template_id` (`template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钟面模板';

-- 4. 命令表（pending/delivered/acked/timeout/failed）
DROP TABLE IF EXISTS `command`;
CREATE TABLE `command` (
    `id`              bigint NOT NULL AUTO_INCREMENT,
    `command_id`      varchar(64) NOT NULL,
    `device_id`       varchar(64) NOT NULL,
    `action`          varchar(32) NOT NULL,
    `params_json`     text DEFAULT NULL,
    `status`          varchar(20) NOT NULL DEFAULT 'pending',
    `error_code`      int DEFAULT NULL,
    `ack_message`     varchar(200) DEFAULT NULL,
    `timeout_seconds` int NOT NULL DEFAULT 30,
    `created_at`      datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `delivered_at`    datetime DEFAULT NULL,
    `acked_at`        datetime DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_command_command_id` (`command_id`),
    KEY `ix_command_device_id` (`device_id`),
    KEY `ix_command_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='命令';

-- 5. 告警表
DROP TABLE IF EXISTS `alarm`;
CREATE TABLE `alarm` (
    `id`         bigint NOT NULL AUTO_INCREMENT,
    `alarm_id`   varchar(64) NOT NULL,
    `device_id`  varchar(64) NOT NULL,
    `type`       varchar(32) NOT NULL DEFAULT 'custom',
    `level`      varchar(10) NOT NULL DEFAULT 'warn',
    `message`    varchar(500) NOT NULL,
    `status`     int NOT NULL DEFAULT 0 COMMENT '0未处理 1已处理',
    `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_alarm_alarm_id` (`alarm_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='告警';

-- 6. 场景表
DROP TABLE IF EXISTS `scene`;
CREATE TABLE `scene` (
    `id`          bigint NOT NULL AUTO_INCREMENT,
    `scene_id`    varchar(64) NOT NULL,
    `scene_name`  varchar(100) NOT NULL,
    `template_id` varchar(64) DEFAULT NULL,
    `status`      int NOT NULL DEFAULT 1,
    `remark`      varchar(200) DEFAULT NULL,
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_scene_scene_id` (`scene_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场景';

-- 6.1 场景-设备模板映射表（同一场景内不同设备可指定不同模板，覆盖默认模板）
DROP TABLE IF EXISTS `scene_device`;
CREATE TABLE `scene_device` (
    `id`          bigint NOT NULL AUTO_INCREMENT,
    `scene_id`    varchar(64) NOT NULL,
    `device_id`   varchar(64) NOT NULL,
    `template_id` varchar(64) NOT NULL,
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_scene_device` (`scene_id`, `device_id`),
    KEY `ix_scene_device_scene` (`scene_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='场景设备模板映射';

-- 7. 素材表
DROP TABLE IF EXISTS `material`;
CREATE TABLE `material` (
    `id`          bigint NOT NULL AUTO_INCREMENT,
    `material_id` varchar(64) NOT NULL,
    `name`        varchar(100) NOT NULL,
    `type`        varchar(20) NOT NULL DEFAULT 'image',
    `url`         varchar(500) NOT NULL,
    `remark`      varchar(200) DEFAULT NULL,
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_material_material_id` (`material_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='素材';

-- 8. 固件表
DROP TABLE IF EXISTS `firmware`;
CREATE TABLE `firmware` (
    `id`          bigint NOT NULL AUTO_INCREMENT,
    `firmware_id` varchar(64) NOT NULL,
    `version`     varchar(50) NOT NULL,
    `file_url`    varchar(500) NOT NULL,
    `remark`      varchar(200) DEFAULT NULL,
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_firmware_firmware_id` (`firmware_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='固件';

-- 9. 升级任务表
DROP TABLE IF EXISTS `upgrade_task`;
CREATE TABLE `upgrade_task` (
    `id`          bigint NOT NULL AUTO_INCREMENT,
    `task_id`     varchar(64) NOT NULL,
    `firmware_id` varchar(64) NOT NULL,
    `device_id`   varchar(64) NOT NULL,
    `status`      varchar(20) NOT NULL DEFAULT 'pending',
    `created_at`  datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `finished_at` datetime DEFAULT NULL,
    `message`     varchar(500) DEFAULT NULL COMMENT '执行结果/失败原因',
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_upgrade_task_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='升级任务';

-- 10. 设备定时开关机表（按星期几，每天可设开机/关机时间）
DROP TABLE IF EXISTS `power_schedule`;
CREATE TABLE `power_schedule` (
    `id`             bigint NOT NULL AUTO_INCREMENT,
    `device_id`      varchar(64) NOT NULL,
    `day_of_week`    int NOT NULL COMMENT '星期几 1=周一 ... 7=周日',
    `power_on_time`  varchar(5) DEFAULT NULL COMMENT '开机时间 HH:mm，空=不自动开机',
    `power_off_time` varchar(5) DEFAULT NULL COMMENT '关机时间 HH:mm，空=不自动关机',
    `created_at`     datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `ux_schedule_device_day` (`device_id`, `day_of_week`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备定时开关机（按星期几）';

-- ============================================================
-- 种子数据（示例模板）
-- ============================================================

-- 示例模板
INSERT INTO `clock_template` (`template_id`, `template_name`, `layout_json`, `version`, `remark`) VALUES
('tpl-pointer-01', '指针时钟',
 '{"widgets":[{"type":"clock","style":"pointer","props":{"showSecond":true}},{"type":"date","props":{"label":"标准时间"}}]}',
 1, 'LCD 模拟指针表盘'),
('tpl-digital-01', '数字时钟',
 '{"widgets":[{"type":"clock","style":"digital","props":{"fontSize":64,"showDate":true}}]}',
 1, '数字时间显示'),
('tpl-weather-01', '天气时钟',
 '{"widgets":[{"type":"clock","style":"digital","props":{"fontSize":52}},{"type":"weather","props":{"icon":"sunny","temp":"26°","city":"深圳","weather":"晴"}}]}',
 1, '时钟 + 天气组合'),
('tpl-countdown-01', '考试倒计时',
 '{"widgets":[{"type":"countdown","props":{"title":"距离高考","targetTime":"2027-06-07 09:00:00"}}]}',
 1, '倒计时模板'),
('tpl-notice-01', '通知播报',
 '{"widgets":[{"type":"notice","props":{"title":"重要通知","content":"请全体师生到操场集合"}}]}',
 1, '通知模板');

SELECT '>>> ClockCenter 数据库建表完成 <<<' AS message;
