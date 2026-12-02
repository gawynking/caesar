<template>
  <section class="workbench-panel">
    <header class="workbench-panel-head">
      <div><h3>{{ titles[mode] }}</h3><p>{{ descriptions[mode] }}</p></div>
      <div>
        <el-button size="small" icon="el-icon-refresh" @click="load">刷新</el-button>
        <el-button v-if="mode === 'cases'" size="small" type="primary" @click="editCase()">添加用例</el-button>
        <el-button v-if="mode === 'dqc'" size="small" type="primary" @click="editDqc()">添加规则</el-button>
        <el-button v-if="mode === 'sla' && sla" size="small" type="primary" :loading="saving" @click="saveSla">保存配置</el-button>
        <el-button v-if="mode === 'runs' && !realtime" size="small" type="primary" @click="backfillVisible = true">数据回刷</el-button>
      </div>
    </header>

    <template v-if="mode === 'cases'">
      <el-table :data="cases" v-loading="loading" class="workbench-table" empty-text="暂无测试用例">
        <el-table-column prop="ruleName" label="测试用例" min-width="180" />
        <el-table-column prop="sqlText" label="SQL" min-width="480" show-overflow-tooltip><template slot-scope="scope"><code>{{ scope.row.sqlText }}</code></template></el-table-column>
        <el-table-column label="状态" width="90"><template slot-scope="scope">{{ scope.row.enabled ? '启用' : '停用' }}</template></el-table-column>
        <el-table-column label="操作" width="210" align="right"><template slot-scope="scope"><el-button type="text" @click="runCase(scope.row)">运行</el-button><el-button type="text" @click="editCase(scope.row)">编辑</el-button><el-button type="text" class="danger-action" @click="remove('cases', scope.row.id)">删除</el-button></template></el-table-column>
      </el-table>
      <div class="workbench-subhead"><div><h4>测试用户</h4><p>指定可参与当前任务测试的账号</p></div><el-button size="small" @click="userVisible = true">添加用户</el-button></div>
      <el-table :data="users" class="workbench-table" empty-text="暂无测试用户"><el-table-column prop="username" label="用户名" /><el-table-column prop="createTime" label="添加时间" /><el-table-column label="操作" width="100" align="right"><template slot-scope="scope"><el-button type="text" class="danger-action" @click="remove('test-users', scope.row.id)">移除</el-button></template></el-table-column></el-table>
    </template>

    <template v-if="mode === 'runs'">
      <el-table :data="runs" v-loading="loading" class="workbench-table" empty-text="暂无运行记录">
        <el-table-column prop="id" label="运行 ID" width="100" /><el-table-column prop="version" label="版本" width="90" />
        <el-table-column label="环境" width="130"><template slot-scope="scope">{{ scope.row.environment === 'production' ? '生产' : '测试' }}</template></el-table-column>
        <el-table-column label="状态" width="120"><template slot-scope="scope"><el-tag size="mini" :type="scope.row.isSuccess === 1 ? 'success' : scope.row.endTime ? 'danger' : 'info'">{{ scope.row.isSuccess === 1 ? '成功' : scope.row.endTime ? '失败' : '运行中' }}</el-tag></template></el-table-column>
        <el-table-column prop="beginTime" label="开始时间" min-width="170" /><el-table-column prop="endTime" label="结束时间" min-width="170" />
        <el-table-column label="操作" width="110" align="right"><template slot-scope="scope"><el-button type="text" @click="showLog(scope.row)">运行日志</el-button></template></el-table-column>
      </el-table>
      <p v-if="realtime" class="workbench-hint">实时任务持续运行；此处显示任务启动与测试记录，流任务不提供日期回刷。</p>
    </template>

    <template v-if="mode === 'dqc'">
      <el-table :data="rules" v-loading="loading" class="workbench-table" empty-text="暂无监控规则">
        <el-table-column prop="ruleName" label="规则名称" min-width="170" /><el-table-column label="类型" width="110"><template slot-scope="scope">{{ kindNames[scope.row.ruleKind] }}</template></el-table-column>
        <el-table-column prop="sqlText" label="监控 SQL" min-width="280" show-overflow-tooltip /><el-table-column prop="alertUsername" label="预警负责人" width="130" />
        <el-table-column label="状态" width="90"><template slot-scope="scope">{{ scope.row.enabled ? '启用' : '停用' }}</template></el-table-column>
        <el-table-column label="操作" width="150" align="right"><template slot-scope="scope"><el-button type="text" @click="editDqc(scope.row)">编辑</el-button><el-button type="text" class="danger-action" @click="remove('dqc', scope.row.id)">删除</el-button></template></el-table-column>
      </el-table>
      <div class="workbench-subhead"><div><h4>监控预警</h4><p>规则触发后由预警负责人处理</p></div></div>
      <alert-table :rows="alerts" @ack="ack" />
    </template>

    <template v-if="mode === 'sla'">
      <div v-if="!sla" class="sla-empty"><el-empty description="暂无 SLA 配置"><el-button size="small" type="primary" @click="editSla">配置 SLA</el-button></el-empty></div>
      <el-form v-else :model="sla" label-position="top" class="sla-form" size="small">
        <el-form-item label="任务优先级"><el-select v-model="sla.priority" style="width:100%"><el-option :value="1" label="低" /><el-option :value="2" label="中" /><el-option :value="3" label="高" /></el-select></el-form-item>
        <el-form-item label="延迟阈值（分钟）"><el-input-number v-model="sla.maxDelayMinutes" :min="1" :max="525600" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="预警负责人"><el-input v-model.trim="sla.alertUsername" placeholder="输入系统用户名" /></el-form-item>
        <el-form-item label="启用延迟预警"><el-switch v-model="sla.enabled" /></el-form-item>
      </el-form>
      <p class="workbench-hint">高优先级任务会写入调度配置；上线任务超过阈值仍无成功生产运行时产生预警。</p>
      <div class="workbench-subhead"><div><h4>延迟预警</h4><p>最近 100 条告警记录</p></div></div>
      <alert-table :rows="alerts" source="SLA" @ack="ack" />
    </template>

    <el-dialog title="测试用例 · SQL" :visible.sync="caseVisible" width="720px" append-to-body><el-form :model="caseForm" label-position="top"><el-form-item label="用例名称"><el-input v-model.trim="caseForm.ruleName" maxlength="128" /></el-form-item><el-form-item label="查询 SQL"><el-input v-model="caseForm.sqlText" type="textarea" :rows="9" placeholder="SELECT ..." class="sql-input" /></el-form-item><el-form-item label="启用"><el-switch v-model="caseForm.enabled" /></el-form-item></el-form><span slot="footer"><el-button @click="caseVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveCase">保存</el-button></span></el-dialog>
    <el-dialog title="添加测试用户" :visible.sync="userVisible" width="420px" append-to-body><el-input v-model.trim="newUsername" placeholder="系统用户名" /><span slot="footer"><el-button @click="userVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="addUser">添加</el-button></span></el-dialog>
    <el-dialog title="DQC 监控规则" :visible.sync="dqcVisible" width="760px" append-to-body><el-form :model="dqcForm" label-position="top"><el-row :gutter="16"><el-col :span="14"><el-form-item label="规则名称"><el-input v-model.trim="dqcForm.ruleName" /></el-form-item></el-col><el-col :span="10"><el-form-item label="规则类型"><el-select v-model="dqcForm.ruleKind" style="width:100%"><el-option value="SQL" label="SQL 阈值" /><el-option value="MOM" label="环比" /><el-option value="YOY" label="同比" /></el-select></el-form-item></el-col></el-row><el-form-item label="当前值 SQL（返回单个数值；SQL 规则以结果大于 0 为异常）"><el-input v-model="dqcForm.sqlText" type="textarea" :rows="5" class="sql-input" placeholder="SELECT ..." /></el-form-item><el-form-item v-if="dqcForm.ruleKind !== 'SQL'" label="对比期 SQL"><el-input v-model="dqcForm.baselineSql" type="textarea" :rows="4" class="sql-input" placeholder="SELECT ..." /></el-form-item><el-row :gutter="16"><el-col v-if="dqcForm.ruleKind !== 'SQL'" :span="12"><el-form-item label="变化阈值（%）"><el-input-number v-model="dqcForm.thresholdPercent" :min="0" :max="10000" style="width:100%" /></el-form-item></el-col><el-col :span="12"><el-form-item label="预警负责人"><el-input v-model.trim="dqcForm.alertUsername" placeholder="系统用户名" /></el-form-item></el-col></el-row><el-form-item label="启用"><el-switch v-model="dqcForm.enabled" /></el-form-item></el-form><span slot="footer"><el-button @click="dqcVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveDqc">保存</el-button></span></el-dialog>
    <el-dialog :title="'运行日志 · ' + logId" :visible.sync="logVisible" width="75%" append-to-body><pre class="run-log">{{ logText || '暂无日志' }}</pre></el-dialog>
    <el-dialog :title="'测试结果 · ' + caseResultName" :visible.sync="resultVisible" width="75%" append-to-body><el-table :data="caseResults" border max-height="480" empty-text="SQL 未返回数据"><el-table-column v-for="column in caseColumns" :key="column" :prop="column" :label="column" min-width="140" show-overflow-tooltip /></el-table><p class="workbench-hint">最多展示 100 行</p></el-dialog>
    <el-dialog title="数据回刷" :visible.sync="backfillVisible" width="440px" append-to-body><el-form :model="backfill" label-position="top"><el-form-item label="回刷周期"><el-select v-model="backfill.period" style="width:100%"><el-option value="day" label="按日" /><el-option value="month" label="按月" /></el-select></el-form-item><el-form-item label="开始日期"><el-date-picker v-model="backfill.startDate" value-format="yyyy-MM-dd" type="date" style="width:100%" /></el-form-item><el-form-item label="结束日期"><el-date-picker v-model="backfill.endDate" value-format="yyyy-MM-dd" type="date" style="width:100%" /></el-form-item></el-form><span slot="footer"><el-button @click="backfillVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitBackfill">提交回刷</el-button></span></el-dialog>
  </section>
