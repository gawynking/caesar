-- Backend-managed DQC rule library and task rule linkage.
CREATE TABLE IF NOT EXISTS caesar_dqc_rule_library (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  rule_code VARCHAR(64) NOT NULL,
  category VARCHAR(32) NOT NULL,
  rule_name VARCHAR(128) NOT NULL,
  description VARCHAR(512) NOT NULL,
  rule_kind VARCHAR(16) NOT NULL COMMENT 'SQL, MOM or YOY',
  period_unit VARCHAR(16) NOT NULL DEFAULT 'day' COMMENT 'day, week or month',
  sql_template MEDIUMTEXT NOT NULL,
  default_threshold DECIMAL(10,2) DEFAULT NULL,
  requires_column TINYINT NOT NULL DEFAULT 0,
  requires_partition_column TINYINT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_dqc_library_code (rule_code),
  KEY idx_dqc_library_category (category, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

SET @caesar_dqc_column_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='caesar_dqc_rule' AND column_name='library_code'
);
SET @caesar_dqc_column_ddl = IF(@caesar_dqc_column_exists=0,
  'ALTER TABLE caesar_dqc_rule ADD COLUMN library_code VARCHAR(64) DEFAULT NULL AFTER task_name',
  'SELECT 1');
PREPARE caesar_dqc_column_stmt FROM @caesar_dqc_column_ddl;
EXECUTE caesar_dqc_column_stmt;
DEALLOCATE PREPARE caesar_dqc_column_stmt;

SET @caesar_dqc_index_exists = (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='caesar_dqc_rule' AND index_name='uq_dqc_task_library'
);
SET @caesar_dqc_index_ddl = IF(@caesar_dqc_index_exists=0,
  'ALTER TABLE caesar_dqc_rule ADD UNIQUE KEY uq_dqc_task_library (task_name, library_code)',
  'SELECT 1');
PREPARE caesar_dqc_index_stmt FROM @caesar_dqc_index_ddl;
EXECUTE caesar_dqc_index_stmt;
DEALLOCATE PREPARE caesar_dqc_index_stmt;

INSERT IGNORE INTO caesar_dqc_rule_library
  (rule_code,category,rule_name,description,rule_kind,period_unit,sql_template,default_threshold,requires_column,requires_partition_column)
VALUES
  ('ROW_COUNT_ZERO','完整性','空表/无产出','目标表没有任何数据时触发，适用于需要保证任务产出数据的表。','SQL','day',
   'SELECT CASE WHEN COUNT(*)=0 THEN 1 ELSE 0 END FROM {{task_table}}',NULL,0,0),
  ('ROW_COUNT_MOM','数据量','行数日环比','比较当前分区与前一日分区的行数变化，超过配置阈值时触发。','MOM','day',
   'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${current_period_start}'' AND {{partition_column}} < ''${current_period_end}'') current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${previous_period_start}'' AND {{partition_column}} < ''${previous_period_end}'') previous_period',30,0,1),
  ('ROW_COUNT_YOY','数据量','行数年同比','比较当前分区与一年前同日分区的行数变化，超过配置阈值时触发。','YOY','day',
   'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${current_period_start}'' AND {{partition_column}} < ''${current_period_end}'') current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${previous_period_start}'' AND {{partition_column}} < ''${previous_period_end}'') previous_period',50,0,1),
  ('COLUMN_NULLS','完整性','字段空值','所选字段存在 NULL 时触发。','SQL','day',
   'SELECT COUNT(*) FROM {{task_table}} WHERE {{column_name}} IS NULL',NULL,1,0),
  ('COLUMN_DUPLICATES','唯一性','字段重复值','所选字段出现重复值时触发，适用于业务主键或唯一键检查。','SQL','day',
   'SELECT COUNT(*) FROM (SELECT {{column_name}} FROM {{task_table}} WHERE {{column_name}} IS NOT NULL GROUP BY {{column_name}} HAVING COUNT(*)>1) dqc_duplicates',NULL,1,0);

ALTER TABLE caesar_dqc_rule CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
