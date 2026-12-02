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
                        <div><strong>实时任务</strong><span>开发 Flink SQL、配置实时运行参数</span></div>
                    </div>
                </div>
                <p class="default-page-tip"><i class="el-icon-info"></i> 在左侧展开任务目录；右键目录可新建任务</p>
            </div>
        </div>

        <section v-if="isRealtimeDemo" class="realtime-workbench">
            <el-tabs value="realtime-task" type="card" closable class="realtime-tabs" @tab-remove="closeRealtimeTask">
                <el-tab-pane :label="realtimeTask ? realtimeTask.taskName : activeTask" name="realtime-task">
                    <el-tabs v-model="realtimeActiveTab" class="indented-tab" @tab-click="syncRealtimeConfig">
                        <el-tab-pane label="数据开发" name="realtime-develop">
                            <section class="develop-workspace" :class="{ 'develop-workspace-maximized': editorMaximized }">
                                <div class="main-code-editor-menu develop-toolbar realtime-toolbar">
                                    <span class="main-code-editor-menu-left"><span class="develop-field-label">版本</span><el-select v-model="realtimeSelectedVersion" size="mini" class="develop-version-select" :disabled="!realtimeTask || realtimeBusy" @change="selectRealtimeVersion"><el-option v-for="version in realtimeVersions" :key="version.version" :label="String(version.version)" :value="version.version" /></el-select><el-tag size="mini" type="info">Flink SQL</el-tag></span>
                                    <span class="main-code-editor-menu-right">
                                        <el-button size="mini" plain :disabled="!realtimeTask || realtimeBusy" @click="realtimeReadOnly = !realtimeReadOnly">{{ realtimeReadOnly ? '开始编辑' : '结束编辑' }}</el-button>
                                        <el-button size="mini" type="primary" plain :loading="realtimeBusy" :disabled="!realtimeTask || !realtimeHasChanges" @click="saveRealtimeVersion">保存</el-button>
                                        <el-button size="mini" type="primary" plain :loading="realtimeBusy" :disabled="!realtimeTask || realtimeHasChanges" @click="testRealtimeVersion">测试</el-button>
                                        <el-button size="mini" type="primary" plain :disabled="!realtimeTask || realtimeHasChanges || realtimeBusy" @click="realtimePublishDialog = true">发布</el-button>
                                    </span>
                                </div>
                                <div v-if="realtimeStatus" class="realtime-status">{{ realtimeStatus }}</div>
                                <div class="main-code-editor-area develop-editor-area realtime-editor-area">
                                    <button class="editor-maximize-icon" type="button" :aria-label="editorMaximized ? '退出最大化' : '最大化代码编辑区'" @click="toggleEditorMaximize"><i :class="editorMaximized ? 'el-icon-close' : 'el-icon-full-screen'"></i></button>
                                    <monaco-editor v-model="realtimeCode" language="sql" theme="vs" :options="editorOptions" :readOnly="realtimeReadOnly" />
                                </div>
                            </section>
                        </el-tab-pane>
                        <el-tab-pane label="实时配置" name="realtime-config">
                            <div class="schedule-config realtime-config-page">
                                <header class="schedule-page-header"><div class="schedule-title"><span class="schedule-title-icon"><i class="el-icon-setting"></i></span><div><h3>实时配置</h3><p>配置随当前代码版本保存；Source 与 Sink 的连接器定义在 SQL 中</p></div></div><el-button size="small" type="primary" :disabled="!realtimeTask || !realtimeHasChanges" :loading="realtimeBusy" @click="saveRealtimeVersion">保存版本</el-button></header>
                                <el-form label-width="140px" :model="realtimeConfig" size="small" class="form-layout">
                                    <section class="schedule-section"><div class="schedule-section-heading"><span class="section-index">01</span><div><h4>运行资源</h4><p>流任务并行度与检查点</p></div></div><el-row :gutter="20"><el-col :span="12"><el-form-item label="执行引擎"><el-input value="Flink SQL" disabled /></el-form-item></el-col><el-col :span="12"><el-form-item label="运行模式"><el-input value="Streaming" disabled /></el-form-item></el-col><el-col :span="12"><el-form-item label="并行度"><el-input-number v-model="realtimeConfig.parallelism" :min="1" :max="128" controls-position="right" style="width:100%" @change="applyRealtimeConfig" /></el-form-item></el-col><el-col :span="12"><el-form-item label="Checkpoint (秒)"><el-input-number v-model="realtimeConfig.checkpointInterval" :min="10" :max="3600" controls-position="right" style="width:100%" @change="applyRealtimeConfig" /></el-form-item></el-col></el-row></section>
                                    <section class="schedule-section"><div class="schedule-section-heading"><span class="section-index">02</span><div><h4>失败恢复</h4><p>重启策略写入当前脚本的引擎参数</p></div></div><el-row :gutter="20"><el-col :span="12"><el-form-item label="失败策略"><el-select v-model="realtimeConfig.restartStrategy" style="width:100%" @change="applyRealtimeConfig"><el-option label="固定间隔重启" value="fixed-delay" /><el-option label="失败后暂停" value="none" /></el-select></el-form-item></el-col></el-row></section>
                                </el-form>
                            </div>
                        </el-tab-pane>
                        <el-tab-pane label="测试用例" name="realtime-cases"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-cases' && realtimeTask" mode="cases" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="任务管理" name="realtime-runs"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-runs' && realtimeTask" mode="runs" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="DQC" name="realtime-dqc"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-dqc' && realtimeTask" mode="dqc" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                        <el-tab-pane label="SLA" name="realtime-sla"><task-workbench-panel v-if="realtimeActiveTab === 'realtime-sla' && realtimeTask" mode="sla" :task-name="realtimeTask.taskName" :version="realtimeTask.version" realtime /></el-tab-pane>
                    </el-tabs>
                </el-tab-pane>
            </el-tabs>
            <el-dialog title="发布实时任务" :visible.sync="realtimePublishDialog" width="420px"><el-input v-model="realtimePublishReason" type="textarea" :rows="3" placeholder="填写变更说明" /><span slot="footer"><el-button @click="realtimePublishDialog = false">取消</el-button><el-button type="primary" :loading="realtimeBusy" @click="publishRealtimeVersion">提交审核</el-button></span></el-dialog>
        </section>

        <el-tabs v-else-if="editableTabs.length > 0" v-model="editableTabsValue" type="card" closable @tab-remove="removeTab" @tab-click="clickTab(editableTabsValue)">
            <el-tab-pane v-for="(item, index) in editableTabs" :key="item.name" :label="item.title" :name="item.name">

                <el-tabs v-model="item.activeName" class="indented-tab" @tab-click="handleSencodTabClick">
                    <el-tab-pane label="数据开发" name="data-develop">
                        <section class="develop-workspace" :class="{ 'develop-workspace-maximized': editorMaximized && editableTabsValue === item.name }">
                        <div class="main-code-editor-menu develop-toolbar">
                            <span class="main-code-editor-menu-left">
                                <span class="develop-field-label">版本</span>
                                <el-select v-model="item.defaultVersion" placeholder="选择版本" size="mini" class="develop-version-select" @change="handleVersionChange">
                                    <el-option v-for="ele in item.taskVersions" :key="ele.version" :label="ele.version" :value="ele.version">
                                        <span>{{ ele.version }}</span><span class="version-option-meta">{{ ele.isOnline === 1 ? '当前版本' : ele.isReleased === 1 ? '已发布' : '草稿' }}</span>
                                    </el-option>
                                </el-select>
                                <el-button size="mini" plain icon="el-icon-sort" :disabled="!item.taskVersions || item.taskVersions.length < 2" @click="openVersionCompare(item)">版本比对</el-button>
                            </span>

                            <span class="main-code-editor-menu-right">
                                <el-button size="mini" plain @click="handleCodeAreaEdit">{{ item.dataDevelop.isCodeAreaReadOnly ? '开始编辑' : '结束编辑' }}</el-button>
                                <el-button type="primary" size="mini" plain :disabled="item.dataDevelop.isCodeAreaReadOnly" @click="handleCodeAreaSave">保存</el-button>
                                <el-button type="primary" size="mini" plain :disabled="item.dataDevelop.codeArea !== item.taskInfo.taskScript" @click="handleExecute('test')">测试</el-button>

                                <div class="develop-dialog-host">
                                    <el-dialog :visible.sync="dialogVisible" title="测试任务">
                                        <el-form :model="form">
                                            <el-form-item label="回刷周期">
                                                <el-select v-model="form.period" placeholder="请选择回刷周期">
                                                    <el-option label="按日" value="day"></el-option>
                                                    <el-option label="按月" value="month"></el-option>
                                                </el-select>
                                            </el-form-item>
                                            <el-form-item label="开始日期">
                                                <el-date-picker v-model="form.startDate" type="date"
                                                    placeholder="选择开始日期"></el-date-picker>
                                            </el-form-item>
                                            <el-form-item label="结束日期">
                                                <el-date-picker v-model="form.endDate" type="date"
                                                    placeholder="选择结束日期"></el-date-picker>
                                            </el-form-item>
                                        </el-form>
                                        <div slot="footer" class="dialog-footer">
                                            <el-button @click="dialogVisible = false">取消</el-button>
                                            <el-button type="primary" @click="submitRefresh">开始测试</el-button>
                                        </div>
                                    </el-dialog>
                                </div>

                                <div class="develop-dialog-host">
                                    <!-- 发布按钮 -->
                                    <el-button type="primary" size="mini" plain :disabled="item.dataDevelop.codeArea !== item.taskInfo.taskScript"
                                        @click="showPublishDialog">发布</el-button>

                                    <!-- 弹出框 -->
                                    <el-dialog title="代码上线变更理由" :visible.sync="publishDialogVisible" width="30%">
                                        <el-form :model="publishForm">
                                            <el-form-item label="变更理由">
                                                <el-input type="textarea" v-model="publishForm.reason"
                                                    rows="4"></el-input>
                                            </el-form-item>
                                        </el-form>
                                        <div slot="footer" class="dialog-footer">
                                            <el-button @click="publishDialogVisible = false">取消</el-button>
                                            <el-button type="primary" @click="handlePublish">确认</el-button>
                                        </div>
                                    </el-dialog>
                                </div>
                            </span>
                        </div>


                        <div class="main-code-editor-area develop-editor-area">
                            <button class="editor-maximize-icon" type="button" :aria-label="editorMaximized ? '退出最大化' : '最大化代码编辑区'" :title="editorMaximized ? '退出最大化 (Esc)' : '最大化代码编辑区'" @click="toggleEditorMaximize">
                                <i :class="editorMaximized ? 'el-icon-close' : 'el-icon-full-screen'"></i>
                            </button>
                            <monaco-editor v-model="item.dataDevelop.codeArea" language="sql" theme="vs"
                                :options="editorOptions" :readOnly="item.dataDevelop.isCodeAreaReadOnly" />
                        </div>
                        </section>

                        <!-- <div v-show="item.dataDevelop.isVisibleLogging" style="margin-top: 10px;">
                            <span>
                                执行日志
                            </span>
                            <el-input type="textarea" size="small" :autosize="{ minRows: 20 }"
                                v-model="item.dataDevelop.logArea" readonly>
                            </el-input>
                        </div> -->

                    </el-tab-pane>





                    <!-- 调度模块 -->
                    <el-tab-pane label="调度配置" name="schedule-config">
                        <div class="schedule-config">
                            <el-form :label-position="item.scheduleConfig.labelPosition" label-width="100px" :model="item.scheduleConfig" size="mini" class="form-layout">
                                <header class="schedule-page-header">
                                    <div class="schedule-title"><span class="schedule-title-icon"><i class="el-icon-time"></i></span><div><h3>调度配置</h3><p>{{ item.title }} · 离线任务</p></div></div>
                                    <div class="schedule-page-actions"><el-button size="small" @click="reEdit">重置</el-button><el-button size="small" type="primary" @click="confirmSaveTaskDependency">保存调度配置</el-button></div>
                                </header>

                                <section class="schedule-section">
                                    <div class="schedule-section-heading"><span class="section-index">01</span><div><h4>基础信息</h4><p>确认调度所属项目与任务类型</p></div></div>
                                <el-row :gutter="20" class="schedule-fields schedule-basic-fields">
                                    <el-col :span="12">
                                        <el-form-item label="调度项目">
                                            <el-input v-model="item.scheduleConfig.project" disabled></el-input>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="任务类型">
                                            <el-input v-model="item.scheduleConfig.taskType" disabled></el-input>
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
                                                <span>{{ item.scheduleConfig.taskNodeName }}</span>
                                                <el-input v-model="item.scheduleConfig.taskNodeNameSuffix"
                                                    :disabled="!isEditable" placeholder="可选后缀">
                                                </el-input>
                                            </div>
                                        </el-form-item>
                                    </el-col>

                                    <el-col :span="12">
                                        <el-form-item label="优先级">
                                            <el-select v-model="item.scheduleConfig.priority" placeholder="请选择优先级"
                                                style="width: 100%">
                                                <el-option label="低" value="lower"></el-option>
                                                <el-option label="中" value="medium"></el-option>
                                                <el-option label="高" value="higher"></el-option>
                                            </el-select>
                                        </el-form-item>
                                    </el-col>
                                </el-row>
                                <el-row :gutter="20" class="schedule-fields schedule-cycle-fields">
                                    <el-col :span="12">
                                        <el-form-item label="调度周期">
                                            <el-select v-model="item.scheduleConfig.period" placeholder="请选择调度周期" style="width: 100%"><el-option label="每天" value="day" /></el-select>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12"><el-form-item label="开始时间"><el-input v-model="item.scheduleConfig.beginTime" disabled /></el-form-item></el-col>
                                </el-row>
                                </section>
                                <section class="schedule-section">
                                    <div class="schedule-section-heading"><span class="section-index">03</span><div><h4>失败重试</h4><p>任务失败后的自动恢复策略</p></div></div>
                                <el-row :gutter="20" class="schedule-fields">
                                    <el-col :span="12">
                                        <el-form-item label="重试间隔">
                                            <el-input-number v-model="item.scheduleConfig.retryInterval" :min="1"
                                                :max="30" :step="1" :value="1" label="重试间隔" style="width: 100%"
                                                controls-position="right" class="align-left">
                                            </el-input-number>
                                        </el-form-item>
                                    </el-col>
                                    <el-col :span="12">
                                        <el-form-item label="重试次数">
                                            <el-input-number v-model="item.scheduleConfig.retryTimes" :min="0" :max="5"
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

                                    <div v-if="!item.scheduleConfig.dependency.length" class="dependency-empty"><i class="el-icon-link"></i><span>暂无依赖任务</span><small>可点击“依赖识别”自动分析，或手动添加上游任务</small></div>

                                    <el-table v-else :data="item.scheduleConfig.dependency" style="width: 100%">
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
                                            <el-button type="primary" @click="saveDependency">{{ isEditMode ? '保存' :
                                                '添加' }}</el-button>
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
                                    <div v-if="!item.scheduleList.length" class="schedule-list-empty">暂无调度实例，保存配置后可在这里管理上线状态</div>

                                    <el-descriptions v-for="(schedule, index) in item.scheduleList" :key="index" :title="'调度名称: ' + schedule.scheduleName + ' ;  状态: ' + (schedule.isOnline ? '在线运行' : '下线状态')" :border="true">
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
                    </el-tab-pane>


                    <el-tab-pane label="测试用例" name="test-cases"><task-workbench-panel v-if="item.activeName === 'test-cases'" mode="cases" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="任务管理" name="subtask-manager"><task-workbench-panel v-if="item.activeName === 'subtask-manager'" mode="runs" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="DQC" name="task-dqc"><task-workbench-panel v-if="item.activeName === 'task-dqc'" mode="dqc" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>
                    <el-tab-pane label="SLA" name="task-sla"><task-workbench-panel v-if="item.activeName === 'task-sla'" mode="sla" :task-name="item.taskInfo.taskName" :version="item.taskInfo.version" /></el-tab-pane>


                </el-tabs>

            </el-tab-pane>

        </el-tabs>
        <el-dialog title="版本比对" :visible.sync="versionCompareVisible" width="94%" top="3vh" custom-class="task-version-compare-dialog" append-to-body>
            <div class="version-compare-content" v-if="versionCompareTask">
                <div class="version-compare-selectors">
                    <el-form inline size="small" class="version-compare-form">
                        <el-form-item label="基准版本"><el-select v-model="compareOldVersion" @change="loadVersionCompare"><el-option v-for="version in versionCompareTask.taskVersions" :key="'old-' + version.version" :label="'版本 ' + version.version" :value="version.version" :disabled="String(version.version) === String(compareNewVersion)" /></el-select></el-form-item>
                        <i class="el-icon-right compare-direction"></i>
                        <el-form-item label="对比版本"><el-select v-model="compareNewVersion" @change="loadVersionCompare"><el-option v-for="version in versionCompareTask.taskVersions" :key="'new-' + version.version" :label="'版本 ' + version.version" :value="version.version" :disabled="String(version.version) === String(compareOldVersion)" /></el-select></el-form-item>
                    </el-form>
                    <span class="version-compare-task">{{ versionCompareTask.taskInfo.taskName }}</span>
                </div>
                <code-compare v-if="compareOldCode !== null && compareNewCode !== null" :key="compareOldVersion + '-' + compareNewVersion" :old-value="compareOldCode" :new-value="compareNewCode" :old-version="compareOldVersion" :new-version="compareNewVersion" old-label="基准版本" new-label="对比版本" language="sql" class="task-version-diff" />
                <el-empty v-else description="正在加载版本代码" :image-size="64" />
            </div>
        </el-dialog>
    </div>
