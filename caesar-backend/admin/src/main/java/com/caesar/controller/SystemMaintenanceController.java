package com.caesar.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.caesar.model.JsonResponse;
import com.caesar.security.CurrentUser;
import com.caesar.security.RequireSuperAdmin;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system-maintenance")
@RequireSuperAdmin
public class SystemMaintenanceController {
    @Resource private JdbcTemplate jdbc;

    @GetMapping("/options")
    public JsonResponse<Map<String, Object>> options() {
        Map<String, Object> options = new LinkedHashMap<>();
        options.put("groups", jdbc.queryForList("SELECT id,group_name groupName FROM caesar_team_group ORDER BY group_name"));
        options.put("users", jdbc.queryForList("SELECT u.id,u.username,ug.group_id groupId FROM caesar_user u JOIN caesar_user_group ug ON ug.user_id=u.id WHERE u.is_activated=1 ORDER BY u.username"));
        options.put("engines", jdbc.queryForList("SELECT id,engine_type engineType FROM caesar_engine ORDER BY id"));
        options.put("folders", jdbc.queryForList("SELECT m.id,m.menu_index menuIndex,m.menu_name menuName,p.menu_name parentName FROM caesar_menu m JOIN caesar_menu p ON p.id=m.parent_id WHERE m.location=2 AND m.node_type=1 AND p.menu_index IN ('offline','realtime') ORDER BY p.sort_order,p.id,m.sort_order,m.id"));
        return JsonResponse.success(options);
    }

    @GetMapping("/datasources")
    public JsonResponse<List<Map<String, Object>>> datasources() {
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT d.id,d.datasource_name datasourceName,d.datasource_type datasourceType,d.engine,e.engine_type engineName,d.datasource_info datasourceInfo,d.owner_id ownerId,d.create_time createTime,d.update_time updateTime FROM caesar_datasource d LEFT JOIN caesar_engine e ON e.id=d.engine ORDER BY d.id");
        for (Map<String, Object> row : rows) {
            JSONObject info = parseInfo(row.get("datasourceInfo"));
            info.remove("password");
            row.put("info", info);
            row.remove("datasourceInfo");
        }
        return JsonResponse.success(rows);
    }

    @PostMapping("/datasources")
    public JsonResponse<String> createDatasource(@RequestBody Map<String, Object> body) { return saveDatasource(null, body); }

    @PutMapping("/datasources/{id}")
    public JsonResponse<String> updateDatasource(@PathVariable int id, @RequestBody Map<String, Object> body) { return saveDatasource(id, body); }

