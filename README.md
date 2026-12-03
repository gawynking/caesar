# caesar

------

>   项目目前还处在公测阶段，下面内容均在作者本地测试现状；
>   - 项目地址：https://github.com/gawynking/caesar
>   - 文档地址：https://gawynking.blog.csdn.net/category_12960755.html

## 一、项目介绍

​	Caesar 数据开发平台是为企业级数据开发流程量身打造的一站式平台，覆盖数据开发的各个关键环节，旨在提升开发效率、规范流程、降低协作与运维成本。


​	平台聚焦于数据开发人员的核心工作场景，主要提供以下能力：

-   SQL 编写与调试
-   调度流程配置与执行
-   任务发布与审批流程

​	通过统一入口与模块化设计，平台实现了开发流程标准化、任务生命周期管理自动化，为数据开发工作提供强有力的支持。

------

## 二、架构介绍

​	Caesar 数据开发平台采用前后端分离架构，系统整体具备良好的扩展性与灵活性。



### 1. 前端架构

-   技术栈：Vue2 + Element-UI
-   核心职责：
    -   提供高效易用的图形化界面
    -   实现任务开发、调度配置、任务发布、日志查看等前端交互功能
    -   支持权限控制与多用户管理

### 2. 后端架构

​	后端采用 Java 实现，按功能划分为以下三个核心模块：

-   **执行器模块**
    负责执行 Shell 脚本任务，支持多种执行引擎（如 MySQL、Spark、Hive、Doris 等），具备任务参数化、日志回传、任务状态反馈等能力。
-   **调度器模块**
    封装 DolphinScheduler、Hera 等主流调度系统的 API 接口，提供自动化的任务注册、调度配置、依赖管理、运行监控等功能，支持定时执行与补数据任务。
-   **工具模块**
    提供系统扩展服务能力，多环境执行器支持等。

------

## 三、功能介绍

### 1. 数据开发



-   在线编写与管理 SQL 脚本
-   支持参数化、模板化开发
-   支持多种引擎（MySQL、Spark、Hive、Doris 等）
-   管理开发任务版本与历史

### 2. 调度管理



-   图形化配置调度依赖关系
-   支持小时、天、周、月等多周期调度(当前版本仅建议天调度)
-   多调度系统（如 DolphinScheduler、Hera）统一接入与管理

### 3. 发版管理

-   支持任务一键发布到测试、生产环境
-   多级审核机制保障任务发布安全
-   发版日志记录与审计追踪
-   环境隔离与版本可回溯
-   支持发布后自动调度注册与生效

## 四、本地开发与执行模式

后端使用 Java 8+、Spring Boot 2.6、Maven；前端保持 Vue 2 + Element UI。先准备本地 MySQL：

```bash
mysql -uroot -pmysql -hlocalhost -P3306 < caesar-backend/admin/src/main/resources/caesar.sql
mysql -uroot -pmysql -hlocalhost -P3306 caesar < caesar-backend/admin/src/main/resources/migration/20261202_realtime_task.sql
mysql -uroot -pmysql -hlocalhost -P3306 caesar < caesar-backend/admin/src/main/resources/migration/20261202_task_workbench.sql
mvn -o test
cd caesar-frontend && npm install && npm run build
```

数据库连接、代码目录、Spark/Hive/Flink 路径支持环境变量覆盖：`CAESAR_DB_URL`、`CAESAR_DB_USERNAME`、`CAESAR_DB_PASSWORD`、`CAESAR_CODE_DIR`、`SPARK_HOME`、`HIVE_HOME`。登录使用后端签名的 12 小时 Bearer token；`admin` 用户自动确保关联角色 ID 1（超级管理员），用户组和用户管理接口由后端校验超级管理员身份。部署时必须设置高熵私密环境变量 `CAESAR_AUTH_SECRET`，不要使用仓库内仅供本地开发的默认值；其他凭据也应通过环境变量或外部配置注入，不要将密码提交到仓库。

任务工作台的测试用例、测试用户、DQC、SLA 和告警数据由上述迁移创建。SLA 每分钟检查上线任务的最近一次成功生产运行；按日调度的任务以当日应运行时间判断延迟。等待执行的本地任务按优先级排序。测试用例试运行和 DQC 监控 SQL 需配置独立的只读数据源 `CAESAR_DQC_JDBC_URL`、`CAESAR_DQC_JDBC_USER`、`CAESAR_DQC_JDBC_PASSWORD`；未配置时不会执行这些查询。SQL 规则要求结果为数值，结果大于 0 触发告警；同比和环比规则比较当前值与对比期值的绝对变化百分比。告警写入平台的告警事件表，可在任务页面确认。

执行引擎入口包括 MySQL、Spark、Hive、Flink、Doris 和 StarRocks。Spark/Hive/MySQL/Doris/StarRocks 以批任务为主；Flink 使用 `execution.mode=stream` 的任务参数走 Flink SQL 客户端，实际提交命令由 `shell/flink.sh` 配置。未安装集群客户端时可以将对应 shell 脚本替换为本地模拟脚本进行回归验证。任务进程有退出码、双流日志、取消和 30 分钟超时保护。

前端使用 `VUE_APP_API_BASE_URL` 覆盖 API 地址。Vue CLI 4 在 Node 22/OpenSSL 3 上通过构建脚本自动启用 legacy provider；升级 Vue CLI 或 webpack 后应移除该兼容参数并重新验证。
