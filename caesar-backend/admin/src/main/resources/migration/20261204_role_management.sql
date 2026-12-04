-- 注册角色管理页面，保持侧边栏由 caesar_menu 驱动。
INSERT INTO caesar_menu(parent_id,menu_index,menu_name,location,node_type,menu_type,extend_properties)
SELECT system_menu.id,'role-management','角色管理',2,2,1,NULL
FROM caesar_menu system_menu
WHERE system_menu.menu_index='system'
AND NOT EXISTS (SELECT 1 FROM caesar_menu existing WHERE existing.menu_index='role-management');

-- 首次启用角色菜单时保留默认任务页访问；已有页面授权不覆盖。
INSERT INTO caesar_role_menu(role_id,menu_id)
SELECT r.id,menu.id
FROM caesar_role r
JOIN caesar_menu menu ON menu.menu_index IN ('task','offline','offline-ods','offline-dw','offline-ads','realtime','realtime-ods','realtime-dw','realtime-ads','code-review','user','exit')
WHERE r.id IN (2,3,4)
AND NOT EXISTS (SELECT 1 FROM caesar_role_menu existing LIMIT 1);

INSERT INTO caesar_user_role(user_id,role_id)
SELECT u.id,4 FROM caesar_user u
WHERE u.username<>'admin'
AND EXISTS (SELECT 1 FROM caesar_role WHERE id=4)
AND NOT EXISTS (SELECT 1 FROM caesar_user_role existing WHERE existing.user_id=u.id);

DELETE older FROM caesar_role_menu older
JOIN caesar_role_menu newer ON newer.role_id=older.role_id AND newer.menu_id=older.menu_id AND newer.id<older.id;
DELETE older FROM caesar_user_role older
JOIN caesar_user_role newer ON newer.user_id=older.user_id AND newer.role_id=older.role_id AND newer.id<older.id;

SET @role_menu_unique_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_role_menu' AND INDEX_NAME='uq_role_menu');
SET @ddl = IF(@role_menu_unique_exists=0,'ALTER TABLE caesar_role_menu ADD UNIQUE KEY uq_role_menu(role_id,menu_id)','SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @user_role_unique_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_user_role' AND INDEX_NAME='uq_user_role');
SET @ddl = IF(@user_role_unique_exists=0,'ALTER TABLE caesar_user_role ADD UNIQUE KEY uq_user_role(user_id,role_id)','SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
