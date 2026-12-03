package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarTaskReviewRecord;
import com.caesar.entity.dto.CaesarReviewTaskDto;
import com.caesar.mapper.TaskReviewRecordMapper;
import com.caesar.service.ReviewService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;


@Service
public class ReviewServiceImpl extends ServiceImpl<TaskReviewRecordMapper, CaesarTaskReviewRecord> implements ReviewService {

    @Resource
    TaskReviewRecordMapper taskReviewRecordMapper;

    @Override
    public List<CaesarReviewTaskDto> getPendingReviewTasks(int reviewerId, boolean superAdmin, String taskKeyword) {
        return taskReviewRecordMapper.getPendingReviewTasks(reviewerId, superAdmin, taskKeyword);
    }

    @Override
    public List<CaesarReviewTaskDto> getReviewedTasks(int reviewerId, boolean superAdmin, String taskKeyword) {
        return taskReviewRecordMapper.getReviewedTasks(reviewerId, superAdmin, taskKeyword);
    }

    @Override
    public boolean hasReviewerPermission(int userId) {
        return taskReviewRecordMapper.countReviewerPermissions(userId) > 0;
    }

    @Override
    public boolean canReview(int recordId, int taskId, int reviewerId, boolean superAdmin) {
        return taskReviewRecordMapper.canReview(recordId, taskId, reviewerId, superAdmin) > 0;
    }

    @Override
    public boolean canViewReview(int recordId, int taskId, int reviewerId, boolean superAdmin) {
        return taskReviewRecordMapper.canViewReview(recordId, taskId, reviewerId, superAdmin) > 0;
    }

    @Override
    public Integer getReviewTaskVersion(int recordId, int taskId) {
        return taskReviewRecordMapper.getReviewTaskVersion(recordId, taskId);
    }

    @Override
    public Boolean review(int id, int taskId, int reviewStatus, int reviewResult, String auditMessage, int reviewerId) {
        return taskReviewRecordMapper.review(id,taskId,reviewStatus,reviewResult,auditMessage,reviewerId);
    }

    @Override
    public Boolean validateTaskReviewing(int taskId) {
        return taskReviewRecordMapper.taskAlreadySubmitted(taskId);
    }

}
