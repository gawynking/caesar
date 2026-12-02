<template>
  <section class="develop-workspace" :class="{ 'develop-workspace-maximized': maximized }">
    <div class="main-code-editor-menu develop-toolbar" :class="{ 'realtime-toolbar': realtime }">
      <span class="main-code-editor-menu-left">
        <span class="develop-field-label">版本</span>
        <el-select :value="version" placeholder="选择版本" size="mini" class="develop-version-select" :disabled="busy" @change="$emit('version-change', $event)">
          <el-option v-for="item in versions" :key="item.version" :label="String(item.version)" :value="item.version">
            <span>{{ item.version }}</span><span v-if="showVersionStatus" class="version-option-meta">{{ versionStatus(item) }}</span>
          </el-option>
        </el-select>
        <el-button v-if="allowCompare" size="mini" plain icon="el-icon-sort" :disabled="versions.length < 2 || busy" @click="$emit('compare')">版本比对</el-button>
      </span>
      <span class="main-code-editor-menu-right">
        <el-button size="mini" plain :disabled="!canEdit || busy" @click="$emit('toggle-edit')">{{ readOnly ? '开始编辑' : '结束编辑' }}</el-button>
        <el-button size="mini" type="primary" plain :loading="busy" :disabled="!canSave" @click="$emit('save')">保存</el-button>
        <el-button size="mini" type="primary" plain :loading="busy" :disabled="!canTest" @click="$emit('test')">测试</el-button>
        <el-button size="mini" type="primary" plain :loading="busy" :disabled="!canPublish" @click="$emit('publish')">发布</el-button>
      </span>
    </div>
    <div v-if="status" class="realtime-status">{{ status }}</div>
    <div class="main-code-editor-area develop-editor-area" :class="{ 'realtime-editor-area': realtime }">
      <button class="editor-maximize-icon" type="button" :aria-label="maximized ? '退出最大化' : '最大化代码编辑区'" :title="maximized ? '退出最大化 (Esc)' : '最大化代码编辑区'" @click="$emit('toggle-maximize')">
        <i :class="maximized ? 'el-icon-close' : 'el-icon-full-screen'"></i>
      </button>
      <monaco-editor :value="value" language="sql" theme="vs" :options="editorOptions" :read-only="readOnly" @input="$emit('input', $event)" />
    </div>
  </section>
</template>

<script>
import MonacoEditor from '@/shared/components/code/MonacoEditor.vue';

export default {
  name: 'TaskCodeWorkspace',
  components: { MonacoEditor },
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
    canPublish: { type: Boolean, default: false }
  },
  methods: {
    versionStatus(version) {
      if (version.isOnline === 1) return '当前版本';
      return version.isReleased === 1 ? '已发布' : '草稿';
    }
  }
};
</script>

<style scoped>
.develop-workspace{width:100%;min-height:calc(100vh - 220px);padding:0;display:flex;flex-direction:column}.develop-workspace-maximized{position:fixed;inset:0;z-index:3000;width:100vw;height:100vh;min-height:0;padding:0;background:#fff}.develop-workspace-maximized .develop-editor-area{min-height:0}.develop-workspace-maximized .develop-editor-area ::v-deep .monaco-editor-container{height:calc(100vh - 44px);min-height:0}.develop-field-label{flex:0 0 auto;color:#475569;font-size:13px;font-weight:600}.develop-version-select{width:220px;max-width:32vw}.version-option-meta{float:right;margin-left:30px;color:#94a3b8;font-size:12px}.develop-toolbar{display:flex;align-items:center;gap:16px;min-height:44px;margin:0;padding:5px 12px;background:#f8fafc;border-bottom:1px solid #e2e8f0}.develop-toolbar .main-code-editor-menu-left{flex:0 0 auto;gap:7px;margin:0;color:#475569;font-size:13px;font-weight:600}.develop-toolbar .main-code-editor-menu-left i{color:#2563eb}.develop-toolbar .main-code-editor-menu-right{flex-wrap:wrap;gap:8px}.develop-toolbar .main-code-editor-menu-right .el-button{margin-left:0}.main-code-editor-menu{display:flex;justify-content:space-between;margin-right:20px;font-size:16px}.main-code-editor-menu-left{display:flex;align-items:center;justify-content:left;margin-inline:20px}.main-code-editor-menu-right{display:flex;align-items:center;justify-content:right}.main-code-editor-area{margin-top:10px}.develop-editor-area{position:relative;flex:1;min-height:420px;margin:0;background:#fff}.editor-maximize-icon{position:absolute;top:10px;right:18px;z-index:5;display:grid;place-items:center;width:30px;height:30px;padding:0;color:#64748b;background:#fff;border:1px solid #e2e8f0;border-radius:5px;cursor:pointer;box-shadow:0 2px 6px rgba(15,23,42,.08)}.editor-maximize-icon:hover,.editor-maximize-icon:focus{color:#2563eb;border-color:#93c5fd;outline:none}.develop-editor-area ::v-deep .monaco-editor-container{width:100%;height:calc(100vh - 225px);min-height:420px;border:0;border-radius:0}.realtime-status{padding:7px 14px;color:#475569;background:#eff6ff;border-bottom:1px solid #dbeafe;font-size:12px}.realtime-toolbar{min-height:44px}@media(max-width:900px){.develop-toolbar{flex-wrap:wrap}.develop-version-select{width:170px}}
</style>
