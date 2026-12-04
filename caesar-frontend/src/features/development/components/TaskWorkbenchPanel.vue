<template>
  <section class="workbench-panel" :class="{ 'is-cases-panel': mode === 'cases', 'is-runs-panel': mode === 'runs', 'is-quality-panel': mode === 'quality' }">
    <header v-if="mode === 'cases'" class="cases-toolbar">
      <span class="cases-count">{{ cases.length }} 个用例</span>
      <div class="cases-actions">
        <el-button size="small" icon="el-icon-refresh" @click="load">刷新</el-button>
        <el-button size="small" @click="editCase()">新建用例</el-button>
        <el-button size="small" type="primary" :disabled="!caseForm.ruleName || !caseForm.sqlText" :loading="saving" @click="saveCase">保存</el-button>
        <el-button size="small" type="success" :disabled="!caseForm.ruleName || !caseForm.sqlText || !caseForm.enabled" :loading="caseRunning || saving" @click="runSelectedCase"><i class="el-icon-video-play"></i> 保存并运行</el-button>
      </div>
    </header>
    <header v-else-if="mode !== 'runs' && mode !== 'dqc' && mode !== 'sla' && mode !== 'quality'" class="workbench-panel-head">
      <div><h3>{{ titles[mode] }}</h3><p>{{ descriptions[mode] }}</p></div>
      <div>
        <el-button size="small" icon="el-icon-refresh" @click="load">刷新</el-button>
        <el-button v-if="mode === 'dqc'" size="small" type="primary" @click="editDqc()">添加规则</el-button>
      </div>
    </header>

    <template v-if="mode === 'cases'">
      <div class="cases-workspace" v-loading="loading">
        <aside class="case-list-pane">
          <div class="pane-heading"><strong>用例</strong><span>{{ cases.length }}</span></div>
          <div v-for="item in cases" :key="item.id" class="case-list-row">
            <button type="button" class="case-list-item" :class="{ active: caseForm.id === item.id }" @click="editCase(item)">
              <i class="el-icon-document"></i><span class="case-list-name">{{ item.ruleName }}</span><i v-if="item.enabled" class="el-icon-circle-check case-enabled"></i>
            </button>
            <el-button type="text" class="case-delete" icon="el-icon-close" aria-label="删除用例" @click="remove('cases', item.id)" />
          </div>
          <div v-if="!cases.length" class="pane-empty">暂无用例</div>
        </aside>

        <div class="case-editor-results">
          <div class="case-editor-pane">
            <div class="editor-fields">
              <el-input v-model.trim="caseForm.ruleName" size="small" placeholder="用例名称" maxlength="128" />
              <el-switch v-model="caseForm.enabled" active-text="启用" inactive-text="停用" />
            </div>
            <el-input v-model="caseForm.sqlText" type="textarea" :rows="8" resize="none" placeholder="输入只读 SELECT SQL" class="sql-input case-sql-editor" />
          </div>
          <section class="case-result-pane">
            <div class="result-toolbar">
              <div class="result-label">结果 <span v-if="caseRunState === 'success'">{{ caseResults.length }} 行 · 最多 100 行</span></div>
              <span v-if="caseRunState === 'running'" class="result-state is-running"><i class="el-icon-loading"></i> 执行中</span>
              <span v-else-if="caseRunState === 'success'" class="result-state is-success"><i class="el-icon-circle-check"></i> 成功 · {{ caseElapsed }} ms</span>
              <span v-else-if="caseRunState === 'failure'" class="result-state is-failure"><i class="el-icon-circle-close"></i> 执行失败</span>
            </div>
            <div v-if="caseRunState === 'failure'" class="result-error">{{ caseRunMessage }}</div>
            <el-table v-else-if="caseColumns.length" :data="caseResults" border height="100%" class="case-result-table" empty-text="查询成功，未返回数据">
              <el-table-column v-for="column in caseColumns" :key="column" :prop="column" :label="column" min-width="130" show-overflow-tooltip />
            </el-table>
            <div v-else class="result-placeholder">{{ caseRunState === 'success' ? '查询成功，未返回数据' : '运行用例后，结果显示在这里' }}</div>
          </section>
        </div>
      </div>
    </template>

    <template v-if="mode === 'runs'">
      <section v-if="!realtime" class="ops-section backfill-section">
        <div class="ops-section-head">
          <button type="button" class="ops-section-toggle" :aria-expanded="backfillSectionExpanded" @click="backfillSectionExpanded = !backfillSectionExpanded"><i :class="backfillSectionExpanded ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"></i><strong>数据回刷</strong><span v-if="activeBackfill" class="ops-section-meta">{{ activeBackfill.completedCount || 0 }} / {{ activeBackfill.totalCount }} 个周期</span></button>
          <el-button size="mini" type="primary" @click="backfillVisible = true">新建回刷</el-button>
        </div>
        <div v-show="backfillSectionExpanded" class="ops-section-body backfill-section-body">
          <template v-if="activeBackfill">
            <div class="backfill-progress-head">
              <div><span>{{ ({ day: '按日', week: '按周', month: '按月' })[activeBackfill.period] || activeBackfill.period }} · {{ activeBackfill.startDate }} 至 {{ activeBackfill.endDate }} · V{{ activeBackfill.version }}</span><el-tag size="mini" :type="backfillStatusType">{{ backfillStatusLabel }}</el-tag></div>
              <span>{{ Number(activeBackfill.percent) || 0 }}%</span>
            </div>
            <el-progress :percentage="Number(activeBackfill.percent) || 0" :status="Number(activeBackfill.status) === 4 ? 'exception' : Number(activeBackfill.status) === 3 ? 'success' : undefined" :stroke-width="7" :show-text="false" />
            <div class="backfill-progress-counts"><span>已处理 {{ activeBackfill.completedCount || 0 }} / {{ activeBackfill.totalCount }} 个周期</span><span class="success-count">成功 {{ activeBackfill.successCount || 0 }}</span><span class="failed-count">失败 {{ activeBackfill.failedCount || 0 }}</span><span>待执行 {{ Math.max(0, activeBackfill.totalCount - activeBackfill.submittedCount) }}</span><span v-if="activeBackfill.runningCount" class="running-count">当前执行 {{ backfillCurrentDate }}</span></div>
            <el-table :data="activeBackfill.cycles || []" size="mini" border height="220" class="backfill-cycle-table" empty-text="暂无周期记录">
              <el-table-column prop="cycleDate" label="回刷周期" min-width="130" />
              <el-table-column label="状态" width="110"><template slot-scope="scope"><el-tag size="mini" :type="cycleStatusType(scope.row.cycleStatus)">{{ cycleStatusLabel(scope.row.cycleStatus) }}</el-tag></template></el-table-column>
              <el-table-column prop="beginTime" label="开始时间" min-width="165" />
              <el-table-column prop="endTime" label="结束时间" min-width="165" />
              <el-table-column label="日志" width="90" align="right"><template slot-scope="scope"><el-button v-if="scope.row.id" type="text" size="mini" @click="showLog(scope.row)">查看日志</el-button><span v-else class="cycle-no-log">—</span></template></el-table-column>
            </el-table>
          </template>
          <el-empty v-else :image-size="54" description="暂无数据回刷记录" />
        </div>
      </section>
      <section class="ops-section execution-log-section" :class="{ 'is-collapsed': !executionLogsExpanded }">
        <div class="ops-section-head">
          <button type="button" class="ops-section-toggle" :aria-expanded="executionLogsExpanded" @click="executionLogsExpanded = !executionLogsExpanded"><i :class="executionLogsExpanded ? 'el-icon-arrow-down' : 'el-icon-arrow-right'"></i><strong>执行日志</strong><span class="ops-section-meta">最近 100 条</span></button>
        </div>
        <div v-show="executionLogsExpanded" class="ops-section-body execution-log-body">
      <div class="runs-overview">
        <div class="run-metric"><span>执行总数</span><strong>{{ runs.length }}</strong></div>
        <div class="run-metric success"><span>成功</span><strong>{{ runCounts.success }}</strong></div>
        <div class="run-metric failed"><span>失败</span><strong>{{ runCounts.failed }}</strong></div>
        <div class="run-metric running"><span>运行中</span><strong>{{ runCounts.running }}</strong></div>
        <div class="runs-kind">{{ realtime ? '实时任务执行记录' : '离线任务执行记录' }}</div>
      </div>
      <div class="runs-filters">
        <el-select v-model="runStatusFilter" size="small" clearable placeholder="全部状态" class="run-filter" popper-class="task-workbench-dropdown"><el-option label="成功" value="success" /><el-option label="失败" value="failed" /><el-option label="运行中" value="running" /></el-select>
        <el-select v-model="runEnvironmentFilter" size="small" clearable placeholder="全部环境" class="run-filter" popper-class="task-workbench-dropdown"><el-option label="测试" value="test" /><el-option label="生产" value="production" /></el-select>
        <span class="filter-count">显示 {{ filteredRuns.length }} 条</span>
      </div>
      <el-table :data="filteredRuns" v-loading="loading" height="100%" class="workbench-table runs-table" empty-text="暂无匹配的执行记录">
        <el-table-column label="运行" width="150"><template slot-scope="scope"><el-tooltip :content="scope.row.uuid || String(scope.row.id)" placement="top"><span class="run-identifier">#{{ scope.row.id }} <small>{{ shortUuid(scope.row.uuid) }}</small></span></el-tooltip></template></el-table-column>
        <el-table-column prop="version" label="版本" width="90"><template slot-scope="scope">V{{ scope.row.version }}</template></el-table-column>
        <el-table-column label="环境" width="110"><template slot-scope="scope"><span class="environment-mark" :class="scope.row.environment === 'production' ? 'production' : 'testing'">{{ scope.row.environment === 'production' ? '生产' : '测试' }}</span></template></el-table-column>
        <el-table-column label="状态" width="110"><template slot-scope="scope"><el-tag size="mini" :type="runStatus(scope.row) === 'success' ? 'success' : runStatus(scope.row) === 'failed' ? 'danger' : 'warning'">{{ runStatusLabel(scope.row) }}</el-tag></template></el-table-column>
        <el-table-column prop="beginTime" label="开始时间" min-width="170" />
        <el-table-column label="耗时" width="120"><template slot-scope="scope">{{ runDuration(scope.row) }}</template></el-table-column>
        <el-table-column label="操作" width="100" align="right"><template slot-scope="scope"><el-button type="text" @click="showLog(scope.row)">查看日志</el-button></template></el-table-column>
      </el-table>
      <div v-if="realtime" class="realtime-ops-note"><i class="el-icon-info"></i> 实时作业的启动、停止和 Savepoint 尚未接入 Flink 控制接口；此处显示 Caesar 已记录的执行与测试日志。</div>
        </div>
      </section>
    </template>

    <div v-if="mode === 'dqc' || mode === 'quality'" class="quality-dqc-column">
    <template v-if="mode === 'dqc' || mode === 'quality'">
      <section class="dqc-library" v-loading="loading">
        <div class="dqc-library-header"><div><strong>预定义规则库</strong><span>勾选后应用到当前任务；阈值和字段要求随规则显示</span></div><el-button size="small" type="primary" :disabled="!selectedDqcLibraryCodes.length" :loading="saving" @click="applyDqcLibrary">应用所选规则 <template v-if="selectedDqcLibraryCodes.length">({{ selectedDqcLibraryCodes.length }})</template></el-button></div>
        <div class="dqc-library-grid">
          <div v-for="item in dqcLibrary" :key="item.ruleCode" class="dqc-library-card" :class="{ selected: selectedDqcLibraryCodes.includes(item.ruleCode), applied: Number(item.applied) === 1 }">
            <el-checkbox v-model="selectedDqcLibraryCodes" :label="item.ruleCode"><span class="dqc-rule-name">{{ item.ruleName }}</span></el-checkbox>
            <span class="dqc-rule-category">{{ item.category }} · {{ kindNames[item.ruleKind] || 'SQL' }}</span>
            <p>{{ item.description }}</p>
            <div class="dqc-rule-requirements"><el-tag v-if="Number(item.requiresColumn)" size="mini" effect="plain">需选监控字段</el-tag><el-tag v-if="Number(item.requiresPartitionColumn)" size="mini" effect="plain">需填日期分区字段</el-tag><el-tag v-if="item.ruleKind !== 'SQL'" size="mini" effect="plain">{{ ({ day: '日', week: '周', month: '月' })[item.periodUnit] || '日' }}周期</el-tag><el-tag v-if="item.defaultThreshold != null" size="mini" effect="plain">默认阈值 {{ item.defaultThreshold }}%</el-tag><el-tag v-if="Number(item.applied)" size="mini" type="success">已应用</el-tag></div>
          </div>
          <el-empty v-if="!dqcLibrary.length" :image-size="52" description="规则库暂无规则" />
        </div>
        <div v-if="selectedDqcLibraryItems.length" class="dqc-apply-options">
          <el-input v-if="dqcNeedsColumn" v-model.trim="dqcLibraryColumn" size="small" placeholder="监控字段，例如 order_id" />
          <el-input v-if="dqcNeedsPartitionColumn" v-model.trim="dqcLibraryPartition" size="small" placeholder="日期分区字段，例如 etl_date（需为 DATE 或 YYYY-MM-DD）" />
          <el-input-number v-if="dqcNeedsThreshold" v-model="dqcLibraryThreshold" size="small" :min="0" :max="10000" :precision="2" controls-position="right" placeholder="变化阈值（%），留空使用规则默认值" />
          <span class="dqc-apply-hint">预警负责人默认为当前登录用户，可在已应用规则中调整。</span>
        </div>
      </section>
      <section class="dqc-active-rules">
        <div class="dqc-section-heading"><div><strong>当前任务监控</strong><span>{{ rules.length }} 条</span></div><el-button size="small" @click="editDqc()">自定义 SQL 规则</el-button></div>
        <el-table :data="rules" v-loading="loading" class="workbench-table" empty-text="暂无监控规则；可从上方规则库勾选，或创建自定义 SQL 规则">
          <el-table-column prop="ruleName" label="规则名称" min-width="160" />
          <el-table-column label="来源" width="100"><template slot-scope="scope"><el-tag size="mini" :type="scope.row.libraryCode ? 'info' : ''">{{ scope.row.libraryCode ? '预定义' : '自定义' }}</el-tag></template></el-table-column>
          <el-table-column label="监控类型" width="100"><template slot-scope="scope">{{ kindNames[scope.row.ruleKind] || scope.row.ruleKind }}</template></el-table-column>
          <el-table-column prop="lastValue" label="最近指标" width="110" />
          <el-table-column prop="lastCheckedAt" label="最近检查" min-width="160" />
          <el-table-column prop="alertUsername" label="预警负责人" width="130" />
          <el-table-column label="状态" width="85"><template slot-scope="scope"><el-tag size="mini" :type="scope.row.enabled ? 'success' : 'info'">{{ scope.row.enabled ? '启用' : '停用' }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="130" align="right"><template slot-scope="scope"><el-button type="text" @click="editDqc(scope.row)">编辑</el-button><el-button type="text" class="danger-action" @click="remove('dqc', scope.row.id)">删除</el-button></template></el-table-column>
        </el-table>
      </section>
    </template>
    </div>

    <div v-if="mode === 'sla' || mode === 'quality'" class="quality-sla-column">
    <template v-if="mode === 'sla' || mode === 'quality'">
      <div v-if="!sla && slaLoadError" class="sla-load-error"><el-alert title="SLA 规则加载失败" :description="slaLoadError" type="error" :closable="false" show-icon /><el-button size="small" icon="el-icon-refresh" @click="load">重新加载</el-button></div>
      <template v-if="sla">
        <div class="sla-rule-card" v-loading="loading">
          <div class="sla-rule-top">
            <div><span class="sla-kind">{{ realtime ? '实时任务规则' : '离线任务规则' }}</span><el-tag size="mini" :type="sla.configured ? (sla.enabled ? 'success' : 'info') : 'warning'">{{ sla.configured ? (sla.enabled ? '监控已启用' : '监控已停用') : '待保存' }}</el-tag></div>
            <el-switch v-model="sla.enabled" active-text="启用" inactive-text="停用" />
          </div>
          <div class="sla-rule-grid">
            <div v-if="!realtime" class="sla-rule-field sla-rule-field-wide">
              <label>产出时间线</label>
              <div class="sla-field-inline"><span>任务应在</span><el-time-picker v-model="sla.deadlineTime" value-format="HH:mm:ss" format="HH:mm" placeholder="选择时间" size="small" /><span>前完成当期产出；超时</span><el-input-number v-model="sla.delayToleranceMinutes" :min="0" :max="1440" :controls="false" size="small" /><span>分钟后告警</span></div>
              <small>调度周期沿用调度配置；此处定义业务要求的最晚产出时间。</small>
            </div>
            <div v-else class="sla-rule-field sla-rule-field-wide">
              <label>数据延迟阈值</label>
              <div class="sla-field-inline"><span>事件时间 / Watermark 落后处理时间超过</span><el-input-number v-model="sla.maxDataDelaySeconds" :min="1" :max="86400" :controls="false" size="small" /><span>秒时告警</span></div>
              <small>阈值针对流数据延迟；需要 Flink 执行器上报 source lag 或 watermark 指标后才能触发自动告警。</small>
            </div>
            <div class="sla-rule-field"><label>任务优先级</label><el-select v-model="sla.priority" size="small" popper-class="task-workbench-dropdown"><el-option :value="1" label="低" /><el-option :value="2" label="中" /><el-option :value="3" label="高" /></el-select><small>高优先级任务优先进入执行队列。</small></div>
            <div class="sla-rule-field"><label>预警负责人</label><el-input v-model.trim="sla.alertUsername" size="small" placeholder="系统用户名" /><small>规则触发后由该负责人处理预警。</small></div>
          </div>
          <div class="sla-rule-footer"><span>{{ realtime ? '实时规则按数据延迟判定，不使用离线产出时间线。' : '离线规则按调度周期核对产出，不以任务启动时间代替产出截止时间。' }}</span><el-button size="small" type="primary" :loading="saving" @click="saveSla">保存规则</el-button></div>
        </div>
      </template>
    </template>
    </div>
    <section v-if="mode === 'quality'" class="quality-alerts">
      <div class="dqc-section-heading"><div><strong>预警记录</strong><span>数据质量与 SLA 告警</span></div><el-button size="small" icon="el-icon-refresh" @click="load">刷新</el-button></div>
      <alert-table :rows="alerts" @ack="ack" />
    </section>

    <el-dialog :title="dqcForm.id ? '编辑 DQC 规则' : '自定义 SQL 规则'" :visible.sync="dqcVisible" width="760px" append-to-body><el-form :model="dqcForm" label-position="top"><el-row :gutter="16"><el-col :span="14"><el-form-item label="规则名称"><el-input v-model.trim="dqcForm.ruleName" /></el-form-item></el-col><el-col :span="10"><el-form-item label="规则类型"><el-select v-model="dqcForm.ruleKind" style="width:100%" popper-class="task-workbench-dropdown"><el-option value="SQL" label="异常 SQL（结果大于 0 时触发）" /><el-option value="MOM" label="环比（变化超过阈值触发）" /><el-option value="YOY" label="同比（变化超过阈值触发）" /></el-select></el-form-item></el-col></el-row><el-form-item v-if="dqcForm.ruleKind !== 'SQL'" label="对比周期"><el-select v-model="dqcForm.periodUnit" style="width:100%"><el-option value="day" label="日" /><el-option value="week" label="周" /><el-option value="month" label="月" /></el-select></el-form-item><el-form-item :label="dqcForm.ruleKind === 'SQL' ? '监控 SQL（返回单个数值）' : '同环比 SQL（返回本期、上期两个数值）'"><el-input v-model="dqcForm.sqlText" type="textarea" :rows="7" class="sql-input" :placeholder="dqcForm.ruleKind === 'SQL' ? 'SELECT COUNT(*) FROM table_name ...' : 'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM table_name WHERE dt >= \u0027${current_period_start}\u0027 AND dt < \u0027${current_period_end}\u0027) current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM table_name WHERE dt >= \u0027${previous_period_start}\u0027 AND dt < \u0027${previous_period_end}\u0027) previous_period'" /></el-form-item><el-row :gutter="16"><el-col v-if="dqcForm.ruleKind !== 'SQL'" :span="12"><el-form-item label="变化阈值（%）"><el-input-number v-model="dqcForm.thresholdPercent" :min="0" :max="10000" style="width:100%" /></el-form-item></el-col><el-col :span="12"><el-form-item label="预警负责人"><el-input v-model.trim="dqcForm.alertUsername" placeholder="系统用户名" /></el-form-item></el-col></el-row><el-form-item label="启用"><el-switch v-model="dqcForm.enabled" /></el-form-item></el-form><span slot="footer"><el-button @click="dqcVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveDqc">保存规则</el-button></span></el-dialog>
    <el-dialog :title="'运行日志 · ' + logId" :visible.sync="logVisible" width="75%" append-to-body><pre class="run-log">{{ logText || '暂无日志' }}</pre></el-dialog>
    <el-dialog title="数据回刷" :visible.sync="backfillVisible" width="440px" append-to-body><el-form :model="backfill" label-position="top"><el-form-item label="回刷周期"><el-select v-model="backfill.period" style="width:100%" popper-class="task-workbench-dropdown"><el-option value="day" label="按日" /><el-option value="week" label="按周" /><el-option value="month" label="按月" /></el-select></el-form-item><el-form-item label="开始日期"><el-date-picker v-model="backfill.startDate" value-format="yyyy-MM-dd" type="date" style="width:100%" /></el-form-item><el-form-item label="结束日期"><el-date-picker v-model="backfill.endDate" value-format="yyyy-MM-dd" type="date" style="width:100%" /></el-form-item></el-form><span slot="footer"><el-button @click="backfillVisible = false">取消</el-button><el-button type="primary" :loading="saving" @click="submitBackfill">提交回刷</el-button></span></el-dialog>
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
  data() { return { titles: { cases: '测试用例', runs: '任务运维', dqc: '数据质量', sla: '数据质量', quality: '数据质量' }, descriptions: { cases: 'SQL 用例执行与结果查看', runs: '查看执行记录、运行日志与数据回刷', dqc: '数据质量规则与延迟预警', sla: '数据质量规则与延迟预警', quality: '数据质量规则与延迟预警' }, kindNames: { SQL: '异常 SQL', MOM: '环比', YOY: '同比' }, loading: false, saving: false, caseRunning: false, caseRunState: 'idle', caseRunMessage: '', caseElapsed: 0, cases: [], runs: [], activeBackfill: null, backfillProgressTimer: null, backfillProgressLoading: false, backfillSectionExpanded: true, executionLogsExpanded: true, runStatusFilter: '', runEnvironmentFilter: '', rules: [], dqcLibrary: [], selectedDqcLibraryCodes: [], dqcLibraryColumn: '', dqcLibraryPartition: '', dqcLibraryThreshold: null, alerts: [], caseResults: [], caseColumns: [], sla: null, slaLoadError: '', caseForm: {}, dqcForm: {}, dqcVisible: false, logVisible: false, backfillVisible: false, logId: '', logText: '', backfill: { period: '', startDate: '', endDate: '' } }; },
  computed: {
    filteredRuns() { return this.runs.filter(row => (!this.runStatusFilter || this.runStatus(row) === this.runStatusFilter) && (!this.runEnvironmentFilter || (this.runEnvironmentFilter === 'production' ? row.environment === 'production' : row.environment !== 'production'))); },
    runCounts() { return this.runs.reduce((counts, row) => { counts[this.runStatus(row)] += 1; return counts; }, { success: 0, failed: 0, running: 0 }); },
    backfillStatusLabel() { return ({ 1: '排队中', 2: '执行中', 3: '已完成', 4: '执行中断' })[Number(this.activeBackfill && this.activeBackfill.status)] || '状态未知'; },
    backfillStatusType() { return ({ 1: 'info', 2: 'warning', 3: 'success', 4: 'danger' })[Number(this.activeBackfill && this.activeBackfill.status)] || 'info'; },
    backfillCurrentDate() { const cycles = this.activeBackfill && this.activeBackfill.cycles || []; const current = cycles.find(item => item.cycleStatus === 'RUNNING'); return current ? current.cycleDate : '等待启动'; },
    selectedDqcLibraryItems() { return this.dqcLibrary.filter(item => this.selectedDqcLibraryCodes.includes(item.ruleCode)); },
    dqcNeedsColumn() { return this.selectedDqcLibraryItems.some(item => Number(item.requiresColumn) === 1); },
    dqcNeedsPartitionColumn() { return this.selectedDqcLibraryItems.some(item => Number(item.requiresPartitionColumn) === 1); },
    dqcNeedsThreshold() { return this.selectedDqcLibraryItems.some(item => item.defaultThreshold != null); }
  },
  watch: { taskName() { this.stopBackfillPolling(); this.activeBackfill = null; this.caseForm = {}; this.caseResults = []; this.caseColumns = []; this.runStatusFilter = ''; this.runEnvironmentFilter = ''; this.load(); } }, mounted() { this.load(); },
  beforeDestroy() { this.stopBackfillPolling(); },
  methods: {
    async get(path) { const res = await taskWorkbenchApi.list(path, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); return res.data.data.items; },
    async post(path, body) { const res = await taskWorkbenchApi.create(path, body); if (res.data.status !== 'success') throw new Error(res.data.message); return res.data.data.items; },
    async load() { if (!this.taskName) return; this.loading = true; try { if (this.mode === 'cases') { const cases = await this.get('cases'); this.cases = cases; const activeCase = cases.find(item => item.id === this.caseForm.id); if (activeCase) this.caseForm = { ...activeCase, enabled: !!activeCase.enabled }; else if (!this.caseForm.ruleName && cases.length) this.editCase(cases[0]); } if (this.mode === 'runs') { this.runs = await this.get('runs'); if (!this.realtime) await this.loadLatestBackfill(); } if (this.mode === 'dqc' || this.mode === 'quality') [this.rules, this.alerts, this.dqcLibrary] = await Promise.all([this.get('dqc'), this.get('alerts'), this.get('dqc/library')]); if (this.mode === 'sla' || this.mode === 'quality') { try { const sla = await this.get('sla'); this.sla = sla ? { ...sla, enabled: !!sla.enabled } : null; this.slaLoadError = ''; } catch (e) { this.slaLoadError = e.message || '加载失败'; if (this.mode === 'sla') throw e; } if (!this.alerts.length) this.alerts = await this.get('alerts'); } } catch (e) { if (this.mode === 'sla' || this.mode === 'quality') this.slaLoadError = e.message || '加载失败'; else this.$message.error(e.message || '加载失败'); } finally { this.loading = false; } },
    editCase(row) { this.caseForm = row ? { ...row, enabled: !!row.enabled } : { ruleName: '', sqlText: '', enabled: true }; this.caseRunState = 'idle'; this.caseRunMessage = ''; this.caseResults = []; this.caseColumns = []; },
    editDqc(row) { this.dqcForm = row ? { ...row, enabled: !!row.enabled } : { ruleName: '', ruleKind: 'SQL', sqlText: '', periodUnit: 'day', thresholdPercent: null, alertUsername: sessionStorage.getItem('loginUser') || '', enabled: true }; this.dqcVisible = true; },
    async saveCase() { if (!this.caseForm.ruleName || !this.caseForm.sqlText) { this.$message.warning('请填写用例名称和 SQL'); return false; } this.saving = true; try { await this.post('cases', { ...this.caseForm, taskName: this.taskName }); const savedName = this.caseForm.ruleName; await this.load(); const savedCase = this.cases.find(item => item.ruleName === savedName); if (savedCase) this.editCase(savedCase); this.$message.success('用例已保存'); return !!savedCase; } catch (e) { this.$message.error(e.message || '保存失败'); return false; } finally { this.saving = false; } },
    async saveDqc() { await this.save('dqc', { ...this.dqcForm, taskName: this.taskName }, 'dqcVisible'); },
    async applyDqcLibrary() { if (!this.selectedDqcLibraryCodes.length) return; this.saving = true; try { await this.post('dqc/library/apply', { taskName: this.taskName, ruleCodes: this.selectedDqcLibraryCodes, columnName: this.dqcLibraryColumn, partitionColumn: this.dqcLibraryPartition, thresholdPercent: this.dqcLibraryThreshold, alertUsername: sessionStorage.getItem('loginUser') }); this.$message.success('已应用预定义规则'); this.selectedDqcLibraryCodes = []; this.dqcLibraryColumn = ''; this.dqcLibraryPartition = ''; this.dqcLibraryThreshold = null; await this.load(); } catch (e) { this.$message.error(e.message || '应用规则失败'); } finally { this.saving = false; } },
    async saveSla() { await this.save('sla', { ...this.sla, taskName: this.taskName }); },
    async save(path, body, dialog) { this.saving = true; try { await this.post(path, body); this.$message.success('保存成功'); if (dialog) this[dialog] = false; await this.load(); return true; } catch (e) { this.$message.error(e.message || '保存失败'); return false; } finally { this.saving = false; } },
    async remove(path, id) { try { await this.$confirm('确定删除这条记录？', '确认删除', { type: 'warning' }); const res = await taskWorkbenchApi.remove(path, id, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); if (path === 'cases' && this.caseForm.id === id) this.caseForm = {}; await this.load(); } catch (e) { if (e !== 'cancel') this.$message.error(e.message || '删除失败'); } },
    async showLog(row) { this.logId = row.id; this.logVisible = true; this.logText = '加载中…'; try { this.logText = await this.get('runs/' + row.id + '/log'); } catch (e) { this.logText = e.message || '读取失败'; } },
    runStatus(row) { if (Number(row.isSuccess) === 1) return 'success'; return row.endTime ? 'failed' : 'running'; },
    runStatusLabel(row) { return ({ success: '成功', failed: '失败', running: '运行中' })[this.runStatus(row)]; },
    shortUuid(uuid) { return uuid ? String(uuid).slice(0, 8) : '—'; },
    runDuration(row) { if (!row.beginTime || !row.endTime) return row.endTime ? '—' : '进行中'; const duration = Math.max(0, new Date(row.endTime).getTime() - new Date(row.beginTime).getTime()); if (!Number.isFinite(duration)) return '—'; if (duration < 1000) return `${duration} ms`; const seconds = Math.floor(duration / 1000); return seconds < 60 ? `${seconds} 秒` : `${Math.floor(seconds / 60)} 分 ${seconds % 60} 秒`; },
    async runSelectedCase() { if (!this.caseForm.id || this.caseRunState === 'running') { const saved = await this.saveCase(); if (!saved) return; } else { const original = this.cases.find(item => item.id === this.caseForm.id); if (!original || original.ruleName !== this.caseForm.ruleName || original.sqlText !== this.caseForm.sqlText || !!original.enabled !== !!this.caseForm.enabled) { const saved = await this.saveCase(); if (!saved) return; } } await this.runCase(this.caseForm); },
    async runCase(row) { if (!row || !row.id) return; this.caseRunning = true; this.caseRunState = 'running'; this.caseRunMessage = ''; this.caseResults = []; this.caseColumns = []; const startedAt = Date.now(); try { const res = await taskWorkbenchApi.runCase(row.id, this.taskName); if (!res.data || res.data.status !== 'success') throw new Error(res.data && res.data.message || 'SQL 执行失败'); this.caseResults = res.data.data && res.data.data.items || []; this.caseColumns = this.caseResults.length ? Object.keys(this.caseResults[0]) : []; this.caseElapsed = Date.now() - startedAt; this.caseRunState = 'success'; this.caseRunMessage = this.caseResults.length ? '' : '查询成功，未返回数据'; } catch (e) { this.caseElapsed = Date.now() - startedAt; this.caseRunState = 'failure'; this.caseRunMessage = e.message || 'SQL 执行失败'; } finally { this.caseRunning = false; } },
    async ack(id) { try { const res = await taskWorkbenchApi.acknowledgeAlert(id, this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); await this.load(); } catch (e) { this.$message.error(e.message || '确认失败'); } },
    async loadLatestBackfill() { const res = await taskWorkbenchApi.getLatestBackfill(this.taskName); if (res.data.status !== 'success') throw new Error(res.data.message); const plan = res.data.data.items; this.activeBackfill = plan || null; if (plan && [1, 2].includes(Number(plan.status))) this.startBackfillPolling(); else this.stopBackfillPolling(); },
    async refreshBackfillProgress() { if (!this.activeBackfill || !this.activeBackfill.uuid || this.backfillProgressLoading) return; const taskName = this.taskName; const uuid = this.activeBackfill.uuid; this.backfillProgressLoading = true; try { const res = await taskWorkbenchApi.getBackfillProgress(uuid, taskName); if (taskName !== this.taskName || !this.activeBackfill || this.activeBackfill.uuid !== uuid) return; if (res.data.status !== 'success') throw new Error(res.data.message); this.activeBackfill = res.data.data.items; if (![1, 2].includes(Number(this.activeBackfill.status))) this.stopBackfillPolling(); } catch (e) { /* Keep polling so transient transport failures do not hide running progress. */ } finally { this.backfillProgressLoading = false; } },
    startBackfillPolling() { this.stopBackfillPolling(); this.backfillProgressTimer = setInterval(() => this.refreshBackfillProgress(), 2000); },
    stopBackfillPolling() { if (this.backfillProgressTimer) clearInterval(this.backfillProgressTimer); this.backfillProgressTimer = null; },
    cycleStatusLabel(status) { return ({ QUEUED: '待执行', RUNNING: '运行中', SUCCESS: '成功', FAILED: '失败' })[status] || '未知'; },
    cycleStatusType(status) { return ({ QUEUED: 'info', RUNNING: 'warning', SUCCESS: 'success', FAILED: 'danger' })[status] || 'info'; },
    async submitBackfill() { if (!this.backfill.period) return this.$message.warning('请选择回刷周期'); if (!this.backfill.startDate || !this.backfill.endDate || this.backfill.startDate > this.backfill.endDate) return this.$message.warning('请选择有效的回刷日期'); this.saving = true; try { const res = await developmentApi.refresh({ taskName: this.taskName, version: this.version, environment: 'production', period: this.backfill.period, startDate: this.backfill.startDate, endDate: this.backfill.endDate, username: sessionStorage.getItem('loginUser') }); if (res.data.status !== 'success') throw new Error(res.data.message); this.activeBackfill = res.data.data.items; this.backfillSectionExpanded = true; this.backfillVisible = false; if (this.activeBackfill && this.activeBackfill.uuid) { this.startBackfillPolling(); await this.refreshBackfillProgress(); } } catch (e) { this.$message.error(e.message || '回刷失败'); } finally { this.saving = false; } }
  }
};
</script>

