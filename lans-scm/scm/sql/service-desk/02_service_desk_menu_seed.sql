-- 服务管理模块菜单。可重复执行:按菜单名判断是否已存在,不修改已有菜单;
-- 只给本次运行新建的菜单绑定超级管理员和企业管理员,重跑不会把管理员撤销的角色绑定又加回来。

INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive)
SELECT 'ServiceDesk', '/servicedesk', '', '服务管理', 0, 'ep:service', 1, 60, 0, 0, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM menu WHERE name = 'ServiceDesk');

SET @serviceDeskId := (SELECT id FROM menu WHERE name = 'ServiceDesk' AND deleteStatus = 0 ORDER BY id LIMIT 1);

SET @existed_service_order := (SELECT COUNT(*) FROM menu WHERE name = 'ServiceOrder' AND deleteStatus = 0);
INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive)
SELECT 'ServiceOrder', '/servicedesk/order', 'servicedesk/order/index.vue', '服务工单', 1, 'ep:tickets', 1, 1, 0, @serviceDeskId, 0
FROM DUAL
WHERE @serviceDeskId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM menu WHERE name = 'ServiceOrder');

SET @existed_service_report := (SELECT COUNT(*) FROM menu WHERE name = 'ServiceReport' AND deleteStatus = 0);
INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive)
SELECT 'ServiceReport', '/servicedesk/report', 'servicedesk/report/index.vue', '统计报表', 1, 'ep:data-analysis', 1, 2, 0, @serviceDeskId, 0
FROM DUAL
WHERE @serviceDeskId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM menu WHERE name = 'ServiceReport');

SET @existed_service_setting := (SELECT COUNT(*) FROM menu WHERE name = 'ServiceSetting' AND deleteStatus = 0);
INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive)
SELECT 'ServiceSetting', '/servicedesk/setting', 'servicedesk/setting/index.vue', '服务设置', 1, 'ep:setting', 1, 3, 0, @serviceDeskId, 0
FROM DUAL
WHERE @serviceDeskId IS NOT NULL AND NOT EXISTS (SELECT 1 FROM menu WHERE name = 'ServiceSetting');

INSERT INTO menu_role (menu_id, role_id)
SELECT m.id, r.id
FROM menu m
JOIN role r ON r.tag IN ('role_sys', 'role_qygly') AND r.deleteStatus = 0
WHERE m.name IN ('ServiceOrder', 'ServiceReport', 'ServiceSetting')
  AND m.deleteStatus = 0
  AND ((m.name = 'ServiceOrder' AND @existed_service_order = 0)
    OR (m.name = 'ServiceReport' AND @existed_service_report = 0)
    OR (m.name = 'ServiceSetting' AND @existed_service_setting = 0))
  AND NOT EXISTS (SELECT 1 FROM menu_role mr WHERE mr.menu_id = m.id AND mr.role_id = r.id);
