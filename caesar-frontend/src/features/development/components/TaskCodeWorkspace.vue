<template>
  <section class="develop-workspace" :style="workspaceStyle" :class="{ 'develop-workspace-maximized': maximized, 'has-log-panel': true, 'has-execution-log': logExpanded, 'log-maximized': logMaximized }">
    <div class="main-code-editor-menu develop-toolbar" :class="{ 'realtime-toolbar': realtime }">
      <span class="main-code-editor-menu-left">
        <span class="develop-field-label">版本</span>
        <el-select :value="version" placeholder="选择版本" size="mini" class="develop-version-select" :disabled="busy" @change="$emit('version-change', $event)">
          <el-option v-for="item in versions" :key="item.version" :label="String(item.version)" :value="item.version">
            <span>{{ item.version }}</span><span v-if="showVersionStatus" class="version-option-meta">{{ versionStatus(item) }}</span>
          </el-option>
        </el-select>
        <el-button v-if="allowCompare" size="mini" plain icon="el-icon-copy-document" :disabled="versions.length < 2 || busy" @click="$emit('compare')">版本比对</el-button>
      </span>
      <span class="main-code-editor-menu-right">
        <el-select v-model="testPeriod" size="mini" class="test-period-select" :disabled="busy" aria-label="测试执行周期">
          <el-option label="按日" value="day" />
          <el-option label="按周" value="week" />
          <el-option label="按月" value="month" />
        </el-select>
        <el-button size="mini" plain :icon="readOnly ? 'el-icon-edit-outline' : 'el-icon-lock'" :disabled="!canEdit || busy" @click="$emit('toggle-edit')">{{ readOnly ? '开始编辑' : '结束编辑' }}</el-button>
        <el-button size="mini" type="primary" plain icon="el-icon-document-checked" :loading="busy" :disabled="!canSave" @click="$emit('save')">保存</el-button>
        <el-button size="mini" type="primary" plain icon="el-icon-video-play" :loading="busy" :disabled="!canTest" @click="$emit('test', testPeriod)">测试</el-button>
        <el-button size="mini" type="primary" plain icon="el-icon-upload2" :loading="busy" :disabled="!canPublish" @click="$emit('publish')">发布</el-button>
      </span>
    </div>
    <div v-if="status" class="realtime-status">{{ status }}</div>
    <div class="main-code-editor-area develop-editor-area" :class="{ 'realtime-editor-area': realtime }">
      <button class="editor-maximize-icon" type="button" :aria-label="maximized ? '退出最大化' : '最大化代码编辑区'" :title="maximized ? '退出最大化 (Esc)' : '最大化代码编辑区'" @click="$emit('toggle-maximize')">
        <i :class="maximized ? 'el-icon-close' : 'el-icon-full-screen'"></i>
      </button>
      <monaco-editor :value="value" language="sql" theme="vs" :options="editorOptions" :read-only="readOnly" @input="$emit('input', $event)" />
    </div>
    <section class="execution-log-panel" :class="{ 'is-collapsed': !logExpanded, 'is-maximized': logMaximized }" :style="logPanelStyle" aria-live="polite">
      <div v-if="logExpanded && !logMaximized" class="execution-log-resize-handle" role="separator" aria-orientation="horizontal" aria-label="拖动调整日志区域高度" @mousedown.prevent="startLogResize"></div>
      <header class="execution-log-header">
        <strong>日志</strong>
        <el-tag v-if="executionState" size="mini" :type="executionState === '执行成功' ? 'success' : executionState === '执行失败' ? 'danger' : 'info'">{{ executionState }}</el-tag>
        <button v-if="!logMaximized" class="log-collapse-icon" type="button" :aria-label="logExpanded ? '收起测试执行日志' : '展开测试执行日志'" :title="logExpanded ? '收起日志' : '展开日志'" @click="logExpanded = !logExpanded"><i :class="logExpanded ? 'el-icon-arrow-down' : 'el-icon-arrow-up'"></i></button>
        <button class="log-maximize-icon" type="button" :aria-label="logMaximized ? '还原日志区域' : '最大化日志区域'" :title="logMaximized ? '还原日志区域' : '最大化日志区域'" @click="toggleLogMaximize">
          <svg v-if="logMaximized" viewBox="0 0 16 16" fill="none" stroke="currentColor" stroke-width="1.4" stroke-linejoin="round" aria-hidden="true"><rect x="5" y="2.5" width="8" height="8" rx=".7"/><rect x="3" y="5.5" width="8" height="8" rx=".7"/></svg>
          <i v-else class="el-icon-full-screen"></i>
        </button>
      </header>
      <pre v-show="logExpanded" class="execution-log-content">{{ executionLog || '运行测试后，执行日志将在此处显示' }}</pre>
    </section>
  </section>
</template>

<script>
import MonacoEditor from '@/shared/components/code/MonacoEditor.vue';

