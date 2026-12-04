<!-- src/components/SystemManagerAside.vue -->
<template>
    <fragment class="system-manager-aside">
        <!-- 管理员专属菜单 -->
        <template v-if="isAdmin">
            <el-menu-item v-for="item in systemMenus" :key="item.menuIndex" :index="item.menuIndex">
                <i :class="menuIcon(item.menuIndex)"></i>
                <span slot="title">{{ item.menuName }}</span>
            </el-menu-item>
        </template>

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
        systemMenus() { const parent = this.menus.find(item => item.menuIndex === 'system'); return parent ? this.menus.filter(item => item.parentId === parent.id && item.location === 2).sort((a, b) => (Number(a.sortOrder) || 1000) - (Number(b.sortOrder) || 1000) || a.id - b.id) : []; }
    },
    methods: {
        menuIcon(index) {
            const icons = {
                'user-group': 'el-icon-s-custom',
                'user-info': 'el-icon-user',
                'role-management': 'el-icon-key',
                datasource: 'el-icon-coin',
                'directory-mapping': 'el-icon-connection',
                'dqc-library': 'el-icon-document-checked',
                'review-config': 'el-icon-s-check'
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
