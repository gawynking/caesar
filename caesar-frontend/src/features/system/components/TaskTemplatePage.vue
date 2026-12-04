<template>
  <div class="template-page">
    <div class="template-heading">
      <div><div class="template-kicker">SYSTEM MANAGEMENT</div><h2>任务模板管理</h2><p>模板只属于创建人。选择资源模板类型后加载标准脚本，保存时由服务端校验章节、占位符和执行引擎。</p></div>
      <el-button type="primary" icon="el-icon-plus" size="small" @click="openCreate">新增模板</el-button>
    </div>
    <div class="template-panel">
      <div class="template-tools"><el-input v-model.trim="keyword" clearable size="small" prefix-icon="el-icon-search" placeholder="搜索我的模板" class="template-search" /><span>我的模板 · {{ filteredRows.length }} 条</span><el-button type="text" icon="el-icon-refresh" @click="load">刷新</el-button></div>
      <el-table v-loading="loading" :data="filteredRows" stripe size="small" empty-text="暂无模板" class="template-table">
        <el-table-column prop="tempName" label="模板名称" min-width="200" />
        <el-table-column label="模板类型" min-width="150"><template slot-scope="scope">{{ templateLabel(scope.row.engine) }}</template></el-table-column>
        <el-table-column label="默认模板" width="120"><template slot-scope="scope"><el-tag size="mini" :type="Number(scope.row.isDefault) === 1 ? 'success' : 'info'">{{ Number(scope.row.isDefault) === 1 ? '是' : '否' }}</el-tag></template></el-table-column>
        <el-table-column prop="updateTime" label="更新时间" min-width="190" />
        <el-table-column label="操作" width="140" fixed="right"><template slot-scope="scope"><el-button type="text" @click="openEdit(scope.row)">编辑</el-button><el-button type="text" class="danger" @click="remove(scope.row)">删除</el-button></template></el-table-column>
      </el-table>
    </div>
    <el-dialog :title="editingId == null ? '新增任务模板' : '编辑任务模板'" :visible.sync="dialogVisible" width="min(860px, calc(100vw - 32px))" append-to-body :close-on-click-modal="false">
      <el-form :model="form" label-width="110px" size="small">
        <el-form-item label="所属用户"><el-input :value="username" disabled /></el-form-item>
        <el-form-item label="模板名称" required><el-input v-model.trim="form.tempName" maxlength="256" show-word-limit placeholder="请输入模板名称" /></el-form-item>
        <el-form-item label="模板类型" required>
          <el-select v-model="form.engine" class="full-width" placeholder="选择 resources 中的模板" @change="selectTemplate">
            <el-option v-for="item in catalog" :key="item.engine" :label="item.templateType" :value="item.engine" />
          </el-select>
        </el-form-item>
        <el-form-item label="默认模板"><el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" /><span class="form-help">同一用户、同一模板类型只保留一个默认模板</span></el-form-item>
        <el-form-item label="模板脚本" required>
          <div class="script-toolbar"><span>可修改业务 SQL；章节、元信息和资源占位符必须保留</span><el-button type="text" :disabled="!selectedCatalog" @click="restoreScript">还原资源模板</el-button></div>
          <el-input v-model="form.taskScript" type="textarea" :rows="18" class="script-input" placeholder="先选择模板类型" />
        </el-form-item>
      </el-form>
      <span slot="footer"><el-button size="small" @click="dialogVisible = false">取消</el-button><el-button type="primary" size="small" :loading="saving" @click="save">保存</el-button></span>
    </el-dialog>
  </div>
</template>

<script>
import { systemApi } from '../services/systemApi';

function unwrap(response) {
  const body = response && response.data;
  if (!body || body.status !== 'success') throw new Error((body && body.message) || '操作失败');
  return body.data && body.data.items;
}

