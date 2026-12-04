package com.caesar.controller;

import com.caesar.model.JsonResponse;
import com.caesar.security.CurrentUser;
import com.caesar.service.TaskTemplateCatalog;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system-maintenance/task-templates")
public class TaskTemplateManagementController {
    @Resource private JdbcTemplate jdbc;
    @Resource private PlatformTransactionManager transactionManager;
    @Resource private TaskTemplateCatalog catalog;

    @GetMapping("/catalog")
    public JsonResponse<List<Map<String, Object>>> catalog() {
        return JsonResponse.success(catalog.list());
    }

    @GetMapping
    public JsonResponse<List<Map<String, Object>>> list() {
        return JsonResponse.success(jdbc.queryForList(
                "SELECT id,temp_name tempName,engine,is_default isDefault,task_script taskScript," +
                "create_time createTime,update_time updateTime FROM caesar_task_template " +
                "WHERE owner_id=? ORDER BY engine,is_default DESC,id", CurrentUser.get().getId()));
    }

    @PostMapping
    public JsonResponse<String> create(@RequestBody Map<String, Object> body) {
        return save(null, body);
    }

    @PutMapping("/{id}")
    public JsonResponse<String> update(@PathVariable int id, @RequestBody Map<String, Object> body) {
        return save(id, body);
    }

    private JsonResponse<String> save(Integer id, Map<String, Object> body) {
        try {
            Object rawName = body.get("tempName");
            String name = rawName == null ? "" : rawName.toString().trim();
            if (name.isEmpty() || name.length() > 256) return JsonResponse.fail("模板名称不能为空且不能超过 256 字");
            int engine = Integer.parseInt(String.valueOf(body.get("engine")));
            Object rawScript = body.get("taskScript");
            String script = rawScript == null ? "" : rawScript.toString();
            if (script.trim().isEmpty()) return JsonResponse.fail("请填写模板脚本");
            if (script.getBytes(StandardCharsets.UTF_8).length > 16_777_215) return JsonResponse.fail("模板脚本超过数据库容量");
            catalog.validate(engine, script);
            int isDefault = "1".equals(String.valueOf(body.get("isDefault"))) || Boolean.TRUE.equals(body.get("isDefault")) ? 1 : 0;
            int ownerId = CurrentUser.get().getId();

            return new TransactionTemplate(transactionManager).execute(status -> {
                // Serialize default changes for one owner, including concurrent inserts.
                jdbc.queryForList("SELECT id FROM caesar_user WHERE id=? FOR UPDATE", Integer.class, ownerId);
                if (id != null && jdbc.queryForObject("SELECT COUNT(*) FROM caesar_task_template WHERE id=? AND owner_id=?", Integer.class, id, ownerId) == 0)
                    return JsonResponse.fail("任务模板不存在或无权修改");
                if (isDefault == 1) jdbc.update("UPDATE caesar_task_template SET is_default=0 WHERE owner_id=? AND engine=? AND is_default=1 AND id<>?", ownerId, engine, id == null ? 0 : id);
                if (id == null) jdbc.update("INSERT INTO caesar_task_template(temp_name,engine,owner_id,is_default,task_script) VALUES(?,?,?,?,?)", name, engine, ownerId, isDefault, script);
                else jdbc.update("UPDATE caesar_task_template SET temp_name=?,engine=?,is_default=?,task_script=? WHERE id=? AND owner_id=?", name, engine, isDefault, script, id, ownerId);
                return JsonResponse.success("任务模板已保存");
            });
        } catch (NumberFormatException e) {
            return JsonResponse.fail("请选择有效的模板类型");
        } catch (IllegalArgumentException e) {
            return JsonResponse.fail(e.getMessage());
        } catch (DataAccessException e) {
            return JsonResponse.fail("保存任务模板失败");
        }
    }

    @DeleteMapping("/{id}")
    public JsonResponse<String> delete(@PathVariable int id) {
        return jdbc.update("DELETE FROM caesar_task_template WHERE id=? AND owner_id=?", id, CurrentUser.get().getId()) == 1
                ? JsonResponse.success("任务模板已删除") : JsonResponse.fail("任务模板不存在或无权删除");
    }
}
