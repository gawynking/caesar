<!-- src/views/Home.vue -->
<template>
  <div class="home-shell">
    <Header :active-module="currentModule" @module-change="changeModule" />
    <div class="home-workspace" :class="{ 'is-resizing': resizingAside }" :style="{ '--aside-width': asideCollapsed ? '64px' : asideWidth + 'px' }">
      <Aside :width="asideWidth" :collapsed.sync="asideCollapsed" :current-module="currentModule" :selected-task="selection" @select="selectWorkspaceItem" />
      <div class="layout-resizer" :class="{ 'is-dragging': resizingAside }" role="separator" aria-orientation="vertical" aria-label="调整侧边栏宽度" @mousedown="startAsideResize" @touchstart.prevent="startAsideResize"><span></span></div>
      <Main :current-module="currentModule" :selection="selection" />
    </div>
    <div class="home-statusbar">
      <span><i class="el-icon-success"></i> 系统运行正常</span>
      <span>Caesar 数据开发平台</span>
    </div>
  </div>
</template>

<script>
import Header from '@/app/layout/Header.vue';
import Aside from '@/app/layout/Aside.vue';
import Main from '@/app/layout/Main.vue';

export default {
  name: 'Home',
  components: {
    Header,
    Aside,
    Main,
  },
  data() { return { asideWidth: 300, asideCollapsed: false, resizingAside: false }; },
  computed: {
    currentModule() { return this.$route.params.module === 'system' ? 'system' : 'tasks'; },
    selection() { return this.$route.params.selection || ''; }
  },
  mounted() { window.addEventListener('mousemove', this.resizeAside); window.addEventListener('mouseup', this.stopAsideResize); window.addEventListener('touchmove', this.resizeAside, { passive: false }); window.addEventListener('touchend', this.stopAsideResize); },
  beforeDestroy() { window.removeEventListener('mousemove', this.resizeAside); window.removeEventListener('mouseup', this.stopAsideResize); window.removeEventListener('touchmove', this.resizeAside); window.removeEventListener('touchend', this.stopAsideResize); document.body.classList.remove('is-resizing-aside'); },
  methods: {
    changeModule(module) {
      const target = module === 'system' ? 'system' : 'tasks';
      if (this.$route.params.module === target && !this.$route.params.selection) return;
      this.$router.push({ name: 'Workspace', params: { module: target } });
    },
    selectWorkspaceItem(selection) {
      if (this.$route.params.module === this.currentModule && this.$route.params.selection === selection) return;
      this.$router.push({ name: 'Workspace', params: { module: this.currentModule, selection } });
    },
    startAsideResize(event) { if (event.type === 'mousedown' && event.button !== 0) return; this.resizingAside = true; document.body.classList.add('is-resizing-aside'); },
    resizeAside(event) { if (!this.resizingAside) return; if (event.cancelable) event.preventDefault(); const point = event.touches && event.touches[0] ? event.touches[0] : event; this.asideWidth = Math.max(220, Math.min(520, point.clientX)); },
    stopAsideResize() { if (!this.resizingAside) return; this.resizingAside = false; document.body.classList.remove('is-resizing-aside'); }
  },
};
</script>

<style scoped>
.home-shell { height: 100%; display: flex; flex-direction: column; background: var(--caesar-page); }
.home-workspace { min-height: 0; flex: 1; display: flex; }
.layout-resizer { position: relative; z-index: 12; width: 7px; flex: 0 0 7px; margin-left: -3px; cursor: col-resize; touch-action: none; display: flex; justify-content: center; }
.layout-resizer span { width: 1px; background: #dce3ee; transition: background .15s, width .15s; }
.layout-resizer:hover span, .layout-resizer.is-dragging span { width: 3px; background: var(--caesar-brand); }
.home-workspace.is-resizing { user-select: none; cursor: col-resize; }
:global(body.is-resizing-aside), :global(body.is-resizing-aside *) { cursor: col-resize !important; user-select: none !important; }
.home-statusbar { height: 28px; flex: 0 0 28px; padding: 0 18px; display: flex; align-items: center; justify-content: space-between; color: #94a3b8; background: #fff; border-top: 1px solid var(--caesar-border); font-size: 12px; }
.home-statusbar i { color: #22c55e; margin-right: 5px; }
@media (max-width: 768px) {
  .home-statusbar { display: none; }
}
</style>
