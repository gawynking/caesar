package com.caesar.entity.vo.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class ScheduleBaseInfoVo {

    int scheduleCategory = 1;       // 调度类别: 1-DolphinScheduler 2-Hera
    int scheduleLevel = 1;          // 调度部署级别: 1-workflow 2-project
    Map<String,String> projects;    // 项目名称
    String defaultProject;
    String defaultTaskType;
    int defaultPriority;
    int defaultRetryTimes;
    int defaultRetryInterval;
    String defaultBeginTime;
    String defaultPeriod;

}
