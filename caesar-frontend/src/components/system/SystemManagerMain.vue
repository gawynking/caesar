<!-- src/components/Header.vue -->
<template>
    <div class="system-page-shell">
        <component :is="getMainComponent()"></component>
    </div>
</template>

<script>
import UserPage from './UserPage.vue';
import UserGroupPage from './UserGroupPage.vue';
import RolePage from './RolePage.vue';
import DatasourcePage from './DatasourcePage.vue';
import DevelopPage from './DevelopPage.vue';
import SchedulePage from './SchedulePage.vue';
import CodeReview from './CodeReview.vue';

import { EventBus } from '../../common/event-bus';

export default {
    name: 'SystemManagerMain',
    components: {
        RolePage,
        UserPage,
        UserGroupPage,
        DatasourcePage,
        DevelopPage,
        SchedulePage,
        CodeReview
    },
    data() {
        return {
            loginUser:'',
            currentSystemAsideMenu : ''
        }
    },
    created() { // tasks-activeTask
        this.handleActiveTask = data => { this.currentSystemAsideMenu = data; };
        EventBus.$on('tasks-activeTask', this.handleActiveTask)
    },
    beforeDestroy() {
        EventBus.$off('tasks-activeTask', this.handleActiveTask);
    },
    methods:{
        getMainComponent(){
            if(this.currentSystemAsideMenu === "user-manager"){
                return "UserPage";
            }else if(this.currentSystemAsideMenu === "user-group-manager"){
                return "UserGroupPage";
            }else if(this.currentSystemAsideMenu == "role-manager"){
                return "RolePage";
            }else if(this.currentSystemAsideMenu == "datasource-manager"){
                return "DatasourcePage";
            }else if(this.currentSystemAsideMenu == "data-dev-manager"){
                return "DevelopPage";
            }else if(this.currentSystemAsideMenu == "schedule-manager"){
                return "SchedulePage";
            }else if(this.currentSystemAsideMenu == "code-review"){
                return "CodeReview";
            }

        }
    }
};
</script>

<style scoped>
.system-page-shell { width: 100%; min-height: 100%; }
</style>
