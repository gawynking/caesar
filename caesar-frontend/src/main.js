// main.js 
// 引入VUE依赖 
import Vue from 'vue';
import App from './app/App.vue';
import router from './app/router';

// 引入element-ui依赖 
import ElementUI from 'element-ui';
import 'element-ui/lib/theme-chalk/index.css';

// 引入全局的CSS依赖
import './assets/global.css';

// 引入vue-fragment依赖,解决左侧菜单栏折叠后文字不消失问题
import Fragment from 'vue-fragment'

import { configureHttp } from './shared/api/http';

configureHttp(router);

Vue.config.productionTip = false;
Vue.use(ElementUI);
Vue.use(Fragment.Plugin)
Vue.use(router)

new Vue({
  router,
  render: h => h(App)
}).$mount('#app')
