<template>
  <div class="task-schedule-panel">
                        <div class="schedule-config">
                            <el-form :label-position="task.scheduleConfig.labelPosition" label-width="100px" :model="task.scheduleConfig" size="mini" class="form-layout">
                                <header class="schedule-page-header">
                                    <div class="schedule-title"><span class="schedule-title-icon"><i class="el-icon-time"></i></span><div><h3>调度配置</h3><p>{{ task.title }} · 离线任务</p></div></div>
                                    <div class="schedule-page-actions"><el-button size="small" @click="reEdit">重置</el-button><el-button size="small" type="primary" @click="confirmSaveTaskDependency">保存调度配置</el-button></div>
                                </header>

                                <section class="schedule-section">
                                    <div class="schedule-section-heading"><span class="section-index">01</span><div><h4>基础信息</h4><p>确认调度所属项目与任务类型</p></div></div>
                                <el-row :gutter="20" class="schedule-fields schedule-basic-fields">
                                    <el-col :span="12">
                                        <el-form-item label="调度项目">
                                            <el-input v-model="task.scheduleConfig.project" disabled></el-input>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="任务类型">
                                            <el-input v-model="task.scheduleConfig.taskType" disabled></el-input>
                                        </el-form-item>
                                    </el-col>
                                </el-row>
                                </section>
                                <section class="schedule-section">
                                    <div class="schedule-section-heading"><span class="section-index">02</span><div><h4>运行规则</h4><p>设置调度名称、运行周期和优先级</p></div></div>
                                <el-row :gutter="20" class="schedule-fields">
                                    <el-col :span="12">
                                        <el-form-item label="调度名称">
                                            <div class="schedule-name-field">
                                                <span>{{ task.scheduleConfig.taskNodeName }}</span>
                                                <el-input v-model="task.scheduleConfig.taskNodeNameSuffix"
                                                    :disabled="!isEditable" placeholder="可选后缀">
                                                </el-input>
                                            </div>
                                        </el-form-item>
                                    </el-col>

                                    <el-col :span="12">
                                        <el-form-item label="优先级">
                                            <el-select v-model="task.scheduleConfig.priority" placeholder="请选择优先级"
                                                style="width: 100%">
                                                <el-option label="低" :value="1"></el-option>
                                                <el-option label="中" :value="2"></el-option>
                                                <el-option label="高" :value="3"></el-option>
                                            </el-select>
                                        </el-form-item>
                                    </el-col>
                                </el-row>
                                <el-row :gutter="20" class="schedule-fields schedule-cycle-fields">
                                    <el-col :span="12">
                                        <el-form-item label="调度周期">
                                            <el-select v-model="task.scheduleConfig.period" placeholder="请选择调度周期" style="width: 100%"><el-option label="每天" value="day" /></el-select>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12"><el-form-item label="开始时间"><el-input v-model="task.scheduleConfig.beginTime" disabled /></el-form-item></el-col>
                                </el-row>
                                </section>
                                <section class="schedule-section">
                                    <div class="schedule-section-heading"><span class="section-index">03</span><div><h4>失败重试</h4><p>任务失败后的自动恢复策略</p></div></div>
                                <el-row :gutter="20" class="schedule-fields">
                                    <el-col :span="12">
                                        <el-form-item label="重试间隔">
                                            <el-input-number v-model="task.scheduleConfig.retryInterval" :min="1"
                                                :max="30" :step="1" :value="1" label="重试间隔" style="width: 100%"
                                                controls-position="right" class="align-left">
                                            </el-input-number>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="重试次数">
                                            <el-input-number v-model="task.scheduleConfig.retryTimes" :min="0" :max="5"
                                                :step="1" :value="3" label="重试次数" style="width: 100%"
                                                controls-position="right" class="align-left">
                                            </el-input-number>
                                        </el-form-item>
                                    </el-col>
                                </el-row>
                                </section>

                                <section class="schedule-dependency-section">
                                    <div class="dependency-header">
                                        <div class="schedule-section-heading"><span class="section-index">04</span><div><h4>上游依赖</h4><p>管理此任务的上游数据依赖</p></div></div>
                                        <div class="dependency-header-actions">
                                            <el-button size="mini" plain @click="fetchTaskDependencies">依赖识别</el-button>
                                            <el-button type="primary" size="mini" plain @click="showAddDialog">添加依赖</el-button>
                                        </div>
                                    </div>

                                    <div v-if="!task.scheduleConfig.dependency.length" class="dependency-empty"><i class="el-icon-link"></i><span>暂无依赖任务</span><small>可点击“依赖识别”自动分析，或手动添加上游任务</small></div>

                                    <el-table v-else :data="task.scheduleConfig.dependency" style="width: 100%">
                                        <el-table-column label="上游依赖">
                                            <template slot-scope="scope">
                                                <el-popover trigger="hover" placement="top">
                                                    <div slot="reference" class="name-wrapper">
                                                        <el-tag size="medium">{{ scope.row.dependencyName }}</el-tag>
                                                    </div>
                                                </el-popover>
                                            </template>
                                        </el-table-column>
                                        <el-table-column label="依赖识别类型">
                                            <template slot-scope="scope">
                                                <el-tag type="info" size="medium">{{ scope.row.joinTypeDesc }}</el-tag>
                                            </template>
                                        </el-table-column>

                                        <el-table-column label="操作">
                                            <template slot-scope="scope">
                                                <div class="operation-buttons">
                                                    <el-button size="mini" type="danger"
                                                        @click="handleDeleteDependency(scope.$index, scope.row)">删除</el-button>
                                                </div>
                                            </template>
                                        </el-table-column>
                                    </el-table>

                                    <el-dialog title="添加/编辑依赖" :visible.sync="updateDialogVisible" width="30%">
                                        <el-form :model="currentDependency" ref="dependencyForm" label-width="120px">
                                            <el-form-item label="依赖名称" prop="dependency"
                                                :rules="[{ required: true, message: '请输入依赖名称', trigger: 'blur' }]">
                                                <el-input v-model="currentDependency.dependencyName"></el-input>
                                            </el-form-item>
                                            <el-form-item label="依赖识别类型" prop="joinTypeDesc"
                                                :rules="[{ required: true, message: '请选择依赖识别类型', trigger: 'change' }]">
                                                <el-select v-model="currentDependency.joinTypeDesc" placeholder="请选择类型"
                                                    disabled>
                                                    <el-option label="人工维护" value="人工维护" selected></el-option>
                                                    <!-- 更多选项已移除，因为类型是固定的 -->
                                                </el-select>
                                            </el-form-item>
                                        </el-form>
                                        <span slot="footer" class="dialog-footer">
                                            <el-button @click="updateDialogVisible = false">取 消</el-button>
                                            <el-button type="primary" @click="saveDependency">添加</el-button>
                                        </span>
                                    </el-dialog>



                                    <!-- 删除确认对话框 -->
                                    <el-dialog title="确认删除" :visible.sync="deleteDialogVisible" width="30%">
                                        <p>确定删除依赖: "{{ currentDependency.dependencyName }}" 吗？</p>
                                        <span slot="footer" class="dialog-footer">
                                            <el-button @click="deleteDialogVisible = false">取 消</el-button>
                                            <el-button type="primary" @click="confirmDelete">确 定</el-button>
                                        </span>
                                    </el-dialog>
                                    <div class="schedule-dependency-actions">
                                        <span class="dependency-hint"><i class="el-icon-info"></i> 修改完成后，点击页面顶部保存调度配置</span>
                                    </div>
                                </section>


                                <div class="schedule-online-section">
                                    <div class="schedule-section-heading"><span class="section-index">05</span><div><h4>已配置调度</h4><p>查看和管理此任务的调度实例</p></div></div>
                                    <div v-if="!task.scheduleList.length" class="schedule-list-empty">暂无调度实例，保存配置后可在这里管理上线状态</div>

                                    <el-descriptions v-for="(schedule, index) in task.scheduleList" :key="index" :title="'调度名称: ' + schedule.scheduleName + ' ;  状态: ' + (schedule.isOnline ? '在线运行' : '下线状态')" :border="true">
                                        <el-descriptions-item label="调度项目">
                                            {{ schedule.project }}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="任务类型">
                                            {{ schedule.taskType === 1 ? 'shell' : '未知类型'}}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="优先级">
                                            {{ schedule.taskPriority === 1 ? 'lower' : schedule.taskPriority === 2?'medium' : schedule.taskPriority === 3? 'higher' : 'other'}}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="重试间隔(分)">
                                            {{schedule.failRetryInterval}}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="重试次数">
                                            {{ schedule.failRetryTimes}}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="调度周期">
                                            {{ schedule.period }}
                                        </el-descriptions-item>
                                        <el-descriptions-item label="开始时间">
                                            {{schedule.beginTime}}
                                        </el-descriptions-item>
                                        <!-- <el-descriptions-item label="调度状态">
                                            {{schedule.isOnline ? '下线状态' : '运行状态'}}
                                        </el-descriptions-item> -->

                                        <el-descriptions-item label="操作">
                                            <div class="align-end margin-top" style="text-align: right;">
                                                <el-button type="primary" size="mini" plain @click="handleOnline(schedule)"> 
                                                    {{ schedule.isOnline ? '下线' : '上线' }}
                                                </el-button>
                                                <el-button type="primary" size="mini" plain :disabled="schedule.isOnline" @click="handleEditConfig(schedule)">编辑</el-button>
                                                <el-button type="danger" size="mini" plain :disabled="schedule.isOnline" @click="handleDeleteConfig(schedule)">删除</el-button>
                                            </div>
                                        </el-descriptions-item>
                                    </el-descriptions>
                                </div>

                            </el-form>
                        </div>
  </div>