</template>

<script>
import { taskWorkbenchApi } from '../services/taskWorkbenchApi';
import { developmentApi } from '../services/developmentApi';

const AlertTable = {
  props: ['rows', 'source'],
  template: `<el-table :data="filtered" class="workbench-table" empty-text="暂无预警"><el-table-column prop="createTime" label="触发时间" width="180"/><el-table-column prop="message" label="预警内容" min-width="300"/><el-table-column prop="alertUsername" label="负责人" width="130"/><el-table-column label="状态" width="90"><template slot-scope="s">{{ s.row.status === 'open' ? '待处理' : '已确认' }}</template></el-table-column><el-table-column label="操作" width="90" align="right"><template slot-scope="s"><el-button v-if="s.row.status === 'open'" type="text" @click="$emit('ack', s.row.id)">确认</el-button></template></el-table-column></el-table>`,
  computed: { filtered() { return this.source ? this.rows.filter(row => row.sourceType === this.source) : this.rows; } }
};
export default {
  name: 'TaskWorkbenchPanel', components: { AlertTable },
  props: { mode: { type: String, required: true }, taskName: { type: String, required: true }, version: { type: Number, default: null }, realtime: { type: Boolean, default: false } },
  data() { return { titles: { cases: '测试用例', runs: '任务运维', dqc: 'DQC 数据质量', sla: 'SLA 服务等级' }, descriptions: { cases: '使用 SQL 定义测试规则与测试用户', runs: '查看执行记录、运行日志与数据回刷', dqc: '上线后按 SQL、同比和环比规则监控数据', sla: '配置执行优先级与延迟预警' }, kindNames: { SQL: 'SQL', MOM: '环比', YOY: '同比' }, loading: false, saving: false, cases: [], users: [], runs: [], rules: [], alerts: [], caseResults: [], caseColumns: [], caseResultName: '', resultVisible: false, sla: null, caseForm: {}, dqcForm: {}, caseVisible: false, dqcVisible: false, userVisible: false, logVisible: false, backfillVisible: false, newUsername: '', logId: '', logText: '', backfill: { period: '', startDate: '', endDate: '' } }; },
  watch: { taskName() { this.load(); } }, mounted() { this.load(); },
  methods: {
    async get(path) { const res = await taskWorkbenchApi.list(path, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); return res.data.data.items; },
    async post(path, body) { const res = await taskWorkbenchApi.create(path, body); if (res.data.status !== 'success') throw new Error(res.data.message); return res.data.data.items; },
    async load() { if (!this.taskName) return; this.loading = true; try { if (this.mode === 'cases') [this.cases, this.users] = await Promise.all([this.get('cases'), this.get('test-users')]); if (this.mode === 'runs') this.runs = await this.get('runs'); if (this.mode === 'dqc') [this.rules, this.alerts] = await Promise.all([this.get('dqc'), this.get('alerts')]); if (this.mode === 'sla') { const [sla, alerts] = await Promise.all([this.get('sla'), this.get('alerts')]); this.alerts = alerts; this.sla = sla ? { ...sla, enabled: !!sla.enabled } : null; } } catch (e) { this.$message.error(e.message || '加载失败'); } finally { this.loading = false; } },
    editCase(row) { this.caseForm = row ? { ...row, enabled: !!row.enabled } : { ruleName: '', sqlText: '', enabled: false }; this.caseVisible = true; },
    editDqc(row) { this.dqcForm = row ? { ...row, enabled: !!row.enabled } : { ruleName: '', ruleKind: '', sqlText: '', baselineSql: '', thresholdPercent: null, alertUsername: '', enabled: false }; this.dqcVisible = true; },
    editSla() { this.sla = { priority: null, maxDelayMinutes: null, alertUsername: '', enabled: false }; },
    async saveCase() { await this.save('cases', { ...this.caseForm, taskName: this.taskName }, 'caseVisible'); },
    async saveDqc() { await this.save('dqc', { ...this.dqcForm, taskName: this.taskName }, 'dqcVisible'); },
    async saveSla() { await this.save('sla', { ...this.sla, taskName: this.taskName }); },
    async save(path, body, dialog) { this.saving = true; try { await this.post(path, body); this.$message.success('保存成功'); if (dialog) this[dialog] = false; await this.load(); return true; } catch (e) { this.$message.error(e.message || '保存失败'); return false; } finally { this.saving = false; } },
    async addUser() { if (!this.newUsername) return this.$message.warning('请输入用户名'); if (await this.save('test-users', { taskName: this.taskName, username: this.newUsername }, 'userVisible')) this.newUsername = ''; },
    async remove(path, id) { try { await this.$confirm('确定删除这条记录？', '确认删除', { type: 'warning' }); const res = await taskWorkbenchApi.remove(path, id, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); await this.load(); } catch (e) { if (e !== 'cancel') this.$message.error(e.message || '删除失败'); } },
    async showLog(row) { this.logId = row.id; this.logVisible = true; this.logText = '加载中…'; try { this.logText = await this.get('runs/' + row.id + '/log'); } catch (e) { this.logText = e.message || '读取失败'; } },
    async runCase(row) { try { const res = await taskWorkbenchApi.runCase(row.id, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); this.caseResults = res.data.data.items; this.caseColumns = this.caseResults.length ? Object.keys(this.caseResults[0]) : []; this.caseResultName = row.ruleName; this.resultVisible = true; } catch (e) { this.$message.error(e.message || '运行失败'); } },
    async ack(id) { try { const res = await taskWorkbenchApi.acknowledgeAlert(id, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); await this.load(); } catch (e) { this.$message.error(e.message || '确认失败'); } },
    async submitBackfill() { if (!this.backfill.startDate || !this.backfill.endDate || this.backfill.startDate > this.backfill.endDate) return this.$message.warning('请选择有效的回刷日期'); this.saving = true; try { const res = await developmentApi.refresh({ taskName: this.taskName, version: this.version, environment: 'production', period: this.backfill.period, startDate: this.backfill.startDate, endDate: this.backfill.endDate, username: sessionStorage.getItem('loginUser') }); if (res.data.status !== 'success') throw new Error(res.data.message); this.$message.success('回刷已提交'); this.backfillVisible = false; await this.load(); } catch (e) { this.$message.error(e.message || '回刷失败'); } finally { this.saving = false; } }
  }
};
</script>

