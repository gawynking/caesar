<template>
    <div class="header">
        <div class="header-brand">
            <img class="brand-mark" src="@/assets/caesar-mark.svg" alt="Caesar eagle logo" />
            <div><div class="brand-name">CAESAR</div><div class="brand-caption">数据开发平台</div></div>
        </div>
        <el-menu class="header-menu" mode="horizontal" :default-active="activeIndex" @select="handleHeaderMenuSelect">
            <template v-for="item in topMenus">
                <el-submenu v-if="topMenuChildren(item).length" :key="item.menuIndex" :index="item.menuIndex">
                    <template slot="title"><span v-if="item.menuIndex === 'user'" class="user-avatar">{{ userInitial }}</span>{{ item.menuIndex === 'user' ? (loginUser || item.menuName) : item.menuName }}</template>
                    <el-menu-item v-for="child in topMenuChildren(item)" :key="child.menuIndex" :index="child.menuIndex">{{ child.menuName }}</el-menu-item>
                </el-submenu>
                <el-menu-item v-else :key="item.menuIndex" :index="item.menuIndex"><i :class="item.menuIndex === 'system' ? 'el-icon-setting' : 'el-icon-s-grid'"></i>{{ item.menuName }}</el-menu-item>
            </template>
        </el-menu>
    </div>
</template>


<script>
import { authApi } from '@/features/auth/services/authApi';

export default {
    name: 'Header',
    props: { activeModule: { type: String, default: 'tasks' }, menus: { type: Array, default: () => [] } },
    data() { return { loginUser: '' }; },
    mounted() {
        this.loginUser = sessionStorage.getItem('loginUser');
    },
    computed: {
        activeIndex() { return this.activeModule === 'system' ? 'system' : 'task'; },
        topMenus() { return this.menus.filter(item => item.location === 1 && item.parentId === 0).sort(this.compareMenu); },
        userInitial() { return (this.loginUser || 'U').slice(0, 1).toUpperCase(); }
    },
    methods: {
        compareMenu(a, b) { return (Number(a.sortOrder) || 1000) - (Number(b.sortOrder) || 1000) || a.id - b.id; },
        topMenuChildren(parent) { return this.menus.filter(item => item.location === 1 && item.parentId === parent.id).sort(this.compareMenu); },
        handleHeaderMenuSelect(index) {
            if (index === 'exit') {
                this.logout();
                return;
            }
            this.$emit('module-change', index);
        },
        logout() {
            // 清除本地存储中的认证信息
            sessionStorage.removeItem('token');
            sessionStorage.removeItem('loginUser');

            // 可选：发送请求到后端通知会话撤销
            authApi.logout().catch(() => {});

            // 重定向到登录页面
            this.$router.replace({ name: 'Login' });
        }
    }
};
</script>


<style scoped>
.header { height: 64px; flex: 0 0 64px; display: flex; align-items: center; padding: 0 22px; color: #fff; background: linear-gradient(110deg, #0f172a, #172554); box-shadow: 0 2px 10px rgba(15,23,42,.18); z-index: 2; }
.header-brand { width: 250px; display: flex; align-items: center; gap: 12px; }
.brand-mark { display: block; width: 40px; height: 40px; flex: 0 0 40px; filter: drop-shadow(0 3px 7px rgba(5,18,49,.3)); }
.brand-name { letter-spacing: 2px; font-size: 17px; font-weight: 700; }
.brand-caption { margin-top: 2px; color: #94a3b8; font-size: 11px; }
.header-menu { height: 64px; flex: 0 0 auto; margin-left: auto; border: 0; background: transparent; }
.header-menu::v-deep .el-menu-item, .header-menu::v-deep .el-submenu__title { height: 64px; line-height: 64px; color: #cbd5e1; border: 0; }
.header-menu::v-deep .el-menu-item:hover, .header-menu::v-deep .el-menu-item.is-active, .header-menu::v-deep .el-submenu__title:hover { color: #fff; background: rgba(255,255,255,.08); border-bottom: 2px solid #60a5fa; }
.header-menu i { margin-right: 7px; }
.user-avatar { width: 25px; height: 25px; display: inline-grid; place-items: center; margin-right: 7px; border-radius: 50%; color: #dbeafe; background: #1d4ed8; font-weight: 700; line-height: 1; }
@media (max-width: 640px) { .header { padding: 0 12px; } .header-brand { width: auto; flex: 1; } .brand-caption { display: none; } .header-menu { flex: 0 0 auto; margin-left: 0; } .header-menu::v-deep .el-menu-item, .header-menu::v-deep .el-submenu__title { padding: 0 10px; font-size: 0; } .header-menu i { margin: 0; font-size: 16px; } .user-avatar { margin: 0; font-size: 11px; } }
</style>
