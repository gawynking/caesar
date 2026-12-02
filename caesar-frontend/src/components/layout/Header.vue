<template>
    <div class="header">
        <div class="header-brand">
            <div class="brand-mark">C</div>
            <div><div class="brand-name">CAESAR</div><div class="brand-caption">数据开发平台</div></div>
        </div>
        <el-menu class="header-menu" mode="horizontal" :default-active="activeIndex" @select="handleHeaderMenuSelect">
            <el-menu-item index="task"><i class="el-icon-s-grid"></i>任务管理</el-menu-item>
            <el-menu-item index="system"><i class="el-icon-setting"></i>系统管理</el-menu-item>
        </el-menu>
        <el-dropdown class="header-user" trigger="click" @command="handleHeaderMenuSelect">
            <span class="user-trigger"><span class="user-avatar">{{ userInitial }}</span>{{ loginUser || '用户' }}<i class="el-icon-arrow-down"></i></span>
            <el-dropdown-menu slot="dropdown"><el-dropdown-item command="exit">退出登录</el-dropdown-item></el-dropdown-menu>
        </el-dropdown>
    </div>
</template>


<script>
import { EventBus } from '../../common/event-bus';

export default {
    name: 'Header',
    data() {
        return {
            loginUser: '',
            activeIndex: 'task', 
            headerMenuList: []
        }
    },
    created() {
        this.handleLoginUser = () => { this.loginUser = sessionStorage.getItem('loginUser') || ''; };
        EventBus.$on('login-user', this.handleLoginUser);
    },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
    },
    computed: {
        userInitial() { return (this.loginUser || 'U').slice(0, 1).toUpperCase(); }
    },
    beforeDestroy() {
        EventBus.$off('login-user', this.handleLoginUser);
    },
    methods: {
        handleHeaderMenuSelect(index) {
            this.activeIndex = index;
            EventBus.$emit('header-menu-selected', index);
            if (index === 'exit') {
                this.logout();
            }
        },
        logout() {
            // 清除本地存储中的认证信息
            sessionStorage.removeItem('token');
            sessionStorage.removeItem('loginUser');

            // 可选：发送请求到后端通知会话撤销
            this.$axios.post('/auth/logout').then(response => {
                console.log('Logout successful:', response);
            }).catch(error => {
                console.error('Logout failed:', error);
            });

            // 重定向到登录页面
            this.$router.replace({ name: 'Login' });
        }
    }
};
</script>


<style scoped>
.header { height: 64px; flex: 0 0 64px; display: flex; align-items: center; padding: 0 22px; color: #fff; background: linear-gradient(110deg, #0f172a, #172554); box-shadow: 0 2px 10px rgba(15,23,42,.18); z-index: 2; }
.header-brand { width: 250px; display: flex; align-items: center; gap: 10px; }
.brand-mark { width: 32px; height: 32px; display: grid; place-items: center; border-radius: 9px; color: #fff; background: linear-gradient(135deg, #60a5fa, #2563eb); font-size: 19px; font-weight: 800; }
.brand-name { letter-spacing: 2px; font-size: 17px; font-weight: 700; }
.brand-caption { margin-top: 2px; color: #94a3b8; font-size: 11px; }
.header-menu { height: 64px; flex: 0 0 auto; margin-left: auto; border: 0; background: transparent; }
.header-menu::v-deep .el-menu-item { height: 64px; line-height: 64px; color: #cbd5e1; border: 0; }
.header-menu::v-deep .el-menu-item:hover, .header-menu::v-deep .el-menu-item.is-active { color: #fff; background: rgba(255,255,255,.08); border-bottom: 2px solid #60a5fa; }
.header-menu i { margin-right: 7px; }
.header-user { margin-left: 22px; cursor: pointer; }
.user-trigger { display: flex; align-items: center; gap: 8px; color: #e2e8f0; }
.user-trigger .el-icon-arrow-down { color: #94a3b8; font-size: 12px; }
.user-avatar { width: 30px; height: 30px; display: grid; place-items: center; border-radius: 50%; color: #dbeafe; background: #1d4ed8; font-weight: 700; }
@media (max-width: 640px) { .header { padding: 0 12px; } .header-brand { width: auto; flex: 1; } .brand-caption { display: none; } .header-menu { flex: 0 0 auto; margin-left: 0; } .header-user { margin-left: 10px; } .header-menu::v-deep .el-menu-item { padding: 0 10px; font-size: 0; } .header-menu i { margin: 0; font-size: 16px; } }
</style>
