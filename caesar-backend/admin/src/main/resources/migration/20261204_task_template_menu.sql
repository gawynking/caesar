-- 任务模板管理入口；由 caesar_menu 控制菜单显示和顺序。
INSERT INTO caesar_menu(parent_id,menu_index,menu_name,location,node_type,menu_type,sort_order)
SELECT parent.id,'task-template','任务模板管理',2,2,1,800
FROM caesar_menu parent
WHERE parent.menu_index='system'
  AND NOT EXISTS (SELECT 1 FROM caesar_menu WHERE menu_index='task-template');

-- 默认业务角色可以访问个人模板；其他系统管理菜单权限保持原状。
INSERT IGNORE INTO caesar_role_menu(role_id,menu_id)
SELECT r.id,m.id FROM caesar_role r JOIN caesar_menu m ON m.menu_index IN ('system','task-template')
WHERE r.id IN (2,3,4);
