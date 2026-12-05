<!-- src/components/SystemManagerAside.vue -->
<template>
    <fragment class="system-manager-aside">
        <el-menu-item v-for="item in visibleMenus" :key="item.menuIndex" :index="item.menuIndex">
            <i :class="menuIcon(item.menuIndex)"></i>
            <span slot="title">{{ item.menuName }}</span>
        </el-menu-item>

    </fragment>
</template>

<script>
import { systemApi } from '../services/systemApi';

export default {
    name: 'SystemManagerAside',
    props: { menus: { type: Array, default: () => [] } },
    data() {
        return {
            isAdmin: false 
        }
    },
    mounted() {
        this.checkAdminStatus();
    },
    computed: {
        systemMenus() { const parent = this.menus.find(item => item.menuIndex === 'system'); return parent ? this.menus.filter(item => item.parentId === parent.id && item.location === 2).sort((a, b) => (Number(a.sortOrder) || 1000) - (Number(b.sortOrder) || 1000) || a.id - b.id) : []; },
        visibleMenus() { const supported = ['user-group', 'user-info', 'role-management', 'review-config', 'directory-mapping', 'datasource', 'task-template']; return this.systemMenus.filter(item => supported.includes(item.menuIndex) && (this.isAdmin || item.menuIndex === 'task-template')); }
    },
    methods: {
        menuIcon(index) {
            const icons = {
                'user-group': 'el-icon-s-custom',
                'user-info': 'el-icon-user',
                'role-management': 'el-icon-key',
                datasource: 'el-icon-coin',
                'directory-mapping': 'el-icon-connection',
                'review-config': 'el-icon-s-check',
                'task-template': 'el-icon-document-copy'
            };
            return icons[index] || 'el-icon-menu';
        },
        async checkAdminStatus() {
            try {
                const response = await systemApi.getCurrentUser();
                if (response.data && response.data.status === 'success') {
                    this.isAdmin = Boolean(response.data.data.items && response.data.data.items.superAdmin);
                } else {
                    this.isAdmin = false;
                }
            } catch (error) {
                console.error("Failed to load current user permissions:", error);
                this.isAdmin = false;
            }
        }
    }
};
</script>

<style scoped>
</style>
