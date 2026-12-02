<!-- src/views/Home.vue -->
<template>
  <div class="home-shell">
    <Header />
    <div class="home-workspace">
      <Aside />
      <Main />
    </div>
    <div class="home-statusbar">
      <span><i class="el-icon-success"></i> 系统运行正常</span>
      <span>Caesar 数据开发平台</span>
    </div>
  </div>
</template>

<script>
import Header from '@/components/layout/Header.vue'; // 引入 Header 组件
import Aside from '@/components/layout/Aside.vue'; // 引入 Aside 组件
import Main from '@/components/layout/Main.vue'; // 引入 Main 组件

export default {
  name: 'Home',
  components: {
    Header,
    Aside,
    Main,
  },
};
</script>

<style scoped>
.home-shell { height: 100%; display: flex; flex-direction: column; background: var(--caesar-page); }
.home-workspace { min-height: 0; flex: 1; display: flex; }
.home-statusbar { height: 28px; flex: 0 0 28px; padding: 0 18px; display: flex; align-items: center; justify-content: space-between; color: #94a3b8; background: #fff; border-top: 1px solid var(--caesar-border); font-size: 12px; }
.home-statusbar i { color: #22c55e; margin-right: 5px; }
@media (max-width: 768px) {
  .home-statusbar { display: none; }
}
</style>
