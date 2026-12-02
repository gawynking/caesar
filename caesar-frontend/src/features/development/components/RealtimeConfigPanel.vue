<template>
  <main class="realtime-config-page">
    <header class="config-header">
      <div>
        <div class="eyebrow">FLINK STREAMING</div>
        <h2>实时运行配置</h2>
        <p>运行参数将写入当前任务版本，并由 Caesar 后端传递给 Flink SQL Client。</p>
      </div>
      <el-button type="primary" :disabled="!task || !hasChanges" :loading="busy" @click="$emit('save')">保存版本</el-button>
    </header>

    <div v-if="loading" class="loading-state"><i class="el-icon-loading"></i> 正在读取后端运行配置</div>
    <el-alert v-else-if="loadError" :title="loadError" type="error" :closable="false" show-icon />
    <el-form v-else :model="form" label-position="top" size="small" class="config-form">
      <section class="config-section">
        <div class="section-title"><span>01</span><div><h3>运行集群</h3><p>选择由服务端预先配置的 Flink 集群</p></div></div>
        <div class="field-grid">
          <el-form-item label="Flink 集群" class="field-wide">
            <el-select v-model="form.clusterId" placeholder="使用默认运行环境" clearable @change="applyCluster" style="width:100%">
              <el-option v-for="cluster in clusters" :key="cluster.id" :label="cluster.name" :value="String(cluster.id)">
                <span>{{ cluster.name }}</span><small class="cluster-meta">{{ cluster.target }}<template v-if="cluster.address"> · {{ cluster.address }}:{{ cluster.port }}</template></small>
              </el-option>
            </el-select>
            <div class="field-hint">集群连接信息由后端配置；此处不保存账号密钥。</div>
          </el-form-item>
          <el-form-item label="运行模式"><el-input value="流式任务 · SQL Client" disabled /></el-form-item>
          <el-form-item label="并行度"><el-input-number v-model="form.parallelism" :min="1" :max="32768" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
        </div>
      </section>

      <section class="config-section">
        <div class="section-title"><span>02</span><div><h3>Checkpoint 与状态</h3><p>定义一致性、快照周期及状态存储位置</p></div></div>
        <div class="field-grid">
          <el-form-item label="Checkpoint 间隔（秒）"><el-input-number v-model="form.checkpointInterval" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="一致性语义"><el-select v-model="form.checkpointMode" style="width:100%" @change="applyForm"><el-option label="Exactly-once" value="EXACTLY_ONCE" /><el-option label="At-least-once" value="AT_LEAST_ONCE" /></el-select></el-form-item>
          <el-form-item label="Checkpoint 超时（秒）"><el-input-number v-model="form.checkpointTimeout" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="最小间隔（秒）"><el-input-number v-model="form.checkpointMinPause" :min="0" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="最大并发快照"><el-input-number v-model="form.maxConcurrentCheckpoints" :min="1" :max="10" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item label="状态后端"><el-select v-model="form.stateBackend" style="width:100%" @change="applyForm"><el-option label="HashMap（内存）" value="hashmap" /><el-option label="RocksDB" value="rocksdb" /></el-select></el-form-item>
          <el-form-item label="Checkpoint 存储路径" class="field-wide"><el-input v-model="form.checkpointDir" placeholder="如 hdfs:///flink/checkpoints 或 s3://bucket/checkpoints" @change="applyForm" /></el-form-item>
          <el-form-item label="Savepoint 路径" class="field-wide"><el-input v-model="form.savepointDir" placeholder="可选，配置持久化 Savepoint 目录" @change="applyForm" /></el-form-item>
        </div>
      </section>

      <section class="config-section">
        <div class="section-title"><span>03</span><div><h3>故障恢复</h3><p>控制任务失败后的自动重启行为</p></div></div>
        <div class="field-grid">
          <el-form-item label="重启策略"><el-select v-model="form.restartStrategy" style="width:100%" @change="applyForm"><el-option label="固定间隔重启" value="fixed-delay" /><el-option label="失败率重启" value="failure-rate" /><el-option label="不自动重启" value="none" /></el-select></el-form-item>
          <el-form-item v-if="form.restartStrategy === 'fixed-delay'" label="最大重启次数"><el-input-number v-model="form.restartAttempts" :min="1" :max="1000" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
          <el-form-item v-if="form.restartStrategy === 'fixed-delay'" label="重启间隔（秒）"><el-input-number v-model="form.restartDelay" :min="1" :max="86400" controls-position="right" style="width:100%" @change="applyForm" /></el-form-item>
        </div>
      </section>
      <footer class="config-note"><i class="el-icon-info"></i> 数据源与目标连接器（如 Kafka、ClickHouse）仍在 SQL 的 CREATE TABLE WITH 子句中配置。</footer>
    </el-form>
  </main>
