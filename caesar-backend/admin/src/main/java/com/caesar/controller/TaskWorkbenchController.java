package com.caesar.controller;

import com.caesar.model.JsonResponse;
import com.caesar.util.DateUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Date;
import java.text.ParseException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/task-workbench")
public class TaskWorkbenchController {
    @Resource private JdbcTemplate jdbc;

    @GetMapping("/cases")
    public JsonResponse<List<Map<String, Object>>> cases(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        ensureDefaultCases(taskName);
        return JsonResponse.success(jdbc.queryForList("SELECT id, rule_code ruleCode, rule_name ruleName, sql_text sqlText, enabled, update_time updateTime FROM caesar_task_test_rule WHERE task_name=? ORDER BY id", taskName));
    }

    @PostMapping("/cases")
    public JsonResponse<String> saveCase(@RequestBody Map<String, Object> body) {
        try {
            String taskName = value(body, "taskName");
            if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
            String sql = selectSql(value(body, "sqlText"));
            String name = required(value(body, "ruleName"), 128);
            int enabled = flag(body.get("enabled"));
            Long id = id(body.get("id"));
            if (id == null) {
                String code = "custom_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
                jdbc.update("INSERT INTO caesar_task_test_rule(task_name,rule_code,rule_name,sql_text,enabled,created_user) VALUES(?,?,?,?,?,1)", taskName, code, name, sql, enabled);
            } else if (jdbc.update("UPDATE caesar_task_test_rule SET rule_name=?,sql_text=?,enabled=? WHERE id=? AND task_name=?", name, sql, enabled, id, taskName) == 0) {
                return JsonResponse.fail("测试用例不存在");
            }
            return JsonResponse.success("保存成功");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
    }

    @DeleteMapping("/cases/{id}")
    public JsonResponse<String> deleteCase(@PathVariable long id, @RequestParam String taskName) {
        return jdbc.update("DELETE FROM caesar_task_test_rule WHERE id=? AND task_name=?", id, taskName) == 1 ? JsonResponse.success("删除成功") : JsonResponse.fail("测试用例不存在");
    }

    @PostMapping("/cases/{id}/run")
    public JsonResponse<List<Map<String, Object>>> runCase(@PathVariable long id, @RequestParam String taskName) {
        List<String> sqlList = jdbc.query("SELECT sql_text FROM caesar_task_test_rule WHERE id=? AND task_name=? AND enabled=1", (rs, row) -> rs.getString(1), id, taskName);
        if (sqlList.isEmpty()) return JsonResponse.fail("测试用例不存在或未启用");
        String url = System.getenv("CAESAR_DQC_JDBC_URL");
        if (url == null || url.trim().isEmpty()) return JsonResponse.fail("尚未配置只读 SQL 数据源");
        try {
            String sql = selectSql(sqlList.get(0));
            String username = System.getenv("CAESAR_DQC_JDBC_USER");
            String password = System.getenv("CAESAR_DQC_JDBC_PASSWORD");
            List<Map<String, Object>> output = new ArrayList<>();
            try (Connection connection = DriverManager.getConnection(url, username == null ? "" : username, password == null ? "" : password)) {
                connection.setReadOnly(true);
                try (Statement statement = connection.createStatement()) {
                    statement.setQueryTimeout(20);
                    statement.setMaxRows(100);
                    try (ResultSet result = statement.executeQuery(sql)) {
                        ResultSetMetaData metadata = result.getMetaData();
                        while (result.next() && output.size() < 100) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int col = 1; col <= metadata.getColumnCount(); col++) row.put(metadata.getColumnLabel(col), result.getObject(col));
                            output.add(row);
                        }
                    }
                }
            }
            return JsonResponse.success(output);
        } catch (Exception e) { return JsonResponse.fail("SQL 执行失败：" + e.getMessage()); }
    }

    @GetMapping("/runs")
    public JsonResponse<List<Map<String, Object>>> runs(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT r.id, r.uuid, r.environment, r.begin_time beginTime, r.end_time endTime, r.is_success isSuccess, t.version FROM caesar_task_execute_record r JOIN caesar_task t ON t.id=r.task_id WHERE r.task_name=? ORDER BY r.id DESC LIMIT 100", taskName));
    }

    @GetMapping("/runs/{id}/log")
    public JsonResponse<String> runLog(@PathVariable long id, @RequestParam String taskName) {
        List<String> logs = jdbc.query("SELECT COALESCE(task_log,'') FROM caesar_task_execute_record WHERE id=? AND task_name=?", (rs, row) -> rs.getString(1), id, taskName);
        return logs.isEmpty() ? JsonResponse.fail("运行记录不存在") : JsonResponse.success(logs.get(0));
    }

    @GetMapping("/backfills/latest")
    public JsonResponse<Map<String, Object>> latestBackfill(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        List<String> plans = jdbc.query("SELECT uuid FROM caesar_task_execute_plan WHERE task_name=? ORDER BY id DESC LIMIT 1", (rs, row) -> rs.getString(1), taskName);
        return plans.isEmpty() ? JsonResponse.success(null) : backfillProgress(plans.get(0), taskName);
    }

    @GetMapping("/backfills/{uuid}")
    public JsonResponse<Map<String, Object>> backfillProgress(@PathVariable String uuid, @RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        List<Map<String, Object>> plans = jdbc.queryForList("SELECT uuid,period,start_date startDate,end_date endDate,task_version version,environment,status,create_time createTime FROM caesar_task_execute_plan WHERE uuid=? AND task_name=?", uuid, taskName);
        if (plans.isEmpty()) return JsonResponse.fail("回刷计划不存在");
        Map<String, Object> progress = plans.get(0);
        List<Map<String, Object>> totals = jdbc.queryForList("SELECT COUNT(*) submittedCount, COALESCE(SUM(CASE WHEN end_time IS NOT NULL THEN 1 ELSE 0 END),0) completedCount, COALESCE(SUM(CASE WHEN end_time IS NOT NULL AND is_success=1 THEN 1 ELSE 0 END),0) successCount, COALESCE(SUM(CASE WHEN end_time IS NOT NULL AND is_success=0 THEN 1 ELSE 0 END),0) failedCount, COALESCE(SUM(CASE WHEN end_time IS NULL THEN 1 ELSE 0 END),0) runningCount FROM caesar_task_execute_record WHERE plan_uuid=? AND task_name=?", uuid, taskName);
        List<Map<String, Object>> records = jdbc.queryForList("SELECT id,parameter,begin_time beginTime,end_time endTime,is_success isSuccess FROM caesar_task_execute_record WHERE plan_uuid=? AND task_name=? ORDER BY id", uuid, taskName);
        int total = expectedBackfillCount(String.valueOf(progress.get("period")), String.valueOf(progress.get("startDate")), String.valueOf(progress.get("endDate")));
        Map<String, Object> counts = totals.get(0);
        int completed = ((Number) counts.get("completedCount")).intValue();
        progress.put("totalCount", total);
        progress.put("submittedCount", counts.get("submittedCount"));
        progress.put("completedCount", completed);
        progress.put("successCount", counts.get("successCount"));
        progress.put("failedCount", counts.get("failedCount"));
        progress.put("runningCount", counts.get("runningCount"));
        progress.put("percent", total == 0 ? 0 : Math.min(100, completed * 100 / total));
        progress.put("cycles", buildBackfillCycles(String.valueOf(progress.get("period")), String.valueOf(progress.get("startDate")), String.valueOf(progress.get("endDate")), records));
        return JsonResponse.success(progress);
    }

    private List<Map<String, Object>> buildBackfillCycles(String period, String start, String end, List<Map<String, Object>> records) {
        try {
            Date cursor = DateUtils.dateParse(start, "yyyy-MM-dd");
            Date last = DateUtils.dateParse(end, "yyyy-MM-dd");
            List<Map<String, Object>> cycles = new ArrayList<>();
            int index = 0;
            while (DateUtils.dateCompare(cursor, last) <= 0 && index < 10000) {
                Map<String, Object> cycle = new LinkedHashMap<>();
                cycle.put("cycleDate", DateUtils.dateFormat(cursor, "yyyy-MM-dd"));
                if (index < records.size()) cycle.putAll(records.get(index));
                Object endTime = cycle.get("endTime");
                Object id = cycle.get("id");
                Object success = cycle.get("isSuccess");
                cycle.put("cycleStatus", id == null ? "QUEUED" : endTime == null ? "RUNNING" : success != null && Integer.parseInt(success.toString()) == 1 ? "SUCCESS" : "FAILED");
                cycles.add(cycle);
                cursor = nextCycle(cursor, period);
                index++;
            }
            return cycles;
        } catch (ParseException e) { throw new IllegalArgumentException("回刷计划日期格式无效", e); }
    }

    private int expectedBackfillCount(String period, String start, String end) {
        try {
            Date cursor = DateUtils.dateParse(start, "yyyy-MM-dd");
            Date last = DateUtils.dateParse(end, "yyyy-MM-dd");
            int count = 0;
            while (DateUtils.dateCompare(cursor, last) <= 0 && count < 10000) {
                count++;
                cursor = nextCycle(cursor, period);
            }
            return count;
        } catch (ParseException e) { throw new IllegalArgumentException("回刷计划日期格式无效", e); }
    }

    private Date nextCycle(Date date, String period) throws ParseException {
        return "day".equals(period) ? DateUtils.dateAdd(date, 1, false)
                : "week".equals(period) ? DateUtils.dateAdd(date, 7, false)
                : DateUtils.addMonth(date, 1);
    }

    @GetMapping("/dqc")
    public JsonResponse<List<Map<String, Object>>> dqc(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT d.id, d.library_code libraryCode, d.rule_name ruleName, d.rule_kind ruleKind, d.sql_text sqlText, d.baseline_sql baselineSql, d.threshold_percent thresholdPercent, d.alert_user_id alertUserId, u.username alertUsername, d.enabled, d.last_metric_value lastValue, d.last_checked_at lastCheckedAt FROM caesar_dqc_rule d JOIN caesar_user u ON u.id=d.alert_user_id WHERE d.task_name=? ORDER BY d.id", taskName));
    }

    @GetMapping("/dqc/library")
    public JsonResponse<List<Map<String, Object>>> dqcLibrary(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT l.rule_code ruleCode,l.category,l.rule_name ruleName,l.description,l.rule_kind ruleKind,l.default_threshold defaultThreshold,l.requires_column requiresColumn,l.requires_partition_column requiresPartitionColumn,CASE WHEN d.id IS NULL THEN 0 ELSE 1 END applied FROM caesar_dqc_rule_library l LEFT JOIN caesar_dqc_rule d ON d.task_name=? AND d.library_code=l.rule_code WHERE l.enabled=1 ORDER BY l.category,l.id", taskName));
    }

    @PostMapping("/dqc/library/apply")
    public JsonResponse<String> applyDqcLibrary(@RequestBody Map<String, Object> body) {
        try {
            String taskName = value(body, "taskName");
            if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
            Object codesValue = body.get("ruleCodes");
            if (!(codesValue instanceof List) || ((List<?>) codesValue).isEmpty()) return JsonResponse.fail("请至少选择一条预定义规则");
            String table = quoteQualifiedIdentifier(taskName, "任务表名");
            String column = value(body, "columnName");
            String partition = value(body, "partitionColumn");
            if (!column.isEmpty()) quoteIdentifier(column, "监控字段");
            if (!partition.isEmpty()) quoteIdentifier(partition, "日期分区字段");
            String alertUsername = value(body, "alertUsername");
            int owner = userId(alertUsername);
            if (owner == 0) return JsonResponse.fail("预警负责人不存在");
            for (Object rawCode : (List<?>) codesValue) {
                String code = rawCode == null ? "" : rawCode.toString();
                List<Map<String, Object>> libraryRows = jdbc.queryForList("SELECT * FROM caesar_dqc_rule_library WHERE rule_code=? AND enabled=1", code);
                if (libraryRows.isEmpty()) return JsonResponse.fail("规则库中不存在规则：" + code);
                Map<String, Object> library = libraryRows.get(0);
                if (((Number) library.get("requires_column")).intValue() == 1 && column.isEmpty()) return JsonResponse.fail(library.get("rule_name") + "需要填写监控字段");
                if (((Number) library.get("requires_partition_column")).intValue() == 1 && partition.isEmpty()) return JsonResponse.fail(library.get("rule_name") + "需要填写日期分区字段");
            }
            int applied = 0;
            for (Object rawCode : (List<?>) codesValue) {
                String code = rawCode == null ? "" : rawCode.toString();
                List<Map<String, Object>> libraryRows = jdbc.queryForList("SELECT * FROM caesar_dqc_rule_library WHERE rule_code=? AND enabled=1", code);
                if (libraryRows.isEmpty()) return JsonResponse.fail("规则库中不存在规则：" + code);
                Map<String, Object> library = libraryRows.get(0);
                boolean needsColumn = ((Number) library.get("requires_column")).intValue() == 1;
                boolean needsPartition = ((Number) library.get("requires_partition_column")).intValue() == 1;
                if (needsColumn && column.isEmpty()) return JsonResponse.fail(library.get("rule_name") + "需要填写监控字段");
                if (needsPartition && partition.isEmpty()) return JsonResponse.fail(library.get("rule_name") + "需要填写日期分区字段");
                String sql = String.valueOf(library.get("sql_template")).replace("{{task_table}}", table);
                String baseline = library.get("baseline_sql_template") == null ? null : String.valueOf(library.get("baseline_sql_template"));
                if (needsColumn) {
                    String quotedColumn = quoteIdentifier(column, "监控字段");
                    sql = sql.replace("{{column_name}}", quotedColumn);
                    if (baseline != null) baseline = baseline.replace("{{column_name}}", quotedColumn);
                }
                if (needsPartition) {
                    String quotedPartition = quoteIdentifier(partition, "日期分区字段");
                    sql = sql.replace("{{partition_column}}", quotedPartition);
                    if (baseline != null) baseline = baseline.replace("{{partition_column}}", quotedPartition);
                }
                Double threshold = library.get("default_threshold") == null ? null : Double.valueOf(library.get("default_threshold").toString());
                if (body.get("thresholdPercent") != null && !body.get("thresholdPercent").toString().trim().isEmpty()) {
                    threshold = number(body.get("thresholdPercent"));
                    if (threshold == null || threshold < 0 || threshold > 10000) return JsonResponse.fail("变化阈值须在0到10000之间");
                }
                jdbc.update("INSERT INTO caesar_dqc_rule(task_name,library_code,rule_name,rule_kind,sql_text,baseline_sql,threshold_percent,alert_user_id,enabled) VALUES(?,?,?,?,?,?,?,?,1) ON DUPLICATE KEY UPDATE rule_name=VALUES(rule_name),rule_kind=VALUES(rule_kind),sql_text=VALUES(sql_text),baseline_sql=VALUES(baseline_sql),threshold_percent=VALUES(threshold_percent),alert_user_id=VALUES(alert_user_id),enabled=1", taskName, code, library.get("rule_name"), library.get("rule_kind"), sql, baseline, threshold, owner);
                applied++;
            }
            return JsonResponse.success("已应用 " + applied + " 条规则");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
    }

    @PostMapping("/dqc")
    public JsonResponse<String> saveDqc(@RequestBody Map<String, Object> body) {
        try {
            String taskName = value(body, "taskName");
            if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
            String kind = value(body, "ruleKind").toUpperCase();
            if (!kind.equals("SQL") && !kind.equals("MOM") && !kind.equals("YOY")) return JsonResponse.fail("规则类型无效");
            String sql = selectSql(value(body, "sqlText"));
            String baseline = kind.equals("SQL") ? null : selectSql(value(body, "baselineSql"));
            String name = required(value(body, "ruleName"), 128);
            String libraryCode = value(body, "libraryCode");
            int owner = userId(value(body, "alertUsername"));
            if (owner == 0) return JsonResponse.fail("预警负责人不存在");
            Double threshold = kind.equals("SQL") ? null : number(body.get("thresholdPercent"));
            if (!kind.equals("SQL") && (threshold == null || threshold < 0 || threshold > 10000)) return JsonResponse.fail("变化阈值无效");
            int enabled = flag(body.get("enabled"));
            Long id = id(body.get("id"));
            if (id == null) jdbc.update("INSERT INTO caesar_dqc_rule(task_name,library_code,rule_name,rule_kind,sql_text,baseline_sql,threshold_percent,alert_user_id,enabled) VALUES(?,?,?,?,?,?,?,?,?)", taskName, libraryCode.isEmpty() ? null : libraryCode, name, kind, sql, baseline, threshold, owner, enabled);
            else if (jdbc.update("UPDATE caesar_dqc_rule SET library_code=?,rule_name=?,rule_kind=?,sql_text=?,baseline_sql=?,threshold_percent=?,alert_user_id=?,enabled=? WHERE id=? AND task_name=?", libraryCode.isEmpty() ? null : libraryCode, name, kind, sql, baseline, threshold, owner, enabled, id, taskName) == 0) return JsonResponse.fail("DQC 规则不存在");
            return JsonResponse.success("保存成功");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
    }

    @DeleteMapping("/dqc/{id}")
    public JsonResponse<String> deleteDqc(@PathVariable long id, @RequestParam String taskName) {
        return jdbc.update("DELETE FROM caesar_dqc_rule WHERE id=? AND task_name=?", id, taskName) == 1 ? JsonResponse.success("删除成功") : JsonResponse.fail("DQC 规则不存在");
    }

    @GetMapping("/sla")
    public JsonResponse<Map<String, Object>> sla(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT s.task_name taskName,t.task_type taskType,s.priority,s.deadline_time deadlineTime,s.delay_tolerance_minutes delayToleranceMinutes,s.max_data_delay_seconds maxDataDelaySeconds,s.enabled,u.username alertUsername FROM caesar_task_sla s JOIN caesar_user u ON u.id=s.alert_user_id JOIN caesar_task t ON t.task_name=s.task_name WHERE s.task_name=?", taskName);
        if (!rows.isEmpty()) {
            rows.get(0).put("configured", 1);
            if (rows.get(0).get("deadlineTime") == null) rows.get(0).put("deadlineTime", "06:00:00");
            return JsonResponse.success(rows.get(0));
        }
        Integer taskType = jdbc.queryForObject("SELECT task_type FROM caesar_task WHERE task_name=? AND is_deleted=0 ORDER BY id DESC LIMIT 1", Integer.class, taskName);
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put("taskName", taskName);
        defaults.put("taskType", taskType);
        defaults.put("priority", 2);
        defaults.put("deadlineTime", "06:00:00");
        defaults.put("delayToleranceMinutes", 30);
        defaults.put("maxDataDelaySeconds", 120);
        defaults.put("enabled", 0);
        defaults.put("alertUsername", "");
        defaults.put("configured", 0);
        return JsonResponse.success(defaults);
    }

    @PostMapping("/sla")
    public JsonResponse<String> saveSla(@RequestBody Map<String, Object> body) {
        try {
            String taskName = value(body, "taskName");
            if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
            int priority = integer(body.get("priority"));
            int taskType = jdbc.queryForObject("SELECT task_type FROM caesar_task WHERE task_name=? AND is_deleted=0 ORDER BY id DESC LIMIT 1", Integer.class, taskName);
            if (priority < 1 || priority > 3) return JsonResponse.fail("任务优先级无效");
            String deadlineTime = null;
            int delayToleranceMinutes = 0;
            int maxDataDelaySeconds = 0;
            if (taskType == 1) {
                deadlineTime = value(body, "deadlineTime");
                try { LocalTime.parse(deadlineTime); } catch (DateTimeParseException | NullPointerException e) { return JsonResponse.fail("请设置有效的产出截止时间"); }
                delayToleranceMinutes = integer(body.get("delayToleranceMinutes"));
                if (delayToleranceMinutes < 0 || delayToleranceMinutes > 1440) return JsonResponse.fail("允许延迟时间须在0到1440分钟之间");
            } else if (taskType == 2) {
                maxDataDelaySeconds = integer(body.get("maxDataDelaySeconds"));
                if (maxDataDelaySeconds < 1 || maxDataDelaySeconds > 86400) return JsonResponse.fail("实时数据延迟阈值须在1到86400秒之间");
            } else return JsonResponse.fail("当前任务类型不支持 SLA 配置");
            int owner = userId(value(body, "alertUsername"));
            if (owner == 0) return JsonResponse.fail("预警负责人不存在");
            int enabled = flag(body.get("enabled"));
            jdbc.update("INSERT INTO caesar_task_sla(task_name,priority,deadline_time,delay_tolerance_minutes,max_data_delay_seconds,max_delay_minutes,alert_user_id,enabled) VALUES(?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE priority=VALUES(priority),deadline_time=VALUES(deadline_time),delay_tolerance_minutes=VALUES(delay_tolerance_minutes),max_data_delay_seconds=VALUES(max_data_delay_seconds),max_delay_minutes=VALUES(max_delay_minutes),alert_user_id=VALUES(alert_user_id),enabled=VALUES(enabled)", taskName, priority, deadlineTime, delayToleranceMinutes, maxDataDelaySeconds, taskType == 1 ? delayToleranceMinutes : Math.max(1, maxDataDelaySeconds / 60), owner, enabled);
            if (taskType == 1) jdbc.update("UPDATE caesar_schedule_config SET task_priority=? WHERE task_name=?", priority, taskName);
            return JsonResponse.success("保存成功");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
    }

    @GetMapping("/alerts")
    public JsonResponse<List<Map<String, Object>>> alerts(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT a.id, a.source_type sourceType, a.message, a.severity, a.status, a.create_time createTime, u.username alertUsername FROM caesar_task_alert_event a JOIN caesar_user u ON u.id=a.alert_user_id WHERE a.task_name=? ORDER BY a.id DESC LIMIT 100", taskName));
    }

    @PostMapping("/alerts/{id}/ack")
    public JsonResponse<String> acknowledge(@PathVariable long id, @RequestParam String taskName) {
        return jdbc.update("UPDATE caesar_task_alert_event SET status='ack' WHERE id=? AND task_name=? AND status='open'", id, taskName) == 1 ? JsonResponse.success("已确认") : JsonResponse.fail("告警不存在或已确认");
    }

    private void ensureDefaultCases(String taskName) {
        jdbc.update("INSERT IGNORE INTO caesar_task_test_rule(task_name,rule_code,rule_name,sql_text,created_user) VALUES(?,?,?,?,1)", taskName, "row_count", "测试数据量统计", "SELECT COUNT(*) AS row_count FROM " + taskName);
        jdbc.update("INSERT IGNORE INTO caesar_task_test_rule(task_name,rule_code,rule_name,sql_text,created_user) VALUES(?,?,?,?,1)", taskName, "detail_100", "展示100条明细", "SELECT * FROM " + taskName + " LIMIT 100");
    }
    private boolean taskExists(String name) { return name != null && !name.trim().isEmpty() && jdbc.queryForObject("SELECT COUNT(*) FROM caesar_task WHERE task_name=? AND is_deleted=0", Integer.class, name) > 0; }
    private int userId(String username) { List<Integer> ids = jdbc.query("SELECT id FROM caesar_user WHERE username=?", (rs, row) -> rs.getInt(1), username); return ids.isEmpty() ? 0 : ids.get(0); }
    private String value(Map<String, Object> body, String key) { Object value = body.get(key); return value == null ? "" : value.toString().trim(); }
    private String required(String value, int max) { if (value.isEmpty() || value.length() > max) throw new IllegalArgumentException("名称不能为空且不能超过" + max + "字"); return value; }
    private String selectSql(String sql) { String clean = sql.trim(); if (!clean.matches("(?is)^select\\b[\\s\\S]*") || clean.length() > 20000 || clean.substring(0, clean.length() - 1).contains(";")) throw new IllegalArgumentException("仅支持单条 SELECT SQL，长度不超过20000字"); return clean; }
    private Long id(Object value) { return value == null || value.toString().isEmpty() ? null : Long.valueOf(value.toString()); }
    private int integer(Object value) { return value == null ? 0 : Integer.parseInt(value.toString()); }
    private Double number(Object value) { return value == null || value.toString().isEmpty() ? null : Double.valueOf(value.toString()); }
    private int flag(Object value) { return Boolean.FALSE.equals(value) || "0".equals(String.valueOf(value)) ? 0 : 1; }
    private String quoteIdentifier(String value, String label) {
        String identifier = required(value, 128);
        if (!identifier.matches("[A-Za-z_][A-Za-z0-9_$]*")) throw new IllegalArgumentException(label + "仅支持字母、数字、下划线和$，且不能以数字开头");
        return "`" + identifier + "`";
    }
    private String quoteQualifiedIdentifier(String value, String label) {
        String[] parts = value.split("\\.", -1);
        if (parts.length < 1 || parts.length > 2) throw new IllegalArgumentException(label + "仅支持表名或库名.表名");
        List<String> quoted = new ArrayList<>();
        for (String part : parts) quoted.add(quoteIdentifier(part, label));
        return String.join(".", quoted);
    }
}
