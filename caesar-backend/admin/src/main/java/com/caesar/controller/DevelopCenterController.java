package com.caesar.controller;

import com.alibaba.fastjson.JSONObject;
import com.caesar.entity.CaesarTaskExecutePlan;
import com.caesar.entity.CaesarTaskExecuteRecord;
import com.caesar.entity.dto.CaesarGroupServiceDto;
import com.caesar.entity.dto.CaesarTaskDto;
import com.caesar.entity.dto.CaesarTaskExecuteRecordDto;
import com.caesar.entity.vo.CaesarEngineVo;
import com.caesar.entity.vo.CaesarGroupServiceVo;
import com.caesar.entity.vo.CaesarTaskParameterVo;
import com.caesar.entity.vo.CaesarTaskVo;
import com.caesar.entity.vo.request.AddTaskVo;
import com.caesar.entity.vo.request.TaskExecuteVo;
import com.caesar.entity.vo.request.TaskRefreshVo;
import com.caesar.entity.vo.response.CaesarTaskVersionVo;
import com.caesar.entity.vo.response.MenuDbs;
import com.caesar.entity.vo.response.ScheduleInfoVo;
import com.caesar.entity.vo.response.TaskExecutionLogVo;
import com.caesar.enums.EngineEnum;
import com.caesar.constant.EngineConfig;
import com.caesar.model.JsonResponse;
import com.caesar.model.MenuModel;
import com.caesar.model.MenuNode;
import com.caesar.model.code.TemplateUtils;
import com.caesar.model.code.enums.DatePeriod;
import com.caesar.service.*;
import com.caesar.tool.BeanConverterTools;
import com.caesar.util.DateUtils;
import com.caesar.util.HashUtils;
import com.caesar.util.JSONUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.logging.Logger;


@RestController
@RequestMapping("/develop")
public class DevelopCenterController {

    private static final Logger logger = Logger.getLogger(DevelopCenterController.class.getName());