</template>

<script>
import { developmentApi } from '../services/developmentApi';
import { applyRealtimeConfig, parseRealtimeConfig } from '../domain/realtimeConfig';

export default {
  name: 'RealtimeConfigPanel',
  model: { prop: 'script', event: 'input' },
  props: {
    script: { type: String, default: '' }, task: { type: Object, default: null },
    busy: { type: Boolean, default: false }, hasChanges: { type: Boolean, default: false }
  },
  data() { return { loading: false, loadError: '', clusters: [], form: parseRealtimeConfig(this.script) }; },
  watch: {
    script(value) { this.form = parseRealtimeConfig(value, this.clusters); },
    clusters() { this.form = parseRealtimeConfig(this.script, this.clusters); }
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
        this.loadError = '';
      } catch (error) { this.loadError = error.message || '实时运行配置读取失败'; }
      finally { this.loading = false; }
    },
    applyCluster() {
      const cluster = this.clusters.find(item => String(item.id) === String(this.form.clusterId));
      this.form.executionTarget = cluster ? cluster.target : '';
      this.form.restAddress = cluster ? cluster.address : '';
      this.form.restPort = cluster ? cluster.port : null;
      this.applyForm();
    },
    applyForm() { this.$emit('input', applyRealtimeConfig(this.script, this.form)); }
  }
};
</script>

<style scoped>
.realtime-config-page{height:100%;min-height:0;overflow:auto;padding:26px 32px 36px;background:#f4f7fb;color:#1e293b}.config-header{display:flex;align-items:center;justify-content:space-between;gap:20px;padding:0 0 22px;border-bottom:1px solid #e2e8f0}.eyebrow{margin-bottom:7px;color:#3b82f6;font-size:10px;font-weight:700;letter-spacing:1.5px}.config-header h2{margin:0;font-size:21px;font-weight:650}.config-header p,.section-title p{margin:6px 0 0;color:#8a9bb3;font-size:12px}.config-form{max-width:1160px;margin:18px auto 0}.config-section{margin-bottom:16px;padding:20px 24px 6px;background:#fff;border:1px solid #e5ebf3;border-radius:8px}.section-title{display:flex;align-items:center;gap:13px;margin-bottom:19px}.section-title>span{display:grid;width:34px;height:34px;place-items:center;border-radius:8px;background:#eff6ff;color:#3b82f6;font-size:11px;font-weight:700}.section-title h3{margin:0;font-size:15px;font-weight:650}.section-title p{margin-top:4px}.field-grid{display:grid;grid-template-columns:repeat(2,minmax(220px,1fr));column-gap:28px}.field-wide{grid-column:1/-1}.field-hint{margin-top:5px;color:#9aa8bb;font-size:11px}.cluster-meta{float:right;color:#94a3b8;font-size:11px}.config-note{padding:8px 4px;color:#8393a9;font-size:12px}.config-note i{margin-right:6px;color:#4b93f5}.loading-state{padding:40px;text-align:center;color:#8293aa}@media(max-width:760px){.realtime-config-page{padding:18px}.field-grid{grid-template-columns:1fr}.field-wide{grid-column:auto}.config-section{padding:17px 16px 4px}}
</style>
