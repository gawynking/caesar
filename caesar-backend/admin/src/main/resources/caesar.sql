-- 创建数据库
create database caesar
  default character set utf8mb4
  default collate utf8mb4_unicode_ci;

use caesar;

-- 系统菜单表
drop table if exists caesar_menu;
create table caesar_menu(
    id                int not null auto_increment                                              comment '菜单ID',
    parent_id         int                                                                      comment '父节点ID,根父节点为0',
    menu_index        varchar(128)                                                             comment 'Menu索引',
    menu_name         varchar(128)                                                             comment 'Menu名称',
    location          int                                                                      comment '位置: 1-头部菜单栏 2-侧边菜单栏',
    node_type         int                                                                      comment '类型: 0-根节点 1-分支节点 2-叶子节点',
    menu_type         int                                                                      comment '菜单类型: 1-静态菜单 2-动态菜单',
    sort_order        int not null default 1000                                                comment '同级菜单显示顺序，按100留间隔',
    extend_properties varchar(512)                                                             comment '扩展属性,JSON格式',
    create_time       timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time       timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(menu_index)
) engine = innodb default charset=utf8mb4
comment '系统菜单表'
;


-- 头部菜单初始化
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(1, 0, 'task', '任务管理', 1, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(2, 0, 'system', '系统管理', 1, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(3, 0, 'user', '用户中心', 1, 1, 2,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(4, 3, 'exit', '退出登录', 1, 2, 1,null);

-- 侧边菜单栏初始化
-- 1 任务管理
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(5, 1, 'offline', '离线任务', 2, 1, 1,'{"task_type":1}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(6, 5, 'offline-ods', '数据接入', 2, 1, 1,'{"task_type":1}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(7, 5, 'offline-dw', '数据仓库', 2, 1, 1,'{"task_type":1}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(8, 5, 'offline-ads', '数据应用', 2, 1, 1,'{"task_type":1}');

insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(17, 1, 'realtime', '实时任务', 2, 1, 1,'{"task_type":2}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(18, 17, 'realtime-ods', '数据接入', 2, 1, 1,'{"task_type":2}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(19, 17, 'realtime-dw', '数据仓库', 2, 1, 1,'{"task_type":2}');
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(20, 17, 'realtime-ads', '数据应用', 2, 1, 1,'{"task_type":2}');

insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(21, 1, 'code-review', '任务审核', 2, 1, 1,null);


-- 系统管理
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(11,2, 'user-group', '用户组管理', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(12,2, 'user-info', '用户管理', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(22,2, 'datasource', '数据源管理', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(23,2, 'directory-mapping', '目录与数据库映射', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(24,2, 'role-management', '角色管理', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(25,2, 'dqc-library', 'DQC 规则库', 2, 2, 1,null);
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(26,2, 'review-config', '审核配置', 2, 2, 1,null);
insert into caesar_menu (parent_id, menu_index, menu_name, location, node_type, menu_type, sort_order) values(2, 'task-template', '任务模板管理', 2, 2, 1,800);

-- 根节点
insert into caesar_menu (id, parent_id, menu_index, menu_name, location, node_type, menu_type,extend_properties) values(0, 0, 'root', '根页面', 0, 0, 1,null);
update caesar_menu set id = 0 where menu_index = 'root';
update caesar_menu set sort_order = case menu_index
    when 'root' then 0
    when 'task' then 100 when 'system' then 200 when 'user' then 300 when 'exit' then 100
    when 'offline' then 100 when 'realtime' then 200 when 'code-review' then 300
    when 'offline-ods' then 100 when 'offline-dw' then 200 when 'offline-ads' then 300
    when 'realtime-ods' then 100 when 'realtime-dw' then 200 when 'realtime-ads' then 300
    when 'user-group' then 100 when 'user-info' then 200 when 'role-management' then 300
    when 'review-config' then 400 when 'dqc-library' then 500
    when 'directory-mapping' then 600 when 'datasource' then 700 when 'task-template' then 800
    else 1000 end;


-- 菜单角色表
drop table if exists caesar_role;
create table caesar_role(
    id          int not null auto_increment                                              comment '角色ID',
    role_name   varchar(64) not null                                                     comment '角色名称',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
) engine = innodb default charset=utf8mb4
comment '菜单角色表'
;
insert into caesar_role(id,role_name)values(1,'超级管理员');
insert into caesar_role(id,role_name)values(2,'组管理员');
insert into caesar_role(id,role_name)values(3,'数据开发');
insert into caesar_role(id,role_name)values(4,'一般用户');


-- 角色权限表
drop table if exists caesar_role_menu;
create table caesar_role_menu(
    id          int not null auto_increment                                              comment 'ID',
    role_id     int                                                                      comment '角色ID',
    menu_id     int                                                                      comment '菜单ID',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key uq_role_menu(role_id, menu_id)
) engine = innodb default charset=utf8mb4
comment '角色权限表'
;

insert into caesar_role_menu(role_id, menu_id)
select r.id, m.id from caesar_role r join caesar_menu m on m.menu_index in ('task','offline','offline-ods','offline-dw','offline-ads','realtime','realtime-ods','realtime-dw','realtime-ads','code-review','system','task-template','user','exit')
where r.id in (2,3,4);


-- 用户角色表
drop table if exists caesar_user_role;
create table caesar_user_role(
    id          int not null auto_increment                                              comment 'ID',
    user_id     int not null                                                             comment '用户ID',
    role_id     int not null                                                             comment '角色ID',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key uq_user_role(user_id, role_id)
) engine = innodb default charset=utf8mb4
comment '用户表'
;
insert into caesar_user_role(user_id,role_id)values(1,1);


-- 用户组(任务编辑权限)，组内用户可编辑，跨组用户可浏览
drop table if exists caesar_team_group;
create table caesar_team_group(
    id          int not null auto_increment                                              comment '组ID',
    group_name  varchar(64)                                                              comment '组名称',
    group_desc  varchar(512)                                                             comment '组描述',
    owner_id    int                                                                      comment '负责人ID',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
) engine = innodb default charset=utf8mb4
comment '用户组'
;
insert into caesar_team_group(id,group_name,group_desc,owner_id)values(1,'默认组','默认团队',1);


-- 用户表
drop table if exists caesar_user;
create table caesar_user(
    id           int not null auto_increment                                             comment '用户ID',
    username     varchar(64)                                                             comment '用户名称',
    password     varchar(128)                                                            comment '密码',
    email        varchar(128)                                                            comment '邮箱',
    phone        varchar(32)                                                             comment '电话',
    is_activated int default 0                                                           comment '是否激活: 1-是 0-否',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(email),
    unique key(phone),
    unique key(username)
) engine = innodb default charset=utf8mb4
comment '用户表'
;
insert into caesar_user(id,username,password,email,phone,is_activated)values(1,'admin','admin','gawynking@gmail.com','15999998888',1);


-- 用户组表
drop table if exists caesar_user_group;
create table caesar_user_group(
    id          int not null auto_increment                                              comment 'ID',
    user_id     int not null                                                             comment '用户ID',
    group_id    int not null                                                             comment '组ID',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
) engine = innodb default charset=utf8mb4
comment '用户组表'
;
insert into caesar_user_group(user_id,group_id)values(1,1);



-- 组服务表
drop table if exists caesar_group_service;
create table caesar_group_service(
    id          int not null auto_increment                                              comment 'ID',
    group_id    int not null                                                             comment '组ID',
    service_tag varchar(64) not null                                                     comment '服务标识',
    menu_index  varchar(32) not null                                                     comment '所属菜单索引',
    level_tag   varchar(64) not null                                                     comment '分层标识',
    is_test     int default 0 not null                                                   comment '是否测试: 1-是 0-否',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
) engine = innodb default charset=utf8mb4
comment '组服务表'
;
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-ods','ods',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-dw','dim',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-dw','dwd',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-dw','dws',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-ads','ads',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','offline-tmp','tmp_db',1);

insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-ods','ods',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-dw','dim',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-dw','dwd',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-dw','dws',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-ads','ads',0);
insert into caesar_group_service(group_id,service_tag,menu_index,level_tag,is_test)values(1,'default','realtime-tmp','tmp_db',1);



-- 任务表
drop table if exists caesar_task;
create table caesar_task(
    id                 int not null auto_increment                                       comment '任务ID',
    menu_id            int                                                               comment '任务所属菜单(父菜单标识)', -- 一个任务必然所属一个菜单
    task_type          int                                                               comment '任务类型: 1-离线任务 2-实时任务',
    task_name          varchar(32)                                                       comment '任务名称(格式: 分层.表名称[.标识符],ex: caesar_dim.dim_date),不可更改',
    engine             int                                                               comment '执行引擎,编码参照 caesar_engine 表',
    version            int                                                               comment '版本号', -- 每次保存生成唯一版本号
    group_id           int                                                               comment '任务所属组标识', -- 任务所属组在创建时根据创建人所属组赋值
    is_released        int                                                               comment '是否发布版本: 1-是 0-否',
    is_online          int                                                               comment '是否在线: 1-是 0-否',
    is_deleted         int default 0                                                     comment '是否删除任务: 1-是 0-否',
    task_script        mediumtext                                                        comment '任务脚本',
    checksum           varchar(256)                                                      comment '任务脚本唯一码',
    created_user       int                                                               comment '创建人',
    updated_user       int                                                               comment '最后更新人',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(version)
) engine = innodb default charset=utf8mb4
comment '任务表'
;


-- 任务模板
drop table if exists caesar_task_template;
create table caesar_task_template(
    id          int not null auto_increment                                              comment '模板ID',
    temp_name   varchar(256) not null                                                    comment '模板名称',
    engine      int not null                                                             comment '资源模板对应的执行引擎',
    owner_id    int not null                                                             comment '创建人',
    is_default  int not null default 0                                                   comment '是否默认: 1-是 0-否',
    task_script mediumtext not null                                                      comment '模板脚本',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    key idx_task_template_owner_engine(owner_id,engine,is_default)
) engine = innodb default charset=utf8mb4
comment '任务模板表'
;


-- 数据源表
drop table if exists caesar_datasource;
create table caesar_datasource(
    id                int not null auto_increment                                        comment '数据源ID',
    datasource_name   varchar(256)                                                       comment '数据源名称',
    datasource_type   int                                                                comment '数据源类型: 1-测试 2-生产',
    engine            int                                                                comment '执行引擎',
    datasource_info   varchar(2048)                                                      comment '数据源信息JSON',
    owner_id          int                                                                comment '创建人',
    create_time timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(engine,datasource_type)
) engine = innodb default charset=utf8mb4
comment '数据源表'
;
insert into caesar_datasource(datasource_name,datasource_type,engine,datasource_info,owner_id)values("MySQL测试数据源",1,301,'{"driver":"com.mysql.cj.jdbc.Driver","url":"jdbc:mysql://localhost:3306/chavin?useUnicode=true&characterEncoding=UTF-8&useJDBCCompliantTimezoneShift=true&useLegacyDatetimeCode=false&serverTimezone=UTC","username":"root","password":"mysql"}',1);
insert into caesar_datasource(datasource_name,datasource_type,engine,datasource_info,owner_id)values("MySQL生产数据源",2,301,'{"driver":"com.mysql.cj.jdbc.Driver","url":"jdbc:mysql://localhost:3306/chavin?useUnicode=true&characterEncoding=UTF-8&useJDBCCompliantTimezoneShift=true&useLegacyDatetimeCode=false&serverTimezone=UTC","username":"root","password":"mysql"}',1);



-- 任务开发参数表
drop table if exists caesar_task_parameter;
create table caesar_task_parameter(
	id             int auto_increment                                                       comment 'ID',
	param_name     varchar(64) not null                                                     comment '参数名称',
	param_desc     varchar(1024) not null                                                   comment '参数说明',
	expression     varchar(512) not null                                                    comment '表达式',
    create_time    timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time    timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
) engine = innodb default charset=utf8mb4
comment '任务开发参数表'
;
insert into caesar_task_parameter(param_name,param_desc,expression)values('\$\{dt\}','ETL调度日期,默认昨天,格式: yyyyMMdd','getDt');
insert into caesar_task_parameter(param_name,param_desc,expression)values('\$\{etl_date\}','ETL调度日期,默认昨天,格式: yyyy-MM-dd','getEtlDate');
insert into caesar_task_parameter(param_name,param_desc,expression)values('\$\{start_date\}','ETL调度日期,默认昨天,格式: yyyy-MM-dd','getStartDate');
insert into caesar_task_parameter(param_name,param_desc,expression)values('\$\{end_date\}','ETL调度日期,默认昨天,格式: yyyy-MM-dd','getEndDate');


-- 数据引擎表
drop table if exists caesar_engine;
create table caesar_engine(
	id             int auto_increment                                                       comment '引擎ID',
	engine_type    varchar(64)                                                              comment '引擎类型: hive spark flink doris mysql',
    engine_name    varchar(64)                                                              comment '引擎名称',
    engine_version varchar(64)                                                              comment '引擎版本',
    is_activated   int default 0                                                            comment '是否有效: 1-是 0-否',
    create_time    timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time    timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
)engine = innodb default charset=utf8mb4
comment '数据引擎表'
;

insert into caesar_engine(id,engine_type,engine_name,engine_version,is_activated)values(101,'Hive','hive','2',1);
insert into caesar_engine(id,engine_type,engine_name,engine_version,is_activated)values(102,'Spark','spark','3',1);
insert into caesar_engine(id,engine_type,engine_name,engine_version,is_activated)values(103,'Flink','flink','1',1);
insert into caesar_engine(id,engine_type,engine_name,engine_version,is_activated)values(301,'Doris','doris','2',1);
insert into caesar_engine(id,engine_type,engine_name,engine_version,is_activated)values(401,'MySQL','mysql','8',1);



-- 任务执行计划
drop table if exists caesar_task_execute_plan;
create table caesar_task_execute_plan(
	id             int auto_increment                                                       comment '执行计划ID',
	uuid           varchar(64)                                                              comment 'UUID',
    task_id        int not null                                                             comment '任务ID',
    task_name      varchar(256) not null                                                    comment '任务名称',
    task_version   int not null                                                             comment '任务版本号',
    environment    varchar(32)                                                              comment '执行环境: test production',
    period         varchar(32) not null                                                     comment '周期: day week month',
    start_date     varchar(32) not null                                                     comment '开始日期',
    end_date       varchar(32) not null                                                     comment '结束日期',
    status         int not null default 1                                                   comment '执行状态: 1-已创建 2-执行中 3-执行成功 4-中断执行',
    create_time    timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time    timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(uuid)
)engine = innodb default charset=utf8mb4
comment '任务执行计划'
;

-- 任务执行记录
drop table if exists caesar_task_execute_record;
create table caesar_task_execute_record(
	id             int auto_increment                                                       comment '执行ID',
	plan_uuid      varchar(64) not null                                                     comment '执行计划UUID',
	uuid           varchar(64)                                                              comment 'UUID',
    task_id        int not null                                                             comment '任务ID',
    task_name      varchar(256) not null                                                    comment '任务名称',
    parameter      varchar(512)                                                             comment '预定义参数,JSON格式',
    environment    varchar(32)                                                              comment '执行环境: test production',
    begin_time     datetime not null default current_timestamp                              comment '执行开始时间戳',
    end_time       datetime                                                                 comment '执行结束时间戳',
    is_success     int not null default 0                                                   comment '是否执行成功: 1-是 0-否',
    task_log       mediumtext                                                               comment '任务日志',
    create_time    timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time    timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
)engine = innodb default charset=utf8mb4
comment '任务执行记录'
;





-- 任务审核流程表
drop table if exists caesar_task_review_config;
create table caesar_task_review_config(
    id             int auto_increment                                                       comment 'ID',
    group_id       int not null                                                             comment '组ID',
    task_type      int not null                                                             comment '任务类型: 1-离线任务 2-实时任务',
    review_user    int not null                                                             comment '审核员',
    review_desc    varchar(128)                                                             comment '审核说明',
    create_time    timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time    timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key uk_task_review_config_reviewer(group_id, task_type, review_user)
)engine = innodb default charset=utf8mb4
comment '任务审核流程表'
;
insert into caesar_task_review_config(group_id,task_type,review_user,review_desc)values(1,1,1,'代码审核');
insert into caesar_task_review_config(group_id,task_type,review_user,review_desc)values(1,2,1,'代码审核');


-- 任务审核记录表
drop table if exists caesar_task_review_record;
create table caesar_task_review_record(
    id              int auto_increment                                                       comment 'ID',
    uuid            varchar(64)                                                              comment 'UUID',
    task_id         int not null                                                             comment '任务ID',
    task_name       varchar(128) not null                                                    comment '任务名称',
    task_version    int not null                                                             comment '任务版本号',
    pre_version     int                                                                      comment '上一个发版任务版本号',
    submit_user_id  int                                                                      comment '提交用户ID',
    code_desc       varchar(512)                                                             comment '任务描述',
    review_user     int                                                                      comment '审核员',
    review_status   int not null                                                             comment '审核状态: 1-审核中 2-已撤回 3-已驳回 4-系统驳回 5-成功',
    review_result   int not null                                                             comment '是否通过: 1-通过 0-处理中 -1-驳回',
    audit_message   varchar(512)                                                             comment '审核意见',
    create_time     timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time     timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    key idx_review_task_stage(task_id, review_status, review_result),
    key idx_review_task_version(task_id, task_version)
)engine = innodb default charset=utf8mb4
comment '任务审核流程表'
;


-- 审核记录的审核人快照，替代审核记录中的逗号分隔 reviewer 列表
drop table if exists caesar_task_review_record_reviewer;
create table caesar_task_review_record_reviewer(
    id              int not null auto_increment                                              comment 'ID',
    record_id       int not null                                                             comment '审核记录ID',
    user_id         int not null                                                             comment '被分配审核人ID',
    create_time     timestamp not null default current_timestamp                             comment '分配时间',
    update_time     timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(record_id, user_id),
    key idx_review_record_reviewer_user(user_id, record_id),
    constraint fk_review_assignment_record foreign key(record_id) references caesar_task_review_record(id) on delete cascade,
    constraint fk_review_assignment_user foreign key(user_id) references caesar_user(id)
)engine = innodb default charset=utf8mb4
comment '任务审核记录审核人关联表'
;



-- 开发工作台测试规则(同一任务下按 rule_code 唯一)
drop table if exists caesar_task_test_rule;
create table caesar_task_test_rule(
    id          bigint not null auto_increment                                             comment 'ID',
    task_name   varchar(128) not null                                                      comment '任务名称',
    rule_code   varchar(32) not null                                                       comment '规则编码',
    rule_name   varchar(128) not null                                                      comment '规则名称',
    sql_text    mediumtext not null                                                        comment '测试SQL',
    enabled     tinyint not null default 1                                                 comment '是否启用',
    created_user int not null                                                              comment '创建用户ID',
    create_time timestamp not null default current_timestamp                               comment '创建时间',
    update_time timestamp not null default current_timestamp on update current_timestamp   comment '更新时间',
    primary key(id),
    unique key uq_test_rule(task_name, rule_code),
    key idx_test_task(task_name)
)engine = innodb default charset=utf8mb4 collate=utf8mb4_general_ci
comment '任务测试规则'
;



-- DQC任务监控规则。内置规则库独立维护，任务规则保存实例化后的SQL和阈值
drop table if exists caesar_dqc_rule;
create table caesar_dqc_rule(
    id                   bigint not null auto_increment                                           comment 'ID',
    task_name            varchar(128) not null                                                    comment '任务名称',
    library_code         varchar(64) default null                                                 comment '内置规则编码,自定义SQL为空',
    rule_name            varchar(128) not null                                                    comment '规则名称',
    rule_kind            varchar(16) not null                                                     comment '规则类型: SQL/MOM/YOY',
    sql_text             mediumtext not null                                                      comment '指标SQL',
    period_unit          varchar(16) not null default 'day'                                      comment '对比周期: day/week/month',
    threshold_percent   decimal(10,2) default null                                                comment '同环比变化阈值百分比',
    alert_user_id        int not null                                                             comment '预警负责人',
    enabled              tinyint not null default 1                                               comment '是否启用',
    last_metric_value    decimal(24,6) default null                                               comment '最近指标值',
    last_checked_at      datetime default null                                                    comment '最近检查时间',
    create_time          timestamp not null default current_timestamp                             comment '创建时间',
    update_time          timestamp not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key(id),
    unique key uq_dqc_task_library(task_name, library_code),
    key idx_dqc_task(task_name),
    key idx_dqc_enabled(enabled, last_checked_at)
)engine = innodb default charset=utf8mb4 collate=utf8mb4_general_ci
comment '任务DQC规则'
;


-- DQC内置规则库
drop table if exists caesar_dqc_rule_library;
create table caesar_dqc_rule_library(
    id                        bigint not null auto_increment                                           comment 'ID',
    rule_code                 varchar(64) not null                                                     comment '规则编码',
    category                  varchar(32) not null                                                     comment '规则分类',
    rule_name                 varchar(128) not null                                                    comment '规则名称',
    description               varchar(512) not null                                                    comment '规则说明',
    rule_kind                 varchar(16) not null                                                     comment '规则类型: SQL/MOM/YOY',
    sql_template              mediumtext not null                                                      comment '监控SQL模板',
    period_unit               varchar(16) not null default 'day'                                      comment '对比周期: day/week/month',
    default_threshold         decimal(10,2) default null                                               comment '默认变化阈值百分比',
    requires_column           tinyint not null default 0                                               comment '是否需要字段',
    requires_partition_column tinyint not null default 0                                               comment '是否需要分区字段',
    enabled                   tinyint not null default 1                                               comment '是否启用',
    create_time               timestamp not null default current_timestamp                             comment '创建时间',
    update_time               timestamp not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key(id),
    unique key uq_dqc_library_code(rule_code),
    key idx_dqc_library_category(category, enabled)
)engine = innodb default charset=utf8mb4 collate=utf8mb4_general_ci
comment 'DQC内置规则库'
;

insert into caesar_dqc_rule_library(rule_code, category, rule_name, description, rule_kind, period_unit, sql_template, default_threshold, requires_column, requires_partition_column)
values
    ('ROW_COUNT_ZERO', '完整性', '空表/无产出', '目标表没有任何数据时触发，适用于需要保证任务产出数据的表。', 'SQL', 'day',
     'SELECT CASE WHEN COUNT(*)=0 THEN 1 ELSE 0 END FROM {{task_table}}', null, 0, 0),
    ('ROW_COUNT_MOM', '数据量', '行数日环比', '比较当前分区与前一日分区的行数变化，超过配置阈值时触发。', 'MOM', 'day',
     'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${current_period_start}'' AND {{partition_column}} < ''${current_period_end}'') current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${previous_period_start}'' AND {{partition_column}} < ''${previous_period_end}'') previous_period', 30, 0, 1),
    ('ROW_COUNT_YOY', '数据量', '行数年同比', '比较当前分区与一年前同日分区的行数变化，超过配置阈值时触发。', 'YOY', 'day',
     'SELECT current_period.metric AS current_metric, previous_period.metric AS previous_metric FROM (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${current_period_start}'' AND {{partition_column}} < ''${current_period_end}'') current_period CROSS JOIN (SELECT COUNT(*) AS metric FROM {{task_table}} WHERE {{partition_column}} >= ''${previous_period_start}'' AND {{partition_column}} < ''${previous_period_end}'') previous_period', 50, 0, 1),
    ('COLUMN_NULLS', '完整性', '字段空值', '所选字段存在 NULL 时触发。', 'SQL', 'day',
     'SELECT COUNT(*) FROM {{task_table}} WHERE {{column_name}} IS NULL', null, 1, 0),
    ('COLUMN_DUPLICATES', '唯一性', '字段重复值', '所选字段出现重复值时触发，适用于业务主键或唯一键检查。', 'SQL', 'day',
     'SELECT COUNT(*) FROM (SELECT {{column_name}} FROM {{task_table}} WHERE {{column_name}} IS NOT NULL GROUP BY {{column_name}} HAVING COUNT(*)>1) dqc_duplicates', null, 1, 0);




-- 任务SLA。离线任务使用产出时间线；实时任务使用数据延迟阈值
drop table if exists caesar_task_sla;
create table caesar_task_sla(
    id                      int not null auto_increment                                   comment 'ID',
    task_name               varchar(128) not null                                         comment '任务名称',
    priority                tinyint not null default 2                                    comment '优先级: 1低 2中 3高',
    deadline_time           time default null                                              comment '离线产出时间线',
    delay_tolerance_minutes int not null default 30                                       comment '离线延迟容忍分钟数',
    max_data_delay_seconds  int not null default 120                                      comment '实时数据最大延迟秒数',
    max_delay_minutes       int not null default 60                                       comment '旧版延迟容忍字段,兼容运行时写入',
    alert_user_id           int not null                                                  comment '预警负责人',
    enabled                 tinyint not null default 1                                   comment '是否启用',
    last_alert_at           datetime default null                                         comment '最近预警时间',
    create_time             timestamp not null default current_timestamp                 comment '创建时间',
    update_time             timestamp not null default current_timestamp on update current_timestamp comment '更新时间',
    primary key(id),
    unique key(task_name)
)engine = innodb default charset=utf8mb4 collate=utf8mb4_general_ci
comment '任务SLA配置'
;


-- DQC和SLA预警事件
drop table if exists caesar_task_alert_event;
create table caesar_task_alert_event(
    id           bigint not null auto_increment                                            comment 'ID',
    task_name    varchar(128) not null                                                    comment '任务名称',
    source_type  varchar(8) not null                                                      comment '来源: DQC/SLA',
    source_id    bigint default null                                                      comment '规则ID',
    alert_user_id int not null                                                           comment '预警负责人',
    severity     varchar(16) not null default 'warning'                                   comment '严重级别',
    message      varchar(1024) not null                                                   comment '预警内容',
    status       varchar(16) not null default 'open'                                      comment '状态: open/ack',
    create_time  timestamp not null default current_timestamp                            comment '创建时间',
    update_time  timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    key idx_alert_task_time(task_name, create_time),
    key idx_alert_owner_status(alert_user_id, status)
)engine = innodb default charset=utf8mb4 collate=utf8mb4_general_ci
comment '任务预警事件'
;



drop table if exists caesar_task_test_case;
create table caesar_task_test_case (
    id                     int not null auto_increment                                              comment 'ID',
    uuid                   varchar(64) collate utf8mb4_general_ci default null                      comment 'UUID',
    task_id                int not null                                                             comment '任务ID',
    task_name              varchar(128) collate utf8mb4_general_ci not null                         comment '任务名称',
    task_version           int not null                                                             comment '任务版本号',
    user_id                int default null                                                         comment '提交用户ID',
    test_code              mediumtext collate utf8mb4_general_ci                                    comment '测试SQL',
    test_result            int not null default '0'                                                 comment '是否通过: 0-处理中 1-通过 2-未通过',
    audit_message          varchar(512) collate utf8mb4_general_ci default null                     comment '测试备注',
    create_time            timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time            timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key (id)
) engine=innodb auto_increment=8
default charset=utf8mb4 collate=utf8mb4_general_ci
comment='测试用例表'
;





-- 调度配置表
drop table if exists caesar_schedule_config;
create table caesar_schedule_config(
    id                  int auto_increment                                                       comment 'ID',
    task_id             int                                                                      comment '调度对应任务ID',
    task_name           varchar(128) not null                                                    comment '调度对应任务名称',
    task_version        int not null                                                             comment '调度对应任务版本',
    schedule_category   int not null                                                             comment '调度类别: 1-DolphinScheduler 2-Hera',
    schedule_level      int default 1 not null                                                   comment '调度部署级别: 1-workflow 2-project',
    project             varchar(64) not null                                                     comment '项目名称',
    schedule_code       varchar(64) not null                                                     comment '调度唯一编码',
    schedule_name       varchar(128) not null                                                    comment '调度名称',
    release_status      int not null                                                             comment '在线状态: 1-在线 2-离线',
    task_type           int not null default 1                                                   comment '调度类型: 1-shell',
    schedule_params     varchar(512)                                                             comment '任务参数',
    task_priority       int default 2                                                            comment '调度优先级',
    fail_retry_times    int default null                                                         comment '失败重试次数',
    fail_retry_interval int default null                                                         comment '失败重试间隔',
    begin_time          varchar(32) default '00:15:00'                                           comment '任务启动时间',
    period              varchar(32) default 'day'                                                comment '调度周期',
    date_value          varchar(32) default 'today'                                              comment '依赖日期',
    owner_id            int                                                                      comment '创建人',
    version             int not null                                                             comment '版本号',
    gen_type            int not null default 1                                                   comment '生成方式: 1-Caesar系统创建 2-同步自调度系统',
    create_time         timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time         timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(task_name,task_version,schedule_code),
    unique key(schedule_name,version),
    unique key(schedule_code,version),
    unique key(schedule_code,release_status)
)engine = innodb default charset=utf8mb4
comment '调度配置表'
;


-- 调度依赖关系表
drop table if exists caesar_schedule_dependency;
create table caesar_schedule_dependency(
    id                  int auto_increment                                                       comment 'ID',
    schedule_code       varchar(32) not null                                                     comment '调度唯一编码',
    pre_schedule_code   varchar(32) not null                                                     comment '依赖任务唯一编码',
    join_type           int default 1 not null                                                   comment '加入方式: 1-自动识别 2-人工加入',
    owner_id            int                                                                      comment '创建人ID',
    create_time         timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time         timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id)
)engine = innodb default charset=utf8mb4
comment '调度依赖关系表'
;

-- 调度集群表
drop table if exists caesar_schedule_cluster;
create table caesar_schedule_cluster(
    id                  int auto_increment                                                       comment 'ID',
    ip_addr             varchar(32) not null                                                     comment 'IP地址',
    schedule_category   int not null                                                             comment '调度类别: 1-DolphinScheduler 2-Hera',
    create_time         timestamp not null default current_timestamp                             comment '创建时间戳',
    update_time         timestamp not null default current_timestamp on update current_timestamp comment '更新时间戳',
    primary key(id),
    unique key(ip_addr)
)engine = innodb default charset=utf8mb4
comment '调度集群表'
;
insert into caesar_schedule_cluster(ip_addr,schedule_category)values('127.0.0.1',1);

