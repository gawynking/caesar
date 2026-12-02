<template>
  <main class="main">
    <div class="main-toolbar">
      <span class="main-kicker">WORKSPACE</span>
      <span class="main-separator">/</span>
      <span>{{ currentHeaderMenuIndex === 'task' ? '任务管理' : '系统管理' }}</span>
      <el-button v-if="currentHeaderMenuIndex === 'task'" class="params-entry" size="mini" plain icon="el-icon-question" @click="openParamsDialog">参数说明</el-button>
    </div>
    <section class="main-content"><component :is="getMainComponent()" /></section>
    <el-dialog title="参数说明" :visible.sync="paramsVisible" width="640px" append-to-body class="params-dialog">
      <p class="params-intro">离线与实时任务共用以下预定义参数，后端执行任务时解析。</p>
      <p v-if="paramsError" class="params-error">{{ paramsError }}</p>
      <el-table v-loading="paramsLoading" :data="paramList" size="small" max-height="360" empty-text="暂无参数">
        <el-table-column prop="paramName" label="参数" width="170"><template slot-scope="scope"><code class="param-name">{{ scope.row.paramName }}</code></template></el-table-column>
        <el-table-column prop="paramDesc" label="说明" min-width="300" />
      </el-table>
      <span slot="footer"><el-button size="small" @click="paramsVisible = false">关闭</el-button></span>
    </el-dialog>
  </main>
</template>
<script>
import TaskManagerMain from '@/components/develop/TaskManagerMain.vue';
import SystemManagerMain from '@/components/system/SystemManagerMain.vue';
import { EventBus } from '../../common/event-bus';
export default {
  name: 'Main', components: { TaskManagerMain, SystemManagerMain },
  data() { return { loginUser: 'admin', currentHeaderMenuIndex: 'task', paramsVisible: false, paramsLoading: false, paramsError: '', paramList: [] }; },
  created() { this.handleLoginUser = data => { this.loginUser = data; }; this.handleHeaderMenu = data => { this.currentHeaderMenuIndex = data; }; EventBus.$on('login-user', this.handleLoginUser); EventBus.$on('header-menu-selected', this.handleHeaderMenu); },
  mounted() { this.loginUser = sessionStorage.getItem('loginUser') || ''; },
  beforeDestroy() { EventBus.$off('login-user', this.handleLoginUser); EventBus.$off('header-menu-selected', this.handleHeaderMenu); },
  methods: {
    getMainComponent() { return this.currentHeaderMenuIndex === 'system' ? 'SystemManagerMain' : 'TaskManagerMain'; },
    async openParamsDialog() {
      this.paramsVisible = true;
      this.paramsError = '';
      this.paramsLoading = true;
      try {
        const response = await this.$axios.get('/develop/getParams');
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '参数加载失败');
        this.paramList = response.data.data.items || [];
      } catch (error) {
        this.paramList = [];
        this.paramsError = error.message || '参数加载失败';
      } finally {
        this.paramsLoading = false;
      }
    }
  }
};
</script>
<style scoped>
.main { min-width: 0; min-height: 0; flex: 1; display: flex; flex-direction: column; background: var(--caesar-page); overflow: hidden; }
.main-toolbar { height: 46px; flex: 0 0 46px; display: flex; align-items: center; gap: 9px; padding: 0 22px; color: #475569; background: #fff; border-bottom: 1px solid var(--caesar-border); font-size: 13px; }
.main-kicker { color: #94a3b8; font-size: 11px; font-weight: 700; letter-spacing: 1px; }
.main-separator { color: #cbd5e1; }
.params-entry { margin-left: auto; color: #475569; border-color: #dce3ee; }
.params-entry:hover, .params-entry:focus { color: var(--caesar-brand); border-color: #93c5fd; background: #eff6ff; }
.params-intro { margin: -4px 0 16px; color: #64748b; font-size: 13px; }
.params-error { margin: 0 0 12px; color: #ef4444; font-size: 13px; }
.param-name { color: #2563eb; background: #eff6ff; padding: 3px 6px; border-radius: 4px; font-size: 12px; }
.params-dialog ::v-deep .el-dialog { max-width: calc(100vw - 32px); }
.main-content { min-height: 0; flex: 1; padding: 0; overflow: auto; }
@media (max-width: 768px) { .main-content { padding: 0; } }
</style>
