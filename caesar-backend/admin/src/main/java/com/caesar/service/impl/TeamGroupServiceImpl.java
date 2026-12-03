package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarTeamGroup;
import com.caesar.entity.vo.CaesarTeamGroupVo;
import com.caesar.mapper.TeamGroupMapper;
import com.caesar.mapper.GroupServiceMapper;
import com.caesar.mapper.UserGroupMapper;
import com.caesar.mapper.TaskReviewConfigMapper;
import com.caesar.service.TeamGroupService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeamGroupServiceImpl extends ServiceImpl<TeamGroupMapper, CaesarTeamGroup> implements TeamGroupService {

    @Resource
    TeamGroupMapper teamGroupMapper;

    @Resource
    GroupServiceMapper groupServiceMapper;

    @Resource
    UserGroupMapper userGroupMapper;

    @Resource
    TaskReviewConfigMapper taskReviewConfigMapper;

    @Override
    public Boolean addTeamGroup(CaesarTeamGroup teamGroup) {
        return teamGroupMapper.addTeamGroup(teamGroup);
    }

    @Override
    public boolean updateTeamGroup(CaesarTeamGroup teamGroup) {
        return teamGroupMapper.updateTeamGroup(teamGroup);
    }

    @Override
    public int countGroupName(String groupName, int id) {
        return teamGroupMapper.countGroupName(groupName, id);
    }

    @Override
    public int countActiveTasks(int groupId) {
        return teamGroupMapper.countActiveTasks(groupId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTeamGroup(int id) {
        groupServiceMapper.deleteByGroupId(id);
        taskReviewConfigMapper.deleteByGroupId(id);
        userGroupMapper.deleteGroupMemberships(id);
        return teamGroupMapper.deleteTeamGroup(id);
    }

    @Override
    public List<CaesarTeamGroupVo> getTeamList() {
        return teamGroupMapper.getTeamList();
    }

}
