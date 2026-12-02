<!-- src/components/TaskManagerMain.vue -->
<template>
    <div class="task-manager-main">

        <div class="default-page" v-if="!isRealtimeDemo && editableTabs.length === 0">
            <div class="default-page-content">
                <span class="default-page-icon"><i class="el-icon-s-operation"></i></span>
                <h1>任务开发工作台</h1>
                <p class="default-page-description">从左侧任务目录选择一张表，开始编写 SQL 和管理任务配置。</p>
                <div class="default-page-options">
                    <div class="default-page-option">
                        <i class="el-icon-document"></i>
                        <div><strong>离线任务</strong><span>开发代码、管理版本和调度配置</span></div>
                    </div>
                    <div class="default-page-option">
                        <i class="el-icon-data-line"></i>
                        <div><strong>实时任务</strong><span>编写流式任务代码并配置运行参数</span></div>
                    </div>
                </div>
                <p class="default-page-tip"><i class="el-icon-info"></i> 在左侧展开任务目录；右键目录可新建任务</p>
            </div>
        </div>

        <section v-if="isRealtimeDemo" class="realtime-workbench">
            <el-tabs value="realtime-task" type="card" closable class="realtime-tabs" @tab-remove="closeRealtimeTask">
                <el-tab-pane :label="realtimeTask ? realtimeTask.taskName : activeTask" name="realtime-task">
                    <el-tabs v-model="realtimeActiveTab" class="indented-tab" :class="{ 'code-tab-active': realtimeActiveTab === 'realtime-develop' }" @tab-click="syncRealtimeConfig">
                        <el-tab-pane label="数据开发" name="realtime-develop">
                            <task-code-workspace
                                v-model="realtimeCode"
                                :version="realtimeSelectedVersion"
                                :versions="realtimeVersions"
                                :editor-options="editorOptions"
                                :read-only="realtimeReadOnly"
                                :busy="realtimeBusy"
                                :maximized="editorMaximized"
                                :can-edit="!!realtimeTask"
                                :can-save="!!realtimeTask && realtimeHasChanges"
                                :can-test="!!realtimeTask && !realtimeBusy && !!realtimeCode.trim()"
                                :can-publish="!!realtimeTask && !realtimeHasChanges && !realtimeBusy"
                                realtime
                                :status="realtimeStatus"
                                :execution-log="realtimeExecutionLog"
                                :execution-state="realtimeExecutionState"
                                allow-compare
                                @version-change="selectRealtimeVersion"
                                @toggle-edit="realtimeReadOnly = !realtimeReadOnly"
                                @save="saveRealtimeVersion"
                                @test="testRealtimeVersion"
                                @publish="realtimePublishDialog = true"
                                @compare="realtimeCompareVisible = true"
                                @toggle-maximize="toggleEditorMaximize"
                            />
                        </el-tab-pane>
                        <el-tab-pane label="实时配置" name="realtime-config">
                            <div class="schedule-config realtime-config-page">
                                <header class="schedule-page-header"><div class="schedule-title"><span class="schedule-title-icon"><i class="el-icon-setting"></i></span><div><h3>实时配置</h3><p>配置随当前代码版本保存；Source 与 Sink 的连接器定义在 SQL 中</p></div></div><el-button size="small" type="primary" :disabled="!realtimeTask || !realtimeHasChanges" :loading="realtimeBusy" @click="saveRealtimeVersion">保存版本</el-button></header>
                                <el-form label-width="140px" :model="realtimeConfig" size="small" class="form-layout">
                                    <section class="schedule-section"><div class="schedule-section-heading"><span class="section-index">01</span><div><h4>运行资源</h4><p>流任务并行度与检查点</p></div></div><el-row :gutter="20"><el-col :span="12"><el-form-item label="运行模式"><el-input value="流式运行" disabled /></el-form-item></el-col><el-col :span="12"><el-form-item label="并行度"><el-input-number v-model="realtimeConfig.parallelism" :min="1" :max="128" controls-position="right" style="width:100%" @change="applyRealtimeConfig" /></el-form-item></el-col><el-col :span="12"><el-form-item label="Checkpoint (秒)"><el-input-number v-model="realtimeConfig.checkpointInterval" :min="10" :max="3600" controls-position="right" style="width:100%" @change="applyRealtimeConfig" /></el-form-item></el-col></el-row></section>
                                    <section class="schedule-section"><div class="schedule-section-heading"><span class="section-index">02</span><div><h4>失败恢复</h4><p>重启策略写入当前脚本的引擎参数</p></div></div><el-row :gutter="20"><el-col :span="12"><el-form-item label="失败策略"><el-select v-model="realtimeConfig.restartStrategy" style="width:100%" @change="applyRealtimeConfig"><el-option label="固定间隔重启" value="fixed-delay" /><el-option label="失败后暂停" value="none" /></el-select></el-form-item></el-col></el-row></section>
                                </el-form>
                            </div>
                        </el-tab-pane>
                        <el-tab-pane label="测试用例" name="realtime-cases"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-cases' && realtimeTask" mode="cases" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="任务运维" name="realtime-runs"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-runs' && realtimeTask" mode="runs" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="DQC" name="realtime-dqc"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-dqc' && realtimeTask" mode="dqc" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="SLA" name="realtime-sla"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-sla' && realtimeTask" mode="sla" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                    </el-tabs>
                </el-tab-pane>
            </el-tabs>
            <task-version-compare-dialog v-model="realtimeCompareVisible" :task-name="realtimeTask ? realtimeTask.taskName : activeTask" :versions="realtimeVersions" :current-version="realtimeSelectedVersion" />
            <el-dialog title="发布实时任务" :visible.sync="realtimePublishDialog" width="420px"><el-input v-model="realtimePublishReason" type="textarea" :rows="3" placeholder="填写变更说明" /><span slot="footer"><el-button @click="realtimePublishDialog = false">取消</el-button><el-button type="primary" :loading="realtimeBusy" @click="publishRealtimeVersion">提交审核</el-button></span></el-dialog>
        </section>

        <el-tabs v-else-if="editableTabs.length > 0" v-model="editableTabsValue" type="card" closable @tab-remove="removeTab">
            <el-tab-pane v-for="(item, index) in editableTabs" :key="item.name" :label="item.title" :name="item.name">

                <el-tabs v-model="item.activeName" class="indented-tab" :class="{ 'code-tab-active': item.activeName === 'data-develop' }">
                    <el-tab-pane label="数据开发" name="data-develop">
                        <task-code-workspace
                            v-model="item.dataDevelop.codeArea"
                            :version="item.defaultVersion"
                            :versions="item.taskVersions"
                            :editor-options="editorOptions"
                            :read-only="item.dataDevelop.isCodeAreaReadOnly"
                            :maximized="editorMaximized && editableTabsValue === item.name"
                            :busy="item.dataDevelop.isExecuting"
                            :execution-log="item.dataDevelop.logArea"
                            :execution-state="item.dataDevelop.executionState"
                            :can-save="!item.dataDevelop.isCodeAreaReadOnly"
                            :can-test="!item.dataDevelop.isExecuting && !!item.dataDevelop.codeArea.trim()"
                            :can-publish="item.dataDevelop.codeArea === item.taskInfo.taskScript"
                            show-version-status
                            allow-compare
                            @version-change="handleVersionChange"
                            @toggle-edit="handleCodeAreaEdit"
                            @save="handleCodeAreaSave"
                            @test="handleExecute('test')"
                            @publish="showPublishDialog"
                            @compare="openVersionCompare(item)"
                            @toggle-maximize="toggleEditorMaximize"
                        />

                    </el-tab-pane>





                    <!-- 调度模块 -->
                    <el-tab-pane label="调度配置" name="schedule-config"><task-schedule-panel :task="item" :login-user="loginUser" :active="item.activeName === 'schedule-config'" /></el-tab-pane>

                    <el-tab-pane label="测试用例" name="test-cases"><task-workbench-panel v-if="item.activeName === 'test-cases'" mode="cases" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="任务运维" name="subtask-manager"><task-workbench-panel v-if="item.activeName === 'subtask-manager'" mode="runs" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="DQC" name="task-dqc"><task-workbench-panel v-if="item.activeName === 'task-dqc'" mode="dqc" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="SLA" name="task-sla"><task-workbench-panel v-if="item.activeName === 'task-sla'" mode="sla" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>


                </el-tabs>

            </el-tab-pane>

        </el-tabs>
        <el-dialog title="代码上线变更理由" :visible.sync="publishDialogVisible" width="30%">
            <el-form :model="publishForm"><el-form-item label="变更理由"><el-input v-model="publishForm.reason" type="textarea" rows="4" /></el-form-item></el-form>
            <div slot="footer" class="dialog-footer"><el-button @click="publishDialogVisible = false">取消</el-button><el-button type="primary" @click="handlePublish">确认</el-button></div>
        </el-dialog>
        <task-version-compare-dialog
            v-model="versionCompareVisible"
            :task-name="versionCompareTask ? versionCompareTask.taskInfo.taskName : ''"
            :versions="versionCompareTask ? versionCompareTask.taskVersions : []"
            :current-version="versionCompareTask ? versionCompareTask.defaultVersion : null"
        />
    </div>
