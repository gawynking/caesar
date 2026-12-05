package com.caesar.controller;

import com.caesar.model.JsonResponse;
import com.caesar.security.RequireSuperAdmin;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/role-management")
@RequireSuperAdmin
public class RoleManagementController {
    @Resource private JdbcTemplate jdbc;

    @GetMapping
    public JsonResponse<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        List<Map<String, Object>> roles = jdbc.queryForList("SELECT id,role_name roleName,create_time createTime FROM caesar_role ORDER BY id");
        List<Map<String, Object>> grants = jdbc.queryForList("SELECT role_id roleId,menu_id menuId FROM caesar_role_menu ORDER BY role_id,menu_id");
        List<Map<String, Object>> members = jdbc.queryForList("SELECT role_id roleId,user_id userId FROM caesar_user_role ORDER BY role_id,user_id");
        for (Map<String, Object> role : roles) {
            int roleId = ((Number) role.get("id")).intValue();
            List<Integer> menuIds = new ArrayList<>();
            List<Integer> userIds = new ArrayList<>();
            for (Map<String, Object> grant : grants) if (((Number) grant.get("roleId")).intValue() == roleId) menuIds.add(((Number) grant.get("menuId")).intValue());
            for (Map<String, Object> member : members) if (((Number) member.get("roleId")).intValue() == roleId) userIds.add(((Number) member.get("userId")).intValue());
            role.put("menuIds", menuIds);
            role.put("userIds", userIds);
        }
        data.put("roles", roles);
        data.put("menus", jdbc.queryForList("SELECT id,parent_id parentId,menu_index menuIndex,menu_name menuName,location,node_type nodeType,sort_order sortOrder FROM caesar_menu WHERE location IN (1,2) AND (parent_id NOT IN (SELECT id FROM caesar_menu WHERE menu_index='system') OR menu_index IN ('user-group','user-info','role-management','review-config','directory-mapping','datasource','task-template')) ORDER BY parent_id,sort_order,id"));
        data.put("users", jdbc.queryForList("SELECT id,username,is_activated isActivated FROM caesar_user ORDER BY username"));
        return JsonResponse.success(data);
    }

    @PutMapping("/roles/{roleId}/menus")
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> saveMenus(@PathVariable int roleId, @RequestBody Map<String, Object> body) {
        if (!roleExists(roleId)) return JsonResponse.fail("角色不存在");
        if (roleId == 1) return JsonResponse.fail("超级管理员默认访问全部页面，无需配置菜单");
        List<Integer> requested;
        try { requested = ids(body.get("menuIds")); }
        catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
        Map<Integer, Map<String, Object>> menus = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbc.queryForList("SELECT id,parent_id parentId,menu_index menuIndex,location FROM caesar_menu WHERE location IN (1,2)"))
            menus.put(((Number) row.get("id")).intValue(), row);
        Set<Integer> allowed = new LinkedHashSet<>();
        for (Integer menuId : requested) {
            Map<String, Object> row = menus.get(menuId);
            if (row == null) return JsonResponse.fail("菜单不存在：" + menuId);
            int cursor = menuId;
            while (cursor > 0) {
                Map<String, Object> current = menus.get(cursor);
                if (current == null) return JsonResponse.fail("菜单上级不存在：" + cursor);
                if ("system".equals(current.get("menuIndex"))) return JsonResponse.fail("系统管理页面仅限超级管理员");
                allowed.add(cursor);
                cursor = ((Number) current.get("parentId")).intValue();
            }
        }
        jdbc.update("DELETE FROM caesar_role_menu WHERE role_id=?", roleId);
        for (Integer menuId : allowed) jdbc.update("INSERT INTO caesar_role_menu(role_id,menu_id) VALUES(?,?)", roleId, menuId);
        return JsonResponse.success("页面权限已保存");
    }

    @PostMapping("/roles/{roleId}/members/{action}")
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> changeMembers(@PathVariable int roleId, @PathVariable String action, @RequestBody Map<String, Object> body) {
        if (!roleExists(roleId)) return JsonResponse.fail("角色不存在");
        if (!"add".equals(action) && !"remove".equals(action)) return JsonResponse.fail("操作无效");
        List<Integer> userIds;
        try { userIds = ids(body.get("userIds")); }
        catch (IllegalArgumentException e) { return JsonResponse.fail(e.getMessage()); }
        if (userIds.isEmpty()) return JsonResponse.fail("请选择用户");
        for (Integer userId : userIds) {
            List<String> names = jdbc.query("SELECT username FROM caesar_user WHERE id=?", (rs, index) -> rs.getString(1), userId);
            if (names.isEmpty()) return JsonResponse.fail("用户不存在：" + userId);
            if ("remove".equals(action) && roleId == 1 && "admin".equals(names.get(0))) return JsonResponse.fail("不能移除 admin 的超级管理员角色");
        }
        for (Integer userId : userIds) {
            if ("add".equals(action)) jdbc.update("INSERT INTO caesar_user_role(user_id,role_id) SELECT ?,? WHERE NOT EXISTS(SELECT 1 FROM caesar_user_role WHERE user_id=? AND role_id=?)", userId, roleId, userId, roleId);
            else jdbc.update("DELETE FROM caesar_user_role WHERE user_id=? AND role_id=?", userId, roleId);
        }
        return JsonResponse.success("add".equals(action) ? "已批量添加用户" : "已批量移除用户");
    }

    private boolean roleExists(int id) { return jdbc.queryForObject("SELECT COUNT(*) FROM caesar_role WHERE id=?", Integer.class, id) > 0; }

    private List<Integer> ids(Object value) {
        if (!(value instanceof List)) throw new IllegalArgumentException("请提交 ID 列表");
        Set<Integer> unique = new LinkedHashSet<>();
        for (Object item : (List<?>) value) {
            try {
                int id = Integer.parseInt(String.valueOf(item));
                if (id <= 0) throw new NumberFormatException();
                unique.add(id);
            } catch (NumberFormatException e) { throw new IllegalArgumentException("ID 必须是正整数"); }
        }
        return new ArrayList<>(unique);
    }
}