export default {
  name: 'TaskCodeWorkspace',
  components: { MonacoEditor },
  data() { return { testPeriod: 'day', logExpanded: false, logHeight: 220, logMaximized: false, logExpandedBeforeMaximize: false, resizingLog: false }; },
  props: {
    value: { type: String, default: '' },
    version: { type: [String, Number], default: null },
    versions: { type: Array, default: () => [] },
    editorOptions: { type: Object, required: true },
    readOnly: { type: Boolean, default: true },
    busy: { type: Boolean, default: false },
    maximized: { type: Boolean, default: false },
    realtime: { type: Boolean, default: false },
    status: { type: String, default: '' },
    allowCompare: { type: Boolean, default: false },
    showVersionStatus: { type: Boolean, default: false },
    canEdit: { type: Boolean, default: true },
    canSave: { type: Boolean, default: false },
    canTest: { type: Boolean, default: false },
    canPublish: { type: Boolean, default: false },
    executionLog: { type: String, default: '' },
    executionState: { type: String, default: '' }
  },
  watch: {
    executionLog() { this.logExpanded = true; },
    executionState() { this.logExpanded = true; }
  },
  computed: {
    workspaceStyle() { return this.executionState || this.executionLog ? { '--execution-log-height': `${this.logHeight}px` } : {}; },
    logPanelStyle() {
      return this.logExpanded && !this.logMaximized ? { height: `${this.logHeight}px`, flexBasis: `${this.logHeight}px` } : {};
    }
  },
  beforeDestroy() { this.stopLogResize(); },
  methods: {
    startLogResize() {
      if (this.logMaximized) return;
      this.resizingLog = true;
      this.previousBodyCursor = document.body.style.cursor;
      this.previousBodyUserSelect = document.body.style.userSelect;
      document.body.style.cursor = 'row-resize';
      document.body.style.userSelect = 'none';
      window.addEventListener('mousemove', this.resizeLog);
      window.addEventListener('mouseup', this.stopLogResize);
    },
    resizeLog(event) {
      if (!this.resizingLog) return;
      const workspaceBounds = this.$el.getBoundingClientRect();
      const nextHeight = workspaceBounds.bottom - event.clientY;
      const maxHeight = Math.round(workspaceBounds.height * 0.6);
      this.logHeight = Math.max(Math.min(140, maxHeight), Math.min(maxHeight, nextHeight));
    },
    stopLogResize() {
      if (!this.resizingLog) return;
      this.resizingLog = false;
      window.removeEventListener('mousemove', this.resizeLog);
      window.removeEventListener('mouseup', this.stopLogResize);
      document.body.style.cursor = this.previousBodyCursor || '';
      document.body.style.userSelect = this.previousBodyUserSelect || '';
    },
    toggleLogMaximize() {
      if (!this.logMaximized) {
        this.logExpandedBeforeMaximize = this.logExpanded;
        this.logExpanded = true;
        this.logMaximized = true;
      } else {
        this.logMaximized = false;
        this.logExpanded = this.logExpandedBeforeMaximize;
      }
      this.$nextTick(() => {
        const editor = this.$el.querySelector('.monaco-editor-container');
        if (editor && editor.__vue__ && editor.__vue__.$emit) editor.__vue__.$emit('resize');
        window.dispatchEvent(new Event('resize'));
      });
    },
    versionStatus(version) {
      if (version.isOnline === 1) return '当前版本';
      return version.isReleased === 1 ? '已发布' : '草稿';
    }
  }
};
</script>

