<template>
  <div class="auth-page">
    <section class="auth-intro">
      <div class="intro-brand"><span class="intro-mark">C</span><span>CAESAR</span></div>
      <div class="intro-copy"><p class="eyebrow">DATA ENGINEERING PLATFORM</p><h1>让数据开发<br><em>更清晰、更可靠</em></h1><p>统一管理离线与实时任务，连接多种计算引擎，让数据价值持续流动。</p></div>
      <div class="intro-footer">Spark · Hive · Flink · Doris · StarRocks · MySQL</div>
    </section>
    <section class="auth-panel">
      <div class="auth-card">
        <div class="auth-heading"><p class="eyebrow">WELCOME BACK</p><h2>{{ isLogin ? '登录 Caesar' : '创建工作账号' }}</h2><p>{{ isLogin ? '使用你的平台账号继续工作' : '填写信息加入数据开发团队' }}</p></div>
        <el-form v-if="isLogin" ref="loginForm" class="auth-form" :model="loginForm" :rules="loginRules" @submit.native.prevent="handleLogin">
          <el-form-item prop="username" label="用户名"><el-input v-model="loginForm.username" prefix-icon="el-icon-user" autocomplete="username" placeholder="请输入用户名" /></el-form-item>
          <el-form-item prop="password" label="密码"><el-input v-model="loginForm.password" prefix-icon="el-icon-lock" type="password" autocomplete="current-password" placeholder="请输入密码" show-password /></el-form-item>
          <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">登录</el-button>
        </el-form>
        <el-form v-else ref="registerForm" class="auth-form register-form" :model="registerForm" :rules="rules" @submit.native.prevent="handleRegister">
          <div class="form-grid"><el-form-item prop="username" label="用户名"><el-input v-model="registerForm.username" prefix-icon="el-icon-user" /></el-form-item><el-form-item prop="password" label="密码"><el-input v-model="registerForm.password" prefix-icon="el-icon-lock" type="password" show-password /></el-form-item><el-form-item prop="email" label="邮箱"><el-input v-model="registerForm.email" /></el-form-item><el-form-item prop="phone" label="手机号"><el-input v-model="registerForm.phone" /></el-form-item></div>
          <el-form-item prop="teamGroup" label="所属团队"><el-select v-model="registerForm.teamGroup" placeholder="请选择团队" style="width:100%"><el-option v-for="item in teamList" :key="item.id" :label="item.groupName" :value="item.id" /></el-select></el-form-item>
          <el-button class="auth-submit" type="primary" native-type="submit" :loading="loading">提交注册</el-button>
        </el-form>
        <div class="auth-switch">{{ isLogin ? '还没有账号？' : '已经有账号？' }}<el-button type="text" @click="toggleForm">{{ isLogin ? '申请注册' : '返回登录' }}</el-button></div>
      </div>
    </section>
  </div>
