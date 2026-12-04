<template>
  <aside class="aside" :class="{ 'is-collapsed': isCollapse }" :style="{ width: isCollapse ? '64px' : width + 'px', flexBasis: isCollapse ? '64px' : width + 'px' }">
    <el-menu class="aside-el-menu" :collapse="isCollapse" :collapse-transition="false" :default-active="activeMenu" @select="handleSelectTask">
      <div v-show="isVisible" class="aside-heading">
        <div class="aside-title"><span>{{ setAsideTitle() }}</span><i :class="asideCollapseIcon" @click="asideCollapse"></i></div>
        <el-input v-if="isShowFilter()" v-model="filterText" class="aside-filter" prefix-icon="el-icon-search" placeholder="筛选任务" />
      </div>
      <div v-show="!isVisible" class="aside-collapsed-action"><i :class="asideCollapseIcon" @click="asideCollapse"></i></div>
      <task-manager-aside v-if="currentModule !== 'system'" :filter-pattern="filterText" :menus="menus" />
      <system-manager-aside v-else :menus="menus" />
    </el-menu>
  </aside>
</template>

<script>
import TaskManagerAside from '@/features/development/components/TaskManagerAside.vue';
import SystemManagerAside from '@/features/system/components/SystemManagerAside.vue';
export default {
  name: 'Aside', components: { TaskManagerAside, SystemManagerAside },
  props: {
    width: { type: Number, default: 300 },
    collapsed: { type: Boolean, default: false },
    currentModule: { type: String, default: 'tasks' },
    selectedTask: { type: String, default: '' },
    menus: { type: Array, default: () => [] }
  },
  data() { return { isCollapse: false, asideWidth: '300px', asideCollapseIcon: 'el-icon-s-fold', isVisible: true, loginUser: '', filterText: '' }; },
  mounted() {
    this.loginUser = sessionStorage.getItem('loginUser') || '';
  },
  watch: { collapsed(value) { this.isCollapse = value; } },
  methods: {
    asideCollapse() { this.isCollapse = !this.isCollapse; this.$emit('update:collapsed', this.isCollapse); this.asideCollapseIcon = this.isCollapse ? 'el-icon-s-unfold' : 'el-icon-s-fold'; this.isVisible = !this.isCollapse; },
    setAsideTitle() { const index = this.currentModule === 'system' ? 'system' : 'task'; const menu = this.menus.find(item => item.menuIndex === index); return menu ? menu.menuName : ''; },
    isShowFilter() { return this.currentModule !== 'system'; },
    handleSelectTask(index) { this.$emit('select', index); }
  },
  computed: { activeMenu() { return this.selectedTask || ''; } }
};
</script>

<style scoped>
.aside { width: 300px; height: 100%; flex: 0 0 300px; background: #fff; border-right: 1px solid var(--caesar-border); transition: none; }
.aside.is-collapsed { width: 64px; flex-basis: 64px; }
.aside-el-menu { height: 100%; border: 0; background: #fff; overflow-y: auto; }
.aside-heading { padding: 15px 12px 4px; }
.aside-title { height: 32px; display: flex; align-items: center; justify-content: space-between; padding: 0 4px 10px; color: #334155; font-size: 15px; font-weight: 700; }
.aside-title i, .aside-collapsed-action i { color: #64748b; cursor: pointer; font-size: 16px; }
.aside-filter { width: 100%; margin-bottom: 10px; }
.aside-filter::v-deep .el-input__inner { background: #f8fafc; border-color: #eef2f7; }
.aside-collapsed-action { height: 58px; display: flex; align-items: center; justify-content: center; }
.aside-el-menu::v-deep .el-menu-item, .aside-el-menu::v-deep .el-submenu__title { color: #475569; }
.aside-el-menu::v-deep .el-menu-item:hover, .aside-el-menu::v-deep .el-submenu__title:hover { color: var(--caesar-brand); background: #eff6ff; }
.aside-el-menu::v-deep .el-menu-item.is-active { color: var(--caesar-brand); background: #eff6ff; border-right: 3px solid var(--caesar-brand); }
@media (max-width: 768px) { .aside { width: 64px !important; flex-basis: 64px !important; } .aside-heading { display: none; } }
</style>
