<template>
  <main class="main">
    <div class="main-toolbar">
      <span class="main-kicker">WORKSPACE</span>
      <span class="main-separator">/</span>
      <span>{{ pageTitle }}</span>
      <el-button v-if="currentModule === 'tasks' && selection !== 'code-review'" class="params-entry" size="mini" plain icon="el-icon-document" @click="openParamsDialog">内置参数</el-button>
    </div>
    <section class="main-content">
      <code-review-center v-if="currentModule === 'tasks' && selection === 'code-review' && menus.some(item => item.menuIndex === 'code-review')" />
      <task-manager-main v-else-if="currentModule === 'tasks'" :selected-task="selection" />
      <system-manager-main v-else :selection="selection" :menus="menus" />
    </section>
    <el-dialog title="内置参数" :visible.sync="paramsVisible" width="640px" append-to-body class="params-dialog">
      <p class="params-intro">离线与实时开发共用的内置参数，由后端任务执行程序解析。</p>
      <p v-if="paramsError" class="params-error">{{ paramsError }}</p>
      <el-table v-loading="paramsLoading" :data="paramList" size="small" max-height="360" empty-text="暂无参数">
        <el-table-column prop="paramName" label="参数" width="170"><template slot-scope="scope"><code class="param-name">{{ scope.row.paramName }}</code></template></el-table-column>
        <el-table-column prop="paramDesc" label="说明" min-width="300" />
        <el-table-column prop="paramExample" label="示例" min-width="180"><template slot-scope="scope"><code class="param-example">{{ scope.row.paramExample || '—' }}</code></template></el-table-column>
      </el-table>
      <span slot="footer"><el-button size="small" @click="paramsVisible = false">关闭</el-button></span>
    </el-dialog>
  </main>
</template>
<script>
import TaskManagerMain from '@/features/development/components/TaskManagerMain.vue';
import CodeReviewCenter from '@/features/development/components/CodeReviewCenter.vue';
import SystemManagerMain from '@/features/system/components/SystemManagerMain.vue';
import { developmentApi } from '@/features/development/services/developmentApi';
export default {
  name: 'Main', components: { TaskManagerMain, CodeReviewCenter, SystemManagerMain },
  props: { currentModule: { type: String, default: 'tasks' }, selection: { type: String, default: '' }, menus: { type: Array, default: () => [] } },
  computed: { pageTitle() { const index = this.selection === 'code-review' ? 'code-review' : this.currentModule === 'system' ? 'system' : 'task'; const menu = this.menus.find(item => item.menuIndex === index); return menu ? menu.menuName : ''; } },
  data() { return { paramsVisible: false, paramsLoading: false, paramsError: '', paramList: [] }; },
  methods: {
    async openParamsDialog() {
      this.paramsVisible = true;
      this.paramsError = '';
      this.paramsLoading = true;
      try {
        const response = await developmentApi.getParameters();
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
.param-example { color: #475569; background: #f1f5f9; padding: 3px 6px; border-radius: 4px; font-size: 12px; }
.params-dialog ::v-deep .el-dialog { max-width: calc(100vw - 32px); }
.main-content { min-width: 0; min-height: 0; flex: 1; padding: 0; overflow: hidden; }
@media (max-width: 768px) { .main-content { padding: 0; } }
</style>
