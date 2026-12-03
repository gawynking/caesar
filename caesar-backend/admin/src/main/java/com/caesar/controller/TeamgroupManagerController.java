package com.caesar.controller;

import com.caesar.entity.CaesarTeamGroup;
import com.caesar.entity.vo.CaesarTeamGroupVo;
import com.caesar.model.JsonResponse;
import com.caesar.service.TeamGroupService;
import com.caesar.service.UserManagerService;
import com.caesar.service.UserGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.logging.Logger;
import org.springframework.transaction.annotation.Transactional;
import com.caesar.security.RequireSuperAdmin;

@RestController
@RequestMapping("/team")
public class TeamgroupManagerController {

    private static final Logger logger = Logger.getLogger(TeamgroupManagerController.class.getName());

    @Autowired
    TeamGroupService teamGroupService;

    @Autowired
    UserManagerService userManagerService;

    @Autowired
    UserGroupService userGroupService;


    @GetMapping("getTeamList")
    @RequireSuperAdmin
    public JsonResponse<List<CaesarTeamGroupVo>> getTeamList(){

        try {
            List<CaesarTeamGroupVo> list = teamGroupService.getTeamList();
            return JsonResponse.success(list);
        }catch (Exception e){
            e.printStackTrace();
        }
        logger.info("获取用户组信息失败");
        return JsonResponse.fail("获取用户组信息失败");
    }



    @PostMapping("/addTeamGroup")
    @RequireSuperAdmin
    public JsonResponse<String> addTeamGroup(@RequestBody CaesarTeamGroup teamGroup){
        try {
            String validation = validateGroup(teamGroup, 0);
            if (validation != null) return JsonResponse.fail(validation);
            if(teamGroupService.addTeamGroup(teamGroup)) {
                return JsonResponse.success("用户组已创建");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("添加用户组失败");
    }

    @PutMapping("/updateTeamGroup")
    @RequireSuperAdmin
    public JsonResponse<String> updateTeamGroup(@RequestBody CaesarTeamGroup teamGroup) {
        try {
            if (teamGroup.getId() <= 0 || teamGroupService.getById(teamGroup.getId()) == null) {
                return JsonResponse.fail("用户组不存在");
            }
            String validation = validateGroup(teamGroup, teamGroup.getId());
            if (validation != null) return JsonResponse.fail(validation);
            if (teamGroupService.updateTeamGroup(teamGroup)) return JsonResponse.success("用户组已更新");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("更新用户组失败");
    }

    @PutMapping("/updateMembers")
    @RequireSuperAdmin
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> updateMembers(@RequestBody GroupMembersRequest request) {
        try {
            if (request == null || request.groupId <= 0 || teamGroupService.getById(request.groupId) == null) {
                return JsonResponse.fail("用户组不存在");
            }
            if (request.userIds == null) return JsonResponse.fail("请提交成员列表");
            java.util.Set<Integer> userIds = new java.util.LinkedHashSet<>(request.userIds);
            userIds.remove(null);
            for (Integer userId : userIds) {
                if (userManagerService.getById(userId) == null) return JsonResponse.fail("成员列表中包含不存在的用户");
            }
            userGroupService.replaceGroupUsers(request.groupId, new java.util.ArrayList<>(userIds));
            return JsonResponse.success("成员关系已更新");
        } catch (Exception e) {
            org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            logger.warning("批量更新用户组成员失败: " + e.getMessage());
            return JsonResponse.fail("更新用户组成员失败");
        }
    }

    public static class GroupMembersRequest {
        public int groupId;
        public List<Integer> userIds;
    }



    @RequestMapping(value = "/deleteTeamGroup", method = {RequestMethod.GET, RequestMethod.DELETE})
    @RequireSuperAdmin
    @Transactional(rollbackFor = Exception.class)
    public JsonResponse<String> deleteTeamGroup(@RequestParam int id){
        try {
            if (teamGroupService.getById(id) == null) return JsonResponse.fail("用户组不存在");
            if (teamGroupService.countActiveTasks(id) > 0) return JsonResponse.fail("该组仍关联任务，请先迁移或删除任务后再删除用户组");
            boolean flag = teamGroupService.deleteTeamGroup(id);
            if(flag) {
                return JsonResponse.success("用户组已删除");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("删除用户组失败");
    }

    private String validateGroup(CaesarTeamGroup group, int currentId) {
        if (group == null || group.getGroupName() == null || group.getGroupName().trim().isEmpty()) return "请输入用户组名称";
        if (group.getGroupName().trim().length() > 64) return "用户组名称不能超过 64 个字符";
        if (group.getGroupDesc() != null && group.getGroupDesc().length() > 512) return "用户组描述不能超过 512 个字符";
        if (group.getOwnerId() <= 0) return "请选择用户组负责人";
        group.setGroupName(group.getGroupName().trim());
        if (group.getGroupDesc() != null) group.setGroupDesc(group.getGroupDesc().trim());
        if (teamGroupService.countGroupName(group.getGroupName(), currentId) > 0) return "用户组名称已存在";
        if (userManagerService.getById(group.getOwnerId()) == null) return "所选负责人不存在";
        return null;
    }

}