<style scoped>
.workbench-panel{width:100%;min-height:calc(100vh - 240px);padding:28px 32px;background:#f4f7fb;box-sizing:border-box;color:#26354d}.workbench-panel-head,.workbench-subhead{display:flex;align-items:center;justify-content:space-between;gap:24px;border-bottom:1px solid #dce4ef;padding-bottom:20px;margin-bottom:20px}.workbench-panel-head h3{font-size:22px;margin:0 0 6px}.workbench-panel-head p,.workbench-subhead p{color:#8b9bb2;margin:0}.workbench-subhead{margin:36px 0 18px}.workbench-subhead h4{margin:0 0 5px;font-size:16px}.workbench-table{width:100%;border:1px solid #e1e8f2;border-radius:8px;overflow:hidden}.workbench-table code{font-family:monospace;color:#3d5b80}.danger-action{color:#e56c6c}.sla-form{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px 28px;max-width:920px}.sla-empty{max-width:920px;min-height:260px;display:grid;place-items:center;background:#fff;border:1px solid #e1e8f2;border-radius:8px}.workbench-hint{color:#8293ad;margin:22px 0}.run-log{max-height:60vh;overflow:auto;padding:20px;background:#152033;color:#e3edfb;white-space:pre-wrap;word-break:break-word;border-radius:6px;font-size:12px;line-height:1.6}.sql-input /deep/ textarea{font-family:monospace;line-height:1.5}@media(max-width:800px){.workbench-panel{padding:18px}.sla-form{grid-template-columns:1fr}.workbench-panel-head{align-items:flex-start;flex-direction:column}}
</style>
