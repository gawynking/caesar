-- 新增菜单同级排序；首次迁移用 100 的间隔初始化，重复执行不覆盖人工调整。
SET @menu_sort_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_menu' AND COLUMN_NAME='sort_order');
SET @ddl = IF(@menu_sort_exists=0, 'ALTER TABLE caesar_menu ADD COLUMN sort_order INT NOT NULL DEFAULT 1000 AFTER menu_type', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE caesar_menu SET sort_order = CASE menu_index
    WHEN 'root' THEN 0
    WHEN 'task' THEN 100 WHEN 'system' THEN 200 WHEN 'user' THEN 300 WHEN 'exit' THEN 100
    WHEN 'offline' THEN 100 WHEN 'realtime' THEN 200 WHEN 'code-review' THEN 300
    WHEN 'offline-ods' THEN 100 WHEN 'offline-dw' THEN 200 WHEN 'offline-ads' THEN 300
    WHEN 'realtime-ods' THEN 100 WHEN 'realtime-dw' THEN 200 WHEN 'realtime-ads' THEN 300
    WHEN 'user-group' THEN 100 WHEN 'user-info' THEN 200 WHEN 'role-management' THEN 300
    WHEN 'review-config' THEN 400 WHEN 'dqc-library' THEN 500
    WHEN 'directory-mapping' THEN 600 WHEN 'datasource' THEN 700
    ELSE 1000 END
WHERE @menu_sort_exists=0;
