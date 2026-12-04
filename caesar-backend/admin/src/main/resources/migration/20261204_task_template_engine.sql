-- 模板改为按资源模板的执行引擎区分；旧记录保留脚本，无法推断引擎的记录需由创建人重新选择。
SET @template_engine_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_task_template' AND COLUMN_NAME='engine');
SET @ddl = IF(@template_engine_exists=0, 'ALTER TABLE caesar_task_template ADD COLUMN engine INT NULL AFTER task_type', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @templates_missing_engine = (SELECT COUNT(*) FROM caesar_task_template WHERE engine IS NULL);
SET @ddl = IF(@templates_missing_engine=0, 'ALTER TABLE caesar_task_template MODIFY COLUMN engine INT NOT NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @templates_missing_owner = (SELECT COUNT(*) FROM caesar_task_template WHERE owner_id IS NULL);
SET @ddl = IF(@templates_missing_owner=0, 'ALTER TABLE caesar_task_template MODIFY COLUMN owner_id INT NOT NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @templates_missing_content = (SELECT COUNT(*) FROM caesar_task_template WHERE temp_name IS NULL OR task_script IS NULL);
SET @ddl = IF(@templates_missing_content=0, 'ALTER TABLE caesar_task_template MODIFY COLUMN temp_name VARCHAR(256) NOT NULL, MODIFY COLUMN task_script MEDIUMTEXT NOT NULL', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE caesar_task_template SET is_default=0 WHERE is_default IS NULL;
ALTER TABLE caesar_task_template MODIFY COLUMN is_default INT NOT NULL DEFAULT 0;

SET @template_task_type_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_task_template' AND COLUMN_NAME='task_type');
SET @ddl = IF(@template_task_type_exists>0, 'ALTER TABLE caesar_task_template DROP COLUMN task_type', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @template_index_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_task_template' AND INDEX_NAME='idx_task_template_owner_engine');
SET @ddl = IF(@template_index_exists=0, 'CREATE INDEX idx_task_template_owner_engine ON caesar_task_template(owner_id,engine,is_default)', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
