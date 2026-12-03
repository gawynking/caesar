<template>
  <section class="admin-crud-page">
    <header class="crud-toolbar">
      <div class="crud-heading"><h2>用户</h2><span class="crud-count">{{ filteredUsers.length }} 个</span></div>
      <div class="crud-actions">
        <el-input v-model.trim="keyword" clearable prefix-icon="el-icon-search" placeholder="搜索用户名、邮箱、手机号或用户组" class="crud-search" />
        <el-button icon="el-icon-refresh" :loading="loading" @click="loadData">刷新</el-button>
        <el-button type="primary" icon="el-icon-plus" @click="openCreate">新建用户</el-button>
      </div>
    </header>

    <el-table v-loading="loading" :data="filteredUsers" class="crud-table" empty-text="暂无用户">
      <el-table-column prop="username" label="用户名" min-width="150">
        <template slot-scope="scope"><span class="primary-cell">{{ scope.row.username }}</span></template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="190" show-overflow-tooltip />
      <el-table-column prop="phone" label="手机号" min-width="140" />
      <el-table-column label="所属用户组" min-width="200">
        <template slot-scope="scope">
          <div class="group-tags" v-if="scope.row.groups && scope.row.groups.length">
            <el-tag v-for="group in scope.row.groups" :key="group.groupId" size="mini" effect="plain">{{ group.groupName }}</el-tag>
          </div>
          <span v-else class="secondary-cell">未分组</span>
        </template>
      </el-table-column>
      <el-table-column prop="isActivated" label="状态" width="100" align="center">
        <template slot-scope="scope"><el-tag :type="scope.row.isActivated ? 'success' : 'info'" size="mini">{{ scope.row.isActivated ? '已激活' : '待激活' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right" align="right">
        <template slot-scope="scope">
          <el-button v-if="!scope.row.isActivated" type="text" @click="activateUser(scope.row)">激活</el-button>
          <el-button v-else type="text" @click="deactivateUser(scope.row)">停用</el-button>
          <el-button type="text" @click="openEdit(scope.row)">编辑</el-button>
          <el-button type="text" class="danger-action" @click="deleteUser(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="editingId ? '编辑用户' : '新建用户'" :visible.sync="dialogVisible" width="600px" :close-on-click-modal="false" @closed="resetForm">
      <el-form ref="userForm" :model="form" :rules="rules" label-position="top">
        <div class="form-grid">
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="form.username" maxlength="64" autocomplete="off" placeholder="用于登录和任务操作记录" />
          </el-form-item>
          <el-form-item :label="editingId ? '重置密码（选填）' : '初始密码'" prop="password">
            <el-input v-model="form.password" type="password" autocomplete="new-password" :placeholder="editingId ? '留空表示不修改' : '设置初始密码'" show-password />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model.trim="form.email" maxlength="128" autocomplete="off" placeholder="name@example.com" />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model.trim="form.phone" maxlength="32" autocomplete="off" placeholder="11 位手机号" />
          </el-form-item>
          <el-form-item label="所属用户组" prop="groupIds" class="form-grid-wide">
            <el-select v-model="form.groupIds" multiple filterable collapse-tags placeholder="选择一个或多个用户组" class="full-width">
              <el-option v-for="group in groups" :key="group.id" :label="group.groupName" :value="group.id" />
            </el-select>
            <div class="field-help">用户可访问其所属用户组下的任务。</div>
          </el-form-item>
        </div>
      </el-form>
      <span slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveUser">{{ editingId ? '保存修改' : '创建用户' }}</el-button>
      </span>
    </el-dialog>
  </section>
</template>

<script>
import { systemApi } from '../services/systemApi';

export default {
  name: 'UserPage',
  data() {
    const passwordValidator = (rule, value, callback) => {
      if (!this.editingId && !value) return callback(new Error('请输入初始密码'));
      if (value && value.length < 6) return callback(new Error('密码至少 6 位'));
      callback();
    };
    return {
      users: [], groups: [], keyword: '', loading: false, saving: false, dialogVisible: false, editingId: null,
      form: { username: '', password: '', email: '', phone: '', groupIds: [] },
      rules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
        password: [{ validator: passwordValidator, trigger: 'blur' }],
        email: [{ required: true, message: '请输入邮箱', trigger: 'blur' }, { type: 'email', message: '请输入有效的邮箱地址', trigger: ['blur', 'change'] }],
        phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '请输入有效的手机号', trigger: ['blur', 'change'] }],
        groupIds: [{ type: 'array', required: true, min: 1, message: '请至少选择一个用户组', trigger: 'change' }]
      }
    };
  },
  computed: {
    filteredUsers() {
      const query = this.keyword.toLocaleLowerCase();
      if (!query) return this.users;
      return this.users.filter(user => [user.username, user.email, user.phone, ...(user.groups || []).map(group => group.groupName)].some(value => String(value || '').toLocaleLowerCase().includes(query)));
    }
  },
  created() { this.loadData(); },
  methods: {
    assertSuccess(response, fallback) {
      if (!response.data || response.data.status !== 'success') throw new Error(response.data && response.data.message || fallback);
    },
    async loadData() {
      this.loading = true;
      try {
        const [usersResponse, groupsResponse] = await Promise.all([systemApi.getUsers(), systemApi.getGroups()]);
        this.assertSuccess(usersResponse, '获取用户列表失败');
        this.assertSuccess(groupsResponse, '获取用户组失败');
        this.users = usersResponse.data.data.items || [];
        this.groups = groupsResponse.data.data.items || [];
      } catch (error) { this.$message.error(error.message || '加载用户数据失败'); }
      finally { this.loading = false; }
    },
    openCreate() { this.editingId = null; this.form = { username: '', password: '', email: '', phone: '', groupIds: [] }; this.dialogVisible = true; },
    openEdit(user) { this.editingId = user.id; this.form = { username: user.username, password: '', email: user.email, phone: user.phone, groupIds: (user.groupIds || (user.groups || []).map(group => group.groupId)).slice() }; this.dialogVisible = true; },
    resetForm() { this.form = { username: '', password: '', email: '', phone: '', groupIds: [] }; this.editingId = null; this.$nextTick(() => this.$refs.userForm && this.$refs.userForm.clearValidate()); },
    async saveUser() {
      if (!this.$refs.userForm || this.saving) return;
      this.$refs.userForm.validate(async valid => {
        if (!valid) return;
        this.saving = true;
        try {
          const payload = { ...this.form, id: this.editingId };
          const response = this.editingId ? await systemApi.updateUser(payload) : await systemApi.addUser(payload);
          this.assertSuccess(response, '保存用户失败');
          this.$message.success(this.editingId ? '用户信息已更新' : '用户已创建');
          this.dialogVisible = false;
          await this.loadData();
        } catch (error) { this.$message.error(error.message || '保存用户失败'); }
        finally { this.saving = false; }
      });
    },
    async activateUser(user) {
      try {
        const response = await systemApi.activateUser({ id: user.id });
        this.assertSuccess(response, '激活用户失败');
        this.$message.success('用户已激活');
        await this.loadData();
      } catch (error) { this.$message.error(error.message || '激活用户失败'); }
    },
    async deactivateUser(user) {
      try {
        await this.$confirm(`停用“${user.username}”后，该账号将无法登录。`, '停用用户', { type: 'warning', confirmButtonText: '停用', cancelButtonText: '取消' });
        const response = await systemApi.deactivateUser({ id: user.id });
        this.assertSuccess(response, '停用用户失败');
        this.$message.success('用户已停用');
        await this.loadData();
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') this.$message.error(error.message || '停用用户失败');
      }
    },
    async deleteUser(user) {
      try {
        await this.$confirm(`确定删除用户“${user.username}”吗？`, '删除用户', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' });
        const response = await systemApi.deleteUser({ id: user.id });
        this.assertSuccess(response, '删除用户失败');
        this.$message.success('用户已删除');
        await this.loadData();
      } catch (error) {
        if (error !== 'cancel' && error !== 'close') this.$message.error(error.message || '删除用户失败');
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
.crud-search { width: 280px; }
.crud-table { width: 100%; }
.primary-cell { color: #334155; font-weight: 600; }
.secondary-cell, .field-help { color: #94a3b8; font-size: 12px; }
.group-tags { display: flex; flex-wrap: wrap; gap: 5px; }
.danger-action { color: #ef4444; }
.full-width { width: 100%; }
.form-grid { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); column-gap: 18px; }
.form-grid-wide { grid-column: 1 / -1; }
.form-grid ::v-deep .el-form-item { margin-bottom: 16px; }
.form-grid ::v-deep .el-form-item__label { padding-bottom: 6px; color: #475569; font-weight: 600; }
.field-help { margin-top: 7px; }
.dialog-footer { display: flex; justify-content: flex-end; gap: 8px; }
@media (max-width: 820px) {
  .admin-crud-page { padding: 18px 14px; }
  .crud-toolbar { align-items: flex-start; flex-direction: column; }
  .crud-actions { width: 100%; flex-wrap: wrap; justify-content: flex-start; }
  .crud-search { width: 100%; }
  .form-grid { grid-template-columns: minmax(0, 1fr); }
  .form-grid-wide { grid-column: auto; }
}
</style>
