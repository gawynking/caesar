<template>
  <div class="maintenance-page">
    <div class="maintenance-heading">
      <div><div class="maintenance-kicker">SYSTEM MANAGEMENT</div><h2>{{ config.title }}</h2><p>{{ config.description }}</p></div>
      <el-button type="primary" icon="el-icon-plus" size="small" @click="openCreate">{{ config.createLabel }}</el-button>
    </div>
    <div class="maintenance-panel">
      <div class="maintenance-tools"><el-input v-model.trim="keyword" clearable size="small" prefix-icon="el-icon-search" placeholder="搜索当前列表" class="maintenance-search" /><span>共 {{ filteredRows.length }} 条</span><el-button type="text" icon="el-icon-refresh" @click="load">刷新</el-button></div>
      <el-table v-loading="loading" :data="filteredRows" stripe size="small" empty-text="暂无记录" class="maintenance-table">
        <el-table-column v-for="column in config.columns" :key="column.key" :label="column.label" :min-width="column.width || 130" show-overflow-tooltip>
          <template slot-scope="scope"><span :class="{ 'missing-reference': column.key === 'menuName' && !scope.row.menuName }">{{ display(scope.row, column.key) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" :width="kind === 'datasource' ? 190 : 150" fixed="right"><template slot-scope="scope"><el-button v-if="kind === 'datasource'" type="text" :loading="testingId === scope.row.id" @click="testDatasource(scope.row)">测试</el-button><el-button type="text" @click="openEdit(scope.row)">编辑</el-button><el-button v-if="canDelete(scope.row)" type="text" class="danger-action" @click="remove(scope.row)">删除</el-button></template></el-table-column>
      </el-table>
    </div>
    <el-dialog :title="(editingId == null ? '新增' : '编辑') + config.title" :visible.sync="dialogVisible" width="620px" append-to-body :close-on-click-modal="false" class="maintenance-dialog">
      <el-form :model="form" label-width="125px" size="small">
        <el-form-item v-for="field in formFields" :key="field.key" :label="field.label" :required="field.required !== false">
          <el-select v-if="field.type === 'select'" v-model="form[field.key]" filterable class="full-width" :disabled="editingId != null && field.lockEdit" placeholder="请选择">
            <el-option v-for="option in fieldOptions(field)" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
          <el-switch v-else-if="field.type === 'switch'" v-model="form[field.key]" :active-value="1" :inactive-value="0" />
          <el-input v-else-if="field.type === 'textarea'" v-model="form[field.key]" type="textarea" :rows="field.rows || 4" :placeholder="field.placeholder || ''" />
          <el-input v-else v-model.trim="form[field.key]" :type="field.type === 'password' ? 'password' : 'text'" :show-password="field.type === 'password'" :disabled="editingId != null && field.lockEdit" :placeholder="field.placeholder || ''" />
          <div v-if="field.help" class="field-help">{{ field.help }}</div>
        </el-form-item>
      </el-form>
      <span slot="footer"><el-button size="small" @click="dialogVisible = false">取消</el-button><el-button type="primary" size="small" :loading="saving" @click="save">保存</el-button></span>
    </el-dialog>
  </div>
</template>
<script>
import { systemApi } from '../services/systemApi';

const definitions = {
  datasource: {
    title: '数据源管理', description: '维护执行引擎在测试和生产环境的连接配置。已保存的密码不会返回到页面。', createLabel: '新增数据源', resource: 'datasources',
    columns: [{ key: 'datasourceName', label: '名称', width: 180 }, { key: 'datasourceType', label: '环境' }, { key: 'engineName', label: '执行引擎' }, { key: 'connection', label: '连接地址', width: 250 }, { key: 'connectionUsername', label: '连接用户名' }, { key: 'updateTime', label: '更新时间', width: 180 }],
    fields: [{ key: 'datasourceName', label: '数据源名称' }, { key: 'datasourceType', label: '环境', type: 'select', choices: [{ value: 1, label: '测试' }, { value: 2, label: '生产' }] }, { key: 'engine', label: '执行引擎', type: 'select', source: 'engines' }, { key: 'url', label: 'JDBC URL', required: false, placeholder: 'Doris / StarRocks / MySQL 使用' }, { key: 'ipAddr', label: '客户端地址', required: false, placeholder: 'Hive / Spark / Flink 使用' }, { key: 'username', label: '用户名', required: false }, { key: 'password', label: '密码', type: 'password', required: false, help: '编辑时留空表示保留原密码' }, { key: 'dbName', label: '默认数据库', required: false }]
  },
  'directory-mapping': {
    title: '目录与数据库映射', description: '为用户组的任务目录设置服务标识和数据库层级。失效目录会在列表中标出。', createLabel: '新增映射', resource: 'mappings',
    columns: [{ key: 'groupName', label: '用户组' }, { key: 'serviceTag', label: '服务标识' }, { key: 'menuName', label: '任务目录' }, { key: 'menuIndex', label: '目录索引' }, { key: 'levelTag', label: '层级' }, { key: 'isTest', label: '测试目录' }],
    fields: [{ key: 'groupId', label: '用户组', type: 'select', source: 'groups' }, { key: 'serviceTag', label: '服务标识' }, { key: 'menuIndex', label: '任务目录', type: 'select', source: 'folders' }, { key: 'levelTag', label: '数据库层级' }, { key: 'isTest', label: '测试目录', type: 'switch', required: false }]
  },
  'dqc-library': {
    title: 'DQC 规则库', description: '管理可应用到任务的数据质量规则模板。已应用的规则不会随模板编辑自动改写。', createLabel: '新增规则', resource: 'dqc-library',
    columns: [{ key: 'ruleCode', label: '规则编码', width: 170 }, { key: 'ruleName', label: '规则名称', width: 180 }, { key: 'category', label: '分类' }, { key: 'ruleKind', label: '类型' }, { key: 'periodUnit', label: '周期' }, { key: 'defaultThreshold', label: '默认阈值' }, { key: 'enabled', label: '状态' }],
    fields: [{ key: 'ruleCode', label: '规则编码', lockEdit: true, placeholder: '大写字母、数字和下划线' }, { key: 'category', label: '分类' }, { key: 'ruleName', label: '规则名称' }, { key: 'description', label: '说明', type: 'textarea', rows: 2 }, { key: 'ruleKind', label: '规则类型', type: 'select', choices: [{ value: 'SQL', label: 'SQL' }, { value: 'MOM', label: '环比' }, { value: 'YOY', label: '同比' }] }, { key: 'periodUnit', label: '对比周期', type: 'select', compareOnly: true, choices: [{ value: 'day', label: '日' }, { value: 'week', label: '周' }, { value: 'month', label: '月' }] }, { key: 'sqlTemplate', label: '规则 SQL', type: 'textarea', rows: 7, help: '同环比只写一条查询，返回 current_metric、previous_metric 两列；时间窗口变量为 ${current_period_start}、${current_period_end}、${previous_period_start}、${previous_period_end}。' }, { key: 'defaultThreshold', label: '默认阈值', required: false, compareOnly: true }, { key: 'requiresColumn', label: '需要字段', type: 'switch', required: false }, { key: 'requiresPartitionColumn', label: '需要分区字段', type: 'switch', required: false }, { key: 'enabled', label: '启用', type: 'switch', required: false }]
  },
  'review-config': {
    title: '审核配置', description: '按用户组和任务类型配置审核人。审核人必须是该组的活跃成员。', createLabel: '新增审核配置', resource: 'review-configs',
    columns: [{ key: 'groupName', label: '用户组' }, { key: 'taskType', label: '任务类型' }, { key: 'reviewerName', label: '审核人' }, { key: 'reviewDesc', label: '审核说明', width: 250 }, { key: 'updateTime', label: '更新时间', width: 180 }],
    fields: [{ key: 'groupId', label: '用户组', type: 'select', source: 'groups' }, { key: 'taskType', label: '任务类型', type: 'select', choices: [{ value: 1, label: '离线任务' }, { value: 2, label: '实时任务' }] }, { key: 'reviewUser', label: '审核人', type: 'select', source: 'users' }, { key: 'reviewDesc', label: '审核说明', type: 'textarea', rows: 2, required: false }]
  }
};

function unwrap(response) {
  const body = response && response.data;
  if (!body || body.status !== 'success') throw new Error((body && body.message) || '操作失败');
  return body.data && body.data.items;
}

export default {
  name: 'MaintenancePage', props: { kind: { type: String, required: true } },
  data() { return { rows: [], options: {}, keyword: '', loading: false, saving: false, testingId: null, dialogVisible: false, editingId: null, form: {} }; },
  computed: {
    config() { return definitions[this.kind]; },
    filteredRows() { const q = this.keyword.toLocaleLowerCase(); return this.rows.filter(row => !q || Object.values(row).some(value => String(value == null ? '' : value).toLocaleLowerCase().includes(q))); },
    formFields() { return this.config.fields.filter(field => !field.compareOnly || this.form.ruleKind === 'MOM' || this.form.ruleKind === 'YOY'); }
  },
  mounted() { this.load(); },
  methods: {
    async load() { this.loading = true; try { const [rows, options] = await Promise.all([systemApi.listMaintenance(this.config.resource), systemApi.getMaintenanceOptions()]); this.rows = unwrap(rows) || []; this.options = unwrap(options) || {}; } catch (error) { this.$message.error(error.message || '加载失败'); } finally { this.loading = false; } },
    display(row, key) {
      if (key === 'connection') return (row.info && (row.info.url || row.info.ipAddr)) || '—';
      if (key === 'connectionUsername') return (row.info && row.info.username) || '—';
      if (key === 'datasourceType') return Number(row[key]) === 1 ? '测试' : '生产';
      if (key === 'isTest') return Number(row[key]) === 1 ? '是' : '否';
      if (key === 'taskType') return Number(row[key]) === 1 ? '离线任务' : '实时任务';
      if (key === 'enabled') return Number(row[key]) === 1 ? '启用' : '停用';
      if (key === 'periodUnit') return ({ day: '日', week: '周', month: '月' })[row[key]] || '—';
      return row[key] == null || row[key] === '' ? '—' : row[key];
    },
    fieldOptions(field) {
      if (field.choices) return field.choices;
      const rows = (this.options[field.source] || []).filter(row => field.source !== 'users' || Number(row.groupId) === Number(this.form.groupId));
      return rows.map(row => ({ value: field.source === 'folders' ? row.menuIndex : row.id, label: field.source === 'groups' ? row.groupName : field.source === 'users' ? row.username : field.source === 'engines' ? `${row.id} · ${row.engineType}` : `${row.parentName} / ${row.menuName}` }));
    },
    openCreate() { this.editingId = null; this.form = { datasourceType: 1, taskType: 1, ruleKind: 'SQL', periodUnit: 'day', enabled: 1, requiresColumn: 0, requiresPartitionColumn: 0, isTest: 0 }; this.dialogVisible = true; },
    openEdit(row) { this.editingId = row.id; this.form = { ...row, ...(row.info || {}), password: '' }; this.dialogVisible = true; },
    canDelete() { return true; },
    async testDatasource(row) {
      this.testingId = row.id;
      try { const message = unwrap(await systemApi.testDatasource(row.id)); this.$message.success(message || '连接成功'); }
      catch (error) { this.$message.error(error.message || '连接失败'); }
      finally { this.testingId = null; }
    },
    payload() { if (this.kind !== 'datasource') return this.form; const { datasourceName, datasourceType, engine, url, ipAddr, username, password, dbName } = this.form; return { datasourceName, datasourceType, engine, info: { ...(this.form.info || {}), url, ipAddr, username, password, dbName } }; },
    async save() {
      const missing = this.formFields.find(field => field.required !== false && field.type !== 'switch' && (this.form[field.key] == null || String(this.form[field.key]).trim() === ''));
      if (missing) return this.$message.warning(`请填写${missing.label}`);
      this.saving = true;
      try { const payload = this.payload(); const response = this.editingId == null ? await systemApi.createMaintenance(this.config.resource, payload) : await systemApi.updateMaintenance(this.config.resource, this.editingId, payload); unwrap(response); this.$message.success('保存成功'); this.dialogVisible = false; await this.load(); }
      catch (error) { this.$message.error(error.message || '保存失败'); } finally { this.saving = false; }
    },
    async remove(row) {
      try { await this.$confirm(`确定删除“${row.ruleName || row.datasourceName || row.serviceTag || row.reviewerName || row.id}”吗？`, '确认删除', { type: 'warning' }); unwrap(await systemApi.deleteMaintenance(this.config.resource, row.id)); this.$message.success('删除成功'); await this.load(); }
      catch (error) { if (error !== 'cancel') this.$message.error(error.message || '删除失败'); }
    }
  }
};
</script>
<style scoped>
.maintenance-page { padding: 26px 30px 36px; min-width: 720px; color: #1f2937; }
.maintenance-heading { display: flex; justify-content: space-between; align-items: center; gap: 24px; margin-bottom: 22px; }
.maintenance-heading h2 { font-size: 23px; margin: 6px 0 6px; font-weight: 650; }
.maintenance-heading p { margin: 0; color: #64748b; font-size: 13px; }
.maintenance-kicker { color: #64748b; font-size: 10px; font-weight: 700; letter-spacing: 1.5px; }
.maintenance-panel { background: #fff; border: 1px solid #e2e8f0; border-radius: 10px; overflow: hidden; }
.maintenance-tools { display: flex; align-items: center; gap: 16px; padding: 15px 18px; color: #94a3b8; font-size: 12px; border-bottom: 1px solid #edf1f6; }
.maintenance-search { width: 260px; margin-right: auto; }
.maintenance-table { width: 100%; }
.danger-action, .missing-reference { color: #e55b5b; }
.full-width { width: 100%; }
.field-help { color: #94a3b8; font-size: 12px; line-height: 18px; }
</style>
