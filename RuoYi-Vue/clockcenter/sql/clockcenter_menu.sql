-- ============================================================
-- ClockCenter 融入若依：菜单 + 权限 SQL
-- 用法：在若依主库 ry-vue 上执行（管理员账号 admin 登录后即可看到"智能时钟"菜单）
-- 说明：admin 为超级管理员，@PreAuthorize 恒放行，故无需配置按钮级权限；
--       普通角色如需使用，需在 sys_role_menu 中关联对应菜单。
-- ============================================================

USE `ry-vue`;

-- 先清理旧数据（幂等，重复执行不报错）
DELETE FROM `sys_menu` WHERE menu_id BETWEEN 2000 AND 2099;

-- 目录：智能时钟
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`) VALUES
(2000, '智能时钟', 0, 1, 'clock', NULL, NULL, 1, 0, 'M', '0', '0', '', 'time', 'admin', sysdate(), '智能时钟信息发布平台');

-- 菜单
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`) VALUES
(2002, '设备列表',   2000, 2, 'device',    'clockcenter/device',          'ClockDevice',    1, 0, 'C', '0', '0', 'clock:device:list',     'monitor',   'admin', sysdate(), '设备管理'),
(2003, '命令下发',   2000, 3, 'command',   'clockcenter/command',         'ClockCommand',   1, 0, 'C', '0', '0', 'clock:command:list',    'button',    'admin', sysdate(), '切换模板下发'),
(2014, '控制中心',   2000, 4, 'control',   'clockcenter/control',         'ClockControl',   1, 0, 'C', '0', '0', 'clock:control:list',    'switch',    'admin', sysdate(), '设备控制（亮度/校时/开关机/重启）'),
(2004, '实时广播',   2000, 5, 'broadcast', 'clockcenter/broadcast',       'ClockBroadcast', 1, 0, 'C', '0', '0', 'clock:broadcast:list',  'message',   'admin', sysdate(), '批量通知'),
(2005, '场景活动',   2000, 6, 'scene',     'clockcenter/scene',           'ClockScene',     1, 0, 'C', '0', '0', 'clock:scene:list',      'example',   'admin', sysdate(), '一键切换显示策略'),
(2006, '模板管理',   2000, 7, 'template',  'clockcenter/template',        'ClockTemplate',  1, 0, 'C', '0', '0', 'clock:template:list',   'form',      'admin', sysdate(), '钟面模板'),
(2007, '模板编辑',   2000, 8, 'template-edit', 'clockcenter/template-editor', 'ClockTemplateEdit', 1, 0, 'C', '1', '0', 'clock:template:edit', 'edit',   'admin', sysdate(), '模板编辑器（隐藏）'),
(2008, '素材库',     2000, 9, 'material',  'clockcenter/material',        'ClockMaterial',  1, 0, 'C', '0', '0', 'clock:material:list',   'clipboard', 'admin', sysdate(), '图片/视频素材'),
(2009, '告警管理',   2000, 10, 'alarm',    'clockcenter/alarm',           'ClockAlarm',     1, 0, 'C', '0', '0', 'clock:alarm:list',      'bell',      'admin', sysdate(), '设备告警'),
(2011, '固件管理',   2000, 12, 'firmware', 'clockcenter/firmware',        'ClockFirmware',  1, 0, 'C', '0', '0', 'clock:firmware:list',   'upload',    'admin', sysdate(), '固件与升级任务'),
(2013, '天气服务',   2000, 14, 'weather',   'clockcenter/weather',         'ClockWeather',   1, 0, 'C', '0', '0', 'clock:system:list',     'sunny',     'admin', sysdate(), '天气设置与实时数据');

-- 关联到超级管理员角色（可选，admin 本就拥有全部菜单）
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, m.menu_id FROM `sys_menu` m WHERE m.menu_id BETWEEN 2000 AND 2099;

-- 把「智能时钟」目录提到侧边栏最前（紧跟首页）：系统管理等目录顺延
UPDATE `sys_menu` SET `order_num` = 2 WHERE `menu_id` = 1;
UPDATE `sys_menu` SET `order_num` = 3 WHERE `menu_id` = 2;
UPDATE `sys_menu` SET `order_num` = 4 WHERE `menu_id` = 3;

SELECT '>>> ClockCenter 菜单已写入 <<<' AS message;
