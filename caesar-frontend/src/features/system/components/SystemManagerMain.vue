<template>
  <div class="system-page-shell">
    <user-page v-if="selection === 'user-info' || selection === 'user-manager'" />
    <user-group-page v-else-if="selection === 'user-group' || selection === 'user-group-manager'" />
    <role-page v-else-if="selection === 'role-management' && registered" />
    <task-template-page v-else-if="selection === 'task-template' && registered" />
    <maintenance-page v-else-if="maintenanceKeys.includes(selection) && registered" :key="selection" :kind="selection" />
    <div v-else class="system-empty">请从左侧选择管理功能</div>
  </div>
</template>
<script>
import UserPage from './UserPage.vue';
import UserGroupPage from './UserGroupPage.vue';
import RolePage from './RolePage.vue';
import TaskTemplatePage from './TaskTemplatePage.vue';
import MaintenancePage from './MaintenancePage.vue';
export default {
  name: 'SystemManagerMain', components: { UserPage, UserGroupPage, RolePage, TaskTemplatePage, MaintenancePage },
  props: { selection: { type: String, default: '' }, menus: { type: Array, default: () => [] } },
  data() { return { maintenanceKeys: ['datasource', 'directory-mapping', 'dqc-library', 'review-config'] }; },
  computed: { registered() { return this.menus.some(item => item.menuIndex === this.selection); } }
};
</script>
<style scoped>
.system-page-shell { width: 100%; height: 100%; overflow: auto; }
.system-empty { padding: 72px 24px; color: #94a3b8; text-align: center; }
</style>
