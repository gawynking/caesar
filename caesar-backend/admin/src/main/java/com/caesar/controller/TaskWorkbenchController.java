package com.caesar.controller;

import com.caesar.model.JsonResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;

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

    @GetMapping("/test-users")
    public JsonResponse<List<Map<String, Object>>> testUsers(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT tu.id, u.id userId, u.username, tu.create_time createTime FROM caesar_task_test_user tu JOIN caesar_user u ON u.id=tu.user_id WHERE tu.task_name=? ORDER BY tu.id", taskName));
    }

    @PostMapping("/test-users")
    public JsonResponse<String> addTestUser(@RequestBody Map<String, Object> body) {
        String taskName = value(body, "taskName");
        String username = value(body, "username");
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        List<Integer> ids = jdbc.query("SELECT id FROM caesar_user WHERE username=?", (rs, row) -> rs.getInt(1), username);
        if (ids.isEmpty()) return JsonResponse.fail("用户不存在");
        jdbc.update("INSERT IGNORE INTO caesar_task_test_user(task_name,user_id) VALUES(?,?)", taskName, ids.get(0));
        return JsonResponse.success("添加成功");
    }

    @DeleteMapping("/test-users/{id}")
    public JsonResponse<String> deleteTestUser(@PathVariable long id, @RequestParam String taskName) {
        return jdbc.update("DELETE FROM caesar_task_test_user WHERE id=? AND task_name=?", id, taskName) == 1 ? JsonResponse.success("移除成功") : JsonResponse.fail("测试用户不存在");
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

    @GetMapping("/dqc")
    public JsonResponse<List<Map<String, Object>>> dqc(@RequestParam String taskName) {
        if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
        return JsonResponse.success(jdbc.queryForList("SELECT d.id, d.rule_name ruleName, d.rule_kind ruleKind, d.sql_text sqlText, d.baseline_sql baselineSql, d.threshold_percent thresholdPercent, d.alert_user_id alertUserId, u.username alertUsername, d.enabled, d.last_metric_value lastValue, d.last_checked_at lastCheckedAt FROM caesar_dqc_rule d JOIN caesar_user u ON u.id=d.alert_user_id WHERE d.task_name=? ORDER BY d.id", taskName));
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
            int owner = userId(value(body, "alertUsername"));
            if (owner == 0) return JsonResponse.fail("预警负责人不存在");
            Double threshold = kind.equals("SQL") ? null : number(body.get("thresholdPercent"));
            if (!kind.equals("SQL") && (threshold == null || threshold < 0 || threshold > 10000)) return JsonResponse.fail("变化阈值无效");
            int enabled = flag(body.get("enabled"));
            Long id = id(body.get("id"));
            if (id == null) jdbc.update("INSERT INTO caesar_dqc_rule(task_name,rule_name,rule_kind,sql_text,baseline_sql,threshold_percent,alert_user_id,enabled) VALUES(?,?,?,?,?,?,?,?)", taskName, name, kind, sql, baseline, threshold, owner, enabled);
            else if (jdbc.update("UPDATE caesar_dqc_rule SET rule_name=?,rule_kind=?,sql_text=?,baseline_sql=?,threshold_percent=?,alert_user_id=?,enabled=? WHERE id=? AND task_name=?", name, kind, sql, baseline, threshold, owner, enabled, id, taskName) == 0) return JsonResponse.fail("DQC 规则不存在");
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
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT s.task_name taskName, s.priority, s.max_delay_minutes maxDelayMinutes, s.enabled, u.username alertUsername FROM caesar_task_sla s JOIN caesar_user u ON u.id=s.alert_user_id WHERE s.task_name=?", taskName);
        return JsonResponse.success(rows.isEmpty() ? null : rows.get(0));
    }

    @PostMapping("/sla")
    public JsonResponse<String> saveSla(@RequestBody Map<String, Object> body) {
        try {
            String taskName = value(body, "taskName");
            if (!taskExists(taskName)) return JsonResponse.fail("任务不存在");
            int priority = integer(body.get("priority"));
            int minutes = integer(body.get("maxDelayMinutes"));
            if (priority < 1 || priority > 3 || minutes < 1 || minutes > 525600) return JsonResponse.fail("优先级或延迟阈值无效");
            int owner = userId(value(body, "alertUsername"));
            if (owner == 0) return JsonResponse.fail("预警负责人不存在");
            int enabled = flag(body.get("enabled"));
            jdbc.update("INSERT INTO caesar_task_sla(task_name,priority,max_delay_minutes,alert_user_id,enabled) VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE priority=VALUES(priority),max_delay_minutes=VALUES(max_delay_minutes),alert_user_id=VALUES(alert_user_id),enabled=VALUES(enabled)", taskName, priority, minutes, owner, enabled);
            jdbc.update("UPDATE caesar_schedule_config SET task_priority=? WHERE task_name=?", priority, taskName);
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
}
