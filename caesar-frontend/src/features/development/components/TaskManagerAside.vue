<!-- src/components/TaskManagerAside.vue -->
<template>
    <fragment class="task-manager-aside">

        <fragment v-for="item in orderedTaskMenus" :key="item.menuIndex">
        <el-submenu v-if="!item.isLeaf" :index="item.menuIndex">
            <template slot="title">
                <i :class="menuIcon(item.menuName)"></i>
                <span>{{ item.menuName }}</span>
            </template>

            <el-submenu v-for="child in orderedChildren(item.children)" :key="child.menuIndex" :index="child.menuIndex"
                v-if="!child.isLeaf && hasMenu(child.menuIndex)">

                <template slot="title">
                    <div class="menu-node-title" @contextmenu.prevent="openContextMenu($event, child, 'folder')">
                        <span>{{ child.menuName }}</span>
                    </div>
                </template>

                <el-menu-item v-for="grandChild in child.children" :key="grandChild.menuIndex"
                    :index="grandChild.menuIndex">
                    <div class="menu-node-title" @contextmenu.prevent="openContextMenu($event, grandChild, 'task')">
                        <span>{{ grandChild.menuName }}</span>
                    </div>
                </el-menu-item>
            </el-submenu>
        </el-submenu>
        <el-menu-item v-else :index="item.menuIndex"><i class="el-icon-document-checked"></i><span slot="title">{{ item.menuName }}</span></el-menu-item>
        </fragment>
        <div v-if="tasksLoading" class="task-list-state"><i class="el-icon-loading"></i> 正在加载任务</div>
        <div v-else-if="taskListError" class="task-list-state is-error">{{ taskListError }}</div>
        <div v-else-if="orderedTaskMenus.length === 0" class="task-list-state">{{ filterPattern.trim() ? '没有匹配的任务' : '当前用户组下暂无任务' }}</div>

        <el-dialog :visible.sync="dialogVisible" width="min(720px, calc(100vw - 32px))" custom-class="task-create-dialog" :close-on-click-modal="false" :before-close="handleClose">
            <div slot="title" class="task-create-title">
                <span class="task-create-title-icon" :class="isRealtimeFolder ? 'is-realtime' : 'is-offline'"><i :class="isRealtimeFolder ? 'el-icon-data-line' : 'el-icon-document'"></i></span>
                <span><strong>新建任务</strong><small>配置任务基础信息后创建开发模板</small></span>
            </div>
            <div class="task-create-body">
                <div class="task-create-context">
                    <span class="task-kind-tag" :class="isRealtimeFolder ? 'is-realtime' : 'is-offline'">{{ isRealtimeFolder ? '实时任务' : '离线任务' }}</span>
                    <span class="task-create-context-path">创建到 <strong>{{ currentMenuItem && currentMenuItem.menuName }}</strong></span>
                    <span v-if="isRealtimeFolder" class="task-create-engine-note">实时任务使用 Flink</span>
                </div>

                <el-form ref="createTaskForm" :model="createTaskForm" :rules="createTaskRules" label-position="top" class="task-create-form" @submit.native.prevent="submitTask">
                    <div class="task-create-grid">
                        <el-form-item label="执行引擎" prop="engine">
                            <el-select v-model="createTaskForm.engine" :disabled="isRealtimeFolder" :loading="enginesLoading" placeholder="选择执行引擎" class="task-create-control">
                                <el-option v-for="item in engines" :key="item.id" :label="item.engineType" :value="item.id" />
                            </el-select>
                        </el-form-item>
                        <el-form-item label="用户组" prop="groupId">
                            <el-select v-model="createTaskForm.groupId" :loading="groupsLoading" placeholder="选择任务所属用户组" class="task-create-control" @change="onGroupChange">
                                <el-option v-for="group in groups" :key="group.groupId" :label="group.groupName" :value="group.groupId" />
                            </el-select>
                        </el-form-item>
                        <el-form-item label="数据库" prop="databaseName" class="task-create-field-wide">
                            <el-select v-model="createTaskForm.databaseName" :loading="databasesLoading" :disabled="!currentMenuItem || filteredDbNames.length === 0" placeholder="选择任务所在数据库" class="task-create-control" @change="validateTaskNameLength">
                                <el-option v-for="item in filteredDbNames" :key="item.dbName" :label="item.dbName" :value="item.dbName" />
                            </el-select>
                        </el-form-item>
                        <el-form-item label="任务名称" prop="taskName" class="task-create-field-wide task-name-item">
                            <el-input v-model.trim="createTaskForm.taskName" maxlength="32" show-word-limit placeholder="输入任务名，例如 order_detail" class="task-create-control" @input="validateTaskNameLength" />
                        </el-form-item>
                    </div>
                </el-form>

                <section class="task-naming-preview" aria-live="polite">
                    <div class="task-naming-preview-heading"><span class="task-naming-icon"><i class="el-icon-connection"></i></span><div><strong>任务命名</strong><small>此区域用于展示当前规则，后续可扩展命名约束配置</small></div></div>
                    <div class="task-naming-preview-content">
                        <div class="task-naming-format"><span>当前格式</span><code>数据库名.任务名称</code></div>
                        <div class="task-naming-result"><span>名称预览</span><code :class="{ 'is-placeholder': !namingPreview }">{{ namingPreview || '选择数据库并输入任务名称' }}</code><span class="task-name-length" :class="{ 'is-over-limit': namingPreview.length > 32 }">{{ namingPreview.length }}/32</span></div>
                    </div>
                </section>
            </div>
            <div slot="footer" class="task-create-footer">
                <el-button @click="cancelTask">取消</el-button>
                <el-button type="primary" :loading="creatingTask" :disabled="namingPreview.length > 32" @click="submitTask"><i v-if="!creatingTask" class="el-icon-plus"></i> 创建任务</el-button>
            </div>
        </el-dialog>

        <div v-if="contextVisible" class="task-context-menu" :style="contextMenuStyle" @click.stop>
            <div v-if="contextType === 'folder'" class="context-menu-item" @click="createFromContext"><i class="el-icon-plus"></i> 新建任务</div>
            <div v-if="contextType === 'task'" class="context-menu-item context-danger" @click="deleteFromContext"><i class="el-icon-delete"></i> 删除任务</div>
        </div>

    </fragment>
