<template>
  <div class="schedule-page" v-loading="loading">
    <header class="schedule-page-header">
      <div class="schedule-heading">
        <span class="schedule-heading-icon"><i class="el-icon-time"></i></span>
        <div>
          <div class="schedule-heading-title"><h2>调度配置</h2><span class="scheduler-badge"><i class="el-icon-connection"></i> DolphinScheduler</span></div>
          <p>{{ task.taskInfo.taskName }}<span class="heading-separator">·</span>离线任务调度</p>
        </div>
      </div>
      <div class="schedule-actions">
        <el-button size="small" :disabled="saving" @click="resetConfig">重置</el-button>
        <el-button size="small" type="primary" :loading="saving" :disabled="isSelectedOnline" @click="saveSchedule">保存调度配置</el-button>
      </div>
    </header>

    <div class="schedule-context-strip">
      <div class="context-item"><span class="context-label">调度项目</span><strong>{{ task.scheduleConfig.project || '加载中' }}</strong></div>
      <span class="context-divider"></span>
      <div class="context-item"><span class="context-label">流程模式</span><strong>{{ scheduleLevelLabel }}</strong></div>
      <span class="context-divider"></span>
      <div class="context-item"><span class="context-label">Dolphin 节点</span><strong>{{ scheduleName }}</strong></div>
      <div class="context-state" :class="{ 'is-online': selectedSchedule && isOnline(selectedSchedule) }"><i :class="selectedSchedule && isOnline(selectedSchedule) ? 'el-icon-circle-check' : 'el-icon-edit-outline'"></i>{{ selectedSchedule && isOnline(selectedSchedule) ? '在线调度' : selectedSchedule ? '离线配置' : '待保存' }}</div>
    </div>

    <div class="schedule-content-grid">
      <section class="schedule-card schedule-main-card">
        <div class="card-heading"><div><h3>运行周期</h3><p>配置 DolphinScheduler 调度时间与任务失败重试策略</p></div><span class="card-step">01</span></div>
        <el-form :model="task.scheduleConfig" label-position="top" size="small" class="schedule-form">
          <div class="schedule-form-grid">
            <el-form-item label="调度周期">
              <el-select v-model="task.scheduleConfig.period" class="full-width" :disabled="isSelectedOnline" @change="changePeriod">
                <el-option label="每小时" value="hour" />
                <el-option label="每天" value="day" />
                <el-option label="每周" value="week" />
                <el-option label="每月" value="month" />
              </el-select>
              <span class="field-help">周期类型决定 DolphinScheduler 调度项目</span>
            </el-form-item>
            <el-form-item label="计划开始时间">
              <el-time-picker v-model="task.scheduleConfig.beginTime" value-format="HH:mm:ss" format="HH:mm:ss" class="full-width" :disabled="isSelectedOnline" placeholder="选择运行时间" />
              <span class="field-help">按调度项目所在时区触发</span>
            </el-form-item>
            <el-form-item label="DolphinScheduler 项目">
              <el-select v-model="task.scheduleConfig.project" class="full-width" :disabled="isSelectedOnline" placeholder="选择调度项目">
                <el-option v-for="(projectName, period) in task.scheduleConfig.projects" :key="period" :label="projectName" :value="projectName"><span>{{ projectName }}</span><small class="project-period">{{ periodLabel(period) }}</small></el-option>
              </el-select>
              <span class="field-help">由 Caesar 调度配置映射提供</span>
            </el-form-item>
            <el-form-item label="任务优先级">
              <el-select v-model="task.scheduleConfig.priority" class="full-width" :disabled="isSelectedOnline">
                <el-option label="低 · priority 1" :value="1" />
                <el-option label="中 · priority 2" :value="2" />
                <el-option label="高 · priority 3" :value="3" />
              </el-select>
              <span class="field-help">优先级将映射到 DolphinScheduler 任务优先级</span>
            </el-form-item>
            <el-form-item label="失败重试次数">
              <el-input-number v-model="task.scheduleConfig.retryTimes" :min="0" :max="5" controls-position="right" class="full-width" :disabled="isSelectedOnline" />
              <span class="field-help">失败后自动重试次数，0 表示不重试</span>
            </el-form-item>
            <el-form-item label="重试间隔（分钟）">
              <el-input-number v-model="task.scheduleConfig.retryInterval" :min="1" :max="30" controls-position="right" class="full-width" :disabled="isSelectedOnline" />
              <span class="field-help">每次重试之间的等待时间</span>
            </el-form-item>
          </div>
          <div class="task-node-summary">
            <span class="node-type-icon"><i class="el-icon-s-operation"></i></span>
            <div><strong>Shell 任务节点</strong><span>由 Caesar 根据当前离线任务版本生成执行脚本</span></div>
            <el-tag size="mini" type="info">{{ task.taskInfo.taskName }}</el-tag>
          </div>
        </el-form>
      </section>

      <section class="schedule-card dependency-card">
        <div class="card-heading"><div><h3>上游依赖</h3><p>依赖关系由 Caesar 后端解析并写入 DolphinScheduler 工作流</p></div><span class="card-step">02</span></div>
        <div class="dependency-explainer"><i class="el-icon-info"></i><span>点击“识别 SQL 依赖”后，后端会根据当前任务版本的 SQL 分析上游表及对应调度节点。</span></div>
        <div class="dependency-actions">
          <el-button size="small" plain :loading="dependencyLoading" :disabled="isSelectedOnline" icon="el-icon-refresh" @click="fetchTaskDependencies">识别 SQL 依赖</el-button>
          <el-button size="small" type="primary" plain :disabled="isSelectedOnline" icon="el-icon-plus" @click="showAddDialog">手动添加</el-button>
        </div>
        <div v-if="!task.scheduleConfig.dependency.length" class="dependency-empty"><i class="el-icon-connection"></i><strong>尚未配置上游依赖</strong><span>无上游任务时可保持为空</span></div>
        <div v-else class="dependency-list">
          <div v-for="(dependency, index) in task.scheduleConfig.dependency" :key="dependency.schedulerCode || dependency.dependencyName + index" class="dependency-row">
            <span class="dependency-node-icon"><i class="el-icon-s-operation"></i></span>
            <div class="dependency-info"><strong>{{ dependency.dependencyName || dependency.preScheduleName }}</strong><span>{{ dependency.schedulerCode || dependency.preScheduleCode ? '已关联 DolphinScheduler 节点' : '保存时由 Caesar 解析关联' }}</span></div>
            <el-tag size="mini" :type="dependency.joinTypeDesc === '自动识别' ? 'success' : 'info'">{{ dependency.joinTypeDesc || '手动维护' }}</el-tag>
            <el-button v-if="!isSelectedOnline" type="text" icon="el-icon-close" aria-label="删除依赖" @click="removeDependency(index)" />
          </div>
        </div>
        <div class="dependency-footer"><i class="el-icon-lock"></i> 依赖解析和 Dolphin 节点关系生成均由 Caesar 后端处理</div>
      </section>

      <section class="schedule-card schedule-list-card">
        <div class="card-heading schedule-list-heading"><div><h3>已配置调度</h3><p>管理此任务在 DolphinScheduler 中的上线状态</p></div><el-tag size="mini" type="info">{{ task.scheduleList.length }} 个调度</el-tag></div>
        <el-table v-if="task.scheduleList.length" :data="task.scheduleList" size="small" row-key="scheduleCode" class="schedule-table">
          <el-table-column prop="scheduleName" label="调度名称" min-width="220"><template slot-scope="scope"><div class="schedule-name-cell"><span class="schedule-name-mark"></span><div><strong>{{ scope.row.scheduleName }}</strong><small>{{ scope.row.project }}</small></div></div></template></el-table-column>
          <el-table-column label="周期" width="110"><template slot-scope="scope">{{ periodLabel(scope.row.period) }}</template></el-table-column>
          <el-table-column label="运行时间" width="110"><template slot-scope="scope">{{ scope.row.beginTime || '—' }}</template></el-table-column>
          <el-table-column label="优先级" width="100"><template slot-scope="scope">{{ priorityLabel(scope.row.taskPriority) }}</template></el-table-column>
          <el-table-column label="状态" width="110"><template slot-scope="scope"><el-tag size="mini" :type="isOnline(scope.row) ? 'success' : 'info'">{{ isOnline(scope.row) ? '在线' : '已下线' }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="230" align="right"><template slot-scope="scope"><el-button type="text" size="mini" @click="toggleSchedule(scope.row)">{{ isOnline(scope.row) ? '下线' : '上线' }}</el-button><el-button type="text" size="mini" :disabled="isOnline(scope.row)" @click="editSchedule(scope.row)">编辑</el-button><el-button type="text" size="mini" class="delete-action" :disabled="isOnline(scope.row)" @click="deleteSchedule(scope.row)">删除</el-button></template></el-table-column>
        </el-table>
        <el-empty v-else :image-size="54" description="保存后，调度配置会显示在这里" />
      </section>
    </div>

    <el-dialog title="手动添加上游任务" :visible.sync="updateDialogVisible" width="460px" append-to-body>
      <el-form ref="dependencyForm" :model="currentDependency" label-position="top" size="small">
        <el-form-item label="DolphinScheduler 任务节点名称" prop="dependencyName" :rules="[{ required: true, message: '请输入上游任务节点名称', trigger: 'blur' }]">
          <el-input v-model.trim="currentDependency.dependencyName" maxlength="200" placeholder="输入上游调度任务名称" />
        </el-form-item>
        <el-form-item label="依赖来源"><el-input value="人工维护" disabled /></el-form-item>
      </el-form>
      <span slot="footer"><el-button size="small" @click="updateDialogVisible = false">取消</el-button><el-button size="small" type="primary" @click="saveDependency">添加依赖</el-button></span>
    </el-dialog>
  </div>
</template>

<script>
import { schedulerApi } from '../services/developmentApi';

export default {
  name: 'TaskSchedulePanel',
  props: {
    task: { type: Object, required: true },
    loginUser: { type: String, default: '' },
    active: { type: Boolean, default: false }
  },
  data() {
    return {
      loading: false,
      saving: false,
      dependencyLoading: false,
      updateDialogVisible: false,
      currentDependency: { dependencyName: '', joinTypeDesc: '人工维护' },
      selectedSchedule: null,
      baseInfoLoaded: false
    };
  },
  computed: {
    scheduleName() {
      const suffix = (this.task.scheduleConfig.taskNodeNameSuffix || '').trim();
      return `${this.task.taskInfo.taskName}${suffix ? `.${suffix}` : ''}`;
    },
    isSelectedOnline() { return !!(this.selectedSchedule && this.isOnline(this.selectedSchedule)); },
    scheduleLevelLabel() {
      return Number(this.task.scheduleConfig.scheduleLevel) === 1 ? '工作流内任务依赖' : '项目级调度';
    }
  },
  watch: {
    active(value) { if (value) this.initialize(); }
  },
  mounted() { if (this.active) this.initialize(); },
  methods: {
    async initialize() {
      this.loading = true;
      try {
        if (!this.baseInfoLoaded) await this.fetchScheduleBaseInfo();
        await this.fetchScheduleList();
        if (!this.baseInfoLoaded) {
          this.baseInfoLoaded = true;
          if (this.task.scheduleList.length) this.editSchedule(this.task.scheduleList[0], false);
        }
      } catch (error) {
        this.$message.error(error.message || '加载 DolphinScheduler 调度信息失败');
      } finally {
        this.loading = false;
      }
    },
    async fetchScheduleBaseInfo() {
      const response = await schedulerApi.getBaseInfo();
      if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '读取 DolphinScheduler 配置失败');
      const baseInfo = response.data.data.items || {};
      const config = this.task.scheduleConfig;
      config.scheduleCategory = baseInfo.scheduleCategory;
      config.scheduleLevel = baseInfo.scheduleLevel;
      config.projects = baseInfo.projects || {};
      config.period = config.period || baseInfo.defaultPeriod || 'day';
      config.project = config.project || config.projects[config.period] || baseInfo.defaultProject || '';
      config.taskNodeName = this.task.taskInfo.taskName;
      config.taskType = baseInfo.defaultTaskType || 'shell';
      config.priority = config.priority || baseInfo.defaultPriority || 2;
      config.retryTimes = config.retryTimes == null ? baseInfo.defaultRetryTimes : config.retryTimes;
      config.retryInterval = config.retryInterval || baseInfo.defaultRetryInterval || 3;
      config.beginTime = config.beginTime || baseInfo.defaultBeginTime || '00:15:00';
      config.dependency = config.dependency || [];
    },
    async fetchScheduleList() {
      const response = await schedulerApi.getTaskSchedules(this.task.taskInfo.taskName);
      if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '获取调度列表失败');
      this.task.scheduleList = response.data.data.items || [];
    },
    async changePeriod(period) {
      const projects = this.task.scheduleConfig.projects || {};
      if (projects[period]) this.task.scheduleConfig.project = projects[period];
      this.task.scheduleConfig.dependency = [];
    },
    async fetchTaskDependencies() {
      this.dependencyLoading = true;
      try {
        const response = await schedulerApi.getDependencies({ taskName: this.task.taskInfo.taskName, taskVersion: this.task.taskInfo.version, period: this.task.scheduleConfig.period });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || 'SQL 依赖识别失败');
        this.task.scheduleConfig.dependency = response.data.data.items || [];
      } catch (error) {
        this.$message.error(error.message || 'SQL 依赖识别失败');
      } finally {
        this.dependencyLoading = false;
      }
    },
    showAddDialog() {
      this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
      this.updateDialogVisible = true;
      this.$nextTick(() => this.$refs.dependencyForm && this.$refs.dependencyForm.clearValidate());
    },
    saveDependency() {
      this.$refs.dependencyForm.validate(valid => {
        if (!valid) return;
        const name = this.currentDependency.dependencyName.trim();
        if (this.task.scheduleConfig.dependency.some(item => (item.dependencyName || item.preScheduleName) === name)) {
          this.$message.warning('该依赖任务已添加');
          return;
        }
        this.task.scheduleConfig.dependency.push({ ...this.currentDependency, dependencyName: name });
        this.updateDialogVisible = false;
      });
    },
    removeDependency(index) { this.task.scheduleConfig.dependency.splice(index, 1); },
    convertToDependency(items) {
      return items.map(item => ({
        preScheduleCode: item.schedulerCode || item.preScheduleCode || null,
        preScheduleName: item.dependencyName || item.preScheduleName,
        joinType: item.joinTypeDesc === '自动识别' ? 1 : 2,
        ownerName: this.loginUser
      }));
    },
    async saveSchedule() {
      const config = this.task.scheduleConfig;
      if (!config.period || !config.project || !config.beginTime || !this.scheduleName) {
        this.$message.warning('请补齐调度周期、项目和开始时间');
        return;
      }
      this.saving = true;
      try {
        const payload = {
          taskName: this.task.taskInfo.taskName,
          taskVersion: this.task.taskInfo.version,
          scheduleCategory: Number(config.scheduleCategory) || 1,
          project: config.project,
          scheduleCode: this.selectedSchedule && this.selectedSchedule.scheduleCode || null,
          scheduleName: this.scheduleName,
          releaseStatus: 2,
          taskType: 1,
          scheduleParams: '[]',
          taskPriority: Number(config.priority) || 2,
          failRetryTimes: Number(config.retryTimes) || 0,
          failRetryInterval: Number(config.retryInterval) || 1,
          beginTime: config.beginTime,
          period: config.period,
          dateValue: config.dateValue || 'today',
          version: this.selectedSchedule && this.selectedSchedule.version || null,
          taskCode: null,
          ownerName: this.loginUser,
          dependency: this.convertToDependency(config.dependency)
        };
        const response = await schedulerApi.saveSchedule(payload);
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '保存调度配置失败');
        this.$message.success('调度配置已保存');
        await this.fetchScheduleList();
        const saved = this.task.scheduleList.find(item => item.scheduleName === payload.scheduleName);
        if (saved) this.editSchedule(saved, false);
      } catch (error) {
        this.$message.error(error.message || '保存调度配置失败');
      } finally {
        this.saving = false;
      }
    },
    editSchedule(schedule, resetSuffix = true) {
      this.selectedSchedule = schedule;
      const config = this.task.scheduleConfig;
      const namePrefix = `${this.task.taskInfo.taskName}.`;
      config.taskNodeNameSuffix = schedule.scheduleName && schedule.scheduleName.startsWith(namePrefix) ? schedule.scheduleName.slice(namePrefix.length) : '';
      if (resetSuffix && schedule.scheduleName === this.task.taskInfo.taskName) config.taskNodeNameSuffix = '';
      config.scheduleCategory = schedule.scheduleCategory;
      config.scheduleLevel = schedule.scheduleLevel || config.scheduleLevel;
      config.project = schedule.project;
      config.period = schedule.period || config.period;
      config.priority = schedule.taskPriority;
      config.retryTimes = schedule.failRetryTimes;
      config.retryInterval = schedule.failRetryInterval;
      config.beginTime = schedule.beginTime;
      config.dependency = (schedule.dependency || []).map(item => ({ dependencyName: item.preScheduleName, schedulerCode: item.preScheduleCode, joinTypeDesc: Number(item.joinType) === 1 ? '自动识别' : '人工维护' }));
    },
    resetConfig() {
      this.selectedSchedule = null;
      const config = this.task.scheduleConfig;
      config.taskNodeNameSuffix = '';
      config.period = 'day';
      config.project = config.projects && config.projects.day || config.project;
      config.priority = 2;
      config.retryTimes = 3;
      config.retryInterval = 5;
      config.beginTime = '00:15:00';
      config.dependency = [];
    },
    isOnline(schedule) { return schedule.isOnline === true || Number(schedule.releaseStatus) === 1; },
    async toggleSchedule(schedule) {
      const releaseState = this.isOnline(schedule) ? 0 : 1;
      const verb = releaseState ? '上线' : '下线';
      try {
        await this.$confirm(`确认将调度“${schedule.scheduleName}”${verb}吗？`, `DolphinScheduler 调度${verb}`, { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' });
        const response = await schedulerApi.releaseSchedule({ scheduleName: schedule.scheduleName, releaseState });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || `${verb}失败`);
        this.$message.success(`${verb}成功`);
        await this.fetchScheduleList();
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') this.$message.error(error.message || `${verb}失败`);
      }
    },
    async deleteSchedule(schedule) {
      try {
        await this.$confirm(`删除“${schedule.scheduleName}”的 Caesar 调度配置？`, '删除调度配置', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' });
        const response = await schedulerApi.deleteSchedule({ scheduleName: schedule.scheduleName });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '删除失败');
        this.$message.success('调度配置已删除');
        this.selectedSchedule = null;
        await this.fetchScheduleList();
        this.resetConfig();
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') this.$message.error(error.message || '删除失败');
      }
    },
    periodLabel(period) { return ({ hour: '每小时', day: '每天', week: '每周', month: '每月' })[period] || period || '—'; },
    priorityLabel(priority) { return ({ 1: '低', 2: '中', 3: '高' })[Number(priority)] || '—'; }
  }
};
</script>