</template>

<script>
import CodeEditor from '../../common/CodeEditor.vue';
import { EventBus } from '../../common/event-bus';
import moment from 'moment-timezone';
import { MessageBox, Message } from 'element-ui';
import MonacoEditor from '../../common/MonacoEditor.vue';
import TaskWorkbenchPanel from './TaskWorkbenchPanel.vue';
import CodeCompare from '../../common/CodeCompare.vue';

export default {
    name: 'TaskManagerMain',
    components: {
        CodeEditor,
        MonacoEditor,
        TaskWorkbenchPanel,
        CodeCompare
    },
    data() {
        return {
            loginUser: "",
            selectedTasks: [],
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
            realtimePublishDialog: false,
            realtimePublishReason: '',
            realtimeConfig: { checkpointInterval: 60, parallelism: 2, restartStrategy: 'fixed-delay' },
            activeTabs: [],
            editableTabsValue: '1',
            editableTabs: [],
            tabIndex: 1,
            currentSelectedTab: {},
            versionCompareVisible: false,
            versionCompareTask: null,
            compareOldVersion: null,
            compareNewVersion: null,
            compareOldCode: null,
            compareNewCode: null,
            environment: '',
            dialogVisible: false,
            form: {
                period: '',
                startDate: '',
                endDate: ''
            },
            publishDialogVisible: false,
            publishForm: {
                reason: ''
            },

            // dependency 
            updateDialogVisible: false,
            currentDependency: {
                dependencyName: '',
                joinTypeDesc: '人工维护'
            },
            isEditMode: false,
            dependencyToDelete: null,
            isEditable: true,
            deleteDialogVisible: false,
            pickerOptions: {
                // 你可以根据需求添加更多选项
                selectableRange: '00:00:00 - 23:59:59', // 可选时间范围
            },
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
    created() {
        this._handleLoginUser = data => {
            this.loginUser = sessionStorage.getItem('loginUser');
        };
        this._handleActiveTask = data => {
            this.activeTask = data;
        };
        this._handleSelectedTasks = data => {
            this.selectedTasks = data;
        };
        EventBus.$on('login-user', this._handleLoginUser);
        EventBus.$on('tasks-activeTask', this._handleActiveTask);
        EventBus.$on('tasks-selectedTasks', this._handleSelectedTasks);
    },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
        window.addEventListener('keydown', this.handleEditorKeydown);
    },
    beforeDestroy() {
        window.removeEventListener('keydown', this.handleEditorKeydown);
        EventBus.$off('login-user', this._handleLoginUser);
        EventBus.$off('tasks-activeTask', this._handleActiveTask);
        EventBus.$off('tasks-selectedTasks', this._handleSelectedTasks);
    },
    watch: {
        async activeTask(newActiveTask) {
            this.activeTask = newActiveTask;
            if (!newActiveTask) return;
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
            const index = this.selectedTasks.indexOf(this.activeTask);
            const flag = this.activeTabs.indexOf(index + '');
            if (flag === -1) {
                this.addTab(this.activeTask, index + '', currentTaskInfo)
                this.activeTabs.push(index + '')
            }
            const currentTab = this.editableTabs.find(tab => tab.title === this.activeTask);
            this.editableTabsValue = currentTab.name;
        },
        selectedTasks(newSelectedTasks) {
            this.selectedTasks = newSelectedTasks;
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
            this.syncRealtimeConfig();
        },
        syncRealtimeConfig() {
            const read = (key, fallback) => {
                const line = this.realtimeCode.split('\n').find(text => text.trim().startsWith(`set ${key} =`));
                return line ? line.split('=')[1].replace(';', '').trim() : fallback;
            };
            this.realtimeConfig = {
                parallelism: Number(read('parallelism.default', '2')) || 2,
                checkpointInterval: parseInt(read('execution.checkpointing.interval', '60s'), 10) || 60,
                restartStrategy: read('restart-strategy.type', 'fixed-delay')
            };
        },
        applyRealtimeConfig() {
            const values = {
                'execution.mode': 'stream',
                'parallelism.default': this.realtimeConfig.parallelism,
                'execution.checkpointing.interval': `${this.realtimeConfig.checkpointInterval}s`,
                'restart-strategy.type': this.realtimeConfig.restartStrategy
            };
            let code = this.realtimeCode;
            Object.keys(values).forEach(key => {
                const replacement = `set ${key} = ${values[key]};`;
                const lines = code.split('\n');
                const index = lines.findIndex(line => line.trim().startsWith(`set ${key} =`));
                if (index >= 0) lines[index] = replacement;
                else {
                    const header = lines.findIndex(line => line.trim() === '## 引擎参数');
                    if (header >= 0) lines.splice(header + 1, 0, replacement);
                }
                code = lines.join('\n');
            });
            this.realtimeCode = code;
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
            this.syncRealtimeConfig();
        },
        async saveRealtimeVersion() {
            if (!this.realtimeTask || !this.realtimeHasChanges) return;
            this.realtimeBusy = true;
            try {
                const task = this.realtimeTask;
                const updatedUser = await this.getUserIdFromUsername(this.loginUser);
                const response = await this.$axios.post('/develop/saveTask', {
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
            if (!this.realtimeTask || this.realtimeHasChanges) return;
            this.realtimeBusy = true;
            this.realtimeStatus = '正在测试已保存的版本…';
            try {
                const response = await this.$axios.post('/develop/execute', {
                    taskName: this.realtimeTask.taskName, version: this.realtimeTask.version, environment: 'test'
                });
                if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '测试失败');
                this.realtimeStatus = `版本 ${this.realtimeTask.version} 测试通过`;
                this.$message.success('测试通过');
            } catch (error) { this.realtimeStatus = '测试失败，请检查 Flink 环境和任务配置'; this.$message.error(error.message || '测试失败'); }
            finally { this.realtimeBusy = false; }
        },
        async publishRealtimeVersion() {
            if (!this.realtimePublishReason.trim()) { this.$message.warning('请填写变更说明'); return; }
            this.realtimeBusy = true;
            try {
                const response = await this.$axios.post('/review/publish', {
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
                const response = await this.$axios.get("/develop/getCurrentTaskInfo", {
                    params: { taskName }
                });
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
            this.editableTabs.push({
                taskInfo: taskObject,
                title: titleName,
                name: targetName,
                activeName: "data-develop",
                editName: '只读',
                taskVersionsInfo: taskVersionsInfo,
                defaultVersion: taskVersionsInfo.currentVersion,
                taskVersions: taskVersionsInfo.caesarTaskVos,
                dataDevelop: {
                    language: 'sql',
                    codeArea: taskObject.taskScript,
                    logArea: "",
                    isCodeAreaReadOnly: true,
                    isVisibleLogging: true
                },
                scheduleConfig: {
                    labelPosition: 'right',
                    system: "DolphinScheduler",
                    project: "数仓调度项目",
                    taskNodeName: '',
                    taskType: "shell",
                    priority: "lower",
                    retryTimes: "3",
                    retryInterval: "5",
                    beginTime: "00:15:00",
                    taskNodeNameSuffix: "",
                    period: "day",
                    dependency: [
                        // {
                        //     dependencyName: 'ods.dim_date',
                        //     joinTypeDesc: "自动识别"
                        // }
                    ]
                },
                scheduleList: []
            });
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
            const index = this.activeTabs.indexOf(targetName);
            if (index !== -1) {
                var item = this.activeTabs.splice(index, 1);
            }
            this.editableTabsValue = activeName;
            this.editableTabs = tabs.filter(tab => tab.name !== targetName);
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
                console.log('save task == ' + JSON.stringify(taskInfo))
                const updateUser = await this.getUserIdFromUsername(this.loginUser);
                const response = await this.$axios.post("/develop/saveTask", {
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
            const response = await this.$axios.get("/user/getUserIdFromUsername", {
                params: {
                    userName: userName
                }
            });
            if (response.data && response.data.status === 'success') {
                return response.data.data.items;
            }
        },
        async getCurrentTaskInfoWithVersion(taskName, version) {
            try {
                const response = await this.$axios.get("/develop/getCurrentTaskInfoWithVersion", {
                    params: {
                        taskName: taskName,
                        version: version
                    }
                });
                if (response.data && response.data.status === 'success') {
                    return response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async getTaskVersions(taskName, currentVersion) {
            try {
                const response = await this.$axios.get("/develop/getTaskVersions", {
                    params: {
                        taskName: taskName,
                        currentVersion: currentVersion
                    }
                });
                if (response.data && response.data.status === 'success') {
                    return response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        clickTab(thisTab, event) {
            const currentTab = this.editableTabs.find(tab => tab.name === thisTab);
            this.currentSelectedTab = currentTab;
        },
        handleSencodTabClick(thisTab, event) {
            if (thisTab.name === "schedule-config") {
                this.fetchScheduleList()
                this.fetchScheduleBaseInfo()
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
            const selectedIndex = versions.findIndex(version => Number(version.version) === Number(item.defaultVersion));
            const rightIndex = selectedIndex >= 0 ? selectedIndex : versions.length - 1;
            const leftIndex = rightIndex > 0 ? rightIndex - 1 : 0;
            this.versionCompareTask = item;
            this.compareOldVersion = versions[leftIndex].version;
            this.compareNewVersion = versions[rightIndex].version;
            this.compareOldCode = null;
            this.compareNewCode = null;
            this.versionCompareVisible = true;
            this.loadVersionCompare();
        },
        loadVersionCompare() {
            this.compareOldCode = null;
            this.compareNewCode = null;
            if (!this.versionCompareTask || this.compareOldVersion == null || this.compareNewVersion == null) return;
            if (String(this.compareOldVersion) === String(this.compareNewVersion)) {
                this.$message.warning('请选择两个不同版本');
                return;
            }
            const versions = this.versionCompareTask.taskVersions || [];
            const oldVersion = versions.find(version => String(version.version) === String(this.compareOldVersion));
            const newVersion = versions.find(version => String(version.version) === String(this.compareNewVersion));
            if (!oldVersion || !newVersion) return this.$message.error('版本信息不存在，请刷新任务后重试');
            this.compareOldCode = oldVersion.taskScript || '';
            this.compareNewCode = newVersion.taskScript || '';
        },
        changeTextarea(code) {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            currentTab.dataDevelop.codeArea = code
        },
        async handleExecute(environment) {
            this.dialogVisible = true;
            this.environment = environment;
        },
        validateForm() {
            if (!this.form.period || !this.form.startDate || !this.form.endDate) {
                this.$message.error('请完整填写表单');
                return false;
            }

            const start = new Date(this.form.startDate);
            const end = new Date(this.form.endDate);

            if (end < start) {
                this.$message.error('结束日期不能小于开始日期');
                return false;
            }

            if (this.form.period === 'month') {
                if (start.getDate() !== end.getDate()) {
                    this.$message.error('对于月粒度，开始日期和结束日期的日必须相同');
                    return false;
                }
            }

            return true;
        },
        async submitRefresh() {
            if (!this.validateForm()) {
                return;
            }

            try {
                const format = 'YYYY-MM-DD';
                const timezone = 'Asia/Shanghai';
                const startDate = moment(this.form.startDate).tz(timezone).format(format);
                const endDate = moment(this.form.endDate).tz(timezone).format(format);

                const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
                const requestData = {
                    version: currentTab.taskInfo.version,
                    taskName: currentTab.taskInfo.taskName,
                    environment: this.environment,
                    period: this.form.period,
                    startDate: startDate,
                    endDate: endDate,
                    username: this.loginUser
                }
                const response = await this.$axios.post('/develop/refresh', requestData);
                if (response.data.status === 'success') {
                    this.$message.success('测试请求已提交');
                } else {
                    this.$message.error(response.data.message || '测试请求失败');
                }
            } catch (error) {
                this.$message.error('测试请求失败');
            } finally {
                this.dialogVisible = false;
                this.form.period = '';
                this.form.startDate = '';
                this.form.endDate = '';
            }
        },
        showPublishDialog() {
            this.publishDialogVisible = true;
        },
        async handlePublish() {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            if (!this.publishForm.reason.trim()) { this.$message.warning('请填写变更理由'); return; }
            try {
                const response = await this.$axios.post('/review/publish', {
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
        async fetchScheduleList() {
            try {
                const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
                const response = await this.$axios.get('/scheduler/getTaskSchedules', {
                    params: {
                        taskName: currentTab.taskInfo.taskName
                    }
                });
                // 根据后端接口修改URL
                currentTab.scheduleList = response.data.data.items;
                console.log("当前任务"+currentTab.taskInfo.taskName+"获取到的调度列表信息如下: " + JSON.stringify(currentTab.scheduleList))
            } catch (error) {
                console.error('Error fetching schedules:', error);
            }
        },
        async fetchScheduleBaseInfo() {
            try {
                const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
                const response = await this.$axios.get('/scheduler/getScheduleBaseInfo');
                // 根据后端接口修改URL
                const baseInfo = response.data.data.items;
                if (baseInfo.scheduleCategory === 1) {
                    currentTab.scheduleConfig.system = "DolphinScheduler";
                } else {
                    currentTab.scheduleConfig.system = "Hera";
                }
                currentTab.scheduleConfig.projects = baseInfo.projects;
                currentTab.scheduleConfig.project = baseInfo.projects.day;
                currentTab.scheduleConfig.labelPosition = 'right';
                currentTab.scheduleConfig.taskNodeName = currentTab.taskInfo.taskName + ".";
                currentTab.scheduleConfig.taskNodeNameSuffix = "";
                currentTab.scheduleConfig.taskType = "shell";
                currentTab.scheduleConfig.priority = "lower";
                currentTab.scheduleConfig.retryTimes = "3";
                currentTab.scheduleConfig.retryInterval = "5";
                currentTab.scheduleConfig.beginTime = "00:15:00";
                currentTab.scheduleConfig.period = "day";
            } catch (error) {
                console.error('Error fetching schedule base info:', error);
            }
        },
        // 点击依赖识别按钮时触发，向后端发送请求并获取依赖数据
        async fetchTaskDependencies() {
            try {
                const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
                const response = await this.$axios.get('/scheduler/getTaskDependencies', {
                    params: {
                        taskName: currentTab.taskInfo.taskName,
                        taskVersion: currentTab.taskInfo.version,
                        period: currentTab.scheduleConfig.period
                    }
                });
                // 根据后端接口修改URL
                currentTab.scheduleConfig.dependency = response.data.data.items;
            } catch (error) {
                console.error('Error fetching schedules:', error);
            }
        },


        // 添加依赖按钮 
        showAddDialog() {
            this.isEditMode = false;
            this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
            this.updateDialogVisible = true;
        },
        handleEditDependency(index, row) {
            this.isEditMode = true;
            this.currentDependency = { ...row };
            this.updateDialogVisible = true;
        },
        handleDeleteDependency(index, row) {
            this.isEditMode = false;
            this.dependencyToDelete = row;
            this.currentDependency = { ...row };
            this.deleteDialogVisible = true;
        },


        saveDependency() {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            currentTab.scheduleConfig.dependency.push({ ...this.currentDependency });
            this.updateDialogVisible = false;
            this.currentDependency = { dependencyName: '', joinTypeDesc: '人工维护' };
        },

        confirmDelete() {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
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
                console.log('用户确认保存');  // 调试用，确认是否进入这里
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
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            var taskPriority = 2;
            if (currentTab.scheduleConfig.priority === "lower") {
                taskPriority = 1;
            } else if (currentTab.scheduleConfig.priority === "medium") {
                taskPriority = 2;
            } else if (currentTab.scheduleConfig.priority === "higher") {
                taskPriority = 3;
            }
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
                scheduleCategory: 1,
                project: currentTab.scheduleConfig.project,
                scheduleCode: null,
                scheduleName: tmpScheduleName,
                releaseStatus: 2,
                taskType: 1,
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

            console.log("本次保存任务信息 " + JSON.stringify(data) + " 后缀 " + currentTab.scheduleConfig.taskNodeNameSuffix)
            this.sendCreateOrUpdate(data, currentTab.scheduleConfig.taskNodeNameSuffix)
        },
        async sendCreateOrUpdate(data, shuffix) {
            if (this.isEditMode) {
                if (shuffix !== "" || null !== shuffix) {
                    // 发送 POST 请求到后端
                    await this.$axios.post('/scheduler/genTaskSchedule', data)
                        .then(response => {
                            console.log("打印更新结果 " + JSON.stringify(response))
                            // 请求成功后的处理
                            if (response.data.status=="success") {
                                Message.success('保存成功');
                            } else {
                                Message.error('保存失败：' + response.data.message);
                            }
                            this.reEdit()
                            this.fetchScheduleList()
                        })
                        .catch(error => {
                            // 请求失败的处理
                            Message.error('请求失败：' + error.message);
                        });
                } else {
                    alert("调度名称尾缀不能为空，请输入正确业务含义标识!")
                }
            } else {
                // 发送 POST 请求到后端
                // await this.$axios.post('/scheduler/updateTaskSchedule', data)
                await this.$axios.post('/scheduler/genTaskSchedule', data)
                    .then(response => {
                        console.log("打印更新结果 " + JSON.stringify(response))
                        // 请求成功后的处理
                        if (response.data.status=="success") {
                            Message.success('保存成功');
                        } else {
                            Message.error('保存失败：' + response.data.message);
                        }
                        this.reEdit()
                        this.fetchScheduleList()
                    })
                    .catch(error => {
                        // 请求失败的处理
                        Message.error('请求失败：' + error.message);
                    });
            }
        },
        async handleOnline(schedule) { // 切换调度上线/下线 
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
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

                const response = await this.$axios.get("/scheduler/releaseSchedule", {
                    params: { 
                        scheduleName: schedule.scheduleName,
                        releaseState: releaseState 
                    }
                });

                if (response.data && response.data.status === 'success') {
                    this.$message({
                        type: 'success',
                        message: '执行成功',
                    });
                    // TODO: 更新数据列表，比如重新加载表格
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

            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
            currentTab.scheduleConfig.labelPosition = 'right',
            currentTab.scheduleConfig.system = "DolphinScheduler",
            currentTab.scheduleConfig.project = schedule.project,
            currentTab.scheduleConfig.taskNodeName = schedule.scheduleName,
            currentTab.scheduleConfig.taskType = (schedule.taskType === 1 ? 'shell' : 'other'),
            currentTab.scheduleConfig.priority = (schedule.taskPriority === 1 ? 'lower' : schedule.taskPriority === 2 ? 'medium' : schedule.taskPriority === 3 ? 'higher' : 'other'),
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

            console.log("编辑区获取到依赖信息" + JSON.stringify(schedule))
        },
        async handleDeleteConfig(schedule) {
            const currentTab = this.editableTabs.find(tab => tab.name === this.editableTabsValue);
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

                console.log("开始删除任务 " + schedule.scheduleName);
                const response = await this.$axios.get("/scheduler/deleteTaskSchedule", {
                    params: { scheduleName: schedule.scheduleName }
                });

                if (response.data && response.data.status === 'success') {
                    this.$message({
                        type: 'success',
                        message: '删除成功',
                    });
                    // TODO: 更新数据列表，比如重新加载表格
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

.main-code-editor-menu {
    display: flex;
    justify-content: space-between;
    margin-right: 20px;
    font-size: 16px;
}

.main-code-editor-menu-left {
    display: flex;
    align-items: center;
    justify-content: left;
    margin-inline: 20px;
}

.main-code-editor-menu-right {
    display: flex;
    align-items: center;
    justify-content: right;
}

.main-code-editor-area {
    margin-top: 10px;
}
.develop-workspace { width: 100%; min-height: calc(100vh - 220px); padding: 0; display: flex; flex-direction: column; }
.develop-workspace-maximized { position: fixed; inset: 0; z-index: 3000; width: 100vw; height: 100vh; min-height: 0; padding: 0; background: #fff; }
.develop-workspace-maximized .develop-editor-area { min-height: 0; }
.develop-workspace-maximized .develop-editor-area ::v-deep .monaco-editor-container { height: calc(100vh - 44px); min-height: 0; }
.develop-field-label { flex: 0 0 auto; color: #475569; font-size: 13px; font-weight: 600; }
.develop-version-select { width: 220px; max-width: 32vw; }
.version-option-meta { float: right; margin-left: 30px; color: #94a3b8; font-size: 12px; }
.develop-toolbar { display: flex; align-items: center; gap: 16px; min-height: 44px; margin: 0; padding: 5px 12px; background: #f8fafc; border-bottom: 1px solid #e2e8f0; }
.develop-toolbar .main-code-editor-menu-left { flex: 0 0 auto; gap: 7px; margin: 0; color: #475569; font-size: 13px; font-weight: 600; }
.develop-toolbar .main-code-editor-menu-left i { color: #2563eb; }
.develop-toolbar .main-code-editor-menu-right { flex-wrap: wrap; gap: 8px; }
.develop-toolbar .main-code-editor-menu-right .el-button { margin-left: 0; }
.develop-dialog-host { display: inline-flex; }
.develop-editor-area { position: relative; flex: 1; min-height: 420px; margin: 0; background: #fff; }
.editor-maximize-icon { position: absolute; top: 10px; right: 18px; z-index: 5; display: grid; place-items: center; width: 30px; height: 30px; padding: 0; color: #64748b; background: #fff; border: 1px solid #e2e8f0; border-radius: 5px; cursor: pointer; box-shadow: 0 2px 6px rgba(15,23,42,.08); }
.editor-maximize-icon:hover, .editor-maximize-icon:focus { color: #2563eb; border-color: #93c5fd; outline: none; }
.develop-editor-area ::v-deep .monaco-editor-container { width: 100%; height: calc(100vh - 225px); min-height: 420px; border: 0; border-radius: 0; }
@media (max-width: 900px) { .develop-toolbar { flex-wrap: wrap; } .develop-version-select { width: 170px; } }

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

.realtime-workbench { width: 100%; }
.realtime-tabs { width: 100%; min-height: 100%; background: transparent; border: 0; border-radius: 0; box-shadow: none; }
.realtime-tabs ::v-deep > .el-tabs__content, .realtime-tabs ::v-deep > .el-tabs__content > .el-tab-pane, .realtime-tabs .indented-tab { width: 100%; box-sizing: border-box; }
.realtime-tabs::v-deep .el-tabs__header { margin-bottom: 0; }
.realtime-tabs ::v-deep > .el-tabs__content { padding-top: 0; }
.realtime-tabs .indented-tab ::v-deep > .el-tabs__content { padding-top: 0; }
.realtime-toolbar { min-height: 44px; }
.realtime-status { padding: 7px 14px; color: #475569; background: #eff6ff; border-bottom: 1px solid #dbeafe; font-size: 12px; }
.realtime-config-page { min-height: 420px; padding: 18px 20px; background: transparent; }
.version-compare-content{height:78vh;min-height:420px;display:flex;flex-direction:column;gap:12px}.version-compare-selectors{min-height:54px;display:flex;align-items:center;justify-content:space-between;gap:16px;padding:8px 14px;background:#f8fafc;border:1px solid #e5eaf1;border-radius:7px}.version-compare-form{margin:0}.version-compare-form .el-form-item{margin:0 8px 0 0}.version-compare-form .el-select{width:140px}.compare-direction{color:#94a3b8;margin:0 10px}.version-compare-task{color:#7c8ba1;font-size:12px}.task-version-diff{flex:1;min-height:0}
@media(max-width:760px){.version-compare-content{height:75vh}.version-compare-selectors{align-items:flex-start;flex-direction:column}.version-compare-form{display:flex;flex-wrap:wrap}}
</style>
