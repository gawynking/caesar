<template>
  <section class="admin-crud-page">
    <header class="crud-toolbar">
      <div class="crud-heading">
        <h2>用户组</h2>
        <span class="crud-count">{{ filteredGroups.length }} 个</span>
      </div>
      <div class="crud-actions">
        <el-input v-model.trim="keyword" clearable prefix-icon="el-icon-search" placeholder="搜索用户组或负责人" class="crud-search" />
        <el-button icon="el-icon-refresh" :loading="loading" @click="fetchGroups">刷新</el-button>
        <el-button type="primary" icon="el-icon-plus" @click="openCreate">新建用户组</el-button>
      </div>
    </header>

    <el-table v-loading="loading" :data="filteredGroups" class="crud-table" empty-text="暂无用户组">
      <el-table-column prop="groupName" label="用户组名称" min-width="180">
        <template slot-scope="scope"><span class="primary-cell">{{ scope.row.groupName }}</span></template>
      </el-table-column>
      <el-table-column prop="groupDesc" label="描述" min-width="240" show-overflow-tooltip>
        <template slot-scope="scope"><span class="secondary-cell">{{ scope.row.groupDesc || '—' }}</span></template>
      </el-table-column>
      <el-table-column prop="ownerName" label="负责人" min-width="140" />
      <el-table-column prop="memberCount" label="成员" width="100" align="center">
        <template slot-scope="scope"><el-tag size="mini" effect="plain">{{ scope.row.memberCount || 0 }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right" align="right">
        <template slot-scope="scope">
          <el-button type="text" @click="openMembers(scope.row)">成员管理</el-button>
          <el-button type="text" @click="openEdit(scope.row)">编辑</el-button>
          <el-button type="text" class="danger-action" @click="deleteGroup(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="memberGroup ? `管理成员 · ${memberGroup.groupName}` : '管理成员'" :visible.sync="membersDialogVisible" width="760px" :close-on-click-modal="false" @closed="resetMemberDialog">
      <div class="members-toolbar">
        <el-tabs v-model="memberTab" class="member-tabs">
          <el-tab-pane :label="`当前成员（${currentMembers.length}）`" name="current" />
          <el-tab-pane :label="`添加成员（${availableMembers.length}）`" name="available" />
        </el-tabs>
        <el-input v-model.trim="memberKeyword" clearable prefix-icon="el-icon-search" :placeholder="memberTab === 'current' ? '搜索当前成员' : '搜索可添加用户'" />
      </div>
      <el-table v-if="memberTab === 'current'" ref="currentMemberTable" :data="filteredCurrentMembers" row-key="id" height="390" @selection-change="removeSelection = $event" empty-text="该用户组暂无成员">
        <el-table-column type="selection" width="50" reserve-selection />
        <el-table-column prop="username" label="用户名" min-width="140" />
        <el-table-column prop="email" label="邮箱" min-width="200" />
        <el-table-column label="其他所属组" min-width="180">
          <template slot-scope="scope">
            <span class="secondary-cell">{{ otherGroups(scope.row) || '—' }}</span>
          </template>
        </el-table-column>
      </el-table>
      <el-table v-else ref="availableMemberTable" :data="filteredAvailableMembers" row-key="id" height="390" @selection-change="addSelection = $event" empty-text="没有可添加的用户">
        <el-table-column type="selection" width="50" reserve-selection />
        <el-table-column prop="username" label="用户名" min-width="140" />
        <el-table-column prop="email" label="邮箱" min-width="200" />
        <el-table-column label="所属用户组" min-width="180">
          <template slot-scope="scope"><span class="secondary-cell">{{ (scope.row.groups || []).map(group => group.groupName).join('、') || '未分组' }}</span></template>
        </el-table-column>
      </el-table>
      <div class="members-selection-count">当前已选 {{ memberTab === 'current' ? removeSelection.length : addSelection.length }} 人</div>
      <span slot="footer" class="dialog-footer">
        <el-button @click="membersDialogVisible = false">取消</el-button>
        <el-button v-if="memberTab === 'current'" type="danger" plain :disabled="!removeSelection.length" :loading="savingMembers" @click="applyMemberChange('remove')">批量移除</el-button>
        <el-button v-else type="primary" :disabled="!addSelection.length" :loading="savingMembers" @click="applyMemberChange('add')">批量添加</el-button>
      </span>
    </el-dialog>

    <el-dialog :title="editingId ? '编辑用户组' : '新建用户组'" :visible.sync="dialogVisible" width="560px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="groupForm" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户组名称" prop="groupName">
          <el-input v-model.trim="form.groupName" maxlength="64" show-word-limit placeholder="输入清晰、易识别的组名" />
        </el-form-item>
        <el-form-item label="负责人" prop="ownerId">
          <el-select v-model="form.ownerId" filterable placeholder="选择负责人" class="full-width">
            <el-option v-for="user in userList" :key="user.id" :label="user.username" :value="user.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述" prop="groupDesc">
          <el-input v-model.trim="form.groupDesc" type="textarea" :rows="3" maxlength="512" show-word-limit placeholder="说明这个用户组的职责或数据范围" />
        </el-form-item>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveGroup">{{ editingId ? '保存修改' : '创建用户组' }}</el-button>
      </span>
    </el-dialog>
  </section>
</template>

<script>
import { systemApi } from '../services/systemApi';

export default {
  name: 'UserGroupPage',
  data() {
    return {
      groups: [], userList: [], keyword: '', loading: false, saving: false, dialogVisible: false, editingId: null,
      membersDialogVisible: false, memberGroup: null, memberKeyword: '', memberTab: 'current', removeSelection: [], addSelection: [], savingMembers: false,
      form: { groupName: '', groupDesc: '', ownerId: null },
      rules: {
        groupName: [{ required: true, message: '请输入用户组名称', trigger: 'blur' }],
        ownerId: [{ required: true, message: '请选择负责人', trigger: 'change' }]
      }
    };
  },
  computed: {
    filteredGroups() {
      const query = this.keyword.toLocaleLowerCase();
      if (!query) return this.groups;
      return this.groups.filter(group => [group.groupName, group.groupDesc, group.ownerName].some(value => String(value || '').toLocaleLowerCase().includes(query)));
    },
    currentMembers() {
      if (!this.memberGroup) return [];
      return this.userList.filter(user => (user.groupIds || []).includes(this.memberGroup.id));
    },
    availableMembers() {
      if (!this.memberGroup) return [];
      return this.userList.filter(user => !(user.groupIds || []).includes(this.memberGroup.id));
    },
    filteredCurrentMembers() {
      const query = this.memberKeyword.toLocaleLowerCase();
      if (!query) return this.currentMembers;
      return this.currentMembers.filter(user => [user.username, user.email, user.phone].some(value => String(value || '').toLocaleLowerCase().includes(query)));
    },
    filteredAvailableMembers() {
      const query = this.memberKeyword.toLocaleLowerCase();
      if (!query) return this.availableMembers;
      return this.availableMembers.filter(user => [user.username, user.email, user.phone].some(value => String(value || '').toLocaleLowerCase().includes(query)));
    }
  },
  created() { this.loadData(); },
  methods: {
    async loadData() {
      this.loading = true;
      try {
        const [groupsResponse, usersResponse] = await Promise.all([systemApi.getGroups(), systemApi.getUsers()]);
        this.assertSuccess(groupsResponse, '获取用户组失败');
        this.assertSuccess(usersResponse, '获取用户列表失败');
        this.groups = groupsResponse.data.data.items || [];
        this.userList = usersResponse.data.data.items || [];
      } catch (error) {
        this.$message.error(error.message || '加载用户组数据失败');
      } finally { this.loading = false; }
    },
    fetchGroups() { return this.loadData(); },
    assertSuccess(response, fallback) {
      if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || fallback);
    },
    openCreate() { this.editingId = null; this.form = { groupName: '', groupDesc: '', ownerId: null }; this.dialogVisible = true; },
    openEdit(group) { this.editingId = group.id; this.form = { groupName: group.groupName, groupDesc: group.groupDesc || '', ownerId: group.ownerId }; this.dialogVisible = true; },
    otherGroups(user) { return (user.groups || []).filter(group => !this.memberGroup || group.groupId !== this.memberGroup.id).map(group => group.groupName).join('、'); },
    async openMembers(group) {
      this.memberGroup = group;
      this.memberKeyword = '';
      this.memberTab = 'current';
      this.removeSelection = [];
      this.addSelection = [];
      this.membersDialogVisible = true;
      await this.$nextTick();
      if (this.$refs.currentMemberTable) this.$refs.currentMemberTable.clearSelection();
    },
    resetMemberDialog() {
      this.memberGroup = null;
      this.memberKeyword = '';
      this.removeSelection = [];
      this.addSelection = [];
    },
    async applyMemberChange(action) {
      if (!this.memberGroup || this.savingMembers) return;
      const selected = action === 'add' ? this.addSelection : this.removeSelection;
      if (!selected.length) return;
      const selectedIds = new Set(selected.map(user => user.id));
      const currentIds = new Set(this.currentMembers.map(user => user.id));
      const nextIds = action === 'add'
        ? [...currentIds, ...selectedIds]
        : [...currentIds].filter(id => !selectedIds.has(id));
      this.savingMembers = true;
      try {
        const response = await systemApi.updateGroupMembers({ groupId: this.memberGroup.id, userIds: nextIds });
        this.assertSuccess(response, '更新成员失败');
        this.$message.success(action === 'add' ? `已添加 ${selected.length} 名成员` : `已移除 ${selected.length} 名成员`);
        this.memberKeyword = '';
        this.removeSelection = [];
        this.addSelection = [];
        await this.loadData();
      } catch (error) { this.$message.error(error.message || '更新成员失败'); }
      finally { this.savingMembers = false; }
    },
    resetForm() { this.form = { groupName: '', groupDesc: '', ownerId: null }; this.editingId = null; this.$nextTick(() => this.$refs.groupForm && this.$refs.groupForm.clearValidate()); },
    async saveGroup() {
      if (!this.$refs.groupForm || this.saving) return;
      this.$refs.groupForm.validate(async valid => {
        if (!valid) return;
        this.saving = true;
        try {
          const payload = { ...this.form, id: this.editingId };
          const response = this.editingId ? await systemApi.updateGroup(payload) : await systemApi.addGroup(payload);
          this.assertSuccess(response, '保存用户组失败');
          this.$message.success(this.editingId ? '用户组已更新' : '用户组已创建');
          this.dialogVisible = false;
          await this.loadData();
        } catch (error) { this.$message.error(error.message || '保存用户组失败'); }
        finally { this.saving = false; }
      });
    },
    async deleteGroup(group) {
      try {
        await this.$confirm(`删除“${group.groupName}”后，组成员关系和组的数据权限配置也会移除。`, '删除用户组', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' });
        const response = await systemApi.deleteGroup({ id: group.id });
        this.assertSuccess(response, '删除用户组失败');
        this.$message.success('用户组已删除');
        await this.loadData();
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') this.$message.error(error.message || '删除用户组失败');
      }
    }
  }
};
</script>

<style scoped>
.admin-crud-page { min-height: 100%; padding: 24px 28px; background: #fff; }
.crud-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 18px; margin-bottom: 18px; }
.crud-heading { display: flex; align-items: baseline; gap: 10px; white-space: nowrap; }
.crud-heading h2 { margin: 0; color: #243247; font-size: 20px; font-weight: 650; }
.crud-count { color: #94a3b8; font-size: 13px; }
.crud-actions { display: flex; align-items: center; justify-content: flex-end; gap: 9px; }
.crud-search { width: 240px; }
.crud-table { width: 100%; }
.primary-cell { color: #334155; font-weight: 600; }
.secondary-cell { color: #64748b; }
.danger-action { color: #ef4444; }
.members-toolbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 14px; color: #64748b; font-size: 13px; }
.member-tabs { flex: 1; min-width: 0; }
.member-tabs ::v-deep .el-tabs__header { margin: 0; }
.member-tabs ::v-deep .el-tabs__content { display: none; }
.members-toolbar .el-input { width: 230px; }
.members-selection-count { margin-top: 12px; color: #64748b; font-size: 12px; text-align: right; }
.full-width { width: 100%; }
.dialog-footer { display: flex; justify-content: flex-end; gap: 8px; }
@media (max-width: 760px) {
  .admin-crud-page { padding: 18px 14px; }
  .crud-toolbar { align-items: flex-start; flex-direction: column; }
  .crud-actions { width: 100%; flex-wrap: wrap; justify-content: flex-start; }
  .crud-search { width: 100%; }
  .members-toolbar { align-items: flex-start; flex-direction: column; }
  .member-tabs { width: 100%; }
  .members-toolbar .el-input { width: 100%; }
}
</style>
