package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarUser;
import com.caesar.entity.CaesarUserGroup;
import com.caesar.entity.vo.CaesarUserVo;
import com.caesar.mapper.UserGroupMapper;
import com.caesar.mapper.UserMapper;
import com.caesar.service.UserManagerService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagerServiceImpl extends ServiceImpl<UserMapper, CaesarUser> implements UserManagerService {

    @Resource
    UserMapper userMapper;

    @Resource
    UserGroupMapper userGroupMapper;

    @Resource
    JdbcTemplate jdbc;


    @Override
    public Integer getUserIdFromUserName(String userName) {
        return userMapper.getUserIdFromUserName(userName);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(CaesarUser user) {
        if (!userMapper.save(user)) return false;
        Integer userId = userMapper.getUserIdFromUserName(user.getUsername());
        if (userId != null && !"admin".equals(user.getUsername())) {
            jdbc.update("INSERT INTO caesar_user_role(user_id,role_id) SELECT ?,4 FROM caesar_role WHERE id=4", userId);
        }
        return true;
    }

    @Override
    public CaesarUser findByUsername(String username) {
        return userMapper.findByUsername(username);
    }

    @Override
    public Boolean activatedUser(int id) {
        return userMapper.activatedUser(id);
    }

    @Override
    public Boolean deactivatedUser(int id) { return userMapper.deactivatedUser(id); }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(int id) {
        userGroupMapper.clearUserGroups(id);
        userMapper.deleteUserRoles(id);
        return userMapper.deleteUser(id);
    }

    @Override
    public boolean updateUser(CaesarUser user) {
        return userMapper.updateUser(user);
    }

    @Override
    public boolean canDeleteUser(int id) {
        return userMapper.countUserReferences(id) == 0;
    }

    @Override
    public int countUsername(String username, int id) { return userMapper.countUsername(username, id); }

    @Override
    public int countEmail(String email, int id) { return userMapper.countEmail(email, id); }

    @Override
    public int countPhone(String phone, int id) { return userMapper.countPhone(phone, id); }

    @Override
    public Boolean addUser(CaesarUser user) {
        return userMapper.save(user);
    }

    @Override
    public boolean addUserGroup(CaesarUserGroup userGroup) {
        return userGroupMapper.addUserGroup(userGroup);
    }

    @Override
    public List<CaesarUserVo> getUserList() {
        return userMapper.getUserList();
    }

    @Override
    public Boolean validAdminUser(String userName) {
        return userMapper.validAdminUser(userName);
    }

    @Override
    public int ensureAdminRole(int userId) { return userMapper.ensureAdminRole(userId); }

}
