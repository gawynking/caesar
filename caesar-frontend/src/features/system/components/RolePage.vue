<template>
  <div class="role-page" v-loading="loading">
    <header class="role-header"><div><span class="eyebrow">SYSTEM MANAGEMENT</span><h2>角色管理</h2><p>默认角色固定；在这里配置可访问页面，并批量添加或移除角色成员。</p></div><el-button icon="el-icon-refresh" size="small" @click="load">刷新</el-button></header>
    <div class="role-layout">
      <aside class="role-list">
        <div class="section-caption">默认角色 · {{ roles.length }}</div>
        <button v-for="role in roles" :key="role.id" class="role-card" :class="{ active: activeRoleId === role.id }" type="button" @click="selectRole(role.id)">
          <span class="role-icon"><i :class="role.id === 1 ? 'el-icon-lock' : 'el-icon-key'"></i></span>
          <span class="role-name"><strong>{{ role.roleName }}</strong><small>{{ (role.userIds || []).length }} 位成员 · {{ role.id === 1 ? '全部页面' : (role.menuIds || []).length + ' 项菜单' }}</small></span>
          <i class="el-icon-arrow-right role-arrow"></i>
        </button>
        <p class="role-list-note">角色名称由系统预设，不能在页面新增、改名或删除。</p>
      </aside>
      <section v-if="activeRole" class="role-detail">
        <div class="detail-header"><div><div class="detail-kicker">ROLE #{{ activeRole.id }}</div><h3>{{ activeRole.roleName }}</h3></div><el-tag v-if="activeRole.id === 1" size="small" type="info">全部页面</el-tag><el-tag v-else size="small" type="success">可配置</el-tag></div>
        <el-tabs v-model="activeTab" class="role-tabs">
          <el-tab-pane label="页面权限" name="menus">
            <div class="tab-intro"><div><strong>可访问页面</strong><p>{{ activeRole.id === 1 ? '超级管理员固定拥有全部页面。' : '按页面名称选择，保存时数据库记录对应菜单 ID；系统管理页面仅限超级管理员。' }}</p></div><el-button v-if="activeRole.id !== 1" type="primary" size="small" :loading="saving" @click="saveMenus">保存页面权限</el-button></div>
            <div v-if="activeRole.id === 1" class="menu-grid"><div v-for="menu in menus" :key="menu.id" class="menu-choice read-only"><i class="el-icon-check"></i><span>{{ menuPath(menu) }}</span></div></div>
            <el-checkbox-group v-else v-model="selectedMenuIds" class="menu-grid"><el-checkbox v-for="menu in configurableMenus" :key="menu.id" :label="menu.id" class="menu-choice"><span>{{ menuPath(menu) }}</span><small>{{ menu.menuIndex }}</small></el-checkbox></el-checkbox-group>
          </el-tab-pane>
          <el-tab-pane :label="`角色成员 (${(activeRole.userIds || []).length})`" name="members">
            <div class="tab-intro"><div><strong>批量管理成员</strong><p>选择多位用户后添加或移除。admin 的超级管理员身份受到保护。</p></div><el-input v-model.trim="userKeyword" prefix-icon="el-icon-search" clearable size="small" placeholder="搜索用户名" class="user-search" /></div>
            <div class="member-columns">
              <div class="member-box"><div class="member-box-head"><strong>可添加用户</strong><el-button size="mini" type="primary" plain :disabled="!addIds.length" :loading="saving" @click="changeMembers('add')">批量添加 {{ addIds.length || '' }}</el-button></div><el-checkbox-group v-model="addIds"><label v-for="user in availableUsers" :key="user.id" class="user-row"><el-checkbox :label="user.id"><span>{{ user.username }}</span><small v-if="!user.isActivated">未激活</small></el-checkbox></label></el-checkbox-group><div v-if="!availableUsers.length" class="empty-list">没有可添加的用户</div></div>
              <div class="member-box"><div class="member-box-head"><strong>当前成员</strong><el-button size="mini" type="danger" plain :disabled="!removeIds.length" :loading="saving" @click="changeMembers('remove')">批量移除 {{ removeIds.length || '' }}</el-button></div><el-checkbox-group v-model="removeIds"><label v-for="user in memberUsers" :key="user.id" class="user-row"><el-checkbox :label="user.id" :disabled="activeRole.id === 1 && user.username === 'admin'"><span>{{ user.username }}</span><small v-if="activeRole.id === 1 && user.username === 'admin'">不可移除</small><small v-else-if="!user.isActivated">未激活</small></el-checkbox></label></el-checkbox-group><div v-if="!memberUsers.length" class="empty-list">暂无成员</div></div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </section>
    </div>
  </div>