    private JsonResponse<String> saveDatasource(Integer id, Map<String, Object> body) {
        try {
            String name = required(body, "datasourceName", 256);
            int type = number(body, "datasourceType");
            int engine = number(body, "engine");
            if (type != 1 && type != 2) return JsonResponse.fail("数据源类型只能是测试或生产");
            if (!exists("SELECT COUNT(*) FROM caesar_engine WHERE id=?", engine)) return JsonResponse.fail("执行引擎不存在");
            if (id != null && !exists("SELECT COUNT(*) FROM caesar_datasource WHERE id=?", id)) return JsonResponse.fail("数据源不存在");
            if (exists("SELECT COUNT(*) FROM caesar_datasource WHERE engine=? AND datasource_type=? AND id<>?", engine, type, id == null ? 0 : id)) return JsonResponse.fail("该引擎与环境的数据源已存在");
            JSONObject info = parseInfo(body.get("info"));
            String password = string(info.get("password"));
            if (id != null && password.isEmpty()) {
                String old = jdbc.queryForObject("SELECT datasource_info FROM caesar_datasource WHERE id=?", String.class, id);
                password = string(parseInfo(old).get("password"));
            }
            if (!password.isEmpty()) info.put("password", password);
            else info.remove("password");
            if (engine == 301 || engine == 302 || engine == 401) {
                if (string(info.get("url")).isEmpty()) return JsonResponse.fail("请填写 JDBC URL");
                info.put("driver", "com.mysql.cj.jdbc.Driver");
            } else if (string(info.get("ipAddr")).isEmpty()) return JsonResponse.fail("请填写客户端地址");
            if (info.toJSONString().length() > 2048) return JsonResponse.fail("数据源配置过长");
            if (id == null) jdbc.update("INSERT INTO caesar_datasource(datasource_name,datasource_type,engine,datasource_info,owner_id) VALUES(?,?,?,?,?)", name, type, engine, info.toJSONString(), CurrentUser.get().getId());
            else jdbc.update("UPDATE caesar_datasource SET datasource_name=?,datasource_type=?,engine=?,datasource_info=? WHERE id=?", name, type, engine, info.toJSONString(), id);
            return JsonResponse.success("数据源已保存");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
          catch (DataAccessException e) { return JsonResponse.fail("保存数据源失败，请检查关联和唯一约束"); }
    }

    @DeleteMapping("/datasources/{id}")
    public JsonResponse<String> deleteDatasource(@PathVariable int id) {
        if (exists("SELECT COUNT(*) FROM caesar_task WHERE IF(JSON_VALID(datasource_info),CAST(JSON_UNQUOTE(JSON_EXTRACT(datasource_info,'$.test')) AS UNSIGNED),NULL)=? OR IF(JSON_VALID(datasource_info),CAST(JSON_UNQUOTE(JSON_EXTRACT(datasource_info,'$.prd')) AS UNSIGNED),NULL)=?", id, id)) return JsonResponse.fail("已有任务引用该数据源，请先调整任务配置");
        return jdbc.update("DELETE FROM caesar_datasource WHERE id=?", id) == 1 ? JsonResponse.success("数据源已删除") : JsonResponse.fail("数据源不存在");
    }

    @PostMapping("/datasources/{id}/test")
    public JsonResponse<String> testDatasource(@PathVariable int id) {
        List<Map<String, Object>> records = jdbc.queryForList("SELECT engine,datasource_info datasourceInfo FROM caesar_datasource WHERE id=?", id);
        if (records.isEmpty()) return JsonResponse.fail("数据源不存在");
        JSONObject info = parseInfo(records.get(0).get("datasourceInfo"));
        int engine = ((Number) records.get(0).get("engine")).intValue();
        try {
            if (engine == 301 || engine == 302 || engine == 401) {
                String url = string(info.get("url"));
                if (!url.startsWith("jdbc:mysql:")) return JsonResponse.fail("该引擎需要 MySQL 协议的 JDBC URL");
                String testUrl = url + (url.contains("?") ? "&" : "?") + "connectTimeout=5000&socketTimeout=5000";
                try (Connection connection = DriverManager.getConnection(testUrl, string(info.get("username")), string(info.get("password")));
                     Statement statement = connection.createStatement()) {
                    statement.setQueryTimeout(5);
                    statement.executeQuery("SELECT 1");
                }
                return JsonResponse.success("连接成功，SELECT 1 执行通过");
            }
            String address = string(info.get("ipAddr"));
            URI uri = new URI(address.contains("://") ? address : "tcp://" + address);
            if (uri.getHost() == null || uri.getPort() < 1 || uri.getPort() > 65535) return JsonResponse.fail("客户端地址需包含主机和端口，例如 host:port");
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(uri.getHost(), uri.getPort()), 5000);
            }
            return JsonResponse.success("网络端口连接成功；非 JDBC 引擎仅验证端口可达");
        } catch (Exception e) {
            String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            String password = string(info.get("password"));
            if (!password.isEmpty()) detail = detail.replace(password, "******");
            return JsonResponse.fail("连接失败：" + detail.substring(0, Math.min(detail.length(), 240)));
        }
    }

    @GetMapping("/mappings")
    public JsonResponse<List<Map<String, Object>>> mappings() {
        return JsonResponse.success(jdbc.queryForList("SELECT s.id,s.group_id groupId,g.group_name groupName,s.service_tag serviceTag,s.menu_index menuIndex,m.menu_name menuName,s.level_tag levelTag,s.is_test isTest,s.create_time createTime,s.update_time updateTime FROM caesar_group_service s LEFT JOIN caesar_team_group g ON g.id=s.group_id LEFT JOIN caesar_menu m ON m.menu_index=s.menu_index ORDER BY s.group_id,s.menu_index,s.level_tag"));
    }

    @PostMapping("/mappings")
    public JsonResponse<String> createMapping(@RequestBody Map<String, Object> body) { return saveMapping(null, body); }

    @PutMapping("/mappings/{id}")
    public JsonResponse<String> updateMapping(@PathVariable int id, @RequestBody Map<String, Object> body) { return saveMapping(id, body); }

    private JsonResponse<String> saveMapping(Integer id, Map<String, Object> body) {
        try {
            int group = number(body, "groupId");
            String service = required(body, "serviceTag", 64);
            String menu = required(body, "menuIndex", 32);
            String level = required(body, "levelTag", 64);
            int isTest = flag(body.get("isTest"));
            if (!exists("SELECT COUNT(*) FROM caesar_team_group WHERE id=?", group)) return JsonResponse.fail("用户组不存在");
            if (!exists("SELECT COUNT(*) FROM caesar_menu m JOIN caesar_menu p ON p.id=m.parent_id WHERE m.menu_index=? AND m.location=2 AND m.node_type=1 AND p.menu_index IN ('offline','realtime')", menu)) return JsonResponse.fail("请选择有效的任务目录");
            if (exists("SELECT COUNT(*) FROM caesar_group_service WHERE group_id=? AND service_tag=? AND menu_index=? AND level_tag=? AND id<>?", group, service, menu, level, id == null ? 0 : id)) return JsonResponse.fail("该目录映射已存在");
            if (id == null) jdbc.update("INSERT INTO caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test) VALUES(?,?,?,?,?)", group, service, menu, level, isTest);
            else if (jdbc.update("UPDATE caesar_group_service SET group_id=?,service_tag=?,menu_index=?,level_tag=?,is_test=? WHERE id=?", group, service, menu, level, isTest, id) == 0) return JsonResponse.fail("目录映射不存在");
            return JsonResponse.success("目录映射已保存");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
          catch (DataAccessException e) { return JsonResponse.fail("保存目录映射失败"); }
    }

    @DeleteMapping("/mappings/{id}")
    public JsonResponse<String> deleteMapping(@PathVariable int id) {
        return jdbc.update("DELETE FROM caesar_group_service WHERE id=?", id) == 1 ? JsonResponse.success("目录映射已删除") : JsonResponse.fail("目录映射不存在");
    }

    @GetMapping("/dqc-library")
    public JsonResponse<List<Map<String, Object>>> dqcLibrary() {
        return JsonResponse.success(jdbc.queryForList("SELECT id,rule_code ruleCode,category,rule_name ruleName,description,rule_kind ruleKind,period_unit periodUnit,sql_template sqlTemplate,default_threshold defaultThreshold,requires_column requiresColumn,requires_partition_column requiresPartitionColumn,enabled,create_time createTime,update_time updateTime FROM caesar_dqc_rule_library ORDER BY category,id"));
    }

    @PostMapping("/dqc-library")
    public JsonResponse<String> createDqcRule(@RequestBody Map<String, Object> body) { return saveDqcRule(null, body); }

    @PutMapping("/dqc-library/{id}")
    public JsonResponse<String> updateDqcRule(@PathVariable long id, @RequestBody Map<String, Object> body) { return saveDqcRule(id, body); }

    private JsonResponse<String> saveDqcRule(Long id, Map<String, Object> body) {
        try {
            String code = required(body, "ruleCode", 64);
            if (!code.matches("[A-Z][A-Z0-9_]*")) return JsonResponse.fail("规则编码只允许大写字母、数字和下划线");
            String category = required(body, "category", 32);
            String name = required(body, "ruleName", 128);
            String description = required(body, "description", 512);
            String kind = required(body, "ruleKind", 16).toUpperCase();
            if (!kind.equals("SQL") && !kind.equals("MOM") && !kind.equals("YOY")) return JsonResponse.fail("规则类型无效");
            String period = optional(body, "periodUnit", 16);
            if (period.isEmpty()) period = "day";
            if (!period.equals("day") && !period.equals("week") && !period.equals("month")) return JsonResponse.fail("周期只能是日、周、月");
            String sql = readOnlySql(required(body, "sqlTemplate", 65535));
            BigDecimal threshold = decimal(body.get("defaultThreshold"));
            if (!kind.equals("SQL") && (threshold == null || threshold.signum() < 0 || threshold.compareTo(new BigDecimal("10000")) > 0)) return JsonResponse.fail("环比和同比规则需要0到10000的变化阈值");
            int requiresColumn = flag(body.get("requiresColumn"));
            int requiresPartition = flag(body.get("requiresPartitionColumn"));
            int enabled = flag(body.get("enabled"));
            if (id == null) jdbc.update("INSERT INTO caesar_dqc_rule_library(rule_code,category,rule_name,description,rule_kind,period_unit,sql_template,default_threshold,requires_column,requires_partition_column,enabled) VALUES(?,?,?,?,?,?,?,?,?,?,?)", code, category, name, description, kind, period, sql, threshold, requiresColumn, requiresPartition, enabled);
            else {
                String oldCode = jdbc.queryForObject("SELECT rule_code FROM caesar_dqc_rule_library WHERE id=?", String.class, id);
                if (!code.equals(oldCode)) return JsonResponse.fail("规则编码已被任务引用，不能修改");
                jdbc.update("UPDATE caesar_dqc_rule_library SET category=?,rule_name=?,description=?,rule_kind=?,period_unit=?,sql_template=?,default_threshold=?,requires_column=?,requires_partition_column=?,enabled=? WHERE id=?", category, name, description, kind, period, sql, threshold, requiresColumn, requiresPartition, enabled, id);
            }
            return JsonResponse.success("DQC 规则已保存；已应用到任务的规则不会自动改写");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
          catch (DataAccessException e) { return JsonResponse.fail("保存 DQC 规则失败，请检查编码是否重复"); }
    }

    @DeleteMapping("/dqc-library/{id}")
    public JsonResponse<String> deleteDqcRule(@PathVariable long id) {
        List<String> codes = jdbc.query("SELECT rule_code FROM caesar_dqc_rule_library WHERE id=?", (rs, row) -> rs.getString(1), id);
        if (codes.isEmpty()) return JsonResponse.fail("规则不存在");
        if (exists("SELECT COUNT(*) FROM caesar_dqc_rule WHERE library_code=?", codes.get(0))) return JsonResponse.fail("已有任务应用该规则，请先停用而非删除");
        jdbc.update("DELETE FROM caesar_dqc_rule_library WHERE id=?", id);
        return JsonResponse.success("DQC 规则已删除");
    }

    @GetMapping("/review-configs")
    public JsonResponse<List<Map<String, Object>>> reviewConfigs() {
        return JsonResponse.success(jdbc.queryForList("SELECT c.id,c.group_id groupId,g.group_name groupName,c.task_type taskType,c.review_user reviewUser,u.username reviewerName,c.review_desc reviewDesc,c.create_time createTime,c.update_time updateTime FROM caesar_task_review_config c LEFT JOIN caesar_team_group g ON g.id=c.group_id LEFT JOIN caesar_user u ON u.id=c.review_user ORDER BY c.group_id,c.task_type,c.id"));
    }

    @PostMapping("/review-configs")
    public JsonResponse<String> createReviewConfig(@RequestBody Map<String, Object> body) { return saveReviewConfig(null, body); }

    @PutMapping("/review-configs/{id}")
    public JsonResponse<String> updateReviewConfig(@PathVariable int id, @RequestBody Map<String, Object> body) { return saveReviewConfig(id, body); }

    private JsonResponse<String> saveReviewConfig(Integer id, Map<String, Object> body) {
        try {
            int group = number(body, "groupId");
            int type = number(body, "taskType");
            int reviewer = number(body, "reviewUser");
            String description = optional(body, "reviewDesc", 128);
            if (type != 1 && type != 2) return JsonResponse.fail("任务类型只能是离线或实时");
            if (!exists("SELECT COUNT(*) FROM caesar_user_group ug JOIN caesar_user u ON u.id=ug.user_id WHERE ug.group_id=? AND ug.user_id=? AND u.is_activated=1", group, reviewer)) return JsonResponse.fail("审核人必须是该用户组的活跃成员");
            if (exists("SELECT COUNT(*) FROM caesar_task_review_config WHERE group_id=? AND task_type=? AND review_user=? AND id<>?", group, type, reviewer, id == null ? 0 : id)) return JsonResponse.fail("该审核配置已存在");
            if (id == null) jdbc.update("INSERT INTO caesar_task_review_config(group_id,task_type,review_user,review_desc) VALUES(?,?,?,?)", group, type, reviewer, description);
            else if (jdbc.update("UPDATE caesar_task_review_config SET group_id=?,task_type=?,review_user=?,review_desc=? WHERE id=?", group, type, reviewer, description, id) == 0) return JsonResponse.fail("审核配置不存在");
            return JsonResponse.success("审核配置已保存");
        } catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
          catch (DataAccessException e) { return JsonResponse.fail("保存审核配置失败"); }
    }

    @DeleteMapping("/review-configs/{id}")
    public JsonResponse<String> deleteReviewConfig(@PathVariable int id) {
        return jdbc.update("DELETE FROM caesar_task_review_config WHERE id=?", id) == 1 ? JsonResponse.success("审核配置已删除") : JsonResponse.fail("审核配置不存在");
    }

    private boolean exists(String sql, Object... args) { return jdbc.queryForObject(sql, Integer.class, args) > 0; }
    private static String string(Object value) { return value == null ? "" : value.toString().trim(); }
    private static String optional(Map<String, Object> body, String key, int max) { String value = string(body.get(key)); if (value.length() > max) throw new IllegalArgumentException(key + "长度超限"); return value; }
    private static String required(Map<String, Object> body, String key, int max) { String value = optional(body, key, max); if (value.isEmpty()) throw new IllegalArgumentException("请填写" + key); return value; }
    private static int number(Map<String, Object> body, String key) { try { int value = Integer.parseInt(string(body.get(key))); if (value <= 0) throw new NumberFormatException(); return value; } catch (NumberFormatException e) { throw new IllegalArgumentException(key + "无效"); } }
    private static int flag(Object value) { return "1".equals(string(value)) || "true".equalsIgnoreCase(string(value)) ? 1 : 0; }
    private static BigDecimal decimal(Object value) { if (string(value).isEmpty()) return null; try { return new BigDecimal(string(value)); } catch (NumberFormatException e) { throw new IllegalArgumentException("阈值不是有效数字"); } }
    private static String readOnlySql(String sql) { String normalized = string(sql); if (!(normalized.toLowerCase().startsWith("select ") || normalized.toLowerCase().startsWith("with ")) || normalized.contains(";")) throw new IllegalArgumentException("规则 SQL 必须是单条只读查询"); return normalized; }
    private static JSONObject parseInfo(Object value) { try { if (value instanceof Map) return JSON.parseObject(JSON.toJSONString(value)); JSONObject result = JSON.parseObject(string(value)); return result == null ? new JSONObject() : result; } catch (Exception e) { throw new IllegalArgumentException("数据源配置必须是 JSON 对象"); } }
}
