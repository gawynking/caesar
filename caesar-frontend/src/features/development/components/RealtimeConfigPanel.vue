<template>
  <main class="realtime-config-page">
    <header class="config-toolbar">
      <span class="config-toolbar-hint"><i class="el-icon-info"></i> 配置随任务版本保存</span>
      <el-button type="primary" :disabled="!task || !hasChanges" :loading="busy" @click="$emit('save')">保存版本</el-button>
    </header>

    <div v-if="loading" class="loading-state"><i class="el-icon-loading"></i> 正在读取后端运行配置</div>
    <el-alert v-else-if="loadError" :title="loadError" type="error" :closable="false" show-icon />
    <el-form v-else :model="form" label-position="top" size="small" class="config-form">
      <div class="config-grid">
      <section class="config-section runtime-section">
        <div class="section-title"><span class="section-icon"><i class="el-icon-cpu"></i></span><div><h3>运行集群</h3><p>集群连接由服务端维护</p></div></div>
        <div class="field-grid">
          <el-form-item label="Flink 集群" class="field-wide">
            <el-select v-model="form.clusterId" placeholder="使用默认运行环境" clearable @change="applyCluster" style="width:100%">
              <el-option v-for="cluster in clusters" :key="cluster.id" :label="cluster.name" :value="String(cluster.id)">
                <span>{{ cluster.name }}</span><small class="cluster-meta">{{ cluster.target }}<template v-if="cluster.address"> · {{ cluster.address }}:{{ cluster.port }}</template></small>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="运行模式"><el-input value="流式任务 · SQL Client" disabled /></el-form-item>
          <el-form-item label="并行度"><el-input-number v-model="form.parallelism" :min="1" :max="32768" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
        </div>
      </section>

      <section class="config-section checkpoint-section">
        <div class="section-title"><span class="section-icon"><i class="el-icon-refresh"></i></span><div><h3>Checkpoint 与状态</h3><p>一致性、快照周期和状态存储</p></div></div>
        <div class="field-grid">
          <el-form-item label="Checkpoint 间隔（秒）"><el-input-number v-model="form.checkpointInterval" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="一致性语义"><el-select v-model="form.checkpointMode" style="width:100%" @change="applyForm"><el-option v-for="option in checkpointModes" :key="option.value" :label="option.label" :value="option.value" /></el-select></el-form-item>
          <el-form-item label="Checkpoint 超时（秒）"><el-input-number v-model="form.checkpointTimeout" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="最小间隔（秒）"><el-input-number v-model="form.checkpointMinPause" :min="0" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="最大并发快照"><el-input-number v-model="form.maxConcurrentCheckpoints" :min="1" :max="10" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="状态后端"><el-select v-model="form.stateBackend" style="width:100%" @change="applyForm"><el-option v-for="option in stateBackends" :key="option.value" :label="option.label" :value="option.value" /></el-select></el-form-item>
          <el-form-item label="Checkpoint 存储路径" class="field-wide"><el-input v-model="form.checkpointDir" placeholder="如 hdfs:///flink/checkpoints 或 s3://bucket/checkpoints" @change="applyForm" /></el-form-item>
          <el-form-item label="Savepoint 路径" class="field-wide"><el-input v-model="form.savepointDir" placeholder="可选，配置持久化 Savepoint 目录" @change="applyForm" /></el-form-item>
        </div>
      </section>

      <section class="config-section recovery-section">
        <div class="section-title"><span class="section-icon"><i class="el-icon-warning-outline"></i></span><div><h3>故障恢复</h3><p>任务失败后的自动重启行为</p></div></div>
        <div class="field-grid">
          <el-form-item label="重启策略"><el-select v-model="form.restartStrategy" style="width:100%" @change="applyForm"><el-option v-for="option in restartStrategies" :key="option.value" :label="option.label" :value="option.value" /></el-select></el-form-item>
          <el-form-item v-if="form.restartStrategy === 'fixed-delay'" label="最大重启次数"><el-input-number v-model="form.restartAttempts" :min="1" :max="1000" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item v-if="form.restartStrategy === 'fixed-delay'" label="重启间隔（秒）"><el-input-number v-model="form.restartDelay" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
        </div>
      </section>
      </div>
      <footer class="config-note"><i class="el-icon-info"></i> 数据源与目标连接器（如 Kafka、ClickHouse）仍在 SQL 的 CREATE TABLE WITH 子句中配置。</footer>
    </el-form>
  </main>
</template>

<script>
import { developmentApi } from '../services/developmentApi';