</template>
<script>
import { systemApi } from '../services/systemApi';
function unwrap(response) { const body = response && response.data; if (!body || body.status !== 'success') throw new Error((body && body.message) || '操作失败'); return body.data && body.data.items; }
export default {
  name: 'RolePage',
  data() { return { roles: [], menus: [], users: [], activeRoleId: null, activeTab: 'menus', selectedMenuIds: [], addIds: [], removeIds: [], userKeyword: '', loading: false, saving: false }; },
  computed: {
    activeRole() { return this.roles.find(role => role.id === this.activeRoleId); },
    configurableMenus() { const system = this.menus.find(menu => menu.menuIndex === 'system'); return this.menus.filter(menu => menu.menuIndex !== 'system' && (!system || menu.parentId !== system.id)); },
    memberUsers() { const ids = new Set((this.activeRole && this.activeRole.userIds) || []); return this.filteredUsers.filter(user => ids.has(user.id)); },
    availableUsers() { const ids = new Set((this.activeRole && this.activeRole.userIds) || []); return this.filteredUsers.filter(user => !ids.has(user.id)); },
    filteredUsers() { const query = this.userKeyword.toLocaleLowerCase(); return this.users.filter(user => !query || user.username.toLocaleLowerCase().includes(query)); }
  },
  mounted() { this.load(); },
  methods: {
    async load() { this.loading = true; try { const data = unwrap(await systemApi.getRoleOverview()); this.roles = data.roles || []; this.menus = data.menus || []; this.users = data.users || []; this.selectRole(this.roles.some(role => role.id === this.activeRoleId) ? this.activeRoleId : (this.roles[0] && this.roles[0].id)); } catch (error) { this.$message.error(error.message || '加载角色失败'); } finally { this.loading = false; } },
    selectRole(id) { this.activeRoleId = id || null; const role = this.roles.find(item => item.id === id); this.selectedMenuIds = role ? (role.menuIds || []).slice() : []; this.addIds = []; this.removeIds = []; },
    menuPath(menu) { const parent = this.menus.find(item => item.id === menu.parentId); return parent ? `${parent.menuName} / ${menu.menuName}` : menu.menuName; },
    async saveMenus() { if (!this.activeRole || this.activeRole.id === 1) return; this.saving = true; try { unwrap(await systemApi.saveRoleMenus(this.activeRoleId, this.selectedMenuIds)); this.$message.success('页面权限已保存'); await this.load(); } catch (error) { this.$message.error(error.message || '保存失败'); } finally { this.saving = false; } },
    async changeMembers(action) { const userIds = (action === 'add' ? this.addIds : this.removeIds).slice(); if (!userIds.length) return; this.saving = true; try { unwrap(await systemApi.changeRoleMembers(this.activeRoleId, action, userIds)); this.$message.success(action === 'add' ? '已添加用户' : '已移除用户'); await this.load(); } catch (error) { this.$message.error(error.message || '操作失败'); } finally { this.saving = false; } }
  }
};
</script>
<style scoped>
.role-page { padding: 28px 30px 36px; min-width: 760px; color: #253247; }
.role-header { display:flex; align-items:flex-start; justify-content:space-between; gap:20px; margin-bottom:24px; }
.eyebrow,.detail-kicker,.section-caption { color:#70839d; font-size:11px; font-weight:700; letter-spacing:1.2px; }
.role-header h2 { margin:7px 0; font-size:24px; }.role-header p,.tab-intro p { margin:0; color:#76869c; font-size:13px; }
.role-layout { display:grid; grid-template-columns:250px minmax(0,1fr); gap:20px; align-items:start; }
.role-list,.role-detail { background:#fff; border:1px solid #e1e8f2; border-radius:10px; }
.role-list { padding:17px 12px; }.section-caption { margin:0 12px 12px; }.role-card { width:100%; display:flex; align-items:center; gap:11px; padding:13px 10px; border:1px solid transparent; border-radius:8px; background:transparent; color:#35445e; text-align:left; cursor:pointer; }.role-card:hover { background:#f5f8fd; }.role-card.active { border-color:#bfd5fc; background:#eff5ff; }.role-icon { width:31px; height:31px; display:grid; place-items:center; border-radius:8px; color:#3574dd; background:#e9f1ff; }.role-name { flex:1; min-width:0; }.role-name strong,.role-name small { display:block; }.role-name strong { font-size:13px; }.role-name small { margin-top:4px; color:#8a9ab0; font-size:11px; }.role-arrow { color:#a5b1c4; font-size:12px; }.role-list-note { margin:15px 10px 2px; color:#9aa8ba; font-size:11px; line-height:1.6; }
.role-detail { min-height:440px; padding:21px 24px; }.detail-header { display:flex; justify-content:space-between; align-items:center; padding-bottom:15px; border-bottom:1px solid #eef1f6; }.detail-header h3 { margin:4px 0 0; font-size:20px; }.role-tabs { margin-top:5px; }.tab-intro { display:flex; align-items:center; justify-content:space-between; gap:20px; margin:16px 0 18px; }.tab-intro strong { display:block; margin-bottom:5px; font-size:14px; }.user-search { width:210px; }
.menu-grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(220px,1fr)); gap:10px; }.menu-choice { display:flex !important; align-items:center; min-height:52px; margin:0 !important; padding:10px 12px; border:1px solid #e6ecf5; border-radius:7px; background:#fbfcfe; white-space:normal; }.menu-choice::v-deep .el-checkbox__label { display:flex; flex-direction:column; line-height:18px; color:#34445d; }.menu-choice small { color:#9aa8bc; font-size:10px; }.menu-choice.read-only { gap:9px; color:#42536b; font-size:12px; }.menu-choice.read-only i { color:#2c9c68; }
.member-columns { display:grid; grid-template-columns:1fr 1fr; gap:15px; }.member-box { min-height:260px; border:1px solid #e7edf5; border-radius:8px; overflow:hidden; }.member-box-head { display:flex; align-items:center; justify-content:space-between; gap:8px; padding:12px 14px; background:#f8fafc; border-bottom:1px solid #e7edf5; font-size:13px; }.user-row { display:block; padding:9px 14px; border-bottom:1px solid #f1f4f8; cursor:pointer; }.user-row:hover { background:#fafcff; }.user-row small { margin-left:8px; color:#97a5b9; font-size:11px; }.empty-list { padding:30px 10px; color:#a3afbf; text-align:center; font-size:12px; }
@media(max-width:900px) { .role-layout { grid-template-columns:1fr; }.role-list { display:flex; flex-wrap:wrap; gap:7px; }.section-caption,.role-list-note { width:100%; }.role-card { width:auto; min-width:175px; }.member-columns { grid-template-columns:1fr; } }
</style>