</template>

<script>
import { MessageBox, Message } from 'element-ui';
import { schedulerApi } from '../services/developmentApi';

export default {
  name: 'TaskSchedulePanel',
  props: { task: { type: Object, required: true }, loginUser: { type: String, default: '' }, active: { type: Boolean, default: false } },
  data() { return { updateDialogVisible: false, currentDependency: { dependencyName: '', joinTypeDesc: '人工维护' }, dependencyToDelete: null, isEditable: true, deleteDialogVisible: false }; },
  watch: { active(value) { if (value) { this.fetchScheduleList(); this.fetchScheduleBaseInfo(); } } },
  methods: {
        async fetchScheduleList() {
            try {
                const currentTab = this.task;
                const response = await schedulerApi.getTaskSchedules(currentTab.taskInfo.taskName);
                // 根据后端接口修改URL
                currentTab.scheduleList = response.data.data.items;
            } catch (error) {
                console.error('Error fetching schedules:', error);
            }
        },
        async fetchScheduleBaseInfo() {
            try {
                const currentTab = this.task;
                const response = await schedulerApi.getBaseInfo();
                // 根据后端接口修改URL
                const baseInfo = response.data.data.items;
                currentTab.scheduleConfig.scheduleCategory = baseInfo.scheduleCategory;
                currentTab.scheduleConfig.system = baseInfo.scheduleCategory === 1 ? "DolphinScheduler" : "Hera";
                currentTab.scheduleConfig.projects = baseInfo.projects;
                currentTab.scheduleConfig.project = baseInfo.defaultProject;
                currentTab.scheduleConfig.labelPosition = 'right';
                currentTab.scheduleConfig.taskNodeName = currentTab.taskInfo.taskName + ".";
                currentTab.scheduleConfig.taskNodeNameSuffix = "";
                currentTab.scheduleConfig.taskType = baseInfo.defaultTaskType;
                currentTab.scheduleConfig.priority = baseInfo.defaultPriority;
                currentTab.scheduleConfig.retryTimes = baseInfo.defaultRetryTimes;
                currentTab.scheduleConfig.retryInterval = baseInfo.defaultRetryInterval;
                currentTab.scheduleConfig.beginTime = baseInfo.defaultBeginTime;
                currentTab.scheduleConfig.period = baseInfo.defaultPeriod;
            } catch (error) {
                console.error('Error fetching schedule base info:', error);
            }
        },
        // 点击依赖识别按钮时触发，向后端发送请求并获取依赖数据
        async fetchTaskDependencies() {
            try {
                const currentTab = this.task;
                const response = await schedulerApi.getDependencies({ taskName: currentTab.taskInfo.taskName, taskVersion: currentTab.taskInfo.version, period: currentTab.scheduleConfig.period });
                // 根据后端接口修改URL
                currentTab.scheduleConfig.dependency = response.data.data.items;
            } catch (error) {
                console.error('Error fetching schedules:', error);
            }
        },


        // 添加依赖按钮 
        showAddDialog() {
            this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
            this.updateDialogVisible = true;
        },
        handleDeleteDependency(index, row) {
            this.dependencyToDelete = row;
            this.currentDependency = { ...row };
            this.deleteDialogVisible = true;
        },


        saveDependency() {
            const currentTab = this.task;
            currentTab.scheduleConfig.dependency.push({ ...this.currentDependency });
            this.updateDialogVisible = false;
            this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
        },

        confirmDelete() {
            const currentTab = this.task;
            const index = currentTab.scheduleConfig.dependency.indexOf(this.dependencyToDelete);
            if (index > -1) {
                currentTab.scheduleConfig.dependency.splice(index, 1);
            }
            this.deleteDialogVisible = false;
            this.dependencyToDelete = null;
            this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
        },

        confirmSaveTaskDependency() {
            // 弹出二次确认框
            MessageBox.confirm('确认要保存依赖吗？', '二次确认', {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            }).then(() => {
                this.handleSaveTaskDependency();
            }).catch(() => {
                // 用户取消时的提示
                Message.info('已取消保存');
            });
        },
        convertToDependency(dependencyList) {
            return dependencyList.map(dep => {
                var joinType = 1;
                if (dep.joinTypeDesc === "自动识别") {
                    joinType = 1;
                } else {
                    joinType = 2;
                }
                return {
                    preScheduleCode: null,
                    preScheduleName: dep.dependencyName,
                    joinType: joinType, // 默认 joinType 为 1
                    ownerName: this.loginUser
                };
            });
        },
        async handleSaveTaskDependency() {
            this.isEditable = true;
            const currentTab = this.task;
            const taskPriority = currentTab.scheduleConfig.priority;
            var tmpScheduleName = currentTab.taskInfo.taskName
            if(currentTab.scheduleConfig.taskNodeNameSuffix != "" && currentTab.scheduleConfig.taskNodeNameSuffix != null){
                tmpScheduleName = tmpScheduleName + "." + currentTab.scheduleConfig.taskNodeNameSuffix 
            }else {
                tmpScheduleName = currentTab.scheduleConfig.taskNodeName
            }

            // 准备要发送的数据
            const data = {
                taskName: currentTab.taskInfo.taskName,
                taskVersion: currentTab.taskInfo.version,
                scheduleCategory: currentTab.scheduleConfig.scheduleCategory,
                project: currentTab.scheduleConfig.project,
                scheduleCode: null,
                scheduleName: tmpScheduleName,
                releaseStatus: 2,
                scheduleParams: "[]",
                taskPriority: taskPriority,
                failRetryTimes: currentTab.scheduleConfig.retryTimes,
                failRetryInterval: currentTab.scheduleConfig.retryInterval,
                beginTime: currentTab.scheduleConfig.beginTime,
                period: currentTab.scheduleConfig.period,
                dateValue: currentTab.scheduleConfig.dateValue,
                version: null,
                taskCode: null,
                ownerName: this.loginUser,
                dependency: this.convertToDependency(currentTab.scheduleConfig.dependency)
            }

            this.sendCreateOrUpdate(data)
        },
        async sendCreateOrUpdate(data) {
            try {
                const response = await schedulerApi.saveSchedule(data);
                if (response.data.status === 'success') Message.success('保存成功');
                else Message.error('保存失败：' + response.data.message);
                this.reEdit();
                await this.fetchScheduleList();
            } catch (error) {
                Message.error('请求失败：' + (error.message || '未知错误'));
            }
        },
        async handleOnline(schedule) { // 切换调度上线/下线 
            const currentTab = this.task;
            schedule.isOnline = !schedule.isOnline
            try {
                var releaseState = 0
                var releaseStateDesc = "下线"
                if(schedule.isOnline){
                    releaseState = 1
                    releaseStateDesc = "上线"
                }

                await this.$confirm(
                    `确定要${releaseStateDesc}任务 "${schedule.scheduleName}" 吗？此操作不可撤销。`,
                    '确认发布',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning',
                    }
                );

                const response = await schedulerApi.releaseSchedule({ scheduleName: schedule.scheduleName, releaseState });

                if (response.data && response.data.status === 'success') {
                    this.$message({
                        type: 'success',
                        message: '执行成功',
                    });
                } else {
                    this.$message.error('执行失败，请检查后再试');
                }
                this.fetchScheduleList()
            } catch (error) {
                if (error !== 'cancel') {
                    console.error("执行出错:", error);
                    this.$message.error('执行过程中发生错误');
                }
            }
        },
        async handleEditConfig(schedule) {

            const currentTab = this.task;
            currentTab.scheduleConfig.labelPosition = 'right',
            currentTab.scheduleConfig.system = "DolphinScheduler",
            currentTab.scheduleConfig.project = schedule.project,
            currentTab.scheduleConfig.taskNodeName = schedule.scheduleName,
            currentTab.scheduleConfig.taskType = (schedule.taskType === 1 ? 'shell' : 'other'),
            currentTab.scheduleConfig.priority = schedule.taskPriority,
            currentTab.scheduleConfig.retryTimes = schedule.failRetryTimes,
            currentTab.scheduleConfig.retryInterval = schedule.failRetryInterval,
            currentTab.scheduleConfig.beginTime = schedule.beginTime,
            currentTab.scheduleConfig.taskNodeNameSuffix = "",
            currentTab.scheduleConfig.period = schedule.period
            currentTab.scheduleConfig.dependency = schedule.dependency.map(dep => {
                var joinTypeDesc = "自动识别";
                if (dep.joinType == 2) {
                    joinTypeDesc = "人工维护"
                }
                return {
                    dependencyName: dep.preScheduleName,
                    joinTypeDesc: joinTypeDesc
                };
            });
            this.isEditable = false;

        },
        async handleDeleteConfig(schedule) {
            const currentTab = this.task;
            try {
                await this.$confirm(
                    `确定要删除任务 "${schedule.scheduleName}" 吗？此操作不可撤销。`,
                    '确认删除',
                    {
                        confirmButtonText: '确定',
                        cancelButtonText: '取消',
                        type: 'warning',
                    }
                );

                const response = await schedulerApi.deleteSchedule({ scheduleName: schedule.scheduleName });

                if (response.data && response.data.status === 'success') {
                    this.$message({
                        type: 'success',
                        message: '删除成功',
                    });
                } else {
                    this.$message.error('删除失败，请稍后再试');
                }
                this.fetchScheduleList()
            } catch (error) {
                if (error !== 'cancel') {
                    console.error("删除出错:", error);
                    this.$message.error('删除过程中发生错误');
                }
                // 如果是用户点击取消，不需要做任何处理
            }
        },
        reEdit() {
            this.fetchScheduleBaseInfo();
            this.isEditable = true;
        }
  }
};
</script>