<style scoped>
.workbench-panel{width:100%;min-height:calc(100vh - 240px);padding:28px 32px;background:#f4f7fb;box-sizing:border-box;color:#26354d}.workbench-panel-head,.workbench-subhead{display:flex;align-items:center;justify-content:space-between;gap:24px;border-bottom:1px solid #dce4ef;padding-bottom:20px;margin-bottom:20px}.workbench-panel-head h3{font-size:22px;margin:0 0 6px}.workbench-panel-head p,.workbench-subhead p{color:#8b9bb2;margin:0}.workbench-subhead{margin:36px 0 18px}.workbench-subhead h4{margin:0 0 5px;font-size:16px}.workbench-table{width:100%;border:1px solid #e1e8f2;border-radius:8px;overflow:hidden}.workbench-table code{font-family:monospace;color:#3d5b80}.danger-action{color:#e56c6c}.sla-empty{max-width:920px;min-height:260px;display:grid;place-items:center;background:#fff;border:1px solid #e1e8f2;border-radius:8px}.sla-rule-card{width:100%;background:#fff;border:1px solid #e1e8f2;border-radius:8px;box-sizing:border-box}.sla-rule-top{min-height:58px;padding:0 22px;display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid #edf1f6}.sla-rule-top>div{display:flex;align-items:center;gap:12px}.sla-kind{font-size:15px;font-weight:600;color:#2d3d56}.sla-rule-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:22px 32px;padding:24px}.sla-rule-field{min-width:0;display:flex;flex-direction:column;gap:9px}.sla-rule-field-wide{grid-column:1/-1}.sla-rule-field>label{font-size:13px;font-weight:600;color:#526581}.sla-rule-field>.el-select,.sla-rule-field>.el-input{width:100%;max-width:420px}.sla-rule-field small{font-size:12px;line-height:1.5;color:#91a0b5}.sla-field-inline{display:flex;align-items:center;flex-wrap:wrap;gap:10px;color:#536580}.sla-field-inline .el-input-number{width:110px}.sla-field-inline .el-date-editor{width:150px}.sla-rule-footer{min-height:58px;padding:0 22px;display:flex;align-items:center;justify-content:space-between;gap:18px;border-top:1px solid #edf1f6;color:#8293ad;font-size:12px}.workbench-hint{color:#8293ad;margin:22px 0}.run-log{max-height:60vh;overflow:auto;padding:20px;background:#152033;color:#e3edfb;white-space:pre-wrap;word-break:break-word;border-radius:6px;font-size:12px;line-height:1.6}.sql-input /deep/ textarea{font-family:monospace;line-height:1.5}
.workbench-panel.is-cases-panel{display:flex;height:100%;min-height:0;flex-direction:column;overflow:hidden;padding:10px 14px 14px}.cases-toolbar{display:flex;align-items:center;justify-content:space-between;gap:16px;flex:none;min-height:44px;margin-bottom:10px;padding:0 2px 8px;border-bottom:1px solid #dfe6ef}.cases-count{color:#8493a8;font-size:12px}.cases-actions{display:flex;align-items:center;gap:8px}.cases-actions .el-button+.el-button{margin-left:0}.cases-workspace{display:grid;grid-template-columns:220px minmax(0,1fr);gap:12px;flex:1;min-height:0}.case-list-pane,.case-editor-pane,.case-result-pane{min-width:0;background:#fff;border:1px solid #e2e8f0;border-radius:6px}.case-list-pane{overflow:auto;padding:10px}.pane-heading{display:flex;align-items:center;justify-content:space-between;min-height:28px;margin-bottom:8px;padding:0 2px;color:#56677d;font-size:12px}.pane-heading>span{display:grid;min-width:20px;height:20px;place-items:center;padding:0 4px;color:#71839d;background:#f1f5f9;border-radius:10px;font-size:10px}.case-list-row{display:flex;align-items:center;gap:3px}.case-list-item{display:flex;align-items:center;gap:8px;flex:1;min-width:0;min-height:38px;padding:0 9px;border:0;border-radius:5px;background:transparent;color:#52647c;text-align:left;cursor:pointer}.case-list-item:hover{background:#f6f9fd}.case-list-item.active{background:#edf5ff;color:#2563eb}.case-list-name{flex:1;overflow:hidden;font-size:12px;text-overflow:ellipsis;white-space:nowrap}.case-enabled{color:#22a06b}.case-delete{padding:5px;color:#aab5c3}.case-delete:hover{color:#df6262}.pane-empty{padding:20px 6px;color:#9aa8bb;text-align:center;font-size:11px}.case-editor-results{display:flex;min-height:0;flex-direction:column;gap:10px}.case-editor-pane{display:flex;flex:0 0 38%;min-height:190px;flex-direction:column;padding:10px}.editor-fields{display:flex;align-items:center;gap:16px;margin-bottom:9px}.editor-fields .el-input{max-width:380px}.editor-fields ::v-deep .el-switch__label{font-size:11px}.case-sql-editor{flex:1;min-height:0}.case-sql-editor ::v-deep .el-textarea,.case-sql-editor ::v-deep textarea{height:100%}.case-sql-editor ::v-deep textarea{min-height:120px!important;padding:12px;border-color:#e5eaf1;background:#fbfcfe;color:#25364d;font-family:Menlo,Monaco,Consolas,monospace;font-size:12px;line-height:1.6}.case-result-pane{display:flex;flex:1;min-height:150px;flex-direction:column;overflow:hidden}.result-toolbar{display:flex;align-items:center;justify-content:space-between;flex:none;min-height:40px;padding:0 12px;border-bottom:1px solid #e9eef5;background:#fbfcfe}.result-label{color:#52647c;font-size:12px;font-weight:600}.result-label span{margin-left:8px;color:#9aa8bb;font-size:10px;font-weight:400}.result-state{font-size:11px}.is-running{color:#4185df}.is-success{color:#199568}.is-failure{color:#df6262}.result-error{margin:10px;padding:10px 12px;border:1px solid #f6d4d4;border-radius:4px;background:#fff7f7;color:#c64f4f;font-family:Menlo,Monaco,Consolas,monospace;font-size:11px;line-height:1.5;white-space:pre-wrap;overflow:auto}.result-placeholder{display:grid;flex:1;place-items:center;color:#a0adbd;font-size:12px}.case-result-table{flex:1;min-height:0}.case-result-table ::v-deep .el-table__body-wrapper{overflow:auto}
.workbench-panel.is-runs-panel{display:flex;height:100%;min-height:0;flex-direction:column;overflow:hidden;padding:10px 18px 14px}.runs-toolbar{display:flex;align-items:center;justify-content:space-between;gap:16px;flex:none;min-height:42px;margin-bottom:10px;padding:0 2px 8px;border-bottom:1px solid #dfe6ef}.runs-toolbar-label{color:#55677f;font-size:12px;font-weight:600}.runs-toolbar-label span{margin-left:8px;color:#9aa8bb;font-size:10px;font-weight:400}.runs-toolbar-actions{display:flex;gap:8px}.runs-toolbar-actions .el-button+.el-button{margin-left:0}.runs-overview{display:flex;align-items:center;gap:0;flex:none;min-height:70px;margin-bottom:10px;padding:8px 16px;background:#fff;border:1px solid #e2e8f0;border-radius:6px}.run-metric{display:flex;min-width:110px;flex-direction:column;gap:5px;padding:0 20px;border-right:1px solid #edf1f5}.run-metric:first-child{padding-left:2px}.run-metric span{color:#91a0b4;font-size:10px}.run-metric strong{color:#334155;font-size:19px;font-weight:650;line-height:1}.run-metric.success strong{color:#1d9b6c}.run-metric.failed strong{color:#df6262}.run-metric.running strong{color:#d68a21}.runs-kind{margin-left:auto;color:#8a9bb1;font-size:11px}.runs-filters{display:flex;align-items:center;gap:8px;flex:none;margin-bottom:8px}.run-filter{width:140px}.filter-count{margin-left:auto;color:#9aa8bb;font-size:10px}.runs-table{flex:1;min-height:0}.runs-table ::v-deep .el-table__body-wrapper{overflow:auto}.run-identifier{color:#53657c;font-family:Menlo,Monaco,Consolas,monospace;font-size:11px}.run-identifier small{display:block;margin-top:3px;color:#9aa8bb;font-size:9px}.environment-mark{display:inline-block;padding:3px 7px;border-radius:4px;font-size:10px}.environment-mark.testing{color:#2563eb;background:#eff6ff}.environment-mark.production{color:#0f8b65;background:#ecfdf5}.realtime-ops-note{flex:none;margin-top:8px;color:#91a0b4;font-size:10px}.realtime-ops-note i{margin-right:5px;color:#6b9ee5}.run-log{border:1px solid #e2e8f0;background:#fff;color:#475569}
.sla-load-error{display:flex;max-width:960px;align-items:flex-start;gap:12px;padding:20px;background:#fff;border:1px solid #e1e8f2;border-radius:8px}.sla-load-error .el-alert{flex:1}
.workbench-panel.is-quality-panel{display:grid;grid-template-columns:minmax(0,1.65fr) minmax(320px,.85fr);grid-template-rows:auto auto;align-content:start;gap:0 16px;height:auto;min-height:calc(100vh - 240px);overflow:visible;padding:16px 20px 24px}.quality-dqc-column,.quality-sla-column{min-width:0}.quality-alerts{grid-column:1/-1;min-width:0;margin-top:4px;padding:16px 18px;background:#fff;border:1px solid #e0e7f0;border-radius:7px}.quality-alerts .dqc-section-heading{margin-bottom:10px}.quality-dqc-column .dqc-library,.quality-dqc-column .dqc-active-rules{margin-bottom:12px;padding:14px}.quality-dqc-column .dqc-library-header{align-items:flex-start}.quality-dqc-column .dqc-library-header>div{align-items:flex-start;flex-direction:column;gap:4px}.quality-dqc-column .dqc-library-grid{grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px}.quality-dqc-column .dqc-library-card{padding:10px}.quality-dqc-column .dqc-library-card p{min-height:0}.quality-dqc-column .dqc-active-rules .el-table{width:100%}.quality-sla-column .sla-rule-card{height:100%;display:flex;flex-direction:column}.quality-sla-column .sla-rule-top{padding:0 16px}.quality-sla-column .sla-rule-grid{grid-template-columns:minmax(0,1fr);gap:18px;padding:18px 16px}.quality-sla-column .sla-rule-field-wide{grid-column:auto}.quality-sla-column .sla-field-inline{align-items:flex-start}.quality-sla-column .sla-rule-footer{align-items:flex-start;flex-direction:column;padding:14px 16px}.quality-sla-column .sla-rule-footer .el-button{align-self:flex-end}
.dqc-library,.dqc-active-rules{margin-bottom:18px;padding:16px 18px;background:#fff;border:1px solid #e0e7f0;border-radius:7px}.dqc-library-header,.dqc-section-heading{display:flex;align-items:center;justify-content:space-between;gap:16px;margin-bottom:14px}.dqc-library-header>div,.dqc-section-heading>div{display:flex;align-items:baseline;gap:10px;min-width:0}.dqc-library-header strong,.dqc-section-heading strong{color:#34465f;font-size:15px}.dqc-library-header span,.dqc-section-heading span{color:#91a0b4;font-size:11px}.dqc-library-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:10px}.dqc-library-card{min-width:0;padding:12px;border:1px solid #e4eaf2;border-radius:6px;background:#fbfcfe;transition:border-color .15s,background .15s}.dqc-library-card.selected{border-color:#78aaf8;background:#f3f8ff}.dqc-library-card.applied:not(.selected){border-color:#cfe7dc}.dqc-library-card .el-checkbox{display:flex;align-items:flex-start;margin-right:0;white-space:normal}.dqc-library-card .el-checkbox__label{overflow:hidden;color:#40536d;line-height:18px;white-space:normal}.dqc-rule-name{font-size:12px;font-weight:600}.dqc-rule-category{display:block;margin:7px 0 4px 23px;color:#5682bd;font-size:10px}.dqc-library-card p{min-height:30px;margin:0 0 8px 23px;color:#8594a9;font-size:10px;line-height:1.5}.dqc-rule-requirements{display:flex;flex-wrap:wrap;gap:4px;margin-left:23px}.dqc-rule-requirements .el-tag{height:19px;padding:0 5px;font-size:9px;line-height:17px}.dqc-apply-options{display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-top:12px;padding-top:12px;border-top:1px solid #edf1f6}.dqc-apply-options .el-input{width:240px}.dqc-apply-options .el-input-number{width:210px}.dqc-apply-hint{color:#93a1b4;font-size:10px}.dqc-section-heading{margin-bottom:12px}.dqc-section-heading>div{align-items:center}.dqc-active-rules .workbench-table{border-radius:5px}
.ops-section{flex:none;min-width:0;margin-bottom:10px;background:#fff;border:1px solid #e0e7f0;border-radius:6px;overflow:hidden}.ops-section-head{display:flex;align-items:center;justify-content:space-between;min-height:40px;padding:0 12px;border-bottom:1px solid #edf1f6;background:#fbfcfe}.ops-section-toggle{display:flex;align-items:center;gap:8px;min-height:38px;padding:0;border:0;background:none;color:#435670;text-align:left;cursor:pointer}.ops-section-toggle>i{color:#8b9bb1;font-size:12px}.ops-section-toggle strong{font-size:12px;font-weight:600}.ops-section-meta{color:#93a1b4;font-size:10px}.ops-section-body{padding:10px 12px}.backfill-section-body{padding-bottom:12px}.backfill-progress-head{display:flex;align-items:center;justify-content:space-between;gap:12px;margin-bottom:6px}.backfill-progress-head>div{display:flex;align-items:center;gap:10px;min-width:0}.backfill-progress-head span{overflow:hidden;color:#8292a8;font-size:10px;text-overflow:ellipsis;white-space:nowrap}.backfill-progress-head>span{color:#4b5f7a;font-size:11px;font-variant-numeric:tabular-nums}.backfill-progress-counts{display:flex;align-items:center;gap:16px;margin-top:7px;margin-bottom:10px;color:#8292a8;font-size:10px}.backfill-progress-counts .success-count{color:#179568}.backfill-progress-counts .failed-count{color:#df6262}.backfill-progress-counts .running-count{color:#c98220}.backfill-cycle-table{width:100%;border-radius:4px}.backfill-cycle-table .el-table__body-wrapper{overflow-y:auto}.cycle-no-log{color:#b0bac8}.execution-log-section{display:flex;flex:1;min-height:0;flex-direction:column}.execution-log-section.is-collapsed{flex:none}.execution-log-body{display:flex;flex:1;min-height:0;flex-direction:column;overflow:hidden}.execution-log-body .runs-overview,.execution-log-body .runs-filters{flex:none}.execution-log-body .runs-table{flex:1;min-height:100px}
@media(max-width:800px){.workbench-panel{padding:18px}.workbench-panel.is-cases-panel,.workbench-panel.is-runs-panel{padding:8px}.sla-rule-grid{grid-template-columns:1fr;padding:16px;gap:18px}.sla-rule-field-wide{grid-column:auto}.sla-rule-footer{align-items:flex-start;flex-direction:column;padding:14px 16px}.workbench-panel-head{align-items:flex-start;flex-direction:column}.cases-toolbar{align-items:flex-start;flex-direction:column;padding-bottom:9px}.cases-actions{flex-wrap:wrap}.cases-workspace{grid-template-columns:1fr;grid-template-rows:minmax(90px,auto) minmax(0,1fr);overflow:auto}.case-list-pane{max-height:150px}.case-editor-pane{flex-basis:260px}.case-result-pane{min-height:240px}.runs-overview{flex-wrap:wrap;gap:10px;padding:10px}.run-metric{min-width:70px;padding:0 10px}.runs-kind{width:100%;margin:4px 0 0}.runs-toolbar{align-items:flex-start}.runs-filters{flex-wrap:wrap}.run-filter{width:calc(50% - 4px)}}
@media(max-width:1000px){.workbench-panel.is-quality-panel{grid-template-columns:minmax(0,1fr);gap:0;padding:12px}.quality-alerts{grid-column:auto}.quality-sla-column{margin-bottom:12px}}
</style>

<style>
.task-workbench-dropdown{min-width:200px!important;max-height:420px!important}
.task-workbench-dropdown .el-select-dropdown__wrap{max-height:400px!important}
.task-workbench-dropdown .el-select-dropdown__item{height:42px;line-height:42px;padding:0 18px;font-size:14px}
</style>

<style scoped>
@media(max-width:800px){.dqc-library,.dqc-active-rules{padding:12px}.dqc-library-header,.dqc-section-heading{align-items:flex-start;flex-direction:column}.dqc-library-grid{grid-template-columns:1fr}.dqc-apply-options{align-items:stretch;flex-direction:column}.dqc-apply-options .el-input,.dqc-apply-options .el-input-number{width:100%}}
</style>
