<template>
  <aside class="aside" :class="{ 'is-collapsed': isCollapse }" :style="{ width: isCollapse ? '64px' : width + 'px', flexBasis: isCollapse ? '64px' : width + 'px' }">
    <el-menu class="aside-el-menu" :collapse="isCollapse" :collapse-transition="false" :default-active="tasks.activeTask" @select="handleSelectTask">
      <div v-show="isVisible" class="aside-heading">
        <div class="aside-title"><span>{{ setAsideTitle() }}</span><i :class="asideCollapseIcon" @click="asideCollapse"></i></div>
        <el-input v-if="isShowFilter()" v-model="filterText" class="aside-filter" prefix-icon="el-icon-search" placeholder="筛选任务" />
      </div>
      <div v-show="!isVisible" class="aside-collapsed-action"><i :class="asideCollapseIcon" @click="asideCollapse"></i></div>
      <component :is="getAsideComponent()" />
    </el-menu>
  </aside>
</template>

<script>
import TaskManagerAside from '@/components/develop/TaskManagerAside.vue';
import SystemManagerAside from '@/components/system/SystemManagerAside.vue';
import { EventBus } from '../../common/event-bus';
export default {
  name: 'Aside', components: { TaskManagerAside, SystemManagerAside },
  props: { width: { type: Number, default: 300 }, collapsed: { type: Boolean, default: false } },
  data() { return { isCollapse: false, asideWidth: '300px', asideCollapseIcon: 'el-icon-s-fold', isVisible: true, loginUser: 'admin', filterText: '', currentHeadMenuIndex: 'task', tasks: { activeTask: '', selectedTasks: [] } }; },
  created() { this.handleLoginUser = data => { this.loginUser = data; this.filterText = `${data}.*`; }; this.handleHeaderMenu = data => { this.currentHeadMenuIndex = data; }; EventBus.$on('login-user', this.handleLoginUser); EventBus.$on('header-menu-selected', this.handleHeaderMenu); },
  mounted() { this.loginUser = sessionStorage.getItem('loginUser') || ''; this.filterText = `${this.loginUser}.*`; },
  beforeDestroy() { EventBus.$off('login-user', this.handleLoginUser); EventBus.$off('header-menu-selected', this.handleHeaderMenu); EventBus.$off('filterText', this.handleFilterText); },
  watch: { filterText(value) { EventBus.$emit('filterText', value); } },
  methods: {
    asideCollapse() { this.isCollapse = !this.isCollapse; this.$emit('update:collapsed', this.isCollapse); this.asideCollapseIcon = this.isCollapse ? 'el-icon-s-unfold' : 'el-icon-s-fold'; this.isVisible = !this.isCollapse; },
    setAsideTitle() { return this.currentHeadMenuIndex === 'system' ? '系统管理' : '任务管理'; },
    isShowFilter() { return this.currentHeadMenuIndex === 'task'; },
    getAsideComponent() { return this.currentHeadMenuIndex === 'system' ? 'SystemManagerAside' : 'TaskManagerAside'; },
    handleSelectTask(index) { this.tasks.activeTask = index; if (!this.tasks.selectedTasks.includes(index)) this.tasks.selectedTasks.push(index); EventBus.$emit('tasks-activeTask', index); EventBus.$emit('tasks-selectedTasks', this.tasks.selectedTasks); }
  }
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