<style scoped>
.schedule-config { width: 100%; min-height: 100%; margin: 0; padding: 24px 32px 40px; background: transparent; }
.schedule-page-header { display: flex; align-items: center; justify-content: space-between; gap: 20px; padding-bottom: 22px; border-bottom: 1px solid #e2e8f0; }
.schedule-page-actions { display: flex; gap: 10px; flex: 0 0 auto; }
.schedule-page-actions .el-button + .el-button { margin-left: 0; }
.schedule-title { display: flex; align-items: center; gap: 12px; }
.schedule-title-icon { width: 38px; height: 38px; display: grid; place-items: center; border-radius: 9px; color: #2563eb; background: #eff6ff; font-size: 19px; }
.schedule-title h3 { margin: 0; color: #1e293b; font-size: 18px; font-weight: 700; }
.schedule-title p { margin: 5px 0 0; color: #94a3b8; font-size: 12px; font-weight: 400; }
.schedule-section { padding: 22px 0 6px; border-bottom: 1px solid #e8edf4; }
.schedule-section-heading { display: flex; align-items: center; gap: 12px; margin-bottom: 16px; }
.section-index { display: grid; place-items: center; flex: 0 0 28px; height: 28px; color: #2563eb; background: #eff6ff; border-radius: 7px; font-size: 12px; font-weight: 700; }
.schedule-section-heading h4 { margin: 0; color: #1e293b; font-size: 15px; }
.schedule-section-heading p { margin: 3px 0 0; color: #94a3b8; font-size: 12px; }
.schedule-fields { padding: 0; }
.schedule-basic-fields { margin: 0; }
.schedule-name-field { display: flex; align-items: center; min-width: 0; gap: 7px; }
.schedule-name-field span { flex: 0 1 auto; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.schedule-name-field .el-input { flex: 1 1 100px; min-width: 100px; }
.schedule-config ::v-deep .el-form-item { margin-bottom: 16px; }
.schedule-config ::v-deep .el-form-item__label { color: #64748b; font-weight: 500; }
.schedule-config ::v-deep .el-input.is-disabled .el-input__inner { color: #64748b; background: #f8fafc; }
.schedule-dependency-section { margin: 0; padding: 22px 0; background: transparent; border-bottom: 1px solid #e8edf4; }
.dependency-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 18px; }
.dependency-header h3 { margin: 0; color: #1e293b; font-size: 16px; }
.dependency-header p { margin: 5px 0 0; color: #94a3b8; font-size: 12px; }
.dependency-header-actions { display: flex; flex: 0 0 auto; gap: 8px; }
.dependency-header-actions .el-button + .el-button { margin-left: 0; }
.schedule-dependency-section ::v-deep .el-table { border-radius: 6px; overflow: hidden; }
.dependency-empty { min-height: 112px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px; color: #94a3b8; border: 1px dashed #dbe5f0; border-radius: 6px; background: #f8fafc; line-height: 1.5; }
.dependency-empty i { color: #94a3b8; font-size: 22px; }
.dependency-empty small { color: #b0bac8; font-size: 12px; }
.schedule-dependency-actions { display: flex; align-items: center; justify-content: flex-end; gap: 14px; margin-top: 18px; padding-top: 14px; border-top: 1px solid #eef2f7; }
.dependency-hint { margin-right: auto; color: #94a3b8; font-size: 12px; }
.dependency-hint i { margin-right: 4px; color: #60a5fa; }
.schedule-online-section { margin-top: 0; padding: 22px 0; }
.schedule-list-empty { padding: 22px; color: #94a3b8; background: #f8fafc; border: 1px dashed #dbe5f0; border-radius: 6px; font-size: 13px; text-align: center; }
.schedule-online-section ::v-deep .el-divider__text { color: #334155; font-weight: 700; }
.schedule-online-section ::v-deep .el-descriptions { margin-top: 14px; margin-bottom: 12px; overflow: hidden; border-radius: 8px; }
.schedule-online-section ::v-deep .el-descriptions__title { color: #334155; font-size: 13px; }
@media (max-width: 800px) { .schedule-config { padding: 16px 12px; } .schedule-basic-fields > .el-col { padding-left: 10px !important; padding-right: 10px !important; } .schedule-config ::v-deep .el-form-item__label { width: 90px !important; } .schedule-config ::v-deep .el-form-item__content { margin-left: 90px !important; } }
</style>
