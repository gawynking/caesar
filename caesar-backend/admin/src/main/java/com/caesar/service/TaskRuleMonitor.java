package com.caesar.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Component
public class TaskRuleMonitor {
    private static final Logger log = LoggerFactory.getLogger(TaskRuleMonitor.class);
    @Resource private JdbcTemplate jdbc;

    @Scheduled(fixedDelayString = "${caesar.workbench.monitor-delay-ms:60000}", initialDelay = 30000)
    public void check() {
        try { checkSla(); } catch (Exception e) { log.error("SLA 检查失败", e); }
        String url = System.getenv("CAESAR_DQC_JDBC_URL");
        if (url == null || url.trim().isEmpty()) return;
        try { checkDqc(url); } catch (Exception e) { log.error("DQC 检查失败", e); }
    }

    private void checkSla() {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT s.task_name, s.delay_tolerance_minutes, s.deadline_time, s.alert_user_id, s.last_alert_at, " +
                "(SELECT MAX(r.end_time) FROM caesar_task_execute_record r WHERE r.task_name=s.task_name AND r.environment='production' AND r.is_success=1) last_success, " +
                "(SELECT MIN(t.update_time) FROM caesar_task t WHERE t.task_name=s.task_name AND t.is_online=1 AND t.is_deleted=0) online_time, " +
                "(SELECT c.period FROM caesar_schedule_config c WHERE c.task_name=s.task_name AND c.release_status=1 ORDER BY c.version DESC LIMIT 1) schedule_period, " +
                "(SELECT c.begin_time FROM caesar_schedule_config c WHERE c.task_name=s.task_name AND c.release_status=1 ORDER BY c.version DESC LIMIT 1) schedule_time " +
                "FROM caesar_task_sla s WHERE s.enabled=1 AND EXISTS (SELECT 1 FROM caesar_task t WHERE t.task_name=s.task_name AND t.task_type=1 AND t.is_online=1 AND t.is_deleted=0)");
        LocalDateTime now = LocalDateTime.now();
        for (Map<String, Object> row : rows) {
            try {
                LocalDateTime last = dateTime(row.get("last_success"));
                LocalDateTime online = dateTime(row.get("online_time"));
                LocalDateTime reference;
                if ("day".equals(row.get("schedule_period")) && row.get("schedule_time") != null) {
                    Object configuredDeadline = row.get("deadline_time");
                    LocalTime deadline = configuredDeadline == null ? LocalTime.of(6, 0) : LocalTime.parse(configuredDeadline.toString());
                    reference = now.toLocalDate().atTime(deadline);
                    if (reference.isAfter(now)) reference = reference.minusDays(1);
                    if (online.isAfter(reference)) continue;
                } else {
                    reference = last != null ? last : online;
                }
                int limit = ((Number) row.get("delay_tolerance_minutes")).intValue();
                LocalDateTime alertAfter = reference.plusMinutes(limit);
                if (now.isBefore(alertAfter)) continue;
                if (last != null && last.isAfter(reference) && !last.isAfter(alertAfter)) continue;
                String taskName = (String) row.get("task_name");
                int updated = jdbc.update("UPDATE caesar_task_sla SET last_alert_at=? WHERE task_name=? AND (last_alert_at IS NULL OR last_alert_at<?)",
                        java.sql.Timestamp.valueOf(now), taskName, java.sql.Timestamp.valueOf(reference));
                if (updated == 1) alert(taskName, "SLA", null, ((Number) row.get("alert_user_id")).intValue(),
                        "任务超过产出截止时间及 " + limit + " 分钟宽限，仍未按时产出");
            } catch (Exception e) { log.warn("SLA 规则检查失败: {}", row.get("task_name"), e); }
        }
    }

    private LocalDateTime dateTime(Object value) {
        if (value == null) return null;
        if (value instanceof LocalDateTime) return (LocalDateTime) value;
        if (value instanceof java.sql.Timestamp) return ((java.sql.Timestamp) value).toLocalDateTime();
        if (value instanceof java.util.Date) return new java.sql.Timestamp(((java.util.Date) value).getTime()).toLocalDateTime();
        return LocalDateTime.parse(value.toString().replace(' ', 'T'));
    }

    private void checkDqc(String url) throws Exception {
        List<Map<String, Object>> rules = jdbc.queryForList("SELECT d.* FROM caesar_dqc_rule d WHERE d.enabled=1 AND EXISTS (SELECT 1 FROM caesar_task t WHERE t.task_name=d.task_name AND t.is_online=1 AND t.is_deleted=0)");
        if (rules.isEmpty()) return;
        String user = System.getenv("CAESAR_DQC_JDBC_USER");
        String password = System.getenv("CAESAR_DQC_JDBC_PASSWORD");
        try (Connection connection = DriverManager.getConnection(url, user == null ? "" : user, password == null ? "" : password)) {
            connection.setReadOnly(true);
            for (Map<String, Object> rule : rules) {
                try {
                    LocalDate metricDate = LocalDate.now();
                    String kind = (String) rule.get("rule_kind");
                    double[] metrics = metrics(connection, DqcPeriodSql.resolve((String) rule.get("sql_text"), metricDate, (String) rule.get("period_unit"), kind), !"SQL".equals(kind));
                    double current = metrics[0];
                    boolean triggered;
                    String details;
                    if ("SQL".equals(kind)) {
                        triggered = current > 0;
                        details = "SQL 监控值=" + current + "，预期为 0";
                    } else {
                        double baseline = metrics[1];
                        double change = baseline == 0 ? (current == 0 ? 0 : 100) : Math.abs((current - baseline) / baseline * 100);
                        double threshold = ((Number) rule.get("threshold_percent")).doubleValue();
                        triggered = change > threshold;
                        details = kind + " 变化=" + String.format("%.2f", change) + "% ，阈值=" + threshold + "%";
                    }
                    long id = ((Number) rule.get("id")).longValue();
                    jdbc.update("UPDATE caesar_dqc_rule SET last_metric_value=?,last_checked_at=NOW() WHERE id=?", current, id);
                    if (triggered && jdbc.queryForObject("SELECT COUNT(*) FROM caesar_task_alert_event WHERE source_type='DQC' AND source_id=? AND status='open'", Integer.class, id) == 0)
                        alert((String) rule.get("task_name"), "DQC", id, ((Number) rule.get("alert_user_id")).intValue(), rule.get("rule_name") + "：" + details);
                } catch (Exception e) { log.warn("DQC 规则检查失败: {}", rule.get("id"), e); }
            }
        }
    }

    private double[] metrics(Connection connection, String sql, boolean comparison) throws Exception {
        if (sql == null || !sql.trim().matches("(?is)^(select|with)\\b[\\s\\S]*") || sql.replaceFirst(";\\s*$", "").contains(";"))
            throw new IllegalArgumentException("仅支持单条 SELECT SQL");
        try (Statement statement = connection.createStatement()) {
            statement.setQueryTimeout(15);
            statement.setMaxRows(1);
            try (ResultSet result = statement.executeQuery(sql)) {
                if (!result.next() || result.getObject(1) == null) throw new IllegalArgumentException("监控 SQL 必须返回数值");
                if (comparison && (result.getMetaData().getColumnCount() < 2 || result.getObject(2) == null))
                    throw new IllegalArgumentException("同环比 SQL 必须返回本期和上期两个数值");
                return new double[] { Double.parseDouble(result.getObject(1).toString()), comparison ? Double.parseDouble(result.getObject(2).toString()) : 0 };
            }
        }
    }

    private void alert(String taskName, String source, Long sourceId, int userId, String message) {
        jdbc.update("INSERT INTO caesar_task_alert_event(task_name,source_type,source_id,alert_user_id,message) VALUES(?,?,?,?,?)", taskName, source, sourceId, userId, message);
    }
}
