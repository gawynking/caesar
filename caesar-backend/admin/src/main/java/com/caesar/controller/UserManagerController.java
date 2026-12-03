package com.caesar.controller;

import com.caesar.entity.CaesarUser;
import com.caesar.entity.vo.CaesarUserGroupVo;
import com.caesar.entity.vo.CaesarUserVo;
import com.caesar.model.JsonResponse;
import com.caesar.service.UserGroupService;
import com.caesar.service.UserManagerService;
import com.caesar.service.TeamGroupService;
import com.caesar.tool.BeanConverterTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.logging.Logger;
import org.springframework.transaction.annotation.Transactional;
import com.caesar.security.RequireSuperAdmin;

@RestController
@RequestMapping("/user")
public class UserManagerController {

    private static final Logger logger = Logger.getLogger(UserManagerController.class.getName());

    @Autowired
    UserManagerService userService;

    @Autowired
    UserGroupService userGroupService;

    @Autowired
    TeamGroupService teamGroupService;


    @GetMapping("getUserList")
    @RequireSuperAdmin
    public JsonResponse<List<CaesarUserVo>> getUserList(){
        try {
            List<CaesarUserVo> list = userService.getUserList();
            List<CaesarUserGroupVo> allGroups = userGroupService.getAllGroups();
            for (CaesarUserVo userVo : list) {
                List<CaesarUserGroupVo> userGroups = new ArrayList<>();
                List<Integer> groupIds = new ArrayList<>();
                int userId = userVo.getId();
                for (CaesarUserGroupVo userGroupVo : allGroups) {
                    if (userId == userGroupVo.getUserId()) {
                        userGroups.add(userGroupVo);
                        groupIds.add(userGroupVo.getGroupId());
                    }
                }
                userVo.setGroups(userGroups);
                userVo.setGroupIds(groupIds);
            }

            return JsonResponse.success(list);
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("获取用户列表失败");
        return JsonResponse.fail("获取用户列表失败");
    }

    @RequestMapping(value = "/activatedUser", method = {RequestMethod.GET, RequestMethod.PATCH})
    @RequireSuperAdmin
    public JsonResponse<String> activatedUser(@RequestParam int id){
        try {
            if (userService.getById(id) == null) return JsonResponse.fail("用户不存在");
            Boolean flag = userService.activatedUser(id);
            if(flag) {
                return JsonResponse.success("激活用户成功");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("激活用户失败");
    }

    @PatchMapping("/deactivatedUser")
    @RequireSuperAdmin
    public JsonResponse<String> deactivatedUser(@RequestParam int id) {
        try {
            CaesarUser target = userService.getById(id);
            if (target == null) return JsonResponse.fail("用户不存在");
            if ("admin".equals(target.getUsername())) return JsonResponse.fail("超级管理员 admin 不能停用");
            if (Boolean.TRUE.equals(userService.deactivatedUser(id))) return JsonResponse.success("用户已停用");
        } catch (Exception e) { logger.warning("停用用户失败: " + e.getMessage()); }
        return JsonResponse.fail("停用用户失败");
    }

    @RequestMapping(value = "/deleteUser", method = {RequestMethod.GET, RequestMethod.DELETE})
    @RequireSuperAdmin
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> delete(@RequestParam int id){
        try {
            CaesarUser target = userService.getById(id);
            if (target == null) return JsonResponse.fail("用户不存在");
            if ("admin".equals(target.getUsername())) return JsonResponse.fail("超级管理员 admin 不能删除");
            if (!userService.canDeleteUser(id)) return JsonResponse.fail("该用户仍是用户组负责人或关联任务/审核记录，暂不能删除；可先停用账号");
            if (userService.delete(id)) return JsonResponse.success("用户已删除");
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("删除用户失败");
    }


    @PostMapping("/addUser")
    @RequireSuperAdmin
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> addUser(@RequestBody CaesarUserVo userVo){
        String validation = validateUser(userVo, 0, true);
        if (validation != null) return JsonResponse.fail(validation);
        try {
            CaesarUser user = BeanConverterTools.convert(userVo, CaesarUser.class);
            if (!userService.save(user)) return JsonResponse.fail("创建用户失败");
            Integer userId = userService.getUserIdFromUserName(userVo.getUsername().trim());
            if (userId == null || !userGroupService.replaceUserGroups(userId, resolveGroupIds(userVo))) {
                throw new IllegalStateException("保存用户组关系失败");
            }
            return JsonResponse.success("用户已创建");
        } catch (Exception e) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            logger.warning("创建用户失败: " + e.getMessage());
            return JsonResponse.fail("创建用户失败，请检查用户名、邮箱和手机号是否重复");
        }
    }

    @PutMapping("/updateUser")
    @RequireSuperAdmin
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> updateUser(@RequestBody CaesarUserVo userVo) {
        try {
            CaesarUser existing = userVo == null ? null : userService.getById(userVo.getId());
            if (userVo == null || userVo.getId() <= 0 || existing == null) return JsonResponse.fail("用户不存在");
            if ("admin".equals(existing.getUsername()) && !"admin".equals(userVo.getUsername())) return JsonResponse.fail("超级管理员账号名称固定为 admin");
            String validation = validateUser(userVo, userVo.getId(), false);
            if (validation != null) return JsonResponse.fail(validation);
            CaesarUser user = BeanConverterTools.convert(userVo, CaesarUser.class);
            user.setId(userVo.getId());
            if (!userService.updateUser(user)) return JsonResponse.fail("更新用户信息失败");
            if (!userGroupService.replaceUserGroups(userVo.getId(), resolveGroupIds(userVo))) throw new IllegalStateException("保存用户组关系失败");
            return JsonResponse.success("用户信息已更新");
        } catch (Exception e) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            logger.warning("更新用户失败: " + e.getMessage());
            return JsonResponse.fail("更新用户失败，请检查用户名、邮箱和手机号是否重复");
        }
    }

    private String validateUser(CaesarUserVo user, int currentId, boolean requirePassword) {
        if (user == null || blank(user.getUsername())) return "请输入用户名";
        if (user.getUsername().trim().length() > 64) return "用户名不能超过 64 个字符";
        if (requirePassword && blank(user.getPassword())) return "请输入初始密码";
        if (!blank(user.getPassword()) && user.getPassword().length() < 6) return "密码至少 6 位";
        if (blank(user.getEmail()) || blank(user.getPhone())) return "邮箱和手机号不能为空";
        user.setUsername(user.getUsername().trim());
        user.setEmail(user.getEmail().trim());
        user.setPhone(user.getPhone().trim());
        if (!user.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) return "请输入有效的邮箱地址";
        if (!user.getPhone().matches("^1[3-9]\\d{9}$")) return "请输入有效的手机号";
        if (userService.countUsername(user.getUsername().trim(), currentId) > 0) return "用户名已存在";
        if (userService.countEmail(user.getEmail().trim(), currentId) > 0) return "邮箱已被使用";
        if (userService.countPhone(user.getPhone().trim(), currentId) > 0) return "手机号已被使用";
        List<Integer> groupIds = resolveGroupIds(user);
        if (groupIds.isEmpty()) return "请至少选择一个所属用户组";
        for (Integer groupId : groupIds) if (groupId == null || teamGroupService.getById(groupId) == null) return "所选用户组不存在";
        return null;
    }

    private List<Integer> resolveGroupIds(CaesarUserVo user) {
        Set<Integer> groupIds = new LinkedHashSet<>();
        if (user.getGroupIds() != null) groupIds.addAll(user.getGroupIds());
        if (groupIds.isEmpty() && user.getTeamGroup() > 0) groupIds.add(user.getTeamGroup());
        groupIds.remove(null);
        return new ArrayList<>(groupIds);
    }

    private boolean blank(String value) { return value == null || value.trim().isEmpty(); }

    @GetMapping("/getUserIdFromUsername")
    public JsonResponse<Integer> getUserIdFromUsername(@RequestParam String userName){
        try {
            Integer userId = userService.getUserIdFromUserName(userName);
            return JsonResponse.success(userId);
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("Username转userId失败");
        return JsonResponse.fail("Username转userId失败");
    }


}
