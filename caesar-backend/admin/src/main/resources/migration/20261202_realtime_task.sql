-- Replace the former menu-only demo with a versioned Flink task.
INSERT INTO caesar_engine(id, engine_type, engine_name, engine_version, is_activated)
VALUES (103, 'Flink', 'flink', '1', 1)
ON DUPLICATE KEY UPDATE engine_type=VALUES(engine_type), engine_name=VALUES(engine_name), is_activated=1;

DELETE FROM caesar_menu WHERE menu_index='dwd.dwd_ord_order_agg_ds' AND parent_id=18;

INSERT INTO caesar_group_service(group_id, service_tag, menu_index, level_tag, is_test)
SELECT 1, 'default', 'realtime-dwd', 'dwd', 0
WHERE NOT EXISTS (SELECT 1 FROM caesar_group_service WHERE group_id=1 AND menu_index='realtime-dwd' AND level_tag='dwd');

SET @flink_task_script = '### Meta ###################################################################################################
### 任务描述
  作   者: admin
  创建时间: 2026-12-02
  任务属组: 默认组
  任务名称: dwd.dwd_ord_order_agg_ds
  执行引擎: Flink
  详细说明: 订单分钟级实时聚合

### Part One ###############################################################################################
### 参数配置
## 系统参数
set caesar.system_user = root;

## 引擎参数
set execution.mode = stream;
set parallelism.default = 2;
set execution.checkpointing.interval = 60s;
set restart-strategy.type = fixed-delay;

## 自定义UDF&参数

### Part Two ###############################################################################################
### Schema定义
-- 请根据测试环境填写实际连接器和地址。
CREATE TABLE orders_source (
    order_id STRING,
    amount DECIMAL(18, 2),
    ts TIMESTAMP(3),
    WATERMARK FOR ts AS ts - INTERVAL ''5'' SECOND
) WITH (
    ''connector'' = ''kafka'',
    ''topic'' = ''orders'',
    ''properties.bootstrap.servers'' = ''localhost:9092'',
    ''format'' = ''json'',
    ''scan.startup.mode'' = ''latest-offset''
);

CREATE TABLE dwd_ord_order_agg_ds (
    window_start TIMESTAMP(3),
    order_count BIGINT,
    total_amount DECIMAL(18, 2)
) WITH (
    ''connector'' = ''print''
);

### Part Three #############################################################################################
### ETL处理
INSERT INTO dwd_ord_order_agg_ds
SELECT window_start, COUNT(*), SUM(amount)
FROM TABLE(TUMBLE(TABLE orders_source, DESCRIPTOR(ts), INTERVAL ''1'' MINUTE))
GROUP BY window_start, window_end;';

INSERT INTO caesar_task(menu_id, task_type, task_name, datasource_info, engine, version, group_id,
                        is_released, is_online, is_deleted, task_script, checksum, created_user, updated_user)
SELECT 18, 2, 'dwd.dwd_ord_order_agg_ds', '{}', 103,
       (SELECT COALESCE(MAX(version), 0) + 1 FROM (SELECT version FROM caesar_task) AS versions),
       1, 0, 0, 0, @flink_task_script, MD5(@flink_task_script), 1, 1
WHERE NOT EXISTS (SELECT 1 FROM caesar_task WHERE task_name='dwd.dwd_ord_order_agg_ds' AND is_deleted=0);
