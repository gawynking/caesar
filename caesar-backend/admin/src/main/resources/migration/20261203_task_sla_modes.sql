-- Separate offline production deadlines from realtime data-lag thresholds.
SET @caesar_sla_deadline_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='caesar_task_sla' AND column_name='deadline_time'
);
SET @caesar_sla_deadline_ddl = IF(@caesar_sla_deadline_exists=0,
  'ALTER TABLE caesar_task_sla ADD COLUMN deadline_time TIME DEFAULT NULL AFTER priority',
  'SELECT 1');
PREPARE caesar_sla_deadline_stmt FROM @caesar_sla_deadline_ddl;
EXECUTE caesar_sla_deadline_stmt;
DEALLOCATE PREPARE caesar_sla_deadline_stmt;

SET @caesar_sla_tolerance_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='caesar_task_sla' AND column_name='delay_tolerance_minutes'
);
SET @caesar_sla_tolerance_ddl = IF(@caesar_sla_tolerance_exists=0,
  'ALTER TABLE caesar_task_sla ADD COLUMN delay_tolerance_minutes INT NOT NULL DEFAULT 30 AFTER deadline_time',
  'SELECT 1');
PREPARE caesar_sla_tolerance_stmt FROM @caesar_sla_tolerance_ddl;
EXECUTE caesar_sla_tolerance_stmt;
DEALLOCATE PREPARE caesar_sla_tolerance_stmt;

SET @caesar_sla_realtime_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='caesar_task_sla' AND column_name='max_data_delay_seconds'
);
SET @caesar_sla_realtime_ddl = IF(@caesar_sla_realtime_exists=0,
  'ALTER TABLE caesar_task_sla ADD COLUMN max_data_delay_seconds INT NOT NULL DEFAULT 120 AFTER delay_tolerance_minutes',
  'SELECT 1');
PREPARE caesar_sla_realtime_stmt FROM @caesar_sla_realtime_ddl;
EXECUTE caesar_sla_realtime_stmt;
DEALLOCATE PREPARE caesar_sla_realtime_stmt;

ALTER TABLE caesar_task_sla CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
