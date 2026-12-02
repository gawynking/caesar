# Caesar 前端结构

## 目录职责

- `src/app`：Vue 应用入口、Hash 路由和全局布局。页面级导航状态来自路由参数。
- `src/features/auth`：登录界面与认证接口。
- `src/features/development`：离线/实时任务工作台、调度和测试/运维能力；请求封装及任务领域配置放在同一 feature 内。
- `src/features/system`：系统管理页面与对应 API。
- `src/shared`：跨业务复用的 Axios 实例、Monaco 编辑器和代码差异组件。

## 路由与刷新

应用保留 Vue Router 3 的 Hash 模式，部署环境不需要为前端路由配置服务器端 fallback。`#/caesar` 是默认工作区入口；新工作区可使用 `#/workspace/tasks/:taskName`、`#/workspace/system/:section`。模块和选中项存入地址栏，可刷新恢复，也能使用浏览器前进/后退。登录状态仍由现有 `sessionStorage` token 维持，未登录访问工作区会跳转登录页。

## 开发工作台复用

离线和实时任务共享 `TaskCodeWorkspace`（代码区、版本选择、保存/测试/发布操作与编辑器最大化）及 `TaskVersionCompareDialog`。代码审查和版本对比共用 `shared/components/code/CodeCompare.vue`。离线调度和实时运行参数仍分别使用各自领域状态，避免把引擎差异塞进共用编辑器。

## 数据请求

页面通过 `features/*/services` 发请求，统一使用 `shared/api/http.js`。该 Axios 实例集中处理 `/caesar` API 前缀、30 秒超时、认证头和 401 登录失效跳转；接口路径及请求方法集中在业务 API service，组件读取既有 `JsonResponse` 的 `data.items` 结构。内置参数示例由后端根据参数表达式计算，接口只返回名称、说明和示例，不向浏览器暴露内部表达式。调度表单默认值也由后端基准信息接口提供；无 SLA 配置时前端显示未配置，不再补造已配置数据。保存/执行使用 JSON POST；本次为删除任务、删除/发布调度及审核提交增加 POST 兼容映射，前端改用 POST，GET 映射暂时保留以兼容旧客户端。

## 已知边界

- 项目仍使用 Vue 2、Vue CLI 4 和 Element UI 2，组件尚未迁移到 Composition API。
- 工作台主组件仍协调两类任务和多个辅助页签；编辑器、版本对比、调度面板与服务已拆开，进一步拆状态机应配套行为回归。
- 系统管理中既有删除/激活接口仍按旧后端 GET 契约调用，后端尚未提供 POST 兼容映射。
- Monaco 编辑器会产生较大的构建资源，需后续按路由拆分和编辑器按需加载继续优化。
