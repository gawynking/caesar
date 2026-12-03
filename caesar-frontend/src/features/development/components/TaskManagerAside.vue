<!-- src/components/TaskManagerAside.vue -->
<template>
    <fragment class="task-manager-aside">

        <el-submenu v-for="item in asideListData" :key="item.menuIndex" :index="item.menuIndex" v-if="!item.isLeaf">
            <template slot="title">
                <i :class="menuIcon(item.menuName)"></i>
                <span>{{ item.menuName }}</span>
            </template>

            <el-submenu v-for="child in item.children" :key="child.menuIndex" :index="child.menuIndex"
                v-if="!child.isLeaf">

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

        <el-dialog title="创建新的ETL任务" :visible.sync="dialogVisible" width="30%" :before-close="handleClose">
            <el-form>
                <el-form-item label="执行引擎">
                    <el-select v-model="engine" placeholder="请选择" :disabled="isRealtimeFolder">
                        <el-option v-for="item in engines" :key="item.id" :label="item.engineType" :value="item.id">
                        </el-option>
                    </el-select>
                </el-form-item>

                <el-form-item label="用户组">
                    <el-select v-model="selectedGroup" placeholder="请选择用户组" @change="onGroupChange">
                        <el-option v-for="group in groups" :key="group.groupId" :label="group.groupName"
                            :value="group.groupId">
                        </el-option>
                    </el-select>
                </el-form-item>

                <el-form-item label="数据库名">
                    <el-select v-model="dbName" placeholder="请选择数据库">
                        <el-option v-for="item in filteredDbNames" :key="item.dbName" :label="item.dbName"
                            :value="item.dbName">
                        </el-option>
                    </el-select>
                </el-form-item>

                <el-form-item label="任务名称">
                    <el-input v-model="newTaskName"></el-input>
                </el-form-item>
            </el-form>
            <div slot="footer" class="dialog-footer">
                <el-button @click="cancelTask">取消</el-button>
                <el-button type="primary" @click="submitTask">确认</el-button>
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

export default {
    name: 'TaskManagerAside',
    data() {
        return {
            asideListData: [],
            loginUser: '',
            menuDbMapping: [],
            dialogVisible: false,
            dbName: '',
            newTaskName: '',
            currentMenuItem: '',
            selectedGroup: null,
            engine: 102,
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
    props: { filterPattern: { type: String, default: '' } },
    created() {
        this.loginUser = sessionStorage.getItem('loginUser') || '';
        this.loadData(this.filterPattern || `${this.loginUser}.*`);
        this.loadMenuDbs();
    },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
        this.loadEngines();
        this.loadBbs();
        window.addEventListener('click', this.closeContextMenu);
    },
    beforeDestroy() {
        window.removeEventListener('click', this.closeContextMenu);
    },
    computed: {
        isRealtimeFolder() { return this.currentMenuItem && this.currentMenuItem.menuIndex === 'realtime-dwd'; },
        filteredDbNames() {
            if (!this.currentMenuItem || !this.currentMenuItem.menuIndex) return [];
            return this.menuDbMapping.filter(item => item.menuIndex === this.currentMenuItem.menuIndex);
        },
        contextMenuStyle() { return { left: `${this.contextX}px`, top: `${this.contextY}px` }; }
    },
    watch: {
        filterPattern(newFilterText) {
            this.loadData(newFilterText);
        }
    },
    methods: {
        menuIcon(menuName) {
            return String(menuName || '').includes('实时') ? 'el-icon-data-line' : 'el-icon-document';
        },
        async loadMenuDbs() {
            try {
                const response = await developmentApi.getMenuDatabases();
                if (response.data && response.data.status === 'success') {
                    this.menuDbMapping = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async loadData(filterText) {
            try {
                const response = await developmentApi.listTasks({ partten: filterText });
                if (response.data && response.data.status === 'success') {
                    this.asideListData = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async loadEngines() {
            try {
                const response = await developmentApi.getEngines();
                if (response.data && response.data.status === 'success') {
                    this.engines = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        async loadBbs() {
            try {
                const response = await developmentApi.getDatabases();
                if (response.data && response.data.status === 'success') {
                    this.groups = response.data.data.items;
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
        },
        onGroupChange(groupId) {
            this.dbName = ''; // 清空之前选择的数据库名
        },
        openContextMenu(event, target, type) { this.contextTarget = target; this.contextType = type; this.contextX = event.clientX; this.contextY = event.clientY; this.contextVisible = true; },
        closeContextMenu() { this.contextVisible = false; },
        createFromContext() { this.currentMenuItem = this.contextTarget; this.contextVisible = false; this.engine = this.isRealtimeFolder ? 103 : 102; this.dialogVisible = true; },
        deleteFromContext() { const task = this.contextTarget; this.contextVisible = false; this.$confirm(`确定删除任务 ${task.menuName} 吗？`, '删除任务', { type: 'warning' }).then(() => this.sendDeleteSubtask(task)).catch(() => {}); },
        addSubtask(event, child) {
            event.stopPropagation();
            this.currentMenuItem = child;
            this.dialogVisible = true;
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
            this.newTaskName = '';
        },
        handleClose(done) {
            this.$confirm('确认关闭？')
                .then(_ => {
                    done();
                })
                .catch(_ => { });
        },
        async submitTask() {
            this.dialogVisible = false;
            try {
                const response = await developmentApi.addTask({
                    menuIndex: this.currentMenuItem.menuIndex,
                    taskName: this.dbName + '.' + this.newTaskName,
                    engine: this.engine,
                    groupId: this.selectedGroup,
                    createdUserName: this.loginUser,
                    updatedUserName: this.loginUser
                });
                if (response.data && response.data.status === 'success') {
                    this.loadData(this.filterPattern);
                }
            } catch (error) {
                console.error("Failed to load data:", error);
            }
            this.newTaskName = '';
            this.selectedGroup = '';
            this.dbName = '';
        },
        cancelTask() {
            this.dialogVisible = false;
            this.newTaskName = '';
            this.selectedGroup = '';
            this.dbName = '';
        },
    }
};
</script>

<style scoped>
.menu-node-title { display: flex; align-items: center; justify-content: space-between; width: 100%; min-width: 0; }
.menu-node-title > span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.task-context-menu { position: fixed; z-index: 3000; min-width: 132px; padding: 5px 0; background: #fff; border: 1px solid var(--caesar-border); border-radius: 6px; box-shadow: 0 8px 22px rgba(15, 23, 42, .14); }
.context-menu-item { padding: 8px 14px; color: #475569; cursor: pointer; font-size: 13px; }
.context-menu-item:hover { color: var(--caesar-brand); background: #eff6ff; }
.context-menu-item i { margin-right: 7px; }
.context-menu-item.context-danger:hover { color: #dc2626; background: #fef2f2; }
</style>
