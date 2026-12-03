package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarUserGroup;
import com.caesar.entity.vo.CaesarUserGroupVo;
import com.caesar.mapper.UserGroupMapper;
import com.caesar.service.UserGroupService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;


@Service
public class UserGroupServiceImpl extends ServiceImpl<UserGroupMapper, CaesarUserGroup> implements UserGroupService {

    @Resource
    UserGroupMapper userGroupMapper;

    @Override
    public boolean deleteUser(int userId) {
        return userGroupMapper.deleteUser(userId);
    }

    @Override
    public List<CaesarUserGroupVo> getAllGroups() {
        return userGroupMapper.getAllGroups();
    }

    @Override
    public List<CaesarUserGroup> getUserGroupsByGroupId(int groupId) {
        return userGroupMapper.getUserGroupsByGroupId(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean replaceUserGroups(int userId, List<Integer> groupIds) {
        userGroupMapper.clearUserGroups(userId);
        if (groupIds == null || groupIds.isEmpty()) return true;
        for (Integer groupId : groupIds) {
            if (groupId == null || !userGroupMapper.addMembership(userId, groupId)) return false;
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean replaceGroupUsers(int groupId, List<Integer> userIds) {
        userGroupMapper.clearGroupUsers(groupId);
        if (userIds == null || userIds.isEmpty()) return true;
        for (Integer userId : userIds) {
            if (userId == null || !userGroupMapper.addMembership(userId, groupId)) {
                throw new IllegalStateException("更新用户组成员关系失败");
            }
        }
        return true;
    }
}
