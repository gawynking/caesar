package com.caesar.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.caesar.entity.CaesarTaskReviewRecord;
import com.caesar.entity.dto.CaesarReviewTaskDto;

import java.util.List;


public interface ReviewService extends IService<CaesarTaskReviewRecord> {


    List<CaesarReviewTaskDto> getPendingReviewTasks(int reviewerId, boolean superAdmin, String taskKeyword);

    List<CaesarReviewTaskDto> getReviewedTasks(int reviewerId, boolean superAdmin, String taskKeyword);

    boolean hasReviewerPermission(int userId);

    boolean canReview(int recordId, int taskId, int reviewerId, boolean superAdmin);

    boolean canViewReview(int recordId, int taskId, int reviewerId, boolean superAdmin);

    Integer getReviewTaskVersion(int recordId, int taskId);

    Boolean review(int id,int taskId, int reviewStatus,int reviewResult, String auditMessage, int reviewerId);

    Boolean validateTaskReviewing(int taskId);

}
