package com.caesar.entity.vo.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TaskExecutionLogVo {
    private String taskName;
    private String environment;
    private Integer isSuccess;
    private String taskLog;
    private LocalDateTime beginTime;
    private LocalDateTime endTime;
}