</template>


<script>
import { developmentApi } from '../services/developmentApi';
import { reviewApi } from '../services/reviewApi';

export default {
    name: 'TaskManagerAside',
    data() {
        return {
            asideListData: [],
            loginUser: '',
            canAccessReviewCenter: false,
            menuDbMapping: [],
            dialogVisible: false,
            tasksLoading: false,
            taskListError: '',
            taskSearchTimer: null,
            taskRequestSequence: 0,
            createTaskForm: { engine: null, groupId: null, databaseName: '', taskName: '' },
            creatingTask: false,
            enginesLoading: false,
            groupsLoading: false,
            databasesLoading: false,
            createTaskRules: {
                engine: [{ required: true, message: '请选择执行引擎', trigger: 'change' }],
                groupId: [{ required: true, message: '请选择用户组', trigger: 'change' }],
                databaseName: [{ required: true, message: '请选择数据库', trigger: 'change' }],
                taskName: [{ required: true, message: '请输入任务名称', trigger: 'blur' }, { validator: (rule, value, callback) => this.validateTaskName(rule, value, callback), trigger: ['blur', 'change'] }]
            },
            currentMenuItem: '',
            engines: [],
            groups: [],
            taskDeleteVisible: false,
            contextVisible: false,
            contextType: '',
            contextTarget: null,
            contextX: 0,
            contextY: 0
        }
    },
    props: { filterPattern: { type: String, default: '' }, menus: { type: Array, default: () => [] } },
    created() {
        this.loginUser = sessionStorage.getItem('loginUser') || '';
        this.loadData(this.filterPattern);
        this.loadMenuDbs();
        this.loadReviewCapability();
    },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
        this.loadEngines();
        this.loadBbs();
        window.addEventListener('click', this.closeContextMenu);
    },
    beforeDestroy() {
        window.removeEventListener('click', this.closeContextMenu);
        clearTimeout(this.taskSearchTimer);
    },
    computed: {
        reviewMenu() { const taskMenu = this.menus.find(item => item.menuIndex === 'task'); return taskMenu && this.menus.find(item => item.menuIndex === 'code-review' && item.parentId === taskMenu.id && item.location === 2); },
        orderedTaskMenus() { const items = this.asideListData.filter(item => !item.isLeaf && this.hasMenu(item.menuIndex)); if (this.canAccessReviewCenter && this.reviewMenu) items.push({ ...this.reviewMenu, isLeaf: true }); return items.sort((a, b) => this.menuOrder(a.menuIndex) - this.menuOrder(b.menuIndex)); },
        isRealtimeFolder() { return this.currentMenuItem && String(this.currentMenuItem.menuIndex || '').startsWith('realtime-'); },
        namingPreview() {
            const databaseName = this.createTaskForm.databaseName || '';
            const taskName = this.createTaskForm.taskName || '';
            return databaseName && taskName ? `${databaseName}.${taskName}` : '';
        },
        filteredDbNames() {
            if (!this.currentMenuItem || !this.currentMenuItem.menuIndex) return [];
            return this.menuDbMapping.filter(item => item.menuIndex === this.currentMenuItem.menuIndex);
        },
        contextMenuStyle() { return { left: `${this.contextX}px`, top: `${this.contextY}px` }; }
    },
    watch: {
        filterPattern(newFilterText) {
            clearTimeout(this.taskSearchTimer);
            this.taskSearchTimer = setTimeout(() => this.loadData(newFilterText), 250);
        }
    },
    methods: {
        hasMenu(index) { return this.menus.some(item => item.menuIndex === index); },
        menuOrder(index) { const menu = this.menus.find(item => item.menuIndex === index); return menu ? Number(menu.sortOrder) || 1000 : 1000; },
        orderedChildren(children) { return (children || []).slice().sort((a, b) => this.menuOrder(a.menuIndex) - this.menuOrder(b.menuIndex)); },
        async loadReviewCapability() {
            try {
                const response = await reviewApi.getCapability();
                this.canAccessReviewCenter = Boolean(response.data && response.data.status === 'success' && response.data.data.items);
            } catch (error) {
                this.canAccessReviewCenter = false;
            }
        },
        menuIcon(menuName) {
            return String(menuName || '').includes('实时') ? 'el-icon-data-line' : 'el-icon-document';
        },
        async loadMenuDbs() {
            this.databasesLoading = true;
            try {
                const response = await developmentApi.getMenuDatabases();
                if (response.data && response.data.status === 'success') {
                    this.menuDbMapping = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            } finally {
                this.databasesLoading = false;
            }
        },
        async loadData(keyword = '') {
            const requestSequence = ++this.taskRequestSequence;
            this.tasksLoading = true;
            this.taskListError = '';
            try {
                const response = await developmentApi.listTasks({ username: this.loginUser, keyword: (keyword || '').trim() });
                if (response.data && response.data.status === 'success') {
                    if (requestSequence !== this.taskRequestSequence) return;
                    this.asideListData = (response.data.data.items || []).filter(item => item.menuIndex !== 'code-review');
                } else {
                    throw new Error(response.data && response.data.message || '任务列表加载失败');
                }
            } catch (error) {
                if (requestSequence === this.taskRequestSequence) {
                    this.asideListData = [];
                    this.taskListError = error.message || '任务列表加载失败';
                }
            } finally {
                if (requestSequence === this.taskRequestSequence) this.tasksLoading = false;
            }
        },
        async loadEngines() {
            this.enginesLoading = true;
            try {
                const response = await developmentApi.getEngines();
                if (response.data && response.data.status === 'success') {
                    this.engines = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            } finally {
                this.enginesLoading = false;
            }
        },
        async loadBbs() {
            this.groupsLoading = true;
            try {
                const response = await developmentApi.getDatabases();
                if (response.data && response.data.status === 'success') {
                    this.groups = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            } finally {
                this.groupsLoading = false;
            }
        },
        onGroupChange() {
            this.createTaskForm.databaseName = '';
            if (this.$refs.createTaskForm) this.$refs.createTaskForm.clearValidate('databaseName');
        },
        openContextMenu(event, target, type) { this.contextTarget = target; this.contextType = type; this.contextX = event.clientX; this.contextY = event.clientY; this.contextVisible = true; },
        closeContextMenu() { this.contextVisible = false; },
        createFromContext() { this.contextVisible = false; this.openCreateDialog(this.contextTarget); },
        deleteFromContext() { const task = this.contextTarget; this.contextVisible = false; this.$confirm(`确定删除任务 ${task.menuName} 吗？`, '删除任务', { type: 'warning' }).then(() => this.sendDeleteSubtask(task)).catch(() => {}); },
        addSubtask(event, child) {
            event.stopPropagation();
            this.openCreateDialog(child);
        },
        async openCreateDialog(folder) {
            this.currentMenuItem = folder;
            this.resetCreateTaskForm();
            this.dialogVisible = true;
            await this.$nextTick();
            const preferredEngine = this.engines.find(item => String(item.engineType).toLowerCase() === (this.isRealtimeFolder ? 'flink' : 'spark')) || this.engines[0];
            this.createTaskForm.engine = preferredEngine ? preferredEngine.id : null;
        },
        deleteSubtask(event, grandChild) {
            event.stopPropagation();
            this.currentMenuItem = grandChild;
        },
        async sendDeleteSubtask(grandChild) {
            try {
                const response = await developmentApi.deleteTask({ taskName: grandChild.menuName });
                if (response.data && response.data.status === 'success') {
                    this.loadData(this.filterPattern);
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        handleClose(done) {
            this.$confirm('关闭后未提交的信息将丢失，确认关闭吗？', '关闭新建任务')
                .then(_ => {
                    this.resetCreateTaskForm();
                    done();
                })
                .catch(_ => { });
        },
        validateTaskName(rule, value, callback) {
            if (this.namingPreview && this.namingPreview.length > 32) return callback(new Error('完整任务名称不能超过 32 个字符'));
            callback();
        },
        validateTaskNameLength() {
            if (this.$refs.createTaskForm) this.$refs.createTaskForm.validateField('taskName');
        },
        async submitTask() {
            if (!this.$refs.createTaskForm || this.creatingTask) return;
            this.$refs.createTaskForm.validate(async valid => {
                if (!valid) return;
                if (!this.currentMenuItem || !this.namingPreview) return;
                this.creatingTask = true;
                try {
                    const response = await developmentApi.addTask({
                        menuIndex: this.currentMenuItem.menuIndex,
                        taskName: this.namingPreview,
                        engine: this.createTaskForm.engine,
                        groupId: this.createTaskForm.groupId,
                        createdUserName: this.loginUser,
                        updatedUserName: this.loginUser
                    });
                    if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '创建任务失败');
                    this.$message.success('任务已创建');
                    this.dialogVisible = false;
                    this.resetCreateTaskForm();
                    await this.loadData(this.filterPattern);
                } catch (error) {
                    this.$message.error(error.message || '创建任务失败');
                } finally {
                    this.creatingTask = false;
                }
            });
        },
        resetCreateTaskForm() {
            this.createTaskForm = { engine: null, groupId: null, databaseName: '', taskName: '' };
            this.$nextTick(() => { if (this.$refs.createTaskForm) this.$refs.createTaskForm.clearValidate(); });
        },
        cancelTask() {
            this.dialogVisible = false;
            this.resetCreateTaskForm();
        },
    }
};
</script>

<style scoped>
.menu-node-title { display: flex; align-items: center; justify-content: space-between; width: 100%; min-width: 0; }
.menu-node-title > span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.task-list-state { padding: 18px 16px; color: #94a3b8; font-size: 13px; text-align: center; }
.task-list-state i { margin-right: 6px; }
.task-list-state.is-error { color: #dc2626; }
.task-context-menu { position: fixed; z-index: 3000; min-width: 132px; padding: 5px 0; background: #fff; border: 1px solid var(--caesar-border); border-radius: 6px; box-shadow: 0 8px 22px rgba(15, 23, 42, .14); }
.context-menu-item { padding: 8px 14px; color: #475569; cursor: pointer; font-size: 13px; }
.context-menu-item:hover { color: var(--caesar-brand); background: #eff6ff; }
.context-menu-item i { margin-right: 7px; }
.context-menu-item.context-danger:hover { color: #dc2626; background: #fef2f2; }

/* el-dialog is appended to body, so its visual rules must cross the scoped boundary. */
::v-deep .task-create-dialog { max-width: calc(100vw - 32px); border-radius: 14px; overflow: hidden; box-shadow: 0 24px 72px rgba(15, 23, 42, .2); }
::v-deep .task-create-dialog .el-dialog__header { padding: 22px 26px 18px; border-bottom: 1px solid #e8edf5; }
::v-deep .task-create-dialog .el-dialog__headerbtn { top: 24px; right: 24px; font-size: 18px; }
::v-deep .task-create-dialog .el-dialog__title { color: #1e293b; }
::v-deep .task-create-dialog .el-dialog__body { padding: 22px 26px 24px; }
::v-deep .task-create-dialog .el-dialog__footer { padding: 16px 26px 20px; border-top: 1px solid #e8edf5; }
.task-create-title { display: flex; align-items: center; gap: 13px; padding-right: 30px; }
.task-create-title-icon { display: grid; width: 42px; height: 42px; flex: 0 0 42px; place-items: center; border-radius: 11px; font-size: 19px; }
.task-create-title-icon.is-offline { color: #2563eb; background: #eff6ff; }
.task-create-title-icon.is-realtime { color: #0891b2; background: #ecfeff; }
.task-create-title strong { display: block; color: #1e293b; font-size: 18px; font-weight: 650; line-height: 1.4; }
.task-create-title small { display: block; margin-top: 3px; color: #94a3b8; font-size: 12px; line-height: 1.4; }
.task-create-context { display: flex; min-height: 40px; align-items: center; gap: 10px; margin-bottom: 22px; padding: 8px 12px; border: 1px solid #e8edf5; border-radius: 8px; background: #f8fafc; }
.task-kind-tag { padding: 3px 8px; border-radius: 5px; font-size: 12px; font-weight: 600; }
.task-kind-tag.is-offline { color: #2563eb; background: #eff6ff; }
.task-kind-tag.is-realtime { color: #0e7490; background: #ecfeff; }
.task-create-context-path { min-width: 0; overflow: hidden; color: #64748b; font-size: 13px; text-overflow: ellipsis; white-space: nowrap; }
.task-create-context-path strong { color: #334155; font-weight: 600; }
.task-create-engine-note { margin-left: auto; color: #64748b; font-size: 12px; white-space: nowrap; }
.task-create-grid { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); column-gap: 20px; }
.task-create-field-wide { grid-column: 1 / -1; }
.task-create-form ::v-deep .el-form-item { margin-bottom: 18px; }
.task-create-form ::v-deep .el-form-item__label { padding-bottom: 7px; color: #475569; font-size: 13px; font-weight: 600; line-height: 1.4; }
.task-create-control { width: 100%; }
.task-create-form ::v-deep .el-input__inner,
.task-create-form ::v-deep .el-select .el-input__inner { height: 42px; border-color: #dbe3ef; border-radius: 7px; color: #334155; }
.task-create-form ::v-deep .el-input__inner:focus,
.task-create-form ::v-deep .el-select .el-input.is-focus .el-input__inner { border-color: #3b82f6; }
.task-create-form ::v-deep .el-input__count { color: #94a3b8; }
.task-name-item { margin-bottom: 20px !important; }
.task-naming-preview { padding: 15px 16px; border: 1px solid #dbe7f7; border-radius: 9px; background: linear-gradient(120deg, #f8fbff, #f5f8fe); }
.task-naming-preview-heading { display: flex; align-items: center; gap: 10px; }
.task-naming-icon { display: grid; width: 30px; height: 30px; place-items: center; border-radius: 8px; color: #2563eb; background: #e8f1ff; }
.task-naming-preview-heading strong { display: block; color: #334155; font-size: 13px; font-weight: 650; }
.task-naming-preview-heading small { display: block; margin-top: 2px; color: #94a3b8; font-size: 11px; }
.task-naming-preview-content { display: grid; grid-template-columns: minmax(145px, .75fr) minmax(0, 1.5fr); gap: 12px; margin-top: 14px; }
.task-naming-format, .task-naming-result { display: flex; min-width: 0; align-items: center; justify-content: space-between; gap: 8px; padding: 9px 10px; border: 1px solid #e3eaf4; border-radius: 6px; background: #fff; }
.task-naming-format > span, .task-naming-result > span:first-child { flex: 0 0 auto; color: #94a3b8; font-size: 11px; }
.task-naming-format code, .task-naming-result code { overflow: hidden; color: #475569; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; text-overflow: ellipsis; white-space: nowrap; }
.task-naming-result code { flex: 1; color: #1d4ed8; }
.task-naming-result code.is-placeholder { color: #a3afbf; font-family: inherit; }
.task-name-length { flex: 0 0 auto; color: #94a3b8; font-size: 11px; font-variant-numeric: tabular-nums; }
.task-name-length.is-over-limit { color: #dc2626; font-weight: 600; }
.task-create-footer { display: flex; justify-content: flex-end; gap: 10px; }
.task-create-footer .el-button { min-width: 92px; height: 38px; border-radius: 7px; }
.task-create-footer .el-button--primary { min-width: 124px; }
.task-create-footer .el-button--primary i { margin-right: 5px; }

@media (max-width: 640px) {
    ::v-deep .task-create-dialog { width: calc(100vw - 24px) !important; margin-top: 5vh !important; }
    ::v-deep .task-create-dialog .el-dialog__header { padding: 18px 18px 15px; }
    ::v-deep .task-create-dialog .el-dialog__body { max-height: 76vh; overflow-y: auto; padding: 18px; }
    ::v-deep .task-create-dialog .el-dialog__footer { padding: 14px 18px 18px; }
    .task-create-grid { grid-template-columns: minmax(0, 1fr); }
    .task-create-field-wide { grid-column: auto; }
    .task-naming-preview-content { grid-template-columns: minmax(0, 1fr); }
    .task-create-context { flex-wrap: wrap; }
    .task-create-engine-note { width: 100%; margin-left: 0; }
}
</style>