</template>

<script>
import TaskCodeWorkspace from './TaskCodeWorkspace.vue';
import TaskVersionCompareDialog from './TaskVersionCompareDialog.vue';
import TaskWorkbenchPanel from './TaskWorkbenchPanel.vue';
import TaskSchedulePanel from './TaskSchedulePanel.vue';
import { developmentApi, reviewApi } from '../services/developmentApi';
import { parseRealtimeConfig, applyRealtimeConfig } from '../domain/realtimeConfig';
import { createOfflineTaskTab } from '../domain/taskWorkspace';

export default {
    name: 'TaskManagerMain',
    props: { selectedTask: { type: String, default: '' } },
    components: {
        TaskCodeWorkspace,
        TaskVersionCompareDialog,
        TaskWorkbenchPanel,
        TaskSchedulePanel,
    },
    data() {
        return {
            loginUser: "",
            activeTask: "",
            isRealtimeDemo: false,
            realtimeTask: null,
            realtimeVersions: [],
            realtimeSelectedVersion: null,
            realtimeActiveTab: 'realtime-develop',
            realtimeCode: '',
            realtimeReadOnly: true,
            realtimeBusy: false,
            realtimeStatus: '',
            realtimeExecutionLog: '',
            realtimeExecutionState: '',
            realtimeCompareVisible: false,
            realtimePublishDialog: false,
            realtimePublishReason: '',
            realtimeConfig: { checkpointInterval: null, parallelism: null, restartStrategy: '' },
            editableTabsValue: '',
            editableTabs: [],
            versionCompareVisible: false,
            versionCompareTask: null,
            publishDialogVisible: false,
            publishForm: {
                reason: ''
            },

            // dependency 
            editorOptions: {
                automaticLayout: true,      // 关键！启用自动布局
                scrollBeyondLastLine: false,
                minimap: { enabled: false },// 关闭缩略图节省空间
                fontSize: 13,
                lineHeight: 20,
                wordWrap: 'on',            // 自动换行
                wrappingIndent: 'indent',  // 换行缩进
                fixedOverflowWidgets: true,// 固定悬浮组件位置
                renderLineHighlight: 'all', // 高亮当前行
                lineNumbersMinChars: 3,    // 行号最小宽度
                scrollbar: {
                    verticalScrollbarSize: 8,
                    horizontalScrollbarSize: 8,
                    useShadows: false
                }
            },
            editorMaximized: false
        }
    },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
        window.addEventListener('keydown', this.handleEditorKeydown);
    },
    beforeDestroy() {
        window.removeEventListener('keydown', this.handleEditorKeydown);
    },
    watch: {
        selectedTask: {
          immediate: true,
          async handler(newActiveTask) {
            this.activeTask = newActiveTask;
            if (!newActiveTask) {
                this.isRealtimeDemo = false;
                return;
            }
            const currentTaskInfo = await this.getCurrentTaskInfo(newActiveTask);
            if (this.activeTask !== newActiveTask) return;
            if (!currentTaskInfo || !currentTaskInfo[0]) {
                this.$message.error('任务信息加载失败');
                return;
            }
            if (currentTaskInfo[0].taskType === 2) {
                this.isRealtimeDemo = true;
                this.loadRealtimeTask(currentTaskInfo);
                return;
            }
            this.isRealtimeDemo = false;
            let currentTab = this.editableTabs.find(tab => tab.title === this.activeTask);
            if (!currentTab) {
                this.addTab(this.activeTask, this.activeTask, currentTaskInfo);
                currentTab = this.editableTabs.find(tab => tab.title === this.activeTask);
            }
            this.editableTabsValue = currentTab.name;
          }
        }
    },
    methods: {
        closeRealtimeTask() {
            this.isRealtimeDemo = false;
            this.activeTask = '';
            this.realtimeTask = null;
            this.realtimeVersions = [];
            this.realtimeCode = '';
            this.realtimeStatus = '';
            this.realtimeExecutionLog = '';
            this.realtimeExecutionState = '';
            this.$router.push({ name: 'Workspace', params: { module: 'tasks' } });
        },
        toggleEditorMaximize() { this.editorMaximized = !this.editorMaximized; },
        handleEditorKeydown(event) { if (event.key === 'Escape' && this.editorMaximized) this.editorMaximized = false; },
        loadRealtimeTask([task, versions]) {
            this.realtimeTask = task;
            this.realtimeVersions = versions.caesarTaskVos || [];
            this.realtimeSelectedVersion = versions.currentVersion;
            this.realtimeCode = task.taskScript || '';
            this.realtimeReadOnly = true;
            this.realtimeStatus = '';
            this.realtimeExecutionLog = '';
            this.realtimeExecutionState = '';
            this.syncRealtimeConfig();
        },
        syncRealtimeConfig() {
            this.realtimeConfig = parseRealtimeConfig(this.realtimeCode);
        },
        applyRealtimeConfig() {
            this.realtimeCode = applyRealtimeConfig(this.realtimeCode, this.realtimeConfig);
        },
        async selectRealtimeVersion(version) {
            if (this.realtimeHasChanges) {
                try { await this.$confirm('切换版本会丢弃未保存的修改，继续吗？', '切换版本'); }
                catch (_) { this.realtimeSelectedVersion = this.realtimeTask.version; return; }
            }
            const selected = this.realtimeVersions.find(item => item.version === version);
            if (!selected) return;
            this.realtimeTask = selected;
            this.realtimeCode = selected.taskScript || '';
            this.realtimeReadOnly = true;
            this.realtimeStatus = '';
            this.realtimeExecutionLog = '';
            this.realtimeExecutionState = '';
            this.syncRealtimeConfig();
        },
        async saveRealtimeVersion() {
            if (!this.realtimeTask || !this.realtimeHasChanges) return;
            this.realtimeBusy = true;
            try {
                const task = this.realtimeTask;
                const updatedUser = await this.getUserIdFromUsername(this.loginUser);
                const response = await developmentApi.saveTask({
                    menuId: task.menuId, taskType: task.taskType, taskName: task.taskName,
                    datasourceInfo: task.datasourceInfo, engine: task.engine, groupId: task.groupId,
                    taskScript: this.realtimeCode, lastVersion: task.version,
                    createdUser: task.createdUser, updatedUser
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '保存失败');
                const version = Number(response.data.data.items);
                const versions = await this.getTaskVersions(task.taskName, version);
                const saved = await this.getCurrentTaskInfoWithVersion(task.taskName, version);
                if (!versions || !saved) throw new Error('版本刷新失败');
                this.loadRealtimeTask([saved, versions]);
                this.realtimeStatus = `版本 ${version} 已保存`;
                this.$message.success('版本已保存');
            } catch (error) { this.$message.error(error.message || '保存失败'); }
            finally { this.realtimeBusy = false; }
        },
        async testRealtimeVersion() {
            if (!this.realtimeTask || !this.realtimeCode.trim() || this.realtimeBusy) return;
            this.realtimeBusy = true;
            this.realtimeStatus = '';
            this.realtimeExecutionLog = '';
            this.realtimeExecutionState = '执行中';
            try {
                const response = await developmentApi.execute({
                    taskName: this.realtimeTask.taskName, version: this.realtimeTask.version,
                    environment: 'test', taskScript: this.realtimeCode
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '测试请求失败');
                const record = response.data.data.items;
                this.realtimeExecutionLog = record.taskLog || '';
                const succeeded = Number(record.isSuccess) === 1;
                this.realtimeExecutionState = succeeded ? '执行成功' : '执行失败';
            } catch (error) {
                this.realtimeExecutionState = '执行失败';
                this.realtimeExecutionLog = error.response && error.response.data && error.response.data.message || error.message || '测试请求失败';
            }
            finally { this.realtimeBusy = false; }
        },
        async publishRealtimeVersion() {
            if (!this.realtimePublishReason.trim()) { this.$message.warning('请填写变更说明'); return; }
            this.realtimeBusy = true;
            try {
                const response = await reviewApi.publish({
                    taskName: this.realtimeTask.taskName, version: this.realtimeTask.version,
                    submitUsername: this.loginUser, codeDesc: this.realtimePublishReason.trim()
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '发布失败');
                this.realtimePublishDialog = false;
                this.realtimePublishReason = '';
                this.realtimeStatus = '发布申请已提交审核';
                this.$message.success('发布申请已提交审核');
            } catch (error) { this.$message.error(error.message || '发布失败'); }
            finally { this.realtimeBusy = false; }
        },
        async getCurrentTaskInfo(taskName = this.activeTask) {
            try {
                const response = await developmentApi.getCurrentTaskInfo(taskName);
                if (response.data && response.data.status === 'success') {
                    const taskVersions = await this.getTaskVersions(taskName, -1)
                    return [response.data.data.items, taskVersions];
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        addTab(titleName, targetName, currentTaskInfo) {
            const taskObject = currentTaskInfo[0];
            const taskVersionsInfo = currentTaskInfo[1];
            this.editableTabs.push(createOfflineTaskTab(taskObject, taskVersionsInfo, titleName, targetName));
            this.editableTabsValue = targetName;
        },
        removeTab(targetName) {
            let tabs = this.editableTabs;
            let activeName = this.editableTabsValue;
            if (activeName === targetName) {
                tabs.forEach((tab, index) => {
                    if (tab.name === targetName) {
                        let nextTab = tabs[index + 1] || tabs[index - 1];
                        if (nextTab) {
                            activeName = nextTab.name;
                        }
                    }
                });
            }
            this.editableTabsValue = activeName;
            this.editableTabs = tabs.filter(tab => tab.name !== targetName);
            const nextTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            this.activeTask = nextTab ? nextTab.title : '';
            this.$router.push({ name: 'Workspace', params: { module: 'tasks', selection: nextTab ? nextTab.title : undefined } });
        },
        handleCodeAreaEdit() {
            // 找到当前激活的标签页对应的项
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            if (currentTab) {
                // 取反 isCodeAreaReadOnly 属性
                currentTab.dataDevelop.isCodeAreaReadOnly = !currentTab.dataDevelop.isCodeAreaReadOnly;
                if (currentTab.dataDevelop.isCodeAreaReadOnly) {
                    currentTab.editName = '只读';
                } else {
                    currentTab.editName = '编辑';
                }
            }
        },
        async handleCodeAreaSave() { // 计划增加-版本控制逻辑
            // 找到当前激活的标签页对应的项
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            const taskInfo = currentTab.taskInfo;
            const code = currentTab.dataDevelop.codeArea;
            this.activeTask = taskInfo.taskName;
            // 调用后端插入数据 
            try {
                const updateUser = await this.getUserIdFromUsername(this.loginUser);
                const response = await developmentApi.saveTask({
                    menuId: taskInfo.menuId,
                    taskType: taskInfo.taskType,
                    taskName: taskInfo.taskName,
                    datasourceInfo: taskInfo.datasourceInfo,
                    engine: taskInfo.engine,
                    groupId: taskInfo.groupId,
                    taskScript: code,
                    lastVersion: taskInfo.version,
                    createdUser: taskInfo.createdUser,
                    updatedUser: updateUser,
                    createTime: taskInfo.createTime
                });
                if (response.data && response.data.status === 'success') {
                    const taskVersions = await this.getTaskVersions(this.activeTask, response.data.data.items);
                    const getTaskInfo = await this.getCurrentTaskInfoWithVersion(this.activeTask, taskVersions.currentVersion)
                    currentTab.taskInfo = getTaskInfo;
                    currentTab.taskVersionsInfo = taskVersions;
                    currentTab.taskVersions = taskVersions.caesarTaskVos;
                    currentTab.defaultVersion = taskVersions.currentVersion;
                }
                if (response.data.status === 'fail') {
                    alert(response.data.message);
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async getUserIdFromUsername(userName) {
            const response = await developmentApi.getUserId(userName);
            if (response.data && response.data.status === 'success') {
                return response.data.data.items;
            }
        },
        async getCurrentTaskInfoWithVersion(taskName, version) {
            try {
                const response = await developmentApi.getCurrentTaskInfoWithVersion(taskName, version);
                if (response.data && response.data.status === 'success') {
                    return response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async getTaskVersions(taskName, currentVersion) {
            try {
                const response = await developmentApi.getTaskVersions(taskName, currentVersion);
                if (response.data && response.data.status === 'success') {
                    return response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        handleVersionChange(selectedVersion) {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            const selectedVersionData = currentTab.taskVersions.find(ele => ele.version === selectedVersion);
            currentTab.dataDevelop.codeArea = selectedVersionData.taskScript;
            currentTab.defaultVersion = selectedVersionData.version;
            currentTab.taskInfo = selectedVersionData;
        },
        openVersionCompare(item) {
            const versions = (item.taskVersions || []).slice().sort((a, b) => Number(a.version) - Number(b.version));
            if (versions.length < 2) return this.$message.info('至少需要两个已保存版本才能进行比对');
            this.versionCompareTask = item;
            this.versionCompareVisible = true;
        },
        changeTextarea(code) {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            currentTab.dataDevelop.codeArea = code
        },
        async handleExecute(environment) {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            if (!currentTab || currentTab.dataDevelop.isExecuting) return;
            const workspace = currentTab.dataDevelop;
            workspace.isExecuting = true;
            workspace.executionState = '执行中';
            workspace.logArea = '';
            await this.$nextTick();
            try {
                const response = await developmentApi.execute({
                    taskName: currentTab.taskInfo.taskName,
                    version: currentTab.taskInfo.version,
                    environment,
                    taskScript: workspace.codeArea
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '测试请求失败');
                const record = response.data.data.items;
                workspace.logArea = record.taskLog || '';
                const succeeded = Number(record.isSuccess) === 1;
                workspace.executionState = succeeded ? '执行成功' : '执行失败';
            } catch (error) {
                workspace.executionState = '执行失败';
                workspace.logArea = error.response && error.response.data && error.response.data.message || error.message || '测试请求失败';
            } finally {
                workspace.isExecuting = false;
            }
        },
        showPublishDialog() {
            this.publishDialogVisible = true;
        },
        async handlePublish() {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            if (!this.publishForm.reason.trim()) { this.$message.warning('请填写变更理由'); return; }
            try {
                const response = await reviewApi.publish({
                    version: currentTab.taskInfo.version,
                    taskName: currentTab.taskInfo.taskName,
                    submitUsername: this.loginUser,
                    codeDesc: this.publishForm.reason.trim()
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '发布申请失败');
                this.$message.success('发布申请已提交审核');
                this.publishDialogVisible = false;
                this.publishForm.reason = '';
            } catch (error) {
                this.$message.error(error.message || '发布申请失败');
            }
        },


        // ---------------------------------------------------------------------------------------------------------------
        // 调度模块方法定义 -------------------------------------------------------------------------------------------------
        // ---------------------------------------------------------------------------------------------------------------
        // 调度模块方法定义
        // ---------------------------------------------------------------------------------------------------------------
        // 调度模块方法定义结束 ---------------------------------------------------------------------------------------------
        // ---------------------------------------------------------------------------------------------------------------
    },
    computed: {
        realtimeHasChanges() { return !!this.realtimeTask && this.realtimeCode !== (this.realtimeTask.taskScript || ''); }
    }
}
</script>


<style scoped>
.task-manager-main {
    width: 100%;
    height: 100%;
    min-height: 0;
    padding: 0 16px;
    box-sizing: border-box;
}
.task-manager-main > .el-tabs { height: 100%; display: flex; flex-direction: column; }
.task-manager-main > .el-tabs ::v-deep > .el-tabs__header { margin-bottom: 0; }
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content { flex: 1; min-height: 0; overflow: auto; }
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content > .el-tab-pane { min-height: 100%; }
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content > .el-tab-pane > .el-tabs { width: 100%; }
.indented-tab { width: 100%; min-height: 100%; }
.indented-tab ::v-deep > .el-tabs__header { margin-bottom: 0; }
.indented-tab ::v-deep > .el-tabs__content { min-height: 0; padding-top: 0; box-sizing: border-box; }


.indented-tab {
    margin-left: 0;
}

.versionTitle {
    font-family: "PingFang SC";
    font-size: 16px;
}

.default-page {
    width: 100%;
    height: 100%;
    min-height: 0;
    display: flex;
    justify-content: center;
    align-items: center;
}
.default-page-content { width: min(540px, 100%); padding: 24px 16px; box-sizing: border-box; }
.default-page-icon { width: 48px; height: 48px; display: grid; place-items: center; margin-bottom: 20px; color: #2563eb; background: #eaf2ff; border-radius: 12px; font-size: 23px; }
.default-page h1 { margin: 0 0 8px; color: #1e293b; font-size: 24px; font-weight: 650; }
.default-page-description { margin: 0; color: #64748b; font-size: 14px; line-height: 1.7; }
.default-page-options { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; margin-top: 28px; }
.default-page-option { display: flex; align-items: flex-start; gap: 12px; min-width: 0; padding: 16px; background: #fff; border: 1px solid #e2e8f0; border-radius: 8px; }
.default-page-option > i { flex: 0 0 auto; margin-top: 1px; color: #3b82f6; font-size: 18px; }
.default-page-option strong, .default-page-option span { display: block; }
.default-page-option strong { margin-bottom: 5px; color: #334155; font-size: 14px; font-weight: 600; }
.default-page-option span { color: #94a3b8; font-size: 12px; line-height: 1.5; }
.default-page-tip { margin: 18px 0 0; color: #94a3b8; font-size: 12px; line-height: 1.5; }
.default-page-tip i { margin-right: 5px; }
@media (max-width: 600px) { .default-page-options { grid-template-columns: 1fr; } }

.realtime-workbench { width: 100%; }
.realtime-tabs { width: 100%; min-height: 100%; background: transparent; border: 0; border-radius: 0; box-shadow: none; }
.realtime-tabs ::v-deep > .el-tabs__content, .realtime-tabs ::v-deep > .el-tabs__content > .el-tab-pane, .realtime-tabs .indented-tab { width: 100%; box-sizing: border-box; }
.realtime-tabs::v-deep .el-tabs__header { margin-bottom: 0; }
.realtime-tabs ::v-deep > .el-tabs__content { padding-top: 0; }
.realtime-tabs .indented-tab ::v-deep > .el-tabs__content { padding-top: 0; }
.realtime-config-page { min-height: 420px; padding: 18px 20px; background: transparent; }
.task-manager-main,.task-manager-main > .el-tabs,.realtime-workbench,.realtime-tabs,.indented-tab{min-height:0;height:100%}
.realtime-tabs{display:flex;flex-direction:column}
.indented-tab{display:flex;flex-direction:column}
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content{flex:1 1 0%;height:auto;min-height:0;display:flex;flex-direction:column;overflow:hidden}
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content > .el-tab-pane{height:100%;min-height:0;flex:1 1 auto;display:flex;flex-direction:column}
.task-manager-main > .el-tabs ::v-deep > .el-tabs__content > .el-tab-pane > .el-tabs{height:100%;min-height:0;flex:1 1 auto;display:flex;flex-direction:column}
.indented-tab ::v-deep > .el-tabs__content{flex:1 1 0%;height:auto;min-height:0;overflow:auto}
.indented-tab ::v-deep > .el-tabs__content > .el-tab-pane{height:100%;min-height:0}
.indented-tab.code-tab-active ::v-deep > .el-tabs__content{overflow:hidden}
.realtime-tabs ::v-deep > .el-tabs__content{flex:1 1 0%;height:auto;min-height:0;display:flex;flex-direction:column;overflow:hidden}
.realtime-tabs ::v-deep > .el-tabs__content > .el-tab-pane{height:100%;min-height:0;flex:1 1 auto;display:flex;flex-direction:column}
.realtime-tabs .indented-tab{display:flex;flex-direction:column}
.realtime-tabs .indented-tab ::v-deep > .el-tabs__content{flex:1 1 0%;height:auto;min-height:0;overflow:hidden}
</style>