<style scoped>
.test-period-select { width: 88px; }
.develop-workspace{width:100%;min-height:calc(100vh - 220px);padding:0;display:flex;flex-direction:column}.develop-workspace-maximized{position:fixed;inset:0;z-index:3000;width:100vw;height:100vh;min-height:0;padding:0;background:#fff}.develop-workspace-maximized .develop-editor-area{min-height:0}.develop-workspace-maximized .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 44px);min-height:0}.develop-workspace-maximized.has-log-panel:not(.has-execution-log) .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 82px)}.develop-field-label{flex:0 0 auto;color:#475569;font-size:13px;font-weight:600}.develop-version-select{width:220px;max-width:32vw}.version-option-meta{float:right;margin-left:30px;color:#94a3b8;font-size:12px}.develop-toolbar{display:flex;align-items:center;gap:16px;min-height:44px;margin:0;padding:5px 12px;background:#f8fafc;border-bottom:1px solid #e2e8f0}.develop-toolbar .main-code-editor-menu-left{flex:0 0 auto;gap:7px;margin:0;color:#475569;font-size:13px;font-weight:600}.develop-toolbar .main-code-editor-menu-left i{color:#2563eb}.develop-toolbar .main-code-editor-menu-right{flex-wrap:wrap;gap:8px}.develop-toolbar .main-code-editor-menu-right .el-button{margin-left:0}.main-code-editor-menu{display:flex;justify-content:space-between;margin-right:20px;font-size:16px}.main-code-editor-menu-left{display:flex;align-items:center;justify-content:left;margin-inline:20px}.main-code-editor-menu-right{display:flex;align-items:center;justify-content:right}.main-code-editor-area{margin-top:10px}.develop-editor-area{position:relative;flex:1;min-height:420px;margin:0;background:#fff}.editor-maximize-icon{position:absolute;top:10px;right:18px;z-index:5;display:grid;place-items:center;width:30px;height:30px;padding:0;color:#64748b;background:#fff;border:1px solid #e2e8f0;border-radius:5px;cursor:pointer;box-shadow:0 2px 6px rgba(15,23,42,.08)}.editor-maximize-icon:hover,.editor-maximize-icon:focus{color:#2563eb;border-color:#93c5fd;outline:none}.develop-editor-area ::v-deep .monaco-editor-container{width:100%;height:calc(100vh - 225px);min-height:420px;border:0;border-radius:0}.has-execution-log .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 480px);min-height:280px}.develop-workspace-maximized.has-execution-log .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 230px);min-height:240px}.realtime-status{padding:7px 14px;color:#475569;background:#eff6ff;border-bottom:1px solid #dbeafe;font-size:12px}.execution-log-panel{flex:0 0 170px;min-height:120px;max-height:260px;display:flex;flex-direction:column;border-top:1px solid #dce4ef;background:#fff}.execution-log-panel.is-collapsed{flex:0 0 38px;min-height:38px;max-height:38px}.execution-log-header{height:38px;flex:none;display:flex;align-items:center;gap:10px;padding:0 14px;color:#334155;background:#f8fafc;border-bottom:1px solid #e8edf4;font-size:12px}.execution-log-header .el-button{margin-left:auto}.execution-log-content{flex:1;min-height:0;margin:0;padding:10px 14px;overflow:auto;color:#cbd5e1;background:#111827;white-space:pre-wrap;word-break:break-word;font:12px/1.6 Menlo,Monaco,Consolas,monospace}.realtime-toolbar{min-height:44px}@media(max-width:900px){.develop-toolbar{flex-wrap:wrap}.develop-version-select{width:170px}}
</style>

<style scoped>
.has-execution-log .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 260px - var(--execution-log-height, 220px));min-height:220px}
.develop-workspace-maximized.has-execution-log .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 82px - var(--execution-log-height, 220px));min-height:160px}
.has-log-panel:not(.has-execution-log) .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 263px)}
.execution-log-resize-handle{height:7px;flex:none;cursor:row-resize;background:linear-gradient(to bottom,transparent 2px,#d8e0ea 2px,#d8e0ea 4px,transparent 4px)}
.execution-log-resize-handle:hover{background:linear-gradient(to bottom,transparent 1px,#3b82f6 1px,#3b82f6 5px,transparent 5px)}
.execution-log-panel.is-maximized{position:fixed;inset:0;z-index:3100;width:100vw;height:100vh!important;max-height:none;min-height:0;flex:none;border:0}
.execution-log-panel.is-maximized .execution-log-header{height:48px}
.execution-log-panel.is-maximized .execution-log-content{font-size:13px;line-height:1.7}
.execution-log-panel{max-height:none;min-height:140px}
.execution-log-content{color:#475569;background:#fff}
.execution-log-resize-handle{height:12px;background:linear-gradient(to bottom,transparent 4px,#d8e0ea 4px,#d8e0ea 7px,transparent 7px)}
.execution-log-resize-handle:hover{background:linear-gradient(to bottom,transparent 3px,#3b82f6 3px,#3b82f6 8px,transparent 8px)}
.execution-log-header{position:relative}
.log-collapse-icon,.log-maximize-icon{display:grid;place-items:center;width:28px;height:28px;padding:0;color:#64748b;background:transparent;border:0;border-radius:4px;cursor:pointer}
.log-collapse-icon:hover,.log-maximize-icon:hover{color:#2563eb;background:#eaf2ff}
.log-collapse-icon{margin-left:auto;margin-right:32px}
.log-maximize-icon{position:absolute;top:5px;right:8px}
.log-maximize-icon svg{width:16px;height:16px}
.execution-log-panel.is-maximized .log-maximize-icon{top:10px}
.develop-workspace{height:100%;min-height:0;overflow:hidden}
.develop-editor-area{min-height:0}
.develop-editor-area ::v-deep .monaco-editor-container{height:100%!important;min-height:0!important}
.has-execution-log .develop-editor-area ::v-deep .monaco-editor-container,.has-log-panel:not(.has-execution-log) .develop-editor-area ::v-deep .monaco-editor-container,.develop-workspace-maximized .develop-editor-area ::v-deep .monaco-editor-container{height:100%!important;min-height:0!important}
</style>