export default {
  name: 'TaskTemplatePage',
  data() { return { rows: [], catalog: [], keyword: '', loading: false, saving: false, dialogVisible: false, editingId: null, form: { tempName: '', engine: null, isDefault: 0, taskScript: '' } }; },
  computed: {
    username() { return sessionStorage.getItem('loginUser') || ''; },
    selectedCatalog() { return this.catalog.find(item => Number(item.engine) === Number(this.form.engine)); },
    filteredRows() { const q = this.keyword.toLocaleLowerCase(); return this.rows.filter(row => !q || [row.tempName, this.templateLabel(row.engine)].some(value => String(value || '').toLocaleLowerCase().includes(q))); }
  },
  mounted() { this.load(); },
  methods: {
    async load() {
      this.loading = true;
      try {
        const [rows, catalog] = await Promise.all([systemApi.listMaintenance('task-templates'), systemApi.getTaskTemplateCatalog()]);
        this.rows = unwrap(rows) || [];
        this.catalog = unwrap(catalog) || [];
      } catch (error) { this.$message.error(error.message || '加载模板失败'); }
      finally { this.loading = false; }
    },
    templateLabel(engine) { const item = this.catalog.find(row => Number(row.engine) === Number(engine)); return item ? item.templateType : '待选择资源模板'; },
    openCreate() { this.editingId = null; this.form = { tempName: '', engine: null, isDefault: 0, taskScript: '' }; this.dialogVisible = true; },
    openEdit(row) { this.editingId = row.id; this.form = { tempName: row.tempName, engine: row.engine, isDefault: Number(row.isDefault), taskScript: row.taskScript || '' }; this.dialogVisible = true; },
    selectTemplate() { this.form.taskScript = this.selectedCatalog ? this.selectedCatalog.script : ''; },
    restoreScript() { if (this.selectedCatalog) this.$confirm('确定用资源模板覆盖当前脚本吗？', '还原模板', { type: 'warning' }).then(() => { this.form.taskScript = this.selectedCatalog.script; }).catch(() => {}); },
    async save() {
      if (!this.form.tempName.trim()) return this.$message.warning('请填写模板名称');
      if (!this.selectedCatalog) return this.$message.warning('请选择模板类型');
      if (!this.form.taskScript.trim()) return this.$message.warning('请填写模板脚本');
      this.saving = true;
      try {
        const response = this.editingId == null
          ? await systemApi.createMaintenance('task-templates', this.form)
          : await systemApi.updateMaintenance('task-templates', this.editingId, this.form);
        unwrap(response);
        this.$message.success('模板已保存');
        this.dialogVisible = false;
        await this.load();
      } catch (error) { this.$message.error(error.message || '保存模板失败'); }
      finally { this.saving = false; }
    },
    async remove(row) {
      try {
        await this.$confirm(`确定删除“${row.tempName}”吗？`, '删除模板', { type: 'warning' });
        unwrap(await systemApi.deleteMaintenance('task-templates', row.id));
        this.$message.success('模板已删除');
        await this.load();
      } catch (error) { if (error !== 'cancel') this.$message.error(error.message || '删除模板失败'); }
    }
  }
};
</script>

<style scoped>
.template-page{padding:26px 30px 36px;min-width:720px;color:#1f2937}.template-heading{display:flex;justify-content:space-between;align-items:center;gap:24px;margin-bottom:22px}.template-heading h2{font-size:23px;margin:6px 0;font-weight:650}.template-heading p{margin:0;color:#64748b;font-size:13px}.template-kicker{color:#64748b;font-size:10px;font-weight:700;letter-spacing:1.5px}.template-panel{background:#fff;border:1px solid #e2e8f0;border-radius:10px;overflow:hidden}.template-tools{display:flex;align-items:center;gap:16px;padding:15px 18px;color:#94a3b8;font-size:12px;border-bottom:1px solid #edf1f6}.template-search{width:260px;margin-right:auto}.template-table{width:100%}.danger{color:#e55b5b}.full-width{width:100%}.form-help{margin-left:12px;color:#94a3b8;font-size:12px}.script-toolbar{display:flex;justify-content:space-between;align-items:center;color:#94a3b8;font-size:12px}.script-input ::v-deep textarea{font-family:ui-monospace,SFMono-Regular,Menlo,Consolas,monospace;line-height:1.5}
</style>
