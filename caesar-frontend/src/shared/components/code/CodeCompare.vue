<template>
  <section class="code-compare" :class="{ 'is-empty-old': !oldValue }">
    <header class="compare-toolbar">
      <div class="compare-side"><span class="compare-dot old-dot"></span><div><strong>{{ oldLabel }}</strong><small>{{ oldVersionLabel }}</small></div></div>
      <div class="compare-center"><span class="change-count" v-if="changeCount !== null">{{ changeCount }} 处变更</span><el-tooltip content="交换左右版本" placement="top"><el-button circle size="mini" icon="el-icon-sort" @click="swapSides" /></el-tooltip><el-tooltip content="同步滚动" placement="top"><el-button circle size="mini" :type="syncScroll ? 'primary' : 'default'" icon="el-icon-connection" @click="syncScroll = !syncScroll" /></el-tooltip></div>
      <div class="compare-side compare-side-new"><span class="compare-dot new-dot"></span><div><strong>{{ newLabel }}</strong><small>{{ newVersionLabel }}</small></div></div>
    </header>
    <div ref="diffHost" class="compare-editor"></div>
    <footer class="compare-legend"><span><i class="legend-added"></i>新增</span><span><i class="legend-removed"></i>删除</span><span class="compare-language">{{ language.toUpperCase() }} · 只读代码差异</span></footer>
  </section>
</template>

<script>
export default {
  name: 'CodeCompare',
  props: {
    oldValue: { type: String, default: '' }, newValue: { type: String, default: '' },
    oldLabel: { type: String, default: '旧版本' }, newLabel: { type: String, default: '新版本' },
    oldVersion: { type: [String, Number], default: '' }, newVersion: { type: [String, Number], default: '' },
    language: { type: String, default: 'sql' }, isReadOnly: { type: Boolean, default: true }
  },
  data() { return { monaco: null, editor: null, syncScroll: true, swapped: false, changeCount: null, updateFrame: null }; },
  computed: {
    leftValue() { return this.swapped ? this.newValue : this.oldValue; },
    rightValue() { return this.swapped ? this.oldValue : this.newValue; },
    oldVersionLabel() { const version = this.swapped ? this.newVersion : this.oldVersion; return version === '' ? '基准版本' : 'Version ' + version; },
    newVersionLabel() { const version = this.swapped ? this.oldVersion : this.newVersion; return version === '' ? '对比版本' : 'Version ' + version; }
  },
  watch: {
    oldValue() { this.updateModels(); }, newValue() { this.updateModels(); }, language(value) { this.setLanguage(value); },
    syncScroll(value) { if (this.editor) this.editor.updateOptions({ syncScroll: value }); }
  },
  mounted() { this.initEditor(); window.addEventListener('resize', this.layoutEditor); },
  beforeDestroy() { window.removeEventListener('resize', this.layoutEditor); if (this.updateFrame) cancelAnimationFrame(this.updateFrame); if (this.editor) this.editor.dispose(); },
  methods: {
    async initEditor() {
      this.monaco = await import('monaco-editor');
      if (!this.$refs.diffHost) return;
      const left = this.monaco.editor.createModel(this.leftValue || '', this.language);
      const right = this.monaco.editor.createModel(this.rightValue || '', this.language);
      this.editor = this.monaco.editor.createDiffEditor(this.$refs.diffHost, {
        theme: 'vs', readOnly: this.isReadOnly, originalEditable: !this.isReadOnly,
        renderSideBySide: true, enableSplitViewResizing: true, automaticLayout: true,
        minimap: { enabled: false }, fontSize: 14, lineNumbers: 'on', lineNumbersMinChars: 3,
        scrollBeyondLastLine: false, wordWrap: 'off', renderOverviewRuler: true,
        ignoreTrimWhitespace: false, diffAlgorithm: 'advanced', hideUnchangedRegions: { enabled: true, contextLineCount: 3, minimumLineCount: 5 },
        diffCodeLens: false, renderIndicators: true, originalAriaLabel: this.oldLabel, modifiedAriaLabel: this.newLabel,
        syncScroll: this.syncScroll
      });
      this.editor.setModel({ original: left, modified: right });
      this.editor.onDidUpdateDiff(() => this.refreshCount());
      this.refreshCount();
      this.$nextTick(this.layoutEditor);
    },
    updateModels() {
      if (!this.editor || !this.monaco) return;
      const models = this.editor.getModel();
      if (!models) return;
      models.original.setValue(this.leftValue || ''); models.modified.setValue(this.rightValue || '');
      this.refreshCount();
    },
    setLanguage(language) { const model = this.editor && this.editor.getModel(); if (model && this.monaco) { this.monaco.editor.setModelLanguage(model.original, language); this.monaco.editor.setModelLanguage(model.modified, language); } },
    refreshCount() {
      if (!this.editor) return;
      const changes = this.editor.getLineChanges();
      this.changeCount = changes ? changes.length : 0;
      this.$emit('change-count', this.changeCount);
    },
    swapSides() { this.swapped = !this.swapped; this.updateModels(); },
    layoutEditor() { if (this.editor) this.editor.layout(); }
  }
};
</script>

<style scoped>
.code-compare{height:100%;min-height:0;display:flex;flex-direction:column;background:#fff;border:1px solid #dfe6ef;border-radius:8px;overflow:hidden}.compare-toolbar{height:58px;flex:0 0 58px;display:grid;grid-template-columns:1fr auto 1fr;align-items:center;padding:0 18px;background:#f8fafc;border-bottom:1px solid #e5eaf1}.compare-side{display:flex;align-items:center;gap:10px;min-width:0}.compare-side-new{justify-content:flex-end;text-align:right}.compare-side strong{display:block;color:#334155;font-size:13px;font-weight:650}.compare-side small{display:block;margin-top:3px;color:#94a3b8;font-size:11px}.compare-dot{width:8px;height:8px;flex:none;border-radius:50%}.old-dot{background:#94a3b8}.new-dot{background:#3b82f6}.compare-center{display:flex;align-items:center;gap:8px}.compare-center .el-button{padding:7px}.change-count{padding:4px 9px;color:#52657f;background:#edf2f8;border-radius:12px;font-size:11px}.compare-editor{position:relative;flex:1;min-height:0;width:100%}.is-empty-old .compare-editor:before{content:'暂无历史版本代码';position:absolute;z-index:1;left:25%;top:50%;transform:translate(-50%,-50%);color:#94a3b8;font-size:13px;pointer-events:none}.compare-legend{height:32px;flex:0 0 32px;display:flex;align-items:center;gap:18px;padding:0 14px;color:#7d8ca2;background:#fafbfd;border-top:1px solid #edf0f5;font-size:11px}.compare-legend span{display:flex;align-items:center;gap:6px}.compare-legend i{width:9px;height:9px;border-radius:2px}.legend-added{background:#b7e3c3}.legend-removed{background:#f4b5b5}.compare-language{margin-left:auto;color:#9aa7b8}.code-compare ::v-deep .monaco-editor,.code-compare ::v-deep .monaco-diff-editor{font-family:Menlo,Monaco,Consolas,monospace}
</style>
