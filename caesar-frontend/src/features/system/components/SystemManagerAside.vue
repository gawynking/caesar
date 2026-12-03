<!-- src/components/SystemManagerAside.vue -->
<template>
    <fragment class="system-manager-aside">
        <!-- 管理员专属菜单 -->
        <template v-if="isAdmin">
            <el-menu-item index="user-group-manager">
                <i class="el-icon-s-custom"></i>
                <span slot="title">用户组管理</span>
            </el-menu-item>
            <el-menu-item index="user-manager">
                <i class="el-icon-user"></i>
                <span slot="title">用户管理</span>
            </el-menu-item>
        </template>

        <!-- 所有用户可见菜单 -->
        <el-menu-item index="code-review">
            <i class="el-icon-document-checked"></i>
            <span slot="title">代码审核</span>
        </el-menu-item>
    </fragment>
</template>

<script>
import { systemApi } from '../services/systemApi';

export default {
    name: 'SystemManagerAside',
    data() {
        return {
            isAdmin: false 
        }
    },
    mounted() {
        this.checkAdminStatus();
    },
    methods: {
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