</template>
<script>
import { EventBus } from '../common/event-bus';
export default {
  name: 'Login',
  data() { return { loginUser: '', isLogin: true, loading: false, loginForm: { username: '', password: '' }, registerForm: { username: '', password: '', email: '', phone: '', teamGroup: '' }, teamList: [], loginRules: { username: [{ required: true, message: '请输入用户名', trigger: 'blur' }], password: [{ required: true, message: '请输入密码', trigger: 'blur' }] }, rules: { username: [{ required: true, message: '请输入用户名', trigger: 'blur' }], password: [{ required: true, message: '请输入密码', trigger: 'blur' }], email: [{ required: true, message: '请输入邮箱地址', trigger: 'blur' }, { type: 'email', message: '请输入正确的邮箱地址', trigger: ['blur', 'change'] }], phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: ['blur', 'change'] }], teamGroup: [{ required: true, message: '请选择所属团队', trigger: 'change' }] } }; },
  mounted() { this.getTeamList(); },
  methods: {
    toggleForm() { this.isLogin = !this.isLogin; this.$nextTick(() => { if (this.$refs.loginForm) this.$refs.loginForm.clearValidate(); }); },
    handleLogin() { this.$refs.loginForm.validate(valid => { if (!valid) return; this.loading = true; this.$axios.post('/auth/login', this.loginForm).then(response => { if (response.data.code === 200) { const token = response.data.data.items; sessionStorage.setItem('token', token); sessionStorage.setItem('loginUser', this.loginForm.username); EventBus.$emit('login-user', this.loginForm.username); this.$router.push({ name: 'Home' }); } else this.$message.error(response.data.message || '登录失败，请检查用户名和密码'); }).catch(() => this.$message.error('登录失败，请检查用户名和密码')).finally(() => { this.loading = false; }); }); },
    handleRegister() { this.$refs.registerForm.validate(valid => { if (!valid) return; this.loading = true; this.$axios.post('/auth/register', this.registerForm).then(response => { if (response.data.code === 200) { this.$message.success('注册成功，请联系管理员审核'); this.toggleForm(); } else this.$message.error(response.data.message || '注册失败，请重试'); }).catch(() => this.$message.error('注册失败，请重试')).finally(() => { this.loading = false; }); }); },
    async getTeamList() { try { const response = await this.$axios.get('/auth/getTeamList'); if (response.data.code === 200) this.teamList = response.data.data.items || []; } catch (error) { console.error('获取团队列表失败:', error); } }
  }
};
</script>
<style scoped>
.auth-page { min-height: 100%; display: flex; background: #f6f8fc; }
.auth-intro { position: relative; width: 46%; padding: 48px 7%; display: flex; flex-direction: column; justify-content: space-between; overflow: hidden; color: #fff; background: radial-gradient(circle at 80% 20%, #1e40af 0, transparent 40%), linear-gradient(145deg, #0f172a, #172554); }
.auth-intro::after { content: ''; position: absolute; width: 330px; height: 330px; right: -110px; bottom: -120px; border: 1px solid rgba(147,197,253,.25); border-radius: 50%; box-shadow: 0 0 0 35px rgba(147,197,253,.06), 0 0 0 70px rgba(147,197,253,.04); }
.intro-brand { display: flex; align-items: center; gap: 11px; letter-spacing: 3px; font-size: 18px; font-weight: 700; }
.intro-mark { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 10px; background: #2563eb; font-size: 20px; }
.intro-copy { position: relative; z-index: 1; max-width: 430px; }.eyebrow { margin: 0 0 14px; color: #60a5fa; font-size: 11px; font-weight: 700; letter-spacing: 1.6px; }.intro-copy h1 { margin: 0; font-size: clamp(32px, 4vw, 54px); line-height: 1.2; letter-spacing: -1px; }.intro-copy h1 em { color: #93c5fd; font-style: normal; }.intro-copy p:not(.eyebrow) { margin-top: 22px; color: #cbd5e1; line-height: 1.8; }.intro-footer { color: #94a3b8; font-size: 12px; letter-spacing: .4px; }
.auth-panel { flex: 1; display: flex; align-items: center; justify-content: center; padding: 36px; }.auth-card { width: min(430px, 100%); padding: 42px 44px; background: #fff; border: 1px solid #e7edf5; border-radius: 14px; box-shadow: 0 20px 50px rgba(15,23,42,.08); }.auth-heading h2 { margin: 0; color: #172033; font-size: 28px; }.auth-heading > p:last-child { margin: 9px 0 28px; color: #94a3b8; }.auth-form label { color: #475569; font-weight: 600; }.auth-submit { width: 100%; height: 42px; margin-top: 8px; font-size: 15px; }.auth-switch { margin-top: 24px; color: #94a3b8; text-align: center; }.auth-switch .el-button { padding: 0 0 0 4px; }.form-grid { display: grid; grid-template-columns: 1fr 1fr; column-gap: 14px; }
@media (max-width: 900px) { .auth-intro { width: 40%; padding: 36px; }.intro-copy h1 { font-size: 34px; } .auth-panel { padding: 24px; } }
@media (max-width: 680px) { .auth-page { display: block; }.auth-intro { width: 100%; min-height: 190px; padding: 24px; }.intro-copy { display: none; }.intro-footer { margin-top: 30px; }.auth-panel { padding: 22px 16px; }.auth-card { padding: 30px 24px; }.form-grid { display: block; } }
</style>
