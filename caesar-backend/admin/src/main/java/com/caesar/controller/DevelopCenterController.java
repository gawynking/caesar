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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.logging.Logger;
import com.caesar.security.CurrentUser;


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
        result.put("stateBackends", java.util.Arrays.asList(option("hashmap", "HashMap（内存）"), option("rocksdb", "RocksDB")));
        result.put("checkpointModes", java.util.Arrays.asList(option("EXACTLY_ONCE", "Exactly-once"), option("AT_LEAST_ONCE", "At-least-once")));
        result.put("restartStrategies", java.util.Arrays.asList(option("fixed-delay", "固定间隔重启"), option("failure-rate", "失败率重启"), option("none", "不自动重启")));
        return JsonResponse.success(result);
    }

    private Map<String, String> option(String value, String label) {
        Map<String, String> option = new LinkedHashMap<>();
        option.put("value", value);
        option.put("label", label);
        return option;
    }

    @PostMapping("/parseRealtimeConfig")
    public JsonResponse<Map<String, Object>> parseRealtimeConfig(@RequestBody Map<String, Object> body) {
        try {
            String taskScript = body == null ? null : String.valueOf(body.get("taskScript"));
            if (taskScript == null || "null".equals(taskScript)) return JsonResponse.fail("任务代码不能为空");
            Map<String, String> params = TemplateUtils.transformSqlTemplate(taskScript).getEngineParams();
            Map<String, Object> config = new LinkedHashMap<>();
            config.put("parallelism", integerParam(params, "parallelism.default", null));
            config.put("checkpointInterval", durationSeconds(params, "execution.checkpointing.interval"));
            config.put("checkpointMode", params.get("execution.checkpointing.mode"));
            config.put("checkpointTimeout", durationSeconds(params, "execution.checkpointing.timeout"));
            config.put("checkpointMinPause", durationSeconds(params, "execution.checkpointing.min-pause"));
            config.put("maxConcurrentCheckpoints", integerParam(params, "execution.checkpointing.max-concurrent-checkpoints", null));
            config.put("stateBackend", params.get("state.backend"));
            config.put("checkpointDir", params.get("state.checkpoints.dir"));
            config.put("savepointDir", params.get("state.savepoints.dir"));
            config.put("restartStrategy", params.get("restart-strategy.type"));
            config.put("restartAttempts", integerParam(params, "restart-strategy.fixed-delay.attempts", null));
            config.put("restartDelay", durationSeconds(params, "restart-strategy.fixed-delay.delay"));
            config.put("executionTarget", params.get("execution.target"));
            config.put("restAddress", params.get("rest.address"));
            config.put("restPort", integerParam(params, "rest.port", null));
            config.put("clusterId", findClusterId(params));
            return JsonResponse.success(config);
        } catch (Exception e) {
            return JsonResponse.fail("实时运行参数解析失败：" + e.getMessage());
        }
    }

    @PostMapping("/applyRealtimeConfig")
    public JsonResponse<String> applyRealtimeConfig(@RequestBody Map<String, Object> body) {
        try {
            if (body == null || body.get("taskScript") == null || !(body.get("config") instanceof Map)) {
                return JsonResponse.fail("实时运行参数不完整");
            }
            String taskScript = String.valueOf(body.get("taskScript"));
            Map<?, ?> config = (Map<?, ?>) body.get("config");
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("parallelism.default", config.get("parallelism"));
            values.put("execution.checkpointing.interval", withSeconds(config.get("checkpointInterval")));
            values.put("execution.checkpointing.mode", config.get("checkpointMode"));
            values.put("execution.checkpointing.timeout", withSeconds(config.get("checkpointTimeout")));
            values.put("execution.checkpointing.min-pause", withSeconds(config.get("checkpointMinPause")));
            values.put("execution.checkpointing.max-concurrent-checkpoints", config.get("maxConcurrentCheckpoints"));
            values.put("state.backend", config.get("stateBackend"));
            values.put("state.checkpoints.dir", config.get("checkpointDir"));
            values.put("state.savepoints.dir", config.get("savepointDir"));
            values.put("restart-strategy.type", config.get("restartStrategy"));
            values.put("restart-strategy.fixed-delay.attempts", "fixed-delay".equals(config.get("restartStrategy")) ? config.get("restartAttempts") : null);
            values.put("restart-strategy.fixed-delay.delay", "fixed-delay".equals(config.get("restartStrategy")) ? withSeconds(config.get("restartDelay")) : null);
            Map<String, ?> flink = EngineConfig.getMap("flink");
            Object configured = flink == null ? null : flink.get("clusters");
            if (config.get("clusterId") != null && configured instanceof List) {
                for (Object clusterValue : (List<?>) configured) {
                    if (!(clusterValue instanceof Map)) continue;
                    Map<?, ?> cluster = (Map<?, ?>) clusterValue;
                    if (!String.valueOf(cluster.get("id")).equals(String.valueOf(config.get("clusterId")))) continue;
                    values.put("execution.target", cluster.get("target"));
                    values.put("rest.address", cluster.get("address"));
                    values.put("rest.port", cluster.get("port"));
                    break;
                }
            } else if (Boolean.TRUE.equals(config.get("clusterSelectionChanged"))) {
                values.put("execution.target", null);
                values.put("rest.address", null);
                values.put("rest.port", null);
            }
            String updated = updateFlinkParameters(taskScript, values);
            TemplateUtils.transformSqlTemplate(updated);
            return JsonResponse.success(updated);
        } catch (Exception e) {
            return JsonResponse.fail("实时运行参数应用失败：" + e.getMessage());
        }
    }

    private Integer integerParam(Map<String, String> params, String key, Integer fallback) {
        String value = params.get(key);
        if (value == null || value.trim().isEmpty()) return fallback;
        Matcher matcher = Pattern.compile("^\\s*(\\d+)").matcher(value.trim());
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : fallback;
    }

    private Integer durationSeconds(Map<String, String> params, String key) {
        String value = params.get(key);
        if (value == null || value.trim().isEmpty()) return null;
        Matcher matcher = Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)\\s*(ms|milliseconds?|s|sec(?:onds?)?|m|min(?:utes?)?|h|hours?|d|days?)?\\s*$", Pattern.CASE_INSENSITIVE).matcher(value);
        if (!matcher.matches()) return null;
        double amount = Double.parseDouble(matcher.group(1));
        String unit = matcher.group(2);
        double seconds = amount;
        if (unit != null) {
            String normalized = unit.toLowerCase(java.util.Locale.ROOT);
            if (normalized.equals("ms") || normalized.startsWith("millisecond")) seconds = amount / 1000d;
            else if (normalized.equals("m") || normalized.startsWith("min")) seconds = amount * 60d;
            else if (normalized.equals("h") || normalized.startsWith("hour")) seconds = amount * 3600d;
            else if (normalized.equals("d") || normalized.startsWith("day")) seconds = amount * 86400d;
        }
        return (int) Math.ceil(seconds);
    }

    private String findClusterId(Map<String, String> params) {
        Map<String, ?> flink = EngineConfig.getMap("flink");
        Object configured = flink == null ? null : flink.get("clusters");
        if (!(configured instanceof List)) return "";
        for (Object item : (List<?>) configured) {
            if (!(item instanceof Map)) continue;
            Map<?, ?> cluster = (Map<?, ?>) item;
            if (String.valueOf(cluster.get("target")).equals(params.get("execution.target"))
                    && String.valueOf(cluster.get("address")).equals(params.get("rest.address"))
                    && String.valueOf(cluster.get("port")).equals(params.get("rest.port"))) return String.valueOf(cluster.get("id"));
        }
        return "";
    }

    private Object withSeconds(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) return null;
        String text = String.valueOf(value).trim();
        return text.matches("(?i).*\\s*[a-z]+$") ? text : text + "s";
    }

    private String updateFlinkParameters(String script, Map<String, Object> values) {
        List<String> lines = new ArrayList<>(java.util.Arrays.asList(script.split("\\n", -1)));
        int heading = -1;
        for (int i = 0; i < lines.size(); i++) if ("## 引擎参数".equals(lines.get(i).trim())) { heading = i; break; }
        if (heading < 0) throw new IllegalArgumentException("代码模板缺少引擎参数区");
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            String key = entry.getKey();
            Pattern pattern = Pattern.compile("^\\s*set\\s+" + Pattern.quote(key) + "\\s*=.*$", Pattern.CASE_INSENSITIVE);
            int index = -1;
            for (int i = heading + 1; i < lines.size(); i++) {
                if (lines.get(i).startsWith("## ")) break;
                if (pattern.matcher(lines.get(i)).matches()) { index = i; break; }
            }
            Object value = entry.getValue();
            if (value == null || String.valueOf(value).trim().isEmpty()) {
                if (index >= 0) lines.remove(index);
            } else if (index >= 0) {
                lines.set(index, "set " + key + " = " + value + ";");
            } else {
                lines.add(++heading, "set " + key + " = " + value + ";");
            }
        }
        return String.join("\n", lines);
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
    public JsonResponse<List<MenuNode>> listTask(@RequestParam(required = false) String partten,
                                                  @RequestParam(required = false) String username,
                                                  @RequestParam(required = false) String keyword) {
        try {
            List<MenuModel> caesarMenus = new ArrayList<>();
            caesarMenus.addAll(menuManagerService.listMenuForAside());
            CurrentUser.Identity currentUser = CurrentUser.get();
            if (currentUser != null && currentUser.isSuperAdmin()) {
                String adminKeyword = keyword == null || keyword.trim().isEmpty() ? partten : keyword;
                caesarMenus.addAll(developCenterService.listTaskToMenu(adminKeyword));
            } else if (currentUser != null) {
                caesarMenus.addAll(developCenterService.listTaskToMenuAccessibleToUser(currentUser.getUsername(), keyword));
            } else {
                caesarMenus.addAll(developCenterService.listTaskToMenu(partten));
            }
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
            CurrentUser.Identity identity = CurrentUser.get();
            if (identity == null) return JsonResponse.fail("登录状态无效");
            Integer createdUser = identity.getId();
            Integer updatedUser = identity.getId();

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
            String period = taskExecuteVo.getPeriod() == null ? "day" : taskExecuteVo.getPeriod().toLowerCase();
            if (!"day".equals(period) && !"week".equals(period) && !"month".equals(period)) return JsonResponse.fail("执行周期必须选择day、week或者month");
            CaesarTaskExecuteRecordDto taskExecuteRecordDto = new CaesarTaskExecuteRecordDto();
            CaesarTaskVo currentTaskInfo = developCenterService.getCurrentTaskInfoWithVersion(taskExecuteVo.getTaskName(), taskExecuteVo.getVersion());
            if (currentTaskInfo == null) return JsonResponse.fail("任务版本不存在");
            taskExecuteRecordDto.setTaskId(currentTaskInfo.getId());
            taskExecuteRecordDto.setEnvironment(taskExecuteVo.getEnvironment());
            taskExecuteRecordDto.setTaskScript(taskExecuteVo.getTaskScript());
            taskExecuteRecordDto.setParameter("{}");
            taskExecuteRecordDto.setPeriod(period);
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
            if (!"day".equals(period) && !"week".equals(period) && !"month".equals(period)) return JsonResponse.fail("回刷周期必须选择day、week或者month");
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
                cursor = "day".equals(period) ? DateUtils.dateAdd(cursor, 1, false) : "week".equals(period) ? DateUtils.dateAdd(cursor, 7, false) : DateUtils.addMonth(cursor, 1);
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