    @GetMapping("/getRealtimeConfigOptions")
    public JsonResponse<Map<String, Object>> getRealtimeConfigOptions() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, ?> flink = EngineConfig.getMap("flink");
        Object configuredClusters = flink == null ? null : flink.get("clusters");
        List<Map<String, Object>> clusters = new ArrayList<>();
        if (configuredClusters instanceof List) {
            for (Object configured : (List<?>) configuredClusters) {
                if (!(configured instanceof Map)) continue;
                Map<?, ?> cluster = (Map<?, ?>) configured;
                Map<String, Object> publicCluster = new LinkedHashMap<>();
                for (String key : java.util.Arrays.asList("id", "name", "target", "address", "port")) {
                    if (cluster.get(key) != null) publicCluster.put(key, cluster.get(key));
                }
                if (publicCluster.containsKey("id") && publicCluster.containsKey("name")) clusters.add(publicCluster);
            }
        }
        result.put("clusters", clusters);
        result.put("stateBackends", java.util.Arrays.asList("hashmap", "rocksdb"));
        result.put("checkpointModes", java.util.Arrays.asList("EXACTLY_ONCE", "AT_LEAST_ONCE"));
        return JsonResponse.success(result);
    }


    @Autowired
    DevelopCenterService developCenterService;

    @Autowired
    MenuManagerService menuManagerService;

    @Autowired
    UserManagerService userManagerService;

    @Autowired
    EngineService engineService;

    @Autowired
    GroupServiceService groupServiceService;

    @Autowired
    TaskExecuteService taskExecuteService;

    @Autowired
    ScheduleCenterService scheduleCenterService;


    @GetMapping("/listTask")
    public JsonResponse<List<MenuNode>> listTask(@RequestParam String partten) {
        try {
            List<MenuModel> caesarMenus = new ArrayList<>();
            caesarMenus.addAll(menuManagerService.listMenuForAside());
            caesarMenus.addAll(developCenterService.listTaskToMenu(partten));
            List<MenuNode> menuNodes = MenuModel.convert(caesarMenus);
            return JsonResponse.success(menuNodes);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取任务列表失败");
    }


    @PostMapping("/addTask")
    public JsonResponse<String> addTask(@RequestBody AddTaskVo addTaskVo) {

        try {
            Integer menuId = menuManagerService.getMenuIdFromMenuIndex(addTaskVo.getMenuIndex());
            Integer createdUser = userManagerService.getUserIdFromUserName(addTaskVo.getCreatedUserName());
            Integer updatedUser = userManagerService.getUserIdFromUserName(addTaskVo.getUpdatedUserName());

            CaesarTaskDto caesarTaskDto = BeanConverterTools.convert(addTaskVo, CaesarTaskDto.class);
            caesarTaskDto.setMenuId(menuId);
            caesarTaskDto.setCreatedUser(createdUser);
            caesarTaskDto.setUpdatedUser(updatedUser);
            boolean flag = developCenterService.addTask(caesarTaskDto);
            if (flag) {
                return JsonResponse.success("添加任务成功");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("添加任务失败");
    }


    @PostMapping("/saveTask")
    public JsonResponse<String> saveTask(@RequestBody CaesarTaskVo caesarTaskVo) {
        try {
            if (caesarTaskVo.getTaskType() == 2) {
                CaesarTaskVo source = developCenterService.getCurrentTaskInfoWithVersion(caesarTaskVo.getTaskName(), caesarTaskVo.getLastVersion());
                if (source == null || source.getTaskType() != 2 || source.getEngine() != EngineEnum.FLINK.getTag()) {
                    return JsonResponse.fail("实时任务或源版本不存在");
                }
                TemplateUtils.ExecuteScript script = TemplateUtils.transformSqlTemplate(caesarTaskVo.getTaskScript());
                if (script.getEngine() != EngineEnum.FLINK
                        || !caesarTaskVo.getTaskName().equals(script.getTaskName())
                        || !"stream".equalsIgnoreCase(script.getEngineParams().get("execution.mode"))) {
                    return JsonResponse.fail("Flink 模板中的任务名称、引擎或流模式不匹配");
                }
            }
            String lastChecksum = developCenterService.getTaskChecksumFromVersion(caesarTaskVo.getTaskName(), caesarTaskVo.getLastVersion());
            String newChecksum = HashUtils.getMD5Hash(caesarTaskVo.getTaskScript());
            if (!newChecksum.equals(lastChecksum)) {
                caesarTaskVo.setChecksum(newChecksum);
                CaesarTaskDto caesarTaskDto = BeanConverterTools.convert(caesarTaskVo, CaesarTaskDto.class);
                int currentVersion = developCenterService.saveTask(caesarTaskDto);
                return JsonResponse.success(String.valueOf(currentVersion));
            }
            return JsonResponse.fail("任务没有变化");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("保存任务失败");
    }


    @RequestMapping(value = "/deleteTask", method = {RequestMethod.GET, RequestMethod.POST})
    public JsonResponse<String> deleteTask(@RequestParam(value = "taskName", required = false) String taskName) {
        try {

            List<CaesarTaskVo> taskInfos = developCenterService.getTaskInfos(taskName);
            for (CaesarTaskVo task : taskInfos) {
                if (task.getIsReleased() == 1) {
                    return JsonResponse.fail("不能删除已发版任务");
                }
            }

            List<ScheduleInfoVo> taskSchedules = scheduleCenterService.getTaskSchedules(taskName);
            for (ScheduleInfoVo scheduleInfo : taskSchedules) {
                if (scheduleInfo.getReleaseStatus() == 1) {
                    return JsonResponse.fail("任务在线,不能删除在线任务");
                }
            }

            if (developCenterService.markDeletedTaskFromTaskName(taskName)) {
                return JsonResponse.success("删除任务成功");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("删除任务失败");
    }


    @GetMapping("/getTaskInfos")
    public JsonResponse<List<CaesarTaskVo>> getTaskInfos(@RequestParam String taskName) {
        try {
            List<CaesarTaskVo> caesarTaskVos = developCenterService.getTaskInfos(taskName);
            return JsonResponse.success(caesarTaskVos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取任务信息失败");
    }

    @GetMapping("/getCurrentTaskInfo")
    public JsonResponse<CaesarTaskVo> getCurrentTaskInfo(@RequestParam String taskName) {
        try {
            CaesarTaskVo caesarTaskVo = developCenterService.getCurrentTaskInfo(taskName);
            return JsonResponse.success(caesarTaskVo);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取当前任务信息失败");
    }

    @GetMapping("/getTaskVersions")
    public JsonResponse<CaesarTaskVersionVo> getTaskVersions(@RequestParam String taskName, @RequestParam int currentVersion) {
        try {
            CaesarTaskVersionVo taskVersions = developCenterService.getTaskVersions(taskName, currentVersion);
            return JsonResponse.success(taskVersions);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取任务版本失败");
    }


    @GetMapping("/getParams")
    public JsonResponse<List<CaesarTaskParameterVo>> getParams() {
        try {
            return JsonResponse.success(developCenterService.getParams());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取参数失败");
    }

    @GetMapping("/getCurrentTaskInfoWithVersion")
    public JsonResponse<CaesarTaskVo> getCurrentTaskInfoWithVersion(@RequestParam String taskName, int version) {
        try {
            return JsonResponse.success(developCenterService.getCurrentTaskInfoWithVersion(taskName, version));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取当前版本对应任务信息失败");
    }

    @GetMapping("/getEngines")
    public JsonResponse<List<CaesarEngineVo>> getEngines() {
        try {
            return JsonResponse.success(engineService.getEngines());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取引擎列表失败");
    }

    @GetMapping("/getDbs")
    public JsonResponse<List<CaesarGroupServiceVo>> getDbs() {
        try {
            List<CaesarGroupServiceDto> dbs = groupServiceService.getDbs();
            CaesarGroupServiceVo caesarGroupServiceVo = new CaesarGroupServiceVo();
            List<CaesarGroupServiceVo> caesarGroupServiceVos = caesarGroupServiceVo.assembleData(dbs);
            return JsonResponse.success(caesarGroupServiceVos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取数据库信息失败");
    }


    @GetMapping("/getMenuDbs")
    public JsonResponse<List<MenuDbs>> getMenuDbs() {
        try {
            List<MenuDbs> menuDbs = groupServiceService.getMenuDbs();
            return JsonResponse.success(menuDbs);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("获取菜单对应数据库信息失败");
    }


    @PostMapping("/execute")
    public JsonResponse<TaskExecutionLogVo> execute(@RequestBody TaskExecuteVo taskExecuteVo) {
        try {
            CaesarTaskExecuteRecordDto taskExecuteRecordDto = new CaesarTaskExecuteRecordDto();
            CaesarTaskVo currentTaskInfo = developCenterService.getCurrentTaskInfoWithVersion(taskExecuteVo.getTaskName(), taskExecuteVo.getVersion());
            if (currentTaskInfo == null) return JsonResponse.fail("任务版本不存在");
            taskExecuteRecordDto.setTaskId(currentTaskInfo.getId());
            taskExecuteRecordDto.setEnvironment(taskExecuteVo.getEnvironment());
            taskExecuteRecordDto.setTaskScript(taskExecuteVo.getTaskScript());
            taskExecuteRecordDto.setParameter("{}");
            taskExecuteRecordDto.setPeriod("day");
            taskExecuteRecordDto.setUuid(UUID.randomUUID().toString().replace("-", ""));
            taskExecuteRecordDto.setPlanUuid(taskExecuteRecordDto.getUuid());
            taskExecuteService.execute(taskExecuteRecordDto);
            CaesarTaskExecuteRecord executeRecord = taskExecuteService.getExecuteRecord(taskExecuteRecordDto.getUuid());
            if (executeRecord != null) {
                TaskExecutionLogVo result = new TaskExecutionLogVo();
                result.setTaskName(executeRecord.getTaskName());
                result.setEnvironment(executeRecord.getEnvironment());
                result.setIsSuccess(executeRecord.getIsSuccess());
                result.setTaskLog(executeRecord.getTaskLog());
                result.setBeginTime(executeRecord.getBeginTime());
                result.setEndTime(executeRecord.getEndTime());
                return JsonResponse.success(result);
            }
            return JsonResponse.fail("执行未生成日志记录，请检查任务脚本和执行环境");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return JsonResponse.fail("执行失败");
    }


    @PostMapping("/refresh")
    public JsonResponse<Map<String, Object>> refresh(@RequestBody TaskRefreshVo taskRefreshVo) {
        try {
            if (taskRefreshVo == null || taskRefreshVo.getTaskName() == null || taskRefreshVo.getStartDate() == null || taskRefreshVo.getEndDate() == null) {
                return JsonResponse.fail("回刷任务信息不完整");
            }
            String period = taskRefreshVo.getPeriod() == null ? "" : taskRefreshVo.getPeriod().toLowerCase();
            if (!"day".equals(period) && !"month".equals(period)) return JsonResponse.fail("回刷周期必须选择day或者month");
            CaesarTaskVo currentTaskInfo = developCenterService.getCurrentTaskInfoWithVersion(taskRefreshVo.getTaskName(), taskRefreshVo.getVersion());
            if (currentTaskInfo == null) return JsonResponse.fail("任务版本不存在");

            Date startDate = DateUtils.dateParse(taskRefreshVo.getStartDate(), "yyyy-MM-dd");
            Date endDate = DateUtils.dateParse(taskRefreshVo.getEndDate(), "yyyy-MM-dd");
            if (DateUtils.dateCompare(startDate, endDate) > 0) return JsonResponse.fail("开始日期不能晚于结束日期");

            String planUuid = UUID.randomUUID().toString().replaceAll("-", "").toLowerCase();
            int userId = userManagerService.getUserIdFromUserName(taskRefreshVo.getUsername());
            List<CaesarTaskExecuteRecordDto> records = new ArrayList<>();
            Date cursor = startDate;
            while (DateUtils.dateCompare(cursor, endDate) <= 0) {
                CaesarTaskExecuteRecordDto record = new CaesarTaskExecuteRecordDto();
                JSONObject parameters = JSONUtils.getJSONObjectFromMap(TemplateUtils.generalRefreshParameter(DatePeriod.fromKey(period), cursor));
                record.setPlanUuid(planUuid);
                record.setUuid(UUID.randomUUID().toString().replaceAll("-", "").toLowerCase());
                record.setTaskName(taskRefreshVo.getTaskName());
                record.setParameter(parameters.toJSONString());
                record.setTaskId(currentTaskInfo.getId());
                record.setEnvironment(taskRefreshVo.getEnvironment());
                record.setPeriod(period);
                record.setUserId(userId);
                records.add(record);
                cursor = "day".equals(period) ? DateUtils.dateAdd(cursor, 1, false) : DateUtils.addMonth(cursor, 1);
            }

            CaesarTaskExecutePlan plan = BeanConverterTools.convert(taskRefreshVo, CaesarTaskExecutePlan.class);
            plan.setUuid(planUuid);
            plan.setTaskId(currentTaskInfo.getId());
            plan.setTaskVersion(taskRefreshVo.getVersion());
            plan.setStatus(1);
            taskExecuteService.saveExecutePlan(plan);
            if (!taskExecuteService.refresh(records)) return JsonResponse.fail("回刷任务未能进入执行队列");

            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("uuid", planUuid);
            result.put("totalCount", records.size());
            return JsonResponse.success(result);
        } catch (Exception e) {
            logger.warning("提交数据回刷失败: " + e.getMessage());
            return JsonResponse.fail("提交回刷任务失败: " + e.getMessage());
        }
    }


}
