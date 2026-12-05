package com.caesar.controller;

import com.caesar.entity.dto.CaesarMenuDto;
import com.caesar.entity.CaesarMenu;
import com.caesar.entity.vo.CaesarMenuVo;
import com.caesar.model.JsonResponse;
import com.caesar.service.MenuManagerService;
import com.caesar.tool.BeanConverterTools;
import com.caesar.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.logging.Logger;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;


@RestController
@RequestMapping("/menu")
public class MenuManagerController {

    private static final Logger logger = Logger.getLogger(MenuManagerController.class.getName());

    @Autowired
    MenuManagerService menuManagerService;

    @Autowired
    JdbcTemplate jdbc;

    @GetMapping("/navigation")
    public JsonResponse<List<CaesarMenu>> navigation() {
        List<CaesarMenu> all = menuManagerService.listNavigationMenus();
        CaesarMenu system = all.stream().filter(menu -> "system".equals(menu.getMenuIndex())).findFirst().orElse(null);
        if (system != null) {
            Set<String> supported = new HashSet<>(java.util.Arrays.asList("user-group", "user-info", "role-management", "review-config", "directory-mapping", "datasource", "task-template"));
            all.removeIf(menu -> menu.getParentId() == system.getId() && !supported.contains(menu.getMenuIndex()));
        }
        CurrentUser.Identity user = CurrentUser.get();
        if (user == null || user.isSuperAdmin()) return JsonResponse.success(all);
        Set<Integer> visible = new HashSet<>(jdbc.queryForList(
                "SELECT DISTINCT rm.menu_id FROM caesar_role_menu rm JOIN caesar_user_role ur ON ur.role_id=rm.role_id WHERE ur.user_id=? AND rm.menu_id IS NOT NULL",
                Integer.class, user.getId()));
        Map<Integer, CaesarMenu> byId = new HashMap<>();
        for (CaesarMenu menu : all) byId.put(menu.getId(), menu);
        for (CaesarMenu menu : all) if ("user".equals(menu.getMenuIndex()) || "exit".equals(menu.getMenuIndex())) visible.add(menu.getId());
        for (Integer id : new HashSet<>(visible)) {
            CaesarMenu current = byId.get(id);
            while (current != null && current.getParentId() > 0) {
                visible.add(current.getParentId());
                current = byId.get(current.getParentId());
            }
        }
        return JsonResponse.success(all.stream().filter(menu -> visible.contains(menu.getId())).collect(Collectors.toList()));
    }


    @PostMapping("/addFolder")
    private JsonResponse<String> addFolder(@RequestBody CaesarMenuVo menu){
        try {
            CaesarMenuDto caesarMenuDto = BeanConverterTools.convert(menu, CaesarMenuDto.class);
            boolean flag = menuManagerService.addFolder(caesarMenuDto);
            if(flag){
                return JsonResponse.success("添加目录成功");
            }

        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("添加目录失败");
    }


    @GetMapping("/deleteFolder")
    private JsonResponse<String> deleteFolder(@RequestParam Integer id){
        try {
            if(menuManagerService.deleteFolder(id)) {
                return JsonResponse.success("删除目录成功");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("删除目录失败");
    }


    @PostMapping("/renameFolder")
    private JsonResponse<String> renameFolder(@RequestBody CaesarMenuVo menu){
        try {
            CaesarMenuDto caesarMenuDto = BeanConverterTools.convert(menu, CaesarMenuDto.class);
            if(menuManagerService.renameFolder(caesarMenuDto)) {
                return JsonResponse.success("重命名目录成功");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("重命名目录失败");
    }

}
