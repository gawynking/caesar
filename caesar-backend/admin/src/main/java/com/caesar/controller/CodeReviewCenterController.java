package com.caesar.controller;

import com.caesar.entity.dto.CaesarReviewTaskDto;
import com.caesar.entity.dto.CaesarTaskPublishDto;
import com.caesar.entity.vo.CaesarTaskVo;
import com.caesar.entity.vo.request.TaskPublishVo;
import com.caesar.model.JsonResponse;
import com.caesar.service.*;
import com.caesar.tool.BeanConverterTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import com.caesar.security.CurrentUser;


@RestController
@RequestMapping("/review")
public class CodeReviewCenterController {

    private static final Logger logger = Logger.getLogger(CodeReviewCenterController.class.getName());

    @Autowired
    DevelopCenterService developCenterService;

    @Autowired
    ScheduleCenterService scheduleCenterService;

    @Autowired
    PublishService publishService;

    @Autowired
    ReviewService reviewService;

    @PostMapping("/publish")
    public JsonResponse<String> publish(@RequestBody TaskPublishVo publishVo) {
        try {
            CurrentUser.Identity identity = CurrentUser.get();
            if (identity == null) return JsonResponse.fail("登录状态无效");
            CaesarTaskVo currentTaskInfo = developCenterService.getCurrentTaskInfoWithVersion(publishVo.getTaskName(), publishVo.getVersion());
            if(null == currentTaskInfo){
                return JsonResponse.fail("任务信息查询失败,请确认信息重新提交.");
            }


//            Boolean isDeploySchedule = scheduleCenterService.validateTaskDeploySchedule(currentTaskInfo.getTaskName());
//            if (null == isDeploySchedule || !isDeploySchedule) {
//                return JsonResponse.fail("当前发布任务没有部署调度,请先完成调度部署,然后重新发布任务.");
//            }


            Boolean isPublish = developCenterService.validateTaskPublish(currentTaskInfo.getId());
            if(null != isPublish && isPublish){
                return JsonResponse.fail("当前任务已经发布,不能重复发布任务.");
            }


            Boolean isReviewing = reviewService.validateTaskReviewing(currentTaskInfo.getId());
            if(null != isReviewing && isReviewing){
                return JsonResponse.fail("当前任务正在Review,不能重复发布任务.");
            }


            CaesarTaskPublishDto publishDto = BeanConverterTools.convert(currentTaskInfo, CaesarTaskPublishDto.class);
            publishDto.setTaskId(currentTaskInfo.getId());
            publishDto.setGroupId(currentTaskInfo.getGroupId());
            publishDto.setSubmitUsername(identity.getUsername());
            publishDto.setCodeDesc(publishVo.getCodeDesc());

            if(publishService.publishTask(publishDto)) {
                return JsonResponse.success("发布任务成功,等待审核上线.");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("发布任务失败,请检查后重试.");
    }


    @GetMapping("/capability")
    public JsonResponse<Boolean> reviewCapability() {
        CurrentUser.Identity identity = CurrentUser.get();
        boolean allowed = identity != null && (identity.isSuperAdmin() || reviewService.hasReviewerPermission(identity.getId()));
        return JsonResponse.success(allowed);
    }

    @GetMapping("/getReviewTaskList")
    public JsonResponse<List<CaesarReviewTaskDto>> getReviewTaskList(
            @RequestParam(required = false) String taskName
    ) {
        try {
            CurrentUser.Identity identity = CurrentUser.get();
            if (identity == null) return JsonResponse.fail("登录状态无效");
            List<CaesarReviewTaskDto> caesarReviewTaskDtos = reviewService.getPendingReviewTasks(
                    identity.getId(), identity.isSuperAdmin(), taskName);
            return JsonResponse.success(caesarReviewTaskDtos);
        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("获取任务review列表失败");
    }

    @GetMapping("/getReviewedReviewTaskList")
    public JsonResponse<List<CaesarReviewTaskDto>> getReviewedReviewTaskList(@RequestParam(required = false) String taskName) {
        CurrentUser.Identity identity = CurrentUser.get();
        if (identity == null) return JsonResponse.fail("登录状态无效");
        return JsonResponse.success(reviewService.getReviewedTasks(identity.getId(), identity.isSuperAdmin(), taskName));
    }

    @PostMapping("/submit")
    public JsonResponse<String> review(
            @RequestParam int id,
            @RequestParam int taskId,
            @RequestParam int reviewResult,
            @RequestParam String auditMessage
    ) {
        try {
            CurrentUser.Identity identity = CurrentUser.get();
            if (identity == null) return JsonResponse.fail("登录状态无效");
            if (reviewResult != 1 && reviewResult != -1) return JsonResponse.fail("审核结果无效");
            if (!reviewService.canReview(id, taskId, identity.getId(), identity.isSuperAdmin())) {
                return JsonResponse.fail("当前用户无权审核此任务，或该审核节点已处理");
            }
            int finalStatus = reviewResult == 1 ? 5 : 3;
            Boolean updated = reviewService.review(id, taskId, finalStatus, reviewResult, auditMessage, identity.getId());
            if (!Boolean.TRUE.equals(updated)) return JsonResponse.fail("审核记录已更新，请刷新后重试");
            if (reviewResult == 1) developCenterService.releaseTask(taskId);
            return JsonResponse.success("审核成功");

        }catch (Exception e){
            e.printStackTrace();
        }
        return JsonResponse.fail("审核失败.");
    }

}
