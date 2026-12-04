-- 把同环比规则迁移为单条 SQL：左侧本期、右侧上期各返回一个指标。
SET @library_period_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_dqc_rule_library' AND COLUMN_NAME='period_unit');
SET @ddl = IF(@library_period_exists=0, 'ALTER TABLE caesar_dqc_rule_library ADD COLUMN period_unit VARCHAR(16) NOT NULL DEFAULT ''day'' AFTER rule_kind', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @task_period_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_dqc_rule' AND COLUMN_NAME='period_unit');
SET @ddl = IF(@task_period_exists=0, 'ALTER TABLE caesar_dqc_rule ADD COLUMN period_unit VARCHAR(16) NOT NULL DEFAULT ''day'' AFTER rule_kind', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @library_baseline_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_dqc_rule_library' AND COLUMN_NAME='baseline_sql_template');
SET @ddl = IF(@library_baseline_exists=1,
  'UPDATE caesar_dqc_rule_library SET sql_template=CONCAT(''SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT ('',sql_template,'') AS metric) current_period CROSS JOIN (SELECT ('',baseline_sql_template,'') AS metric) previous_period'') WHERE rule_kind IN (''MOM'',''YOY'') AND baseline_sql_template IS NOT NULL',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(@library_baseline_exists=1, 'ALTER TABLE caesar_dqc_rule_library DROP COLUMN baseline_sql_template', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @task_baseline_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='caesar_dqc_rule' AND COLUMN_NAME='baseline_sql');
SET @ddl = IF(@task_baseline_exists=1,
  'UPDATE caesar_dqc_rule SET sql_text=CONCAT(''SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT ('',sql_text,'') AS metric) current_period CROSS JOIN (SELECT ('',baseline_sql,'') AS metric) previous_period'') WHERE rule_kind IN (''MOM'',''YOY'') AND baseline_sql IS NOT NULL',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(@task_baseline_exists=1, 'ALTER TABLE caesar_dqc_rule DROP COLUMN baseline_sql', 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 已有内置同环比规则改为按日、周、月窗口计算的左右子查询。
UPDATE caesar_dqc_rule_library
SET sql_template = 'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${current_period_start}'' AND {{partition_column}} < ''${current_period_end}'') current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${previous_period_start}'' AND {{partition_column}} < ''${previous_period_end}'') previous_period'
WHERE rule_code IN ('ROW_COUNT_MOM','ROW_COUNT_YOY');
