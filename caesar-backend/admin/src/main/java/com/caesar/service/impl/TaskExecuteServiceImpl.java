package com.caesar.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.caesar.entity.CaesarTask;
import com.caesar.entity.CaesarTaskExecuteRecord;
import com.caesar.entity.dto.CaesarTaskExecuteRecordDto;
import com.caesar.enums.EnvironmentEnum;
import com.caesar.mapper.*;
import com.caesar.runner.ExecutionResult;
import com.caesar.runner.Executor;
import com.caesar.service.TaskExecuteService;
import com.caesar.runner.params.TaskInfo;
import com.caesar.shell.ShellTask;
import com.caesar.util.TaskUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;


@Service
public class TaskExecuteServiceImpl extends ServiceImpl<TaskExecuteMapper, CaesarTaskExecuteRecord> implements TaskExecuteService {

    private static final Logger logger = Logger.getLogger(TaskExecuteServiceImpl.class);


    @Resource
    TaskExecuteMapper taskExecuteMapper;

    @Resource
    TaskMapper taskMapper;

    @Override
    public Boolean execute(CaesarTaskExecuteRecordDto taskExecuteRecordDto) {

        if (taskExecuteRecordDto == null) return false;

        String parameter = taskExecuteRecordDto.getParameter();
        EnvironmentEnum environment = EnvironmentEnum.fromKey(taskExecuteRecordDto.getEnvironment());

        CaesarTask caesarTask = taskMapper.getTaskInfoFromId(taskExecuteRecordDto.getTaskId());
        if (caesarTask == null) return false;
        if (taskExecuteRecordDto.getTaskScript() != null) {
            caesarTask.setTaskScript(taskExecuteRecordDto.getTaskScript());
        }
        TaskInfo task = TaskUtils.generalTaskInfo(taskExecuteRecordDto, caesarTask);
        if (task == null) return false;

        CaesarTaskExecuteRecord taskExecuteRecord = new CaesarTaskExecuteRecord();
        taskExecuteRecord.setTaskId(caesarTask.getId());
        taskExecuteRecord.setUuid(taskExecuteRecordDto.getUuid());
        taskExecuteRecord.setTaskName(caesarTask.getTaskName());
        taskExecuteRecord.setEnvironment(environment.getKey());
        taskExecuteRecord.setBeginTime(LocalDateTime.now());
        taskExecuteRecord.setIsSuccess(0);
        taskExecuteRecord.setParameter(parameter);
        taskExecuteRecord.setPlanUuid(taskExecuteRecordDto.getPlanUuid());

        Integer id = null;
        switch (environment) {
            case TEST:
                taskExecuteMapper.insert(taskExecuteRecord);
                id = taskExecuteMapper.findIdFromUUID(taskExecuteRecord);
                taskExecuteRecord.setId(id);
                try {
                    ExecutionResult<ShellTask> job = Executor.execute(task); // 执行测试任务
                    ShellTask jobTask = job == null ? null : job.getData();
                    taskExecuteRecord.setTaskLog(executionLog(job, jobTask));
                    if (isSuccessful(job)) {
                        taskExecuteRecord.setEndTime(LocalDateTime.now());
                        taskExecuteRecord.setIsSuccess(1);
                    } else {
                        taskExecuteRecord.setEndTime(LocalDateTime.now());
                        taskExecuteRecord.setIsSuccess(0);
                    }
                    if (jobTask != null) jobTask.cancel();
                } catch (Exception e) {
                    taskExecuteRecord.setIsSuccess(0);
                    taskExecuteRecord.setEndTime(LocalDateTime.now());
                    taskExecuteRecord.setTaskLog("执行异常: " + e.getMessage());
                    logger.warn("Task execution failed", e);
                }
                taskExecuteMapper.updateExecuteState(taskExecuteRecord.getIsSuccess(), taskExecuteRecord.getEndTime(), taskExecuteRecord.getTaskLog(), taskExecuteRecord.getId());
                break;
            case PRODUCTION:
                boolean isOnline = null != taskMapper.checkOnlineById(taskExecuteRecord.getTaskId()) ? true : false;
                if (isOnline) {
                    taskExecuteMapper.insert(taskExecuteRecord);
                    id = taskExecuteMapper.findIdFromUUID(taskExecuteRecord);
                    taskExecuteRecord.setId(id);
                    try {
                        ExecutionResult<ShellTask> job = Executor.execute(task); // 执行任务
                        ShellTask jobTask = job == null ? null : job.getData();
                        taskExecuteRecord.setTaskLog(executionLog(job, jobTask));
                        if (isSuccessful(job)) {
                            taskExecuteRecord.setEndTime(LocalDateTime.now());
                            taskExecuteRecord.setIsSuccess(1);
                        } else {
                            taskExecuteRecord.setEndTime(LocalDateTime.now());
                            taskExecuteRecord.setIsSuccess(0);
                        }
                        if (jobTask != null) jobTask.cancel();
                    } catch (Exception e) {
                        taskExecuteRecord.setIsSuccess(0);
                        taskExecuteRecord.setEndTime(LocalDateTime.now());
                        taskExecuteRecord.setTaskLog("执行异常: " + e.getMessage());
                        logger.warn("Task execution failed", e);
                    }
                    taskExecuteMapper.updateExecuteState(taskExecuteRecord.getIsSuccess(), taskExecuteRecord.getEndTime(), taskExecuteRecord.getTaskLog(), taskExecuteRecord.getId());
                } else {
                    logger.info(String.format("不能执行未发版任务"));
                    return false;
                }
                break;
        }

        return taskExecuteRecord.getIsSuccess() == 1;
    }

    @Override
    public CaesarTaskExecuteRecord getExecuteRecord(String uuid) {
        return taskExecuteMapper.findByUUID(uuid);
    }


    private boolean isSuccessful(ExecutionResult<ShellTask> result) {
        if (result == null || !result.isSuccess()) return false;
        ShellTask task = result.getData();
        return task == null || task.getStatus() != null && task.getStatus().isSuccess();
    }

    private String executionLog(ExecutionResult<ShellTask> result, ShellTask task) {
        String log = task != null && task.getExecutionLog() != null ? task.getExecutionLog()
                : result == null ? "执行未返回结果" : result.getMessage();
        if ((log == null || log.trim().isEmpty()) && task != null) log = task.getOutput();
        if (log == null) log = "";
        return log.length() > 1000000 ? log.substring(0, 1000000) : log;
    }


}
