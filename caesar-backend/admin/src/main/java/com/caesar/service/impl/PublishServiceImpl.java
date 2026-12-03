package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarTask;
import com.caesar.entity.CaesarTaskReviewRecord;
import com.caesar.entity.dto.CaesarTaskPublishDto;
import com.caesar.mapper.TaskMapper;
import com.caesar.mapper.TaskReviewConfigMapper;
import com.caesar.mapper.TaskReviewRecordMapper;
import com.caesar.mapper.UserMapper;
import com.caesar.service.PublishService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;


@Service
public class PublishServiceImpl extends ServiceImpl<TaskMapper, CaesarTask> implements PublishService {

    @Resource
    TaskMapper taskMapper;

    @Resource
    TaskReviewConfigMapper taskReviewConfigMapper;

    @Resource
    TaskReviewRecordMapper taskReviewRecordMapper;

    @Resource
    UserMapper userMapper;


    @Override
    @Transactional
    public Boolean publishTask(CaesarTaskPublishDto publishDto) {
        try {

            if (publishDto == null || publishDto.getTaskId() <= 0 || publishDto.getVersion() <= 0) {
                return false;
            }
            if (Boolean.TRUE.equals(taskReviewRecordMapper.taskAlreadySubmitted(publishDto.getTaskId()))) {
                return false;
            }

            List<Integer> configuredReviewerIds = taskReviewConfigMapper.getReviewerIds(publishDto.getGroupId(), publishDto.getTaskType());
            if (configuredReviewerIds == null || configuredReviewerIds.isEmpty()) return false;
            List<Integer> reviewerIds = new LinkedHashSet<>(configuredReviewerIds).stream()
                    .filter(userId -> userId != null && userId > 0)
                    .collect(java.util.stream.Collectors.toList());
            if (reviewerIds.isEmpty()) return false;

            Integer preVersion = taskMapper.getTaskPreVersionReleased(publishDto.getTaskId());

            CaesarTaskReviewRecord taskReviewRecord = new CaesarTaskReviewRecord();
            taskReviewRecord.setUuid(UUID.randomUUID().toString().toLowerCase().replaceAll("-", ""));
            taskReviewRecord.setTaskId(publishDto.getTaskId());
            taskReviewRecord.setTaskName(publishDto.getTaskName());
            taskReviewRecord.setTaskVersion(publishDto.getVersion());
            if (preVersion != null) taskReviewRecord.setPreVersion(preVersion);
            taskReviewRecord.setSubmitUserId(userMapper.getUserIdFromUserName(publishDto.getSubmitUsername()));
            taskReviewRecord.setCodeDesc(publishDto.getCodeDesc());
            taskReviewRecord.setReviewStatus(1);
            taskReviewRecord.setReviewResult(0);

            int savedReviewRecord = taskReviewRecordMapper.insert(taskReviewRecord);
            if (savedReviewRecord != 1 || taskReviewRecord.getId() <= 0) throw new IllegalStateException("审核记录保存失败");
            int savedReviewerCount = taskReviewRecordMapper.insertRecordReviewers(taskReviewRecord.getId(), reviewerIds);
            if (savedReviewerCount != reviewerIds.size()) throw new IllegalStateException("审核人关联记录保存不完整");
        } catch (Exception e) {
            e.printStackTrace();
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return false;
        }
        return true;
    }

}