export default {
  name: 'RealtimeConfigPanel',
  model: { prop: 'script', event: 'input' },
  props: {
    script: { type: String, default: '' }, task: { type: Object, default: null },
    busy: { type: Boolean, default: false }, hasChanges: { type: Boolean, default: false }
  },
  data() { return { loading: false, loadError: '', clusters: [], stateBackends: [], checkpointModes: [], restartStrategies: [], form: {}, parseRequestId: 0, applyRequestId: 0, lastAppliedScript: null, clusterSelectionChanged: false }; },
  watch: {
    script(value) { if (value !== this.lastAppliedScript) this.syncScript(value); }
  },
  created() { this.loadOptions(); },
  methods: {
    async loadOptions() {
      this.loading = true;
      try {
        const response = await developmentApi.getRealtimeConfigOptions();
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '实时运行配置读取失败');
        const payload = response.data.data && response.data.data.items;
        this.clusters = (payload && payload.clusters) || [];
        this.stateBackends = (payload && payload.stateBackends) || [];
        this.checkpointModes = (payload && payload.checkpointModes) || [];
        this.restartStrategies = (payload && payload.restartStrategies) || [];
        this.loadError = '';
        await this.syncScript(this.script);
      } catch (error) { this.loadError = error.message || '实时运行配置读取失败'; }
      finally { this.loading = false; }
    },
    applyCluster() {
      this.clusterSelectionChanged = true;
      this.applyForm();
    },
    async syncScript(script) {
      const requestId = ++this.parseRequestId;
      try {
        const response = await developmentApi.parseRealtimeConfig(script || '');
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '实时运行参数解析失败');
        if (requestId === this.parseRequestId) this.form = response.data.data && response.data.data.items || {};
      } catch (error) {
        if (requestId === this.parseRequestId) this.loadError = error.message || '实时运行参数解析失败';
      }
    },
    async applyForm() {
      const requestId = ++this.applyRequestId;
      try {
        const response = await developmentApi.applyRealtimeConfig(this.script || '', { ...this.form, clusterSelectionChanged: this.clusterSelectionChanged });
        if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || '实时运行参数保存失败');
        const updatedScript = response.data.data && response.data.data.items;
        if (requestId === this.applyRequestId && typeof updatedScript === 'string') {
          this.lastAppliedScript = updatedScript;
          this.clusterSelectionChanged = false;
          this.$emit('input', updatedScript);
        }
      } catch (error) { this.$message.error(error.message || '实时运行参数更新失败'); }
    }
  }
};
</script>

<style scoped>
.realtime-config-page{height:100%;min-height:0;overflow:auto;padding:10px 22px 28px;background:#f4f7fb;color:#1e293b}.config-toolbar{display:flex;align-items:center;justify-content:space-between;min-height:42px;margin-bottom:12px;padding:0 2px 9px;border-bottom:1px solid #e2e8f0}.config-toolbar-hint{color:#94a3b8;font-size:12px}.config-toolbar-hint i{margin-right:6px;color:#60a5fa}.config-form{width:100%;margin:0}.config-grid{display:grid;grid-template-columns:minmax(320px,.8fr) minmax(480px,1.2fr);grid-template-areas:"runtime checkpoint" "recovery checkpoint";gap:14px;align-items:start}.runtime-section{grid-area:runtime}.checkpoint-section{grid-area:checkpoint}.recovery-section{grid-area:recovery}.config-section{min-width:0;margin:0;padding:16px 19px 5px;background:#fff;border:1px solid #e5ebf3;border-radius:8px;box-shadow:0 1px 2px rgba(15,23,42,.025)}.section-title{display:flex;align-items:center;gap:11px;margin-bottom:16px;padding-bottom:12px;border-bottom:1px solid #f0f3f7}.section-icon{display:grid;width:32px;height:32px;place-items:center;flex:none;border-radius:8px;background:#eff6ff;color:#3b82f6;font-size:15px}.section-title h3{margin:0;color:#263449;font-size:14px;font-weight:650}.section-title p{margin:4px 0 0;color:#9aa8bb;font-size:11px}.field-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));column-gap:20px}.config-section ::v-deep .el-form-item{margin-bottom:13px}.config-section ::v-deep .el-form-item__label{padding-bottom:5px;color:#55657b;font-size:12px;line-height:1.3}.field-wide{grid-column:1/-1}.cluster-meta{float:right;color:#94a3b8;font-size:11px}.config-note{padding:12px 3px;color:#8998ac;font-size:11px}.config-note i{margin-right:6px;color:#4b93f5}.loading-state{padding:40px;text-align:center;color:#8293aa}@media(max-width:980px){.config-grid{grid-template-columns:minmax(0,1fr);grid-template-areas:"runtime" "checkpoint" "recovery"}}@media(max-width:760px){.realtime-config-page{padding:8px 12px 20px}.config-section{padding:14px 14px 4px}.field-grid{grid-template-columns:1fr}.field-wide{grid-column:auto}.config-toolbar{padding-bottom:8px}}
</style>