<style scoped>
.schedule-page{width:100%;height:100%;min-height:0;overflow:auto;padding:22px 26px 30px;background:transparent;color:#1e293b}
.schedule-page-header{display:flex;align-items:center;justify-content:space-between;gap:20px;margin-bottom:18px;padding:0 0 18px;border-bottom:1px solid #e2e8f0}
.schedule-heading{display:flex;align-items:center;gap:13px;min-width:0}
.schedule-heading-icon{display:grid;place-items:center;width:42px;height:42px;flex:none;color:#2563eb;background:#eff6ff;border-radius:10px;font-size:20px}
.schedule-heading-title{display:flex;align-items:center;gap:10px;flex-wrap:wrap}
.schedule-heading h2{margin:0;color:#172033;font-size:19px;font-weight:700}
.schedule-heading p{margin:5px 0 0;color:#94a3b8;font-size:12px;overflow-wrap:anywhere}
.heading-separator{margin:0 7px;color:#cbd5e1}
.scheduler-badge{display:inline-flex;align-items:center;gap:5px;padding:4px 8px;color:#2563eb;background:#eff6ff;border:1px solid #dbeafe;border-radius:5px;font-size:11px;font-weight:600}
.schedule-actions{display:flex;gap:8px;flex:none}.schedule-actions .el-button+.el-button{margin-left:0}
.schedule-context-strip{display:flex;align-items:center;gap:22px;min-height:70px;margin-bottom:16px;padding:12px 18px;background:#fff;border:1px solid #e5eaf2;border-radius:8px}
.context-item{display:flex;flex-direction:column;gap:5px;min-width:0}.context-label{color:#94a3b8;font-size:11px}.context-item strong{max-width:330px;overflow:hidden;color:#334155;font-size:13px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}
.context-divider{width:1px;height:32px;background:#e8edf4}.context-state{display:flex;align-items:center;gap:6px;margin-left:auto;color:#64748b;font-size:12px;white-space:nowrap}.context-state.is-online{color:#16a34a}
.schedule-content-grid{display:grid;grid-template-columns:minmax(0,1.2fr) minmax(360px,.8fr);gap:16px;align-items:start}
.schedule-card{min-width:0;padding:18px 20px;background:#fff;border:1px solid #e5eaf2;border-radius:8px}
.card-heading{display:flex;align-items:flex-start;justify-content:space-between;gap:14px;margin-bottom:16px}.card-heading h3{margin:0;color:#1e293b;font-size:15px;font-weight:700}.card-heading p{margin:5px 0 0;color:#94a3b8;font-size:12px;line-height:1.5}.card-step{display:grid;place-items:center;width:26px;height:26px;flex:none;color:#2563eb;background:#eff6ff;border-radius:7px;font-size:11px;font-weight:700}
.schedule-form-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0 18px}.schedule-form ::v-deep .el-form-item{margin-bottom:15px}.schedule-form ::v-deep .el-form-item__label{padding:0 0 6px;color:#475569;font-size:12px;line-height:1.4}.full-width{width:100%}.field-help{display:block;margin-top:5px;color:#a0acbc;font-size:11px;line-height:1.4}.project-period{float:right;color:#94a3b8;font-size:11px}
.task-node-summary{display:flex;align-items:center;gap:10px;margin-top:4px;padding:11px 12px;background:#f8fafc;border:1px solid #edf1f6;border-radius:6px}.node-type-icon,.dependency-node-icon{display:grid;place-items:center;width:30px;height:30px;flex:none;color:#2563eb;background:#eff6ff;border-radius:6px}.task-node-summary>div,.dependency-info{display:flex;flex:1;flex-direction:column;gap:3px;min-width:0}.task-node-summary strong,.dependency-info strong{overflow:hidden;color:#334155;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.task-node-summary span:not(.node-type-icon),.dependency-info span{color:#94a3b8;font-size:11px}
.dependency-card{display:flex;flex-direction:column}.dependency-explainer{display:flex;align-items:flex-start;gap:8px;margin:0 0 13px;padding:10px 11px;color:#64748b;background:#f8fafc;border-radius:6px;font-size:11px;line-height:1.6}.dependency-explainer i{flex:none;margin-top:2px;color:#3b82f6}.dependency-actions{display:flex;gap:8px;margin-bottom:12px}.dependency-actions .el-button+.el-button{margin-left:0}
.dependency-empty{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px;min-height:145px;color:#94a3b8;border:1px dashed #dbe3ed;border-radius:6px;background:#fbfcfe}.dependency-empty i{font-size:22px;color:#a7b5c8}.dependency-empty strong{color:#64748b;font-size:12px}.dependency-empty span{font-size:11px}.dependency-list{display:flex;flex-direction:column;max-height:300px;overflow:auto;border:1px solid #edf1f6;border-radius:6px}.dependency-row{display:flex;align-items:center;gap:9px;min-width:0;padding:9px 10px;border-bottom:1px solid #edf1f6}.dependency-row:last-child{border-bottom:0}.dependency-row .el-button{padding:5px;color:#94a3b8}.dependency-footer{display:flex;align-items:flex-start;gap:6px;margin-top:12px;color:#9aa7b7;font-size:10px;line-height:1.5}.dependency-footer i{flex:none;color:#94a3b8}
.schedule-list-card{grid-column:1/-1}.schedule-list-heading{align-items:center;margin-bottom:12px}.schedule-name-cell{display:flex;align-items:center;gap:9px;min-width:0}.schedule-name-mark{width:7px;height:7px;flex:none;background:#3b82f6;border-radius:50%}.schedule-name-cell>div{display:flex;flex-direction:column;gap:3px;min-width:0}.schedule-name-cell strong{overflow:hidden;color:#334155;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.schedule-name-cell small{overflow:hidden;color:#94a3b8;font-size:10px;text-overflow:ellipsis;white-space:nowrap}.schedule-table{width:100%}.schedule-table ::v-deep th{background:#f8fafc;color:#64748b;font-size:11px}.schedule-table ::v-deep td{padding:9px 0}.schedule-table ::v-deep .el-button--text{padding:5px 6px}.delete-action{color:#ef4444}.schedule-list-card ::v-deep .el-empty{padding:10px 0}.schedule-list-card ::v-deep .el-empty__description p{color:#94a3b8;font-size:12px}
@media(max-width:1100px){.schedule-content-grid{grid-template-columns:minmax(0,1fr)}.schedule-list-card{grid-column:auto}.dependency-card{min-height:0}}
@media(max-width:700px){.schedule-page{padding:14px 12px 22px}.schedule-page-header{align-items:flex-start;flex-direction:column}.schedule-actions{align-self:flex-end}.schedule-context-strip{align-items:flex-start;flex-wrap:wrap;gap:12px}.context-divider{display:none}.context-state{margin-left:0}.schedule-form-grid{grid-template-columns:1fr}.schedule-card{padding:15px}.schedule-list-card{overflow:auto}.schedule-table{min-width:700px}}
</style>
