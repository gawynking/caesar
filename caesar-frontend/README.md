# Caesar Frontend

Caesar 前端负责任务开发、调度配置、任务运维和系统管理界面。项目使用 Vue 2、Vue Router 3、Element UI、Axios 和 Monaco Editor。

## 源码结构

```text
src/
├── app/                 # Vue 应用、路由、页面布局
├── features/
│   ├── auth/            # 登录和认证接口
│   ├── development/     # 离线/实时任务工作台、调度、测试与运维
│   └── system/          # 用户、数据源、调度集群、代码审核等管理页面
├── shared/
│   ├── api/             # 共享 Axios 实例与认证拦截器
│   └── components/code/ # Monaco 编辑器和共享代码比对
└── assets/              # 全局样式及品牌资源
```

页面和业务 API 按 feature 放置；跨模块复用的网络层、代码编辑器和比对组件放在 `shared`。离线与实时任务共用 `TaskCodeWorkspace`、版本比对弹窗和代码比对组件，分别保留各自的调度及实时运行配置。

## 路由与工作区

路由采用 Vue Router Hash 模式，部署时不需要为前端路由配置服务器 fallback。

- `#/caesar`：默认任务工作区，保留为兼容入口。
- `#/workspace/tasks/:selection?`：任务工作区及选中任务。
- `#/workspace/system/:selection?`：系统管理及选中页面。
- `#/login`：登录页面。

工作区模块和选中项写入地址栏，浏览器刷新、前进和后退可恢复对应页面。登录 token 由现有认证流程保存在 `sessionStorage`；未登录访问受保护页面会跳转登录，接口返回 401 时共享请求层清理会话并跳转登录。

## 数据请求与职责

组件通过 `features/*/services` 调用后端 API，所有请求共用 `src/shared/api/http.js`。请求层集中配置 API 地址、默认 30 秒超时和 Bearer token；长时间任务执行接口单独延长超时。业务服务负责维护接口路径和 HTTP 方法，组件使用后端 `JsonResponse` 的 `data.items` 结果。

任务、版本、运行选项、测试结果、回刷进度、监控规则及系统管理记录均由后端提供。前端负责表单交互、显示和临时页面状态，不生成业务记录或回刷进度。实时运行参数由后端接口解析和写回任务脚本；内置参数示例也由后端计算并返回。

可通过 `VUE_APP_API_BASE_URL` 配置 API 基地址；默认值为 `/caesar`。

## 本地开发

在本目录运行：

```bash
npm ci
npm run serve
```

生产构建：

```bash
npm run build
```

依赖版本以 `package-lock.json` 为准。当前使用 Vue CLI 4；构建脚本为兼容较新 Node/OpenSSL 环境启用了 legacy provider。

## 当前技术边界

- 项目仍基于 Vue 2 和 Vue CLI 4，尚未迁移 Vue 3。
- 任务工作台主组件负责组合多个页签和任务状态；编辑器、版本比对及各业务面板已拆分复用。
- Monaco Editor 与 vendors 构建资源较大；后续可评估路由级拆分和编辑器按需加载。
