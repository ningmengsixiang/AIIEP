-- ============================================================
-- 基础数据库(生产使用): 表结构 + 必须数据(菜单/字典/参数/权限/内置租户/部门/角色/账号/公告)
-- 不含演示/业务数据; 演示/业务数据仅在 全量数据库 (full/ry_vue_5.X.sql) 中
-- 导入方式(在 backend/script/sql 目录执行): 直接导入本文件; SnailJob/定制菜单/流程脚本已并入
-- ============================================================

-- ----------------------------
-- 第三方平台授权表
-- ----------------------------
create table sys_social
(
    id                 bigint           not null        comment '主键',
    user_id            bigint           not null        comment '用户ID',
    tenant_id          varchar(20)      default '000000' comment '租户id',
    auth_id            varchar(255)     not null        comment '平台+平台唯一id',
    source             varchar(255)     not null        comment '用户来源',
    open_id            varchar(255)     default null    comment '平台编号唯一id',
    user_name          varchar(30)      not null        comment '登录账号',
    nick_name          varchar(30)      default ''      comment '用户昵称',
    email              varchar(255)     default ''      comment '用户邮箱',
    avatar             varchar(500)     default ''      comment '头像地址',
    access_token       varchar(2000)     not null       comment '用户的授权令牌',
    expire_in          int              default null    comment '用户的授权令牌的有效期，部分平台可能没有',
    refresh_token      varchar(255)     default null    comment '刷新令牌，部分平台可能没有',
    access_code        varchar(2000)     default null   comment '平台的授权信息，部分平台可能没有',
    union_id           varchar(255)     default null    comment '用户的 unionid',
    scope              varchar(255)     default null    comment '授予的权限，部分平台可能没有',
    token_type         varchar(255)     default null    comment '个别平台的授权信息，部分平台可能没有',
    id_token           varchar(2000)    default null    comment 'id token，部分平台可能没有',
    mac_algorithm      varchar(255)     default null    comment '小米平台用户的附带属性，部分平台可能没有',
    mac_key            varchar(255)     default null    comment '小米平台用户的附带属性，部分平台可能没有',
    code               varchar(255)     default null    comment '用户的授权code，部分平台可能没有',
    oauth_token        varchar(255)     default null    comment 'Twitter平台用户的附带属性，部分平台可能没有',
    oauth_token_secret varchar(255)     default null    comment 'Twitter平台用户的附带属性，部分平台可能没有',
    create_dept        bigint(20)                       comment '创建部门',
    create_by          bigint(20)                       comment '创建者',
    create_time        datetime                         comment '创建时间',
    update_by          bigint(20)                       comment '更新者',
    update_time        datetime                         comment '更新时间',
    del_flag           char(1)          default '0'     comment '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (id)
) engine=innodb comment = '社会化关系表';


-- ----------------------------
-- 租户表
-- ----------------------------
create table sys_tenant
(
    id                bigint(20)    not null        comment 'id',
    tenant_id         varchar(20)   not null        comment '租户编号',
    contact_user_name varchar(20)                   comment '联系人',
    contact_phone     varchar(20)                   comment '联系电话',
    company_name      varchar(30)                   comment '企业名称',
    license_number    varchar(30)                   comment '统一社会信用代码',
    address           varchar(200)                  comment '地址',
    intro             varchar(200)                  comment '企业简介',
    domain            varchar(200)                  comment '域名',
    remark            varchar(200)                  comment '备注',
    package_id        bigint(20)                    comment '租户套餐编号',
    expire_time       datetime                      comment '过期时间',
    account_count     int           default -1      comment '用户数量（-1不限制）',
    status            char(1)       default '0'     comment '租户状态（0正常 1停用）',
    del_flag          char(1)       default '0'     comment '删除标志（0代表存在 1代表删除）',
    create_dept       bigint(20)                    comment '创建部门',
    create_by         bigint(20)                    comment '创建者',
    create_time       datetime                      comment '创建时间',
    update_by         bigint(20)                    comment '更新者',
    update_time       datetime                      comment '更新时间',
    primary key (id)
) engine=innodb comment = '租户表';


-- ----------------------------
-- 初始化-租户表数据
-- ----------------------------

insert into sys_tenant values(1, '000000', '图灵', '0531-88992255', '图灵软件工厂', null, '山东省济南市高新区新泺大街 2117 号', '图灵软件工厂多租户 SaaS 平台', null, null, null, null, -1, '0', '0', 103, 1, sysdate(), null, null);
insert into sys_tenant values(2, '100001', '库克', '18605317799', '山东图灵软件技术有限责任公司', null, '山东省济南市历下区经十路 9777 号', '基于图灵软件工厂的数字化研发管理租户', null, null, null, '2027-12-31 23:59:59', -1, '0', '0', 103, 1, sysdate(), null, null);


-- ----------------------------
-- 租户套餐表
-- ----------------------------
create table sys_tenant_package (
    package_id              bigint(20)     not null    comment '租户套餐id',
    package_name            varchar(20)                comment '套餐名称',
    menu_ids                varchar(3000)              comment '关联菜单id',
    remark                  varchar(200)               comment '备注',
    menu_check_strictly     tinyint(1)     default 1   comment '菜单树选择项是否关联显示',
    status                  char(1)        default '0' comment '状态（0正常 1停用）',
    del_flag                char(1)        default '0' comment '删除标志（0代表存在 1代表删除）',
    create_dept             bigint(20)                 comment '创建部门',
    create_by               bigint(20)                 comment '创建者',
    create_time             datetime                   comment '创建时间',
    update_by               bigint(20)                 comment '更新者',
    update_time             datetime                   comment '更新时间',
    primary key (package_id)
) engine=innodb comment = '租户套餐表';


-- ----------------------------
-- 1、部门表
-- ----------------------------
create table sys_dept (
    dept_id           bigint(20)      not null                   comment '部门id',
    tenant_id         varchar(20)     default '000000'           comment '租户编号',
    parent_id         bigint(20)      default 0                  comment '父部门id',
    ancestors         varchar(500)    default ''                 comment '祖级列表',
    dept_name         varchar(30)     default ''                 comment '部门名称',
    dept_category     varchar(100)    default null               comment '部门类别编码',
    order_num         int(4)          default 0                  comment '显示顺序',
    leader            bigint(20)      default null               comment '负责人',
    phone             varchar(11)     default null               comment '联系电话',
    email             varchar(50)     default null               comment '邮箱',
    status            char(1)         default '0'                comment '部门状态（0正常 1停用）',
    del_flag          char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (dept_id)
) engine=innodb comment = '部门表';

-- ----------------------------
-- 初始化-部门表数据
-- ----------------------------


insert into sys_dept values(100, '000000', 0,   '0',          '图灵软件工厂', null,0, 1, '18605316888', 'contact@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(101, '000000', 100, '0,100',      '济南总部', null,1, 3, '18605317766', 'jinan@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(102, '000000', 100, '0,100',      '青岛分公司', null,2, 4, '18653208899', 'qingdao@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(103, '000000', 101, '0,100,101',  '平台研发部',   null,1, 3, '18605317711', 'rnd@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(104, '000000', 101, '0,100,101',  '产品事业部',   null,2, null, '18605317722', 'product@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(105, '000000', 101, '0,100,101',  '质量保障部',   null,3, null, '18605317733', 'qa@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(106, '000000', 101, '0,100,101',  '财务部',       null,4, null, '18605317744', 'finance@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(107, '000000', 101, '0,100,101',  '运维保障部',   null,5, null, '18605317755', 'ops@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(108, '000000', 102, '0,100,102',  '交付服务部',   null,1, null, '18653208811', 'delivery@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);
insert into sys_dept values(109, '000000', 102, '0,100,102',  '综合管理部',   null,2, null, '18653208822', 'admin@turingfactory.com', '0', '0', 103, 1, sysdate(), null, null);


-- ----------------------------
-- 2、用户信息表
-- ----------------------------
create table sys_user (
    user_id           bigint(20)      not null                   comment '用户ID',
    tenant_id         varchar(20)     default '000000'           comment '租户编号',
    dept_id           bigint(20)      default null               comment '部门ID',
    user_name         varchar(30)     not null                   comment '用户账号',
    nick_name         varchar(30)     not null                   comment '用户昵称',
    user_type         varchar(10)     default 'sys_user'         comment '用户类型（sys_user系统用户）',
    email             varchar(50)     default ''                 comment '用户邮箱',
    phonenumber       varchar(11)     default ''                 comment '手机号码',
    sex               char(1)         default '0'                comment '用户性别（0男 1女 2未知）',
    avatar            bigint(20)                                 comment '头像地址',
    password          varchar(100)    default ''                 comment '密码',
    status            char(1)         default '0'                comment '账号状态（0正常 1停用）',
    del_flag          char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    login_ip          varchar(128)    default ''                 comment '最后登录IP',
    login_date        datetime                                   comment '最后登录时间',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (user_id)
) engine=innodb comment = '用户信息表';

-- ----------------------------
-- 初始化-用户信息表数据
-- ----------------------------
insert into sys_user values(1, '000000', 103, 'admin', '图灵', 'sys_user', 'admin@turingfactory.com', '18605316688', '1', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, '管理员');
insert into sys_user values(3, '000000', 103, 'jensen', '黄仁勋', 'sys_user', 'jensen@turingfactory.com', '13853102277', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), 3, sysdate(), null);
insert into sys_user values(4, '000000', 103, 'musk', '马斯克', 'sys_user', 'musk@turingfactory.com', '13953108866', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), 4, sysdate(), null);

-- ----------------------------
-- 3、岗位信息表
-- ----------------------------
create table sys_post
(
    post_id       bigint(20)      not null                   comment '岗位ID',
    tenant_id     varchar(20)     default '000000'           comment '租户编号',
    dept_id       bigint(20)      not null                   comment '部门id',
    post_code     varchar(64)     not null                   comment '岗位编码',
    post_category varchar(100)    default null               comment '岗位类别编码',
    post_name     varchar(50)     not null                   comment '岗位名称',
    post_sort     int(4)          not null                   comment '显示顺序',
    status        char(1)         not null                   comment '状态（0正常 1停用）',
    create_dept   bigint(20)      default null               comment '创建部门',
    create_by     bigint(20)      default null               comment '创建者',
    create_time   datetime                                   comment '创建时间',
    update_by     bigint(20)      default null               comment '更新者',
    update_time   datetime                                   comment '更新时间',
    remark        varchar(500)    default null               comment '备注',
    primary key (post_id)
) engine=innodb comment = '岗位信息表';

-- ----------------------------
-- 初始化-岗位信息表数据
-- ----------------------------
insert into sys_post values(1, '000000', 103, 'ceo',  null, '董事长',    1, '0', 103, 1, sysdate(), null, null, '');
insert into sys_post values(2, '000000', 100, 'se',   null, '项目经理',  2, '0', 103, 1, sysdate(), null, null, '');
insert into sys_post values(3, '000000', 100, 'hr',   null, '人力资源',  3, '0', 103, 1, sysdate(), null, null, '');
insert into sys_post values(4, '000000', 100, 'user', null, '普通员工',  4, '0', 103, 1, sysdate(), null, null, '');


-- ----------------------------
-- 4、角色信息表
-- ----------------------------
create table sys_role (
    role_id              bigint(20)      not null                   comment '角色ID',
    tenant_id            varchar(20)     default '000000'           comment '租户编号',
    role_name            varchar(30)     not null                   comment '角色名称',
    role_key             varchar(100)    not null                   comment '角色权限字符串',
    role_sort            int(4)          not null                   comment '显示顺序',
    data_scope           char(1)         default '1'                comment '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限 5：仅本人数据权限 6：部门及以下或本人数据权限）',
    menu_check_strictly  tinyint(1)      default 1                  comment '菜单树选择项是否关联显示',
    dept_check_strictly  tinyint(1)      default 1                  comment '部门树选择项是否关联显示',
    status               char(1)         not null                   comment '角色状态（0正常 1停用）',
    del_flag             char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    create_dept          bigint(20)      default null               comment '创建部门',
    create_by            bigint(20)      default null               comment '创建者',
    create_time          datetime                                   comment '创建时间',
    update_by            bigint(20)      default null               comment '更新者',
    update_time          datetime                                   comment '更新时间',
    remark               varchar(500)    default null               comment '备注',
    primary key (role_id)
) engine=innodb comment = '角色信息表';

-- ----------------------------
-- 初始化-角色信息表数据
-- ----------------------------
insert into sys_role values(1, '000000', '超级管理员', 'superadmin',  1, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '超级管理员');
insert into sys_role values(3, '000000', '项目经理',   'pm',          3, 4, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '项目负责人，可查看本部门及以下数据');
insert into sys_role values(4, '000000', '开发者',     'developer',   4, 5, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '研发工程师，仅可查看本人数据');

-- ----------------------------
-- 5、菜单权限表
-- ----------------------------
create table sys_menu (
    menu_id           bigint(20)      not null                   comment '菜单ID',
    menu_name         varchar(50)     not null                   comment '菜单名称',
    parent_id         bigint(20)      default 0                  comment '父菜单ID',
    order_num         int(4)          default 0                  comment '显示顺序',
    path              varchar(200)    default ''                 comment '路由地址',
    component         varchar(255)    default null               comment '组件路径',
    query_param       varchar(255)    default null               comment '路由参数',
    is_frame          int(1)          default 1                  comment '是否为外链（0是 1否）',
    is_cache          int(1)          default 0                  comment '是否缓存（0缓存 1不缓存）',
    menu_type         char(1)         default ''                 comment '菜单类型（M目录 C菜单 F按钮）',
    visible           char(1)         default 0                  comment '显示状态（0显示 1隐藏）',
    status            char(1)         default 0                  comment '菜单状态（0正常 1停用）',
    perms             varchar(100)    default null               comment '权限标识',
    icon              varchar(100)    default '#'                comment '菜单图标',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default ''                 comment '备注',
    primary key (menu_id)
) engine=innodb comment = '菜单权限表';

-- ----------------------------
-- 初始化-菜单信息表数据
-- ----------------------------
-- 一级菜单
insert into sys_menu values('1', '系统管理', '0', '1', 'system',           null, '', 1, 0, 'M', '0', '0', '', 'system',   103, 1, sysdate(), null, null, '系统管理目录');
insert into sys_menu values('6', '租户管理', '0', '2', 'tenant',           null, '', 1, 0, 'M', '0', '0', '', 'tenant',    103, 1, sysdate(), null, null, '租户管理目录');
insert into sys_menu values('2', '系统监控', '0', '3', 'monitor',          null, '', 1, 0, 'M', '0', '0', '', 'monitor',  103, 1, sysdate(), null, null, '系统监控目录');
insert into sys_menu values('3', '系统工具', '0', '4', 'tool',             null, '', 1, 0, 'M', '0', '0', '', 'tool',     103, 1, sysdate(), null, null, '系统工具目录');
insert into sys_menu values('4', 'PLUS官网', '0', '5', 'https://gitee.com/dromara/RuoYi-Vue-Plus', null, '', 0, 0, 'M', '0', '0', '', 'guide',    103, 1, sysdate(), null, null, 'RuoYi-Vue-Plus官网地址');
insert into sys_menu values('5', '测试菜单', '0', '5', 'demo',             null, '', 1, 0, 'M', '0', '0', '', 'star',     103, 1, sysdate(), null, null, '测试菜单');
-- 二级菜单
insert into sys_menu values('100',  '用户管理',     '1',   '1', 'user',             'system/user/index',            '', 1, 0, 'C', '0', '0', 'system:user:list',            'user',          103, 1, sysdate(), null, null, '用户管理菜单');
insert into sys_menu values('101',  '角色管理',     '1',   '2', 'role',             'system/role/index',            '', 1, 0, 'C', '0', '0', 'system:role:list',            'peoples',       103, 1, sysdate(), null, null, '角色管理菜单');
insert into sys_menu values('102',  '菜单管理',     '1',   '3', 'menu',             'system/menu/index',            '', 1, 0, 'C', '0', '0', 'system:menu:list',            'tree-table',    103, 1, sysdate(), null, null, '菜单管理菜单');
insert into sys_menu values('103',  '部门管理',     '1',   '4', 'dept',             'system/dept/index',            '', 1, 0, 'C', '0', '0', 'system:dept:list',            'tree',          103, 1, sysdate(), null, null, '部门管理菜单');
insert into sys_menu values('104',  '岗位管理',     '1',   '5', 'post',             'system/post/index',            '', 1, 0, 'C', '0', '0', 'system:post:list',            'post',          103, 1, sysdate(), null, null, '岗位管理菜单');
insert into sys_menu values('105',  '字典管理',     '1',   '6', 'dict',             'system/dict/index',            '', 1, 0, 'C', '0', '0', 'system:dict:list',            'dict',          103, 1, sysdate(), null, null, '字典管理菜单');
insert into sys_menu values('106',  '参数设置',     '1',   '7', 'config',           'system/config/index',          '', 1, 0, 'C', '0', '0', 'system:config:list',          'config',          103, 1, sysdate(), null, null, '参数设置菜单');
insert into sys_menu values('107',  '通知公告',     '1',   '8', 'notice',           'system/notice/index',          '', 1, 0, 'C', '0', '0', 'system:notice:list',          'message',       103, 1, sysdate(), null, null, '通知公告菜单');
insert into sys_menu values('108',  '日志管理',     '1',   '9', 'log',              '',                             '', 1, 0, 'M', '0', '0', '',                            'log',           103, 1, sysdate(), null, null, '日志管理菜单');
insert into sys_menu values('109',  '在线用户',     '2',   '1', 'online',           'monitor/online/index',         '', 1, 0, 'C', '0', '0', 'monitor:online:list',         'online',        103, 1, sysdate(), null, null, '在线用户菜单');
insert into sys_menu values('113',  '缓存监控',     '2',   '5', 'cache',            'monitor/cache/index',          '', 1, 0, 'C', '0', '0', 'monitor:cache:list',          'redis',         103, 1, sysdate(), null, null, '缓存监控菜单');
insert into sys_menu values('115',  '代码生成',     '3',   '2', 'gen',              'tool/gen/index',               '', 1, 0, 'C', '0', '0', 'tool:gen:list',               'code',          103, 1, sysdate(), null, null, '代码生成菜单');
insert into sys_menu values('121',  '租户管理',     '6',   '1', 'tenant',           'system/tenant/index',          '', 1, 0, 'C', '0', '0', 'system:tenant:list',          'tenant-list',          103, 1, sysdate(), null, null, '租户管理菜单');
insert into sys_menu values('122',  '租户套餐管理',  '6',   '2', 'tenantPackage',    'system/tenantPackage/index',   '', 1, 0, 'C', '0', '0', 'system:tenantPackage:list',   'package',          103, 1, sysdate(), null, null, '租户套餐管理菜单');
insert into sys_menu values('123',  '客户端管理',   '1',   '11', 'client',           'system/client/index',          '', 1, 0, 'C', '0', '0', 'system:client:list',          'client', 103, 1, sysdate(), null, null, '客户端管理菜单');
insert into sys_menu values('116', '修改生成配置',  '3',   '2', 'gen-edit/index/:tableId', 'tool/gen/editTable', '', 1, 1, 'C', '1', '0', 'tool:gen:edit',           '#',               103, 1, sysdate(), null, null, '/tool/gen');
insert into sys_menu values('131', '分配角色',     '1',   '1', 'user-auth/role/:userId', 'system/user/authRole', '', 1, 1, 'C', '1', '0', 'system:user:edit',      '#',               103, 1, sysdate(), null, null, '/system/user');
insert into sys_menu values('132', '字典数据',     '1',   '6', 'dict-data/index/:dictId', 'system/dict/data', '', 1, 1, 'C', '1', '0', 'system:dict:list',         '#',               103, 1, sysdate(), null, null, '/system/dict');
insert into sys_menu values('133', '文件配置管理',  '1',   '10', 'oss-config/index',              'system/oss/config', '', 1, 1, 'C', '1', '0', 'system:ossConfig:list',  'oss-config',                103, 1, sysdate(), null, null, '/system/oss');

-- springboot-admin监控
insert into sys_menu values('117',  'Admin监控',   '2',   '5',  'Admin',            'monitor/admin/index',         '', 1, 0, 'C', '0', '0', 'monitor:admin:list',           'admin-monitor',     103, 1, sysdate(), null, null, 'Admin监控菜单');
-- oss菜单
insert into sys_menu values('118',  '文件管理',     '1',   '10', 'oss',              'system/oss/index',            '', 1, 0, 'C', '0', '0', 'system:oss:list',              'oss',        103, 1, sysdate(), null, null, '文件管理菜单');
-- snail-job server控制台
insert into sys_menu values('120',  '任务调度中心',  '2',   '6',  'snailjob',     'monitor/snailjob/index',    '', 1, 0, 'C', '0', '0', 'monitor:snailjob:list',          'job',           103, 1, sysdate(), null, null, 'SnailJob控制台菜单');

-- 三级菜单
insert into sys_menu values('500',  '操作日志', '108', '1', 'operlog',    'monitor/operlog/index',    '', 1, 0, 'C', '0', '0', 'monitor:operlog:list',    'operlog',          103, 1, sysdate(), null, null, '操作日志菜单');
insert into sys_menu values('501',  '登录日志', '108', '2', 'logininfor', 'monitor/logininfor/index', '', 1, 0, 'C', '0', '0', 'monitor:logininfor:list', 'logininfor',    103, 1, sysdate(), null, null, '登录日志菜单');
-- 用户管理按钮
insert into sys_menu values('1001', '用户查询', '100', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1002', '用户新增', '100', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1003', '用户修改', '100', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1004', '用户删除', '100', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:remove',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1005', '用户导出', '100', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:export',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1006', '用户导入', '100', '6',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:import',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1007', '重置密码', '100', '7',  '', '', '', 1, 0, 'F', '0', '0', 'system:user:resetPwd',       '#', 103, 1, sysdate(), null, null, '');
-- 角色管理按钮
insert into sys_menu values('1008', '角色查询', '101', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1009', '角色新增', '101', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1010', '角色修改', '101', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1011', '角色删除', '101', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:remove',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1012', '角色导出', '101', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:role:export',         '#', 103, 1, sysdate(), null, null, '');
-- 菜单管理按钮
insert into sys_menu values('1013', '菜单查询', '102', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1014', '菜单新增', '102', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1015', '菜单修改', '102', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1016', '菜单删除', '102', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:menu:remove',         '#', 103, 1, sysdate(), null, null, '');
-- 部门管理按钮
insert into sys_menu values('1017', '部门查询', '103', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1018', '部门新增', '103', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1019', '部门修改', '103', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1020', '部门删除', '103', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:dept:remove',         '#', 103, 1, sysdate(), null, null, '');
-- 岗位管理按钮
insert into sys_menu values('1021', '岗位查询', '104', '1',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1022', '岗位新增', '104', '2',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1023', '岗位修改', '104', '3',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1024', '岗位删除', '104', '4',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:remove',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1025', '岗位导出', '104', '5',  '', '', '', 1, 0, 'F', '0', '0', 'system:post:export',         '#', 103, 1, sysdate(), null, null, '');
-- 字典管理按钮
insert into sys_menu values('1026', '字典查询', '105', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:query',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1027', '字典新增', '105', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:add',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1028', '字典修改', '105', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:edit',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1029', '字典删除', '105', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:remove',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1030', '字典导出', '105', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:dict:export',         '#', 103, 1, sysdate(), null, null, '');
-- 参数设置按钮
insert into sys_menu values('1031', '参数查询', '106', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:query',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1032', '参数新增', '106', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:add',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1033', '参数修改', '106', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:edit',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1034', '参数删除', '106', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:remove',       '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1035', '参数导出', '106', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:config:export',       '#', 103, 1, sysdate(), null, null, '');
-- 通知公告按钮
insert into sys_menu values('1036', '公告查询', '107', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:query',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1037', '公告新增', '107', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:add',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1038', '公告修改', '107', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:edit',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1039', '公告删除', '107', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:notice:remove',       '#', 103, 1, sysdate(), null, null, '');
-- 操作日志按钮
insert into sys_menu values('1040', '操作查询', '500', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:query',      '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1041', '操作删除', '500', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:remove',     '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1042', '日志导出', '500', '4', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:operlog:export',     '#', 103, 1, sysdate(), null, null, '');
-- 登录日志按钮
insert into sys_menu values('1043', '登录查询', '501', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:query',   '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1044', '登录删除', '501', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:remove',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1045', '日志导出', '501', '3', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:export',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1050', '账户解锁', '501', '4', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:logininfor:unlock',  '#', 103, 1, sysdate(), null, null, '');
-- 在线用户按钮
insert into sys_menu values('1046', '在线查询', '109', '1', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:query',       '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1047', '批量强退', '109', '2', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:batchLogout', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1048', '单条强退', '109', '3', '#', '', '', 1, 0, 'F', '0', '0', 'monitor:online:forceLogout', '#', 103, 1, sysdate(), null, null, '');
-- 代码生成按钮
insert into sys_menu values('1055', '生成查询', '115', '1', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:query',             '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1056', '生成修改', '115', '2', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:edit',              '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1057', '生成删除', '115', '3', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:remove',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1058', '导入代码', '115', '2', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:import',            '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1059', '预览代码', '115', '4', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:preview',           '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1060', '生成代码', '115', '5', '#', '', '', 1, 0, 'F', '0', '0', 'tool:gen:code',              '#', 103, 1, sysdate(), null, null, '');
-- oss相关按钮
insert into sys_menu values('1600', '文件查询', '118', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:query',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1601', '文件上传', '118', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:upload',       '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1602', '文件下载', '118', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:download',     '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1603', '文件删除', '118', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:oss:remove',       '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1620', '配置列表', '118', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:list',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1621', '配置添加', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:add',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1622', '配置编辑', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:edit',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1623', '配置删除', '118', '6', '#', '', '', 1, 0, 'F', '0', '0', 'system:ossConfig:remove',      '#', 103, 1, sysdate(), null, null, '');

-- 租户管理相关按钮
insert into sys_menu values ('1606', '租户查询', '121', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:query',   '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1607', '租户新增', '121', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:add',     '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1608', '租户修改', '121', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:edit',    '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1609', '租户删除', '121', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:remove',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1610', '租户导出', '121', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenant:export',  '#', 103, 1, sysdate(), null, null, '');
-- 租户套餐管理相关按钮
insert into sys_menu values ('1611', '租户套餐查询', '122', '1', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:query',   '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1612', '租户套餐新增', '122', '2', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:add',     '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1613', '租户套餐修改', '122', '3', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:edit',    '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1614', '租户套餐删除', '122', '4', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:remove',  '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values ('1615', '租户套餐导出', '122', '5', '#', '', '', 1, 0, 'F', '0', '0', 'system:tenantPackage:export',  '#', 103, 1, sysdate(), null, null, '');
-- 客户端管理按钮
insert into sys_menu values('1061', '客户端管理查询', '123', '1',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:query',        '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1062', '客户端管理新增', '123', '2',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:add',          '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1063', '客户端管理修改', '123', '3',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:edit',         '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1064', '客户端管理删除', '123', '4',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:remove',       '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1065', '客户端管理导出', '123', '5',  '#', '', '', 1, 0, 'F', '0', '0', 'system:client:export',       '#', 103, 1, sysdate(), null, null, '');
-- 测试菜单
insert into sys_menu values('1500', '测试单表',      '5',    '1', 'demo', 'demo/demo/index', '',  1, 0, 'C', '0', '0', 'demo:demo:list', '#', 103, 1, sysdate(), null, null, '测试单表菜单');
insert into sys_menu values('1501', '测试单表查询',   '1500', '1', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:demo:query',               '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1502', '测试单表新增',   '1500', '2', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:demo:add',                 '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1503', '测试单表修改',   '1500', '3', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:demo:edit',                '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1504', '测试单表删除',   '1500', '4', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:demo:remove',              '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1505', '测试单表导出',   '1500', '5', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:demo:export',              '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1506', '测试树表',      '5',    '1', 'tree', 'demo/tree/index', '',  1, 0, 'C', '0', '0', 'demo:tree:list', '#', 103, 1, sysdate(), null, null, '测试树表菜单');
insert into sys_menu values('1507', '测试树表查询',   '1506', '1', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:tree:query',               '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1508', '测试树表新增',   '1506', '2', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:tree:add',                 '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1509', '测试树表修改',   '1506', '3', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:tree:edit',                '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1510', '测试树表删除',   '1506', '4', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:tree:remove',              '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('1511', '测试树表导出',   '1506', '5', '#',    '', '',  1, 0, 'F', '0', '0', 'demo:tree:export',              '#', 103, 1, sysdate(), null, null, '');

-- ----------------------------
-- 6、用户和角色关联表  用户N-1角色
-- ----------------------------
create table sys_user_role (
    user_id   bigint(20) not null comment '用户ID',
    role_id   bigint(20) not null comment '角色ID',
    primary key(user_id, role_id)
) engine=innodb comment = '用户和角色关联表';

-- ----------------------------
-- 初始化-用户和角色关联表数据
-- ----------------------------
insert into sys_user_role values ('1', '1');
insert into sys_user_role values ('3', '3');
insert into sys_user_role values ('4', '4');

-- ----------------------------
-- 7、角色和菜单关联表  角色1-N菜单
-- ----------------------------
create table sys_role_menu (
    role_id   bigint(20) not null comment '角色ID',
    menu_id   bigint(20) not null comment '菜单ID',
    primary key(role_id, menu_id)
) engine=innodb comment = '角色和菜单关联表';

-- ----------------------------
-- 初始化-角色和菜单关联表数据
-- ----------------------------
insert into sys_role_menu values ('3', '1');
insert into sys_role_menu values ('3', '5');
insert into sys_role_menu values ('3', '100');
insert into sys_role_menu values ('3', '101');
insert into sys_role_menu values ('3', '102');
insert into sys_role_menu values ('3', '103');
insert into sys_role_menu values ('3', '104');
insert into sys_role_menu values ('3', '105');
insert into sys_role_menu values ('3', '106');
insert into sys_role_menu values ('3', '107');
insert into sys_role_menu values ('3', '108');
insert into sys_role_menu values ('3', '118');
insert into sys_role_menu values ('3', '123');
insert into sys_role_menu values ('3', '131');
insert into sys_role_menu values ('3', '132');
insert into sys_role_menu values ('3', '133');
insert into sys_role_menu values ('3', '500');
insert into sys_role_menu values ('3', '501');
insert into sys_role_menu values ('3', '1001');
insert into sys_role_menu values ('3', '1002');
insert into sys_role_menu values ('3', '1003');
insert into sys_role_menu values ('3', '1004');
insert into sys_role_menu values ('3', '1005');
insert into sys_role_menu values ('3', '1006');
insert into sys_role_menu values ('3', '1007');
insert into sys_role_menu values ('3', '1008');
insert into sys_role_menu values ('3', '1009');
insert into sys_role_menu values ('3', '1010');
insert into sys_role_menu values ('3', '1011');
insert into sys_role_menu values ('3', '1012');
insert into sys_role_menu values ('3', '1013');
insert into sys_role_menu values ('3', '1014');
insert into sys_role_menu values ('3', '1015');
insert into sys_role_menu values ('3', '1016');
insert into sys_role_menu values ('3', '1017');
insert into sys_role_menu values ('3', '1018');
insert into sys_role_menu values ('3', '1019');
insert into sys_role_menu values ('3', '1020');
insert into sys_role_menu values ('3', '1021');
insert into sys_role_menu values ('3', '1022');
insert into sys_role_menu values ('3', '1023');
insert into sys_role_menu values ('3', '1024');
insert into sys_role_menu values ('3', '1025');
insert into sys_role_menu values ('3', '1026');
insert into sys_role_menu values ('3', '1027');
insert into sys_role_menu values ('3', '1028');
insert into sys_role_menu values ('3', '1029');
insert into sys_role_menu values ('3', '1030');
insert into sys_role_menu values ('3', '1031');
insert into sys_role_menu values ('3', '1032');
insert into sys_role_menu values ('3', '1033');
insert into sys_role_menu values ('3', '1034');
insert into sys_role_menu values ('3', '1035');
insert into sys_role_menu values ('3', '1036');
insert into sys_role_menu values ('3', '1037');
insert into sys_role_menu values ('3', '1038');
insert into sys_role_menu values ('3', '1039');
insert into sys_role_menu values ('3', '1040');
insert into sys_role_menu values ('3', '1041');
insert into sys_role_menu values ('3', '1042');
insert into sys_role_menu values ('3', '1043');
insert into sys_role_menu values ('3', '1044');
insert into sys_role_menu values ('3', '1045');
insert into sys_role_menu values ('3', '1050');
insert into sys_role_menu values ('3', '1061');
insert into sys_role_menu values ('3', '1062');
insert into sys_role_menu values ('3', '1063');
insert into sys_role_menu values ('3', '1064');
insert into sys_role_menu values ('3', '1065');
insert into sys_role_menu values ('3', '1500');
insert into sys_role_menu values ('3', '1501');
insert into sys_role_menu values ('3', '1502');
insert into sys_role_menu values ('3', '1503');
insert into sys_role_menu values ('3', '1504');
insert into sys_role_menu values ('3', '1505');
insert into sys_role_menu values ('3', '1506');
insert into sys_role_menu values ('3', '1507');
insert into sys_role_menu values ('3', '1508');
insert into sys_role_menu values ('3', '1509');
insert into sys_role_menu values ('3', '1510');
insert into sys_role_menu values ('3', '1511');
insert into sys_role_menu values ('3', '1600');
insert into sys_role_menu values ('3', '1601');
insert into sys_role_menu values ('3', '1602');
insert into sys_role_menu values ('3', '1603');
insert into sys_role_menu values ('3', '1620');
insert into sys_role_menu values ('3', '1621');
insert into sys_role_menu values ('3', '1622');
insert into sys_role_menu values ('3', '1623');
insert into sys_role_menu values ('4', '5');
insert into sys_role_menu values ('4', '1500');
insert into sys_role_menu values ('4', '1501');
insert into sys_role_menu values ('4', '1502');
insert into sys_role_menu values ('4', '1503');
insert into sys_role_menu values ('4', '1504');
insert into sys_role_menu values ('4', '1505');
insert into sys_role_menu values ('4', '1506');
insert into sys_role_menu values ('4', '1507');
insert into sys_role_menu values ('4', '1508');
insert into sys_role_menu values ('4', '1509');
insert into sys_role_menu values ('4', '1510');
insert into sys_role_menu values ('4', '1511');

-- ----------------------------
-- 8、角色和部门关联表  角色1-N部门
-- ----------------------------
create table sys_role_dept (
    role_id   bigint(20) not null comment '角色ID',
    dept_id   bigint(20) not null comment '部门ID',
    primary key(role_id, dept_id)
) engine=innodb comment = '角色和部门关联表';

-- ----------------------------
-- 9、用户与岗位关联表  用户1-N岗位
-- ----------------------------
create table sys_user_post
(
    user_id   bigint(20) not null comment '用户ID',
    post_id   bigint(20) not null comment '岗位ID',
    primary key (user_id, post_id)
) engine=innodb comment = '用户与岗位关联表';

-- ----------------------------
-- 初始化-用户与岗位关联表数据
-- ----------------------------
insert into sys_user_post values ('1', '1');
insert into sys_user_post values ('3', '2');
insert into sys_user_post values ('4', '4');

-- ----------------------------
-- 10、操作日志记录
-- ----------------------------
create table sys_oper_log (
    oper_id           bigint(20)      not null                   comment '日志主键',
    tenant_id         varchar(20)     default '000000'           comment '租户编号',
    title             varchar(50)     default ''                 comment '模块标题',
    business_type     int(2)          default 0                  comment '业务类型（0其它 1新增 2修改 3删除）',
    method            varchar(100)    default ''                 comment '方法名称',
    request_method    varchar(10)     default ''                 comment '请求方式',
    operator_type     int(1)          default 0                  comment '操作类别（0其它 1后台用户 2手机端用户）',
    oper_name         varchar(50)     default ''                 comment '操作人员',
    dept_name         varchar(50)     default ''                 comment '部门名称',
    oper_url          varchar(255)    default ''                 comment '请求URL',
    oper_ip           varchar(128)    default ''                 comment '主机地址',
    oper_location     varchar(255)    default ''                 comment '操作地点',
    oper_param        varchar(4000)   default ''                 comment '请求参数',
    json_result       varchar(4000)   default ''                 comment '返回参数',
    status            int(1)          default 0                  comment '操作状态（0正常 1异常）',
    error_msg         varchar(4000)   default ''                 comment '错误消息',
    oper_time         datetime                                   comment '操作时间',
    cost_time         bigint(20)      default 0                  comment '消耗时间',
    primary key (oper_id),
    key idx_sys_oper_log_bt (business_type),
    key idx_sys_oper_log_s  (status),
    key idx_sys_oper_log_ot (oper_time)
) engine=innodb comment = '操作日志记录';


-- ----------------------------
-- 11、字典类型表
-- ----------------------------
create table sys_dict_type
(
    dict_id          bigint(20)      not null                   comment '字典主键',
    tenant_id        varchar(20)     default '000000'           comment '租户编号',
    dict_name        varchar(100)    default ''                 comment '字典名称',
    dict_type        varchar(100)    default ''                 comment '字典类型',
    create_dept      bigint(20)      default null               comment '创建部门',
    create_by        bigint(20)      default null               comment '创建者',
    create_time      datetime                                   comment '创建时间',
    update_by        bigint(20)      default null               comment '更新者',
    update_time      datetime                                   comment '更新时间',
    remark           varchar(500)    default null               comment '备注',
    primary key (dict_id),
    unique (tenant_id, dict_type)
) engine=innodb comment = '字典类型表';

insert into sys_dict_type values(1, '000000', '用户性别', 'sys_user_sex',        103, 1, sysdate(), null, null, '用户性别列表');
insert into sys_dict_type values(2, '000000', '菜单状态', 'sys_show_hide',       103, 1, sysdate(), null, null, '菜单状态列表');
insert into sys_dict_type values(3, '000000', '系统开关', 'sys_normal_disable',  103, 1, sysdate(), null, null, '系统开关列表');
insert into sys_dict_type values(6, '000000', '系统是否', 'sys_yes_no',          103, 1, sysdate(), null, null, '系统是否列表');
insert into sys_dict_type values(7, '000000', '通知类型', 'sys_notice_type',     103, 1, sysdate(), null, null, '通知类型列表');
insert into sys_dict_type values(8, '000000', '通知状态', 'sys_notice_status',   103, 1, sysdate(), null, null, '通知状态列表');
insert into sys_dict_type values(9, '000000', '操作类型', 'sys_oper_type',       103, 1, sysdate(), null, null, '操作类型列表');
insert into sys_dict_type values(10, '000000', '系统状态', 'sys_common_status',  103, 1, sysdate(), null, null, '登录状态列表');
insert into sys_dict_type values(11, '000000', '授权类型', 'sys_grant_type',     103, 1, sysdate(), null, null, '认证授权类型');
insert into sys_dict_type values(12, '000000', '设备类型', 'sys_device_type',    103, 1, sysdate(), null, null, '客户端设备类型');


-- ----------------------------
-- 12、字典数据表
-- ----------------------------
create table sys_dict_data
(
    dict_code        bigint(20)      not null                   comment '字典编码',
    tenant_id        varchar(20)     default '000000'           comment '租户编号',
    dict_sort        int(4)          default 0                  comment '字典排序',
    dict_label       varchar(100)    default ''                 comment '字典标签',
    dict_value       varchar(100)    default ''                 comment '字典键值',
    dict_type        varchar(100)    default ''                 comment '字典类型',
    css_class        varchar(100)    default null               comment '样式属性（其他样式扩展）',
    list_class       varchar(100)    default null               comment '表格回显样式',
    is_default       char(1)         default 'N'                comment '是否默认（Y是 N否）',
    create_dept      bigint(20)      default null               comment '创建部门',
    create_by        bigint(20)      default null               comment '创建者',
    create_time      datetime                                   comment '创建时间',
    update_by        bigint(20)      default null               comment '更新者',
    update_time      datetime                                   comment '更新时间',
    remark           varchar(500)    default null               comment '备注',
    primary key (dict_code)
) engine=innodb comment = '字典数据表';

insert into sys_dict_data values(1, '000000', 1,  '男',       '0',       'sys_user_sex',        '',   '',        'Y', 103, 1, sysdate(), null, null, '性别男');
insert into sys_dict_data values(2, '000000', 2,  '女',       '1',       'sys_user_sex',        '',   '',        'N', 103, 1, sysdate(), null, null, '性别女');
insert into sys_dict_data values(3, '000000', 3,  '未知',     '2',       'sys_user_sex',        '',   '',        'N', 103, 1, sysdate(), null, null, '性别未知');
insert into sys_dict_data values(4, '000000', 1,  '显示',     '0',       'sys_show_hide',       '',   'primary', 'Y', 103, 1, sysdate(), null, null, '显示菜单');
insert into sys_dict_data values(5, '000000', 2,  '隐藏',     '1',       'sys_show_hide',       '',   'danger',  'N', 103, 1, sysdate(), null, null, '隐藏菜单');
insert into sys_dict_data values(6, '000000', 1,  '正常',     '0',       'sys_normal_disable',  '',   'primary', 'Y', 103, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(7, '000000', 2,  '停用',     '1',       'sys_normal_disable',  '',   'danger',  'N', 103, 1, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(12, '000000', 1,  '是',       'Y',       'sys_yes_no',          '',   'primary', 'Y', 103, 1, sysdate(), null, null, '系统默认是');
insert into sys_dict_data values(13, '000000', 2,  '否',       'N',       'sys_yes_no',          '',   'danger',  'N', 103, 1, sysdate(), null, null, '系统默认否');
insert into sys_dict_data values(14, '000000', 1,  '通知',     '1',       'sys_notice_type',     '',   'warning', 'Y', 103, 1, sysdate(), null, null, '通知');
insert into sys_dict_data values(15, '000000', 2,  '公告',     '2',       'sys_notice_type',     '',   'success', 'N', 103, 1, sysdate(), null, null, '公告');
insert into sys_dict_data values(16, '000000', 1,  '正常',     '0',       'sys_notice_status',   '',   'primary', 'Y', 103, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(17, '000000', 2,  '关闭',     '1',       'sys_notice_status',   '',   'danger',  'N', 103, 1, sysdate(), null, null, '关闭状态');
insert into sys_dict_data values(29, '000000', 99, '其他',     '0',       'sys_oper_type',       '',   'info',    'N', 103, 1, sysdate(), null, null, '其他操作');
insert into sys_dict_data values(18, '000000', 1,  '新增',     '1',       'sys_oper_type',       '',   'info',    'N', 103, 1, sysdate(), null, null, '新增操作');
insert into sys_dict_data values(19, '000000', 2,  '修改',     '2',       'sys_oper_type',       '',   'info',    'N', 103, 1, sysdate(), null, null, '修改操作');
insert into sys_dict_data values(20, '000000', 3,  '删除',     '3',       'sys_oper_type',       '',   'danger',  'N', 103, 1, sysdate(), null, null, '删除操作');
insert into sys_dict_data values(21, '000000', 4,  '授权',     '4',       'sys_oper_type',       '',   'primary', 'N', 103, 1, sysdate(), null, null, '授权操作');
insert into sys_dict_data values(22, '000000', 5,  '导出',     '5',       'sys_oper_type',       '',   'warning', 'N', 103, 1, sysdate(), null, null, '导出操作');
insert into sys_dict_data values(23, '000000', 6,  '导入',     '6',       'sys_oper_type',       '',   'warning', 'N', 103, 1, sysdate(), null, null, '导入操作');
insert into sys_dict_data values(24, '000000', 7,  '强退',     '7',       'sys_oper_type',       '',   'danger',  'N', 103, 1, sysdate(), null, null, '强退操作');
insert into sys_dict_data values(25, '000000', 8,  '生成代码', '8',       'sys_oper_type',       '',   'warning', 'N', 103, 1, sysdate(), null, null, '生成操作');
insert into sys_dict_data values(26, '000000', 9,  '清空数据', '9',       'sys_oper_type',       '',   'danger',  'N', 103, 1, sysdate(), null, null, '清空操作');
insert into sys_dict_data values(27, '000000', 1,  '成功',     '0',       'sys_common_status',   '',   'primary', 'N', 103, 1, sysdate(), null, null, '正常状态');
insert into sys_dict_data values(28, '000000', 2,  '失败',     '1',       'sys_common_status',   '',   'danger',  'N', 103, 1, sysdate(), null, null, '停用状态');
insert into sys_dict_data values(30, '000000', 0,  '密码认证', 'password',   'sys_grant_type',   'el-check-tag',   'default', 'N', 103, 1, sysdate(), null, null, '密码认证');
insert into sys_dict_data values(31, '000000', 0,  '短信认证', 'sms',        'sys_grant_type',   'el-check-tag',   'default', 'N', 103, 1, sysdate(), null, null, '短信认证');
insert into sys_dict_data values(32, '000000', 0,  '邮件认证', 'email',      'sys_grant_type',   'el-check-tag',   'default', 'N', 103, 1, sysdate(), null, null, '邮件认证');
insert into sys_dict_data values(33, '000000', 0,  '小程序认证', 'xcx',      'sys_grant_type',   'el-check-tag',   'default', 'N', 103, 1, sysdate(), null, null, '小程序认证');
insert into sys_dict_data values(34, '000000', 0,  '三方登录认证', 'social', 'sys_grant_type',   'el-check-tag',   'default', 'N', 103, 1, sysdate(), null, null, '三方登录认证');
insert into sys_dict_data values(35, '000000', 0,  'PC',    'pc',         'sys_device_type',     '',   'default', 'N', 103, 1, sysdate(), null, null, 'PC');
insert into sys_dict_data values(36, '000000', 0,  '安卓', 'android',     'sys_device_type',     '',   'default', 'N', 103, 1, sysdate(), null, null, '安卓');
insert into sys_dict_data values(37, '000000', 0,  'iOS', 'ios',          'sys_device_type',     '',   'default', 'N', 103, 1, sysdate(), null, null, 'iOS');
insert into sys_dict_data values(38, '000000', 0,  '小程序', 'xcx',       'sys_device_type',     '',   'default', 'N', 103, 1, sysdate(), null, null, '小程序');


-- ----------------------------
-- 13、参数配置表
-- ----------------------------
create table sys_config (
    config_id         bigint(20)      not null                   comment '参数主键',
    tenant_id         varchar(20)     default '000000'           comment '租户编号',
    config_name       varchar(100)    default ''                 comment '参数名称',
    config_key        varchar(100)    default ''                 comment '参数键名',
    config_value      varchar(500)    default ''                 comment '参数键值',
    config_type       char(1)         default 'N'                comment '系统内置（Y是 N否）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (config_id)
) engine=innodb comment = '参数配置表';

insert into sys_config values(1, '000000', '主框架页-默认皮肤样式名称',     'sys.index.skinName',            'skin-blue',     'Y', 103, 1, sysdate(), null, null, '蓝色 skin-blue、绿色 skin-green、紫色 skin-purple、红色 skin-red、黄色 skin-yellow' );
insert into sys_config values(2, '000000', '用户管理-账号初始密码',        'sys.user.initPassword',         '123456',        'Y', 103, 1, sysdate(), null, null, '初始化密码 123456' );
insert into sys_config values(3, '000000', '主框架页-侧边栏主题',          'sys.index.sideTheme',           'theme-dark',    'Y', 103, 1, sysdate(), null, null, '深色主题theme-dark，浅色主题theme-light' );
insert into sys_config values(5, '000000', '账号自助-是否开启用户注册功能',  'sys.account.registerUser',      'false',         'Y', 103, 1, sysdate(), null, null, '是否开启注册用户功能（true开启，false关闭）');
insert into sys_config values(11, '000000', 'OSS预览列表资源开关',         'sys.oss.previewListResource',   'true',          'Y', 103, 1, sysdate(), null, null, 'true:开启, false:关闭');


-- ----------------------------
-- 14、系统访问记录
-- ----------------------------
create table sys_logininfor (
    info_id        bigint(20)     not null                  comment '访问ID',
    tenant_id      varchar(20)    default '000000'          comment '租户编号',
    user_name      varchar(50)    default ''                comment '用户账号',
    client_key     varchar(32)    default ''                comment '客户端',
    device_type    varchar(32)    default ''                comment '设备类型',
    ipaddr         varchar(128)   default ''                comment '登录IP地址',
    login_location varchar(255)   default ''                comment '登录地点',
    browser        varchar(50)    default ''                comment '浏览器类型',
    os             varchar(50)    default ''                comment '操作系统',
    status         char(1)        default '0'               comment '登录状态（0成功 1失败）',
    msg            varchar(255)   default ''                comment '提示消息',
    login_time     datetime                                 comment '访问时间',
    primary key (info_id),
    key idx_sys_logininfor_s  (status),
    key idx_sys_logininfor_lt (login_time)
) engine=innodb comment = '系统访问记录';


-- ----------------------------
-- 17、通知公告表
-- ----------------------------
create table sys_notice (
    notice_id         bigint(20)      not null                   comment '公告ID',
    tenant_id         varchar(20)     default '000000'           comment '租户编号',
    notice_title      varchar(50)     not null                   comment '公告标题',
    notice_type       char(1)         not null                   comment '公告类型（1通知 2公告）',
    notice_content    longblob        default null               comment '公告内容',
    status            char(1)         default '0'                comment '公告状态（0正常 1关闭）',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(255)    default null               comment '备注',
    primary key (notice_id)
) engine=innodb comment = '通知公告表';

-- ----------------------------
-- 初始化-公告信息表数据
-- ----------------------------
insert into sys_notice values('1', '000000', '图灵软件工厂多租户平台 V2.6.0 发布通知', '2', '<p>平台已于 2026-12-05 发布 V2.6.0 版本，新增租户套餐管理与流程委托能力，详情见版本说明。</p>', '0', 103, 1, sysdate(), null, null, '管理员');
insert into sys_notice values('2', '000000', '关于平台例行维护的通知', '1', '<p>为保障系统稳定运行，平台每周六 00:00-04:00 进行例行维护，请提前安排相关工作。</p>', '0', 103, 1, sysdate(), null, null, '管理员');


-- ----------------------------
-- 18、代码生成业务表
-- ----------------------------
create table gen_table (
    table_id          bigint(20)      not null                   comment '编号',
    data_name         varchar(200)    default ''                 comment '数据源名称',
    table_name        varchar(200)    default ''                 comment '表名称',
    table_comment     varchar(500)    default ''                 comment '表描述',
    sub_table_name    varchar(64)     default null               comment '关联子表的表名',
    sub_table_fk_name varchar(64)     default null               comment '子表关联的外键名',
    class_name        varchar(100)    default ''                 comment '实体类名称',
    tpl_category      varchar(200)    default 'crud'             comment '使用的模板（crud单表操作 tree树表操作）',
    package_name      varchar(100)                               comment '生成包路径',
    module_name       varchar(30)                                comment '生成模块名',
    business_name     varchar(30)                                comment '生成业务名',
    function_name     varchar(50)                                comment '生成功能名',
    function_author   varchar(50)                                comment '生成功能作者',
    gen_type          char(1)         default '0'                comment '生成代码方式（0zip压缩包 1自定义路径）',
    gen_path          varchar(200)    default '/'                comment '生成路径（不填默认项目路径）',
    options           varchar(1000)                              comment '其它生成选项',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    remark            varchar(500)    default null               comment '备注',
    primary key (table_id)
) engine=innodb comment = '代码生成业务表';


-- ----------------------------
-- 19、代码生成业务表字段
-- ----------------------------
create table gen_table_column (
    column_id         bigint(20)      not null                   comment '编号',
    table_id          bigint(20)                                 comment '归属表编号',
    column_name       varchar(200)                               comment '列名称',
    column_comment    varchar(500)                               comment '列描述',
    column_type       varchar(100)                               comment '列类型',
    java_type         varchar(500)                               comment 'JAVA类型',
    java_field        varchar(200)                               comment 'JAVA字段名',
    is_pk             char(1)                                    comment '是否主键（1是）',
    is_increment      char(1)                                    comment '是否自增（1是）',
    is_required       char(1)                                    comment '是否必填（1是）',
    is_insert         char(1)                                    comment '是否为插入字段（1是）',
    is_edit           char(1)                                    comment '是否编辑字段（1是）',
    is_list           char(1)                                    comment '是否列表字段（1是）',
    is_query          char(1)                                    comment '是否查询字段（1是）',
    query_type        varchar(200)    default 'EQ'               comment '查询方式（等于、不等于、大于、小于、范围）',
    html_type         varchar(200)                               comment '显示类型（文本框、文本域、下拉框、复选框、单选框、日期控件）',
    dict_type         varchar(200)    default ''                 comment '字典类型',
    sort              int                                        comment '排序',
    create_dept       bigint(20)      default null               comment '创建部门',
    create_by         bigint(20)      default null               comment '创建者',
    create_time       datetime                                   comment '创建时间',
    update_by         bigint(20)      default null               comment '更新者',
    update_time       datetime                                   comment '更新时间',
    primary key (column_id)
) engine=innodb comment = '代码生成业务表字段';

-- ----------------------------
-- OSS对象存储表
-- ----------------------------
create table sys_oss (
    oss_id          bigint(20)   not null                   comment '对象存储主键',
    tenant_id       varchar(20)           default '000000'  comment '租户编号',
    file_name       varchar(255) not null default ''        comment '文件名',
    original_name   varchar(255) not null default ''        comment '原名',
    file_suffix     varchar(10)  not null default ''        comment '文件后缀名',
    url             varchar(500) not null                   comment 'URL地址',
    ext1            text                  default null      comment '扩展字段',
    create_dept     bigint(20)            default null      comment '创建部门',
    create_time     datetime              default null      comment '创建时间',
    create_by       bigint(20)            default null      comment '上传人',
    update_time     datetime              default null      comment '更新时间',
    update_by       bigint(20)            default null      comment '更新人',
    service         varchar(20)  not null default 'minio'   comment '服务商',
    primary key (oss_id)
) engine=innodb comment ='OSS对象存储表';

-- ----------------------------
-- OSS对象存储动态配置表
-- ----------------------------
create table sys_oss_config (
    oss_config_id   bigint(20)    not null                  comment '主键',
    tenant_id       varchar(20)             default '000000'comment '租户编号',
    config_key      varchar(20)   not null  default ''      comment '配置key',
    access_key      varchar(255)            default ''      comment 'accessKey',
    secret_key      varchar(255)            default ''      comment '秘钥',
    bucket_name     varchar(255)            default ''      comment '桶名称',
    prefix          varchar(255)            default ''      comment '前缀',
    endpoint        varchar(255)            default ''      comment '访问站点',
    domain          varchar(255)            default ''      comment '自定义域名',
    is_https        char(1)                 default 'N'     comment '是否https（Y=是,N=否）',
    region          varchar(255)            default ''      comment '域',
    access_policy   char(1)       not null  default '1'     comment '桶权限类型(0=private 1=public 2=custom)',
    status          char(1)                 default '1'     comment '是否默认（0=是,1=否）',
    ext1            varchar(255)            default ''      comment '扩展字段',
    create_dept     bigint(20)              default null    comment '创建部门',
    create_by       bigint(20)              default null    comment '创建者',
    create_time     datetime                default null    comment '创建时间',
    update_by       bigint(20)              default null    comment '更新者',
    update_time     datetime                default null    comment '更新时间',
    remark          varchar(500)            default null    comment '备注',
    primary key (oss_config_id)
) engine=innodb comment='对象存储配置表';

insert into sys_oss_config values (1, '000000', 'minio',  'ruoyi',            'ruoyi123',        'ruoyi',             '', '127.0.0.1:9000',                '','N', '',             '1' ,'0', '', 103, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (2, '000000', 'qiniu',  'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', 'ruoyi',             '', 's3-cn-north-1.qiniucs.com',     '','N', '',             '1' ,'1', '', 103, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (3, '000000', 'aliyun', 'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', 'ruoyi',             '', 'oss-cn-beijing.aliyuncs.com',   '','N', '',             '1' ,'1', '', 103, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (4, '000000', 'qcloud', 'XXXXXXXXXXXXXXX',  'XXXXXXXXXXXXXXX', 'ruoyi-1240000000',  '', 'cos.ap-beijing.myqcloud.com',   '','N', 'ap-beijing',   '1' ,'1', '', 103, 1, sysdate(), 1, sysdate(), null);
insert into sys_oss_config values (5, '000000', 'image',  'ruoyi',            'ruoyi123',        'ruoyi',             'image', '127.0.0.1:9000',           '','N', '',             '1' ,'1', '', 103, 1, sysdate(), 1, sysdate(), null);

-- ----------------------------
-- 系统授权表
-- ----------------------------
create table sys_client (
    id                  bigint(20)    not null            comment 'id',
    client_id           varchar(64)   default null        comment '客户端id',
    client_key          varchar(32)   default null        comment '客户端key',
    client_secret       varchar(255)  default null        comment '客户端秘钥',
    grant_type          varchar(255)  default null        comment '授权类型',
    device_type         varchar(32)   default null        comment '设备类型',
    active_timeout      int(11)       default 1800        comment 'token活跃超时时间',
    timeout             int(11)       default 604800      comment 'token固定超时',
    status              char(1)       default '0'         comment '状态（0正常 1停用）',
    del_flag            char(1)       default '0'         comment '删除标志（0代表存在 1代表删除）',
    create_dept         bigint(20)    default null        comment '创建部门',
    create_by           bigint(20)    default null        comment '创建者',
    create_time         datetime      default null        comment '创建时间',
    update_by           bigint(20)    default null        comment '更新者',
    update_time         datetime      default null        comment '更新时间',
    primary key (id)
) engine=innodb comment='系统授权表';

insert into sys_client values (1, 'e5cd7e4891bf95d1d19206ce24a7b32e', 'pc', 'pc123', 'password,social', 'pc', 1800, 604800, 0, 0, 103, 1, sysdate(), 1, sysdate());
insert into sys_client values (2, '428a8310cd442757ae699df5d894f051', 'app', 'app123', 'password,sms,social', 'android', 1800, 604800, 0, 0, 103, 1, sysdate(), 1, sysdate());


CREATE TABLE test_demo
(
    id          bigint(0)    NOT NULL COMMENT '主键',
    tenant_id   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    dept_id     bigint(0)    NULL DEFAULT NULL COMMENT '部门id',
    user_id     bigint(0)    NULL DEFAULT NULL COMMENT '用户id',
    order_num   int(0)       NULL DEFAULT 0 COMMENT '排序号',
    test_key    varchar(255) NULL DEFAULT NULL COMMENT 'key键',
    value       varchar(255) NULL DEFAULT NULL COMMENT '值',
    version     int(0)       NULL DEFAULT 0 COMMENT '版本',
    create_dept bigint(0)    NULL DEFAULT NULL COMMENT '创建部门',
    create_time datetime(0)  NULL DEFAULT NULL COMMENT '创建时间',
    create_by   bigint(0)    NULL DEFAULT NULL COMMENT '创建人',
    update_time datetime(0)  NULL DEFAULT NULL COMMENT '更新时间',
    update_by   bigint(0)    NULL DEFAULT NULL COMMENT '更新人',
    del_flag    int(0)       NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '测试单表';

CREATE TABLE test_tree
(
    id          bigint(0)    NOT NULL COMMENT '主键',
    tenant_id   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    parent_id   bigint(0)    NULL DEFAULT 0 COMMENT '父id',
    dept_id     bigint(0)    NULL DEFAULT NULL COMMENT '部门id',
    user_id     bigint(0)    NULL DEFAULT NULL COMMENT '用户id',
    tree_name   varchar(255) NULL DEFAULT NULL COMMENT '值',
    version     int(0)       NULL DEFAULT 0 COMMENT '版本',
    create_dept bigint(0)    NULL DEFAULT NULL COMMENT '创建部门',
    create_time datetime(0)  NULL DEFAULT NULL COMMENT '创建时间',
    create_by   bigint(0)    NULL DEFAULT NULL COMMENT '创建人',
    update_time datetime(0)  NULL DEFAULT NULL COMMENT '更新时间',
    update_by   bigint(0)    NULL DEFAULT NULL COMMENT '更新人',
    del_flag    int(0)       NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '测试树表';

-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入

-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入


-- ----------------------------
-- 测试菜单扩展：多条件搜索 / 主从表 / 复杂表单
-- ----------------------------
CREATE TABLE test_search
(
    id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    search_key  varchar(64)  NOT NULL COMMENT '事项编号',
    subject     varchar(128) NOT NULL COMMENT '事项主题',
    category    varchar(32)  NULL DEFAULT NULL COMMENT '事项类别',
    level       varchar(32)  NULL DEFAULT NULL COMMENT '优先级',
    status      char(1)      NULL DEFAULT '0' COMMENT '状态',
    source      varchar(32)  NULL DEFAULT NULL COMMENT '来源',
    region      varchar(32)  NULL DEFAULT NULL COMMENT '所属地区',
    dept_id     bigint       NULL DEFAULT NULL COMMENT '归属部门',
    user_id     bigint       NULL DEFAULT NULL COMMENT '负责人',
    amount      decimal(12, 2) NULL DEFAULT 0.00 COMMENT '金额',
    score       int          NULL DEFAULT 0 COMMENT '评分',
    urgent      char(1)      NULL DEFAULT '0' COMMENT '是否加急',
    tags        varchar(255) NULL DEFAULT NULL COMMENT '标签',
    create_dept bigint       NULL DEFAULT NULL COMMENT '创建部门',
    create_time datetime     NULL DEFAULT NULL COMMENT '创建时间',
    create_by   bigint       NULL DEFAULT NULL COMMENT '创建人',
    update_time datetime     NULL DEFAULT NULL COMMENT '更新时间',
    update_by   bigint       NULL DEFAULT NULL COMMENT '更新人',
    del_flag    int          NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_test_search_key (search_key)
) ENGINE = InnoDB COMMENT = '测试搜索';

CREATE TABLE test_order
(
    id           bigint         NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id    varchar(20)    NULL DEFAULT '000000' COMMENT '租户编号',
    order_no     varchar(32)    NOT NULL COMMENT '订单编号',
    title        varchar(128)   NOT NULL COMMENT '订单标题',
    supplier     varchar(128)   NULL DEFAULT NULL COMMENT '供应商',
    order_date   date           NULL DEFAULT NULL COMMENT '下单日期',
    status       char(1)        NULL DEFAULT '0' COMMENT '状态',
    total_amount decimal(12, 2) NULL DEFAULT 0.00 COMMENT '订单总额',
    remark       varchar(500)   NULL DEFAULT NULL COMMENT '备注',
    create_dept  bigint         NULL DEFAULT NULL COMMENT '创建部门',
    create_time  datetime       NULL DEFAULT NULL COMMENT '创建时间',
    create_by    bigint         NULL DEFAULT NULL COMMENT '创建人',
    update_time  datetime       NULL DEFAULT NULL COMMENT '更新时间',
    update_by    bigint         NULL DEFAULT NULL COMMENT '更新人',
    del_flag     int            NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE
) ENGINE = InnoDB COMMENT = '测试主从-订单';

CREATE TABLE test_order_item
(
    id           bigint         NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id    varchar(20)    NULL DEFAULT '000000' COMMENT '租户编号',
    order_id     bigint         NOT NULL COMMENT '订单id',
    product_name varchar(128)   NOT NULL COMMENT '产品名称',
    spec         varchar(64)    NULL DEFAULT NULL COMMENT '规格型号',
    quantity     int            NULL DEFAULT 0 COMMENT '数量',
    price        decimal(12, 2) NULL DEFAULT 0.00 COMMENT '单价',
    amount       decimal(12, 2) NULL DEFAULT 0.00 COMMENT '金额',
    sort         int            NULL DEFAULT 0 COMMENT '排序号',
    create_dept  bigint         NULL DEFAULT NULL COMMENT '创建部门',
    create_time  datetime       NULL DEFAULT NULL COMMENT '创建时间',
    create_by    bigint         NULL DEFAULT NULL COMMENT '创建人',
    update_time  datetime       NULL DEFAULT NULL COMMENT '更新时间',
    update_by    bigint         NULL DEFAULT NULL COMMENT '更新人',
    del_flag     int            NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_test_order_item_order (order_id)
) ENGINE = InnoDB COMMENT = '测试主从-订单明细';

CREATE TABLE test_contract
(
    id                   bigint         NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id            varchar(20)    NULL DEFAULT '000000' COMMENT '租户编号',
    contract_no          varchar(32)    NOT NULL COMMENT '合同编号',
    contract_name        varchar(128)   NOT NULL COMMENT '合同名称',
    contract_type        varchar(32)    NULL DEFAULT NULL COMMENT '合同类型',
    contract_status      char(1)        NULL DEFAULT '0' COMMENT '合同状态',
    sign_date            date           NULL DEFAULT NULL COMMENT '签订日期',
    effective_date       date           NULL DEFAULT NULL COMMENT '生效日期',
    expire_date          date           NULL DEFAULT NULL COMMENT '到期日期',
    sign_dept_id         bigint         NULL DEFAULT NULL COMMENT '签约部门',
    signer_user_id       bigint         NULL DEFAULT NULL COMMENT '签约人',
    contact_phone        varchar(20)    NULL DEFAULT NULL COMMENT '联系电话',
    partner_name         varchar(128)   NULL DEFAULT NULL COMMENT '对方单位',
    partner_contact      varchar(64)    NULL DEFAULT NULL COMMENT '对方联系人',
    partner_phone        varchar(20)    NULL DEFAULT NULL COMMENT '对方电话',
    contract_source      varchar(32)    NULL DEFAULT NULL COMMENT '合同来源',
    amount               decimal(14, 2) NULL DEFAULT 0.00 COMMENT '合同金额',
    tax_rate             decimal(5, 2)  NULL DEFAULT 0.00 COMMENT '税率(%)',
    tax_amount           decimal(14, 2) NULL DEFAULT 0.00 COMMENT '含税金额',
    payment_method       varchar(32)    NULL DEFAULT NULL COMMENT '付款方式',
    payment_cycle        varchar(32)    NULL DEFAULT NULL COMMENT '付款周期',
    first_payment_ratio  decimal(5, 2)  NULL DEFAULT 0.00 COMMENT '首付款比例(%)',
    warranty_ratio       decimal(5, 2)  NULL DEFAULT 0.00 COMMENT '质保金比例(%)',
    invoice_type         varchar(32)    NULL DEFAULT NULL COMMENT '发票类型',
    perform_status       char(1)        NULL DEFAULT '0' COMMENT '履约状态',
    perform_user_id      bigint         NULL DEFAULT NULL COMMENT '履约负责人',
    project_name         varchar(128)   NULL DEFAULT NULL COMMENT '关联项目',
    accept_method        varchar(32)    NULL DEFAULT NULL COMMENT '验收方式',
    risk_level           char(1)        NULL DEFAULT '0' COMMENT '风险等级',
    archive_no           varchar(64)    NULL DEFAULT NULL COMMENT '归档编号',
    archive_date         date           NULL DEFAULT NULL COMMENT '归档日期',
    renew_flag           char(1)        NULL DEFAULT '0' COMMENT '是否续签',
    renew_remind_date    date           NULL DEFAULT NULL COMMENT '续签提醒日期',
    attachment_desc      varchar(255)   NULL DEFAULT NULL COMMENT '附件说明',
    remark               varchar(500)   NULL DEFAULT NULL COMMENT '备注',
    create_dept          bigint         NULL DEFAULT NULL COMMENT '创建部门',
    create_time          datetime       NULL DEFAULT NULL COMMENT '创建时间',
    create_by            bigint         NULL DEFAULT NULL COMMENT '创建人',
    update_time          datetime       NULL DEFAULT NULL COMMENT '更新时间',
    update_by            bigint         NULL DEFAULT NULL COMMENT '更新人',
    del_flag             int            NULL DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id) USING BTREE,
    KEY idx_test_contract_no (contract_no)
) ENGINE = InnoDB COMMENT = '测试复杂表单-合同';

-- 测试搜索种子数据
-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入

-- 测试主从种子数据(订单)
-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入

-- 测试主从种子数据(订单明细)
-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入

-- 测试复杂表单种子数据(合同)
-- [基础数据库] 演示/业务数据仅在 全量数据库(full/) 中, 此处不导入

-- ============================================================
-- SnailJob 调度平台表与配置（两库共用）
-- ============================================================

SET NAMES utf8mb4;

CREATE TABLE `sj_namespace`
(
    `id`          bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        varchar(64)         NOT NULL COMMENT '名称',
    `unique_id`   varchar(64)         NOT NULL COMMENT '唯一id',
    `description` varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `deleted`     tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`   datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`   datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_name` (`name`),
    UNIQUE KEY `uk_unique_id` (`unique_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='命名空间';

INSERT INTO `sj_namespace` VALUES (1, 'Development', 'dev', '', 0, now(), now());
INSERT INTO `sj_namespace` VALUES (2, 'Production', 'prod', '', 0, now(), now());

CREATE TABLE `sj_group_config`
(
    `id`                bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`      varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`        varchar(64)         NOT NULL DEFAULT '' COMMENT '组名称',
    `description`       varchar(256)        NOT NULL DEFAULT '' COMMENT '组描述',
    `token`             varchar(64)         NOT NULL DEFAULT 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT' COMMENT 'token',
    `group_status`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '组状态 0、未启用 1、启用',
    `version`           int(11)             NOT NULL COMMENT '版本号',
    `group_partition`   int(11)             NOT NULL COMMENT '分区',
    `id_generator_mode` tinyint(4)          NOT NULL DEFAULT 1 COMMENT '唯一id生成模式 默认号段模式',
    `init_scene`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '是否初始化场景 0:否 1:是',
    `create_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='组配置';

INSERT INTO `sj_group_config` VALUES (1, 'dev', 'ruoyi_group', '', 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT', 1, 1, 0, 1, 1,  now(), now());
INSERT INTO `sj_group_config` VALUES (2, 'prod', 'ruoyi_group', '', 'SJ_cKqBTPzCsWA3VyuCfFoccmuIEGXjr5KT', 1, 1, 0, 1, 1,  now(), now());

CREATE TABLE `sj_notify_config`
(
    `id`                     bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`           varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`             varchar(64)         NOT NULL COMMENT '组名称',
    `notify_name`            varchar(64)         NOT NULL DEFAULT '' COMMENT '通知名称',
    `system_task_type`       tinyint(4)          NOT NULL DEFAULT 3 COMMENT '任务类型 1. 重试任务 2. 重试回调 3、JOB任务 4、WORKFLOW任务',
    `notify_status`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知状态 0、未启用 1、启用',
    `recipient_ids`          varchar(128)        NOT NULL COMMENT '接收人id列表',
    `notify_threshold`       int(11)             NOT NULL DEFAULT 0 COMMENT '通知阈值',
    `notify_scene`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知场景',
    `rate_limiter_status`    tinyint(4)          NOT NULL DEFAULT 0 COMMENT '限流状态 0、未启用 1、启用',
    `rate_limiter_threshold` int(11)             NOT NULL DEFAULT 0 COMMENT '每秒限流阈值',
    `description`            varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`              datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`              datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='通知配置';

CREATE TABLE `sj_notify_recipient`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `recipient_name`   varchar(64)         NOT NULL COMMENT '接收人名称',
    `notify_type`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '通知类型 1、钉钉 2、邮件 3、企业微信 4 飞书 5 webhook',
    `notify_attribute` varchar(512)        NOT NULL COMMENT '配置属性',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id` (`namespace_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='告警通知接收人';

CREATE TABLE `sj_retry_dead_letter`
(
    `id`              bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`    varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`      varchar(64)         NOT NULL COMMENT '组名称',
    `group_id`        bigint(20)          NOT NULL COMMENT '组Id',
    `scene_name`      varchar(64)         NOT NULL COMMENT '场景名称',
    `scene_id`        bigint(20)          NOT NULL COMMENT '场景ID',
    `idempotent_id`   varchar(64)         NOT NULL COMMENT '幂等id',
    `biz_no`          varchar(64)         NOT NULL DEFAULT '' COMMENT '业务编号',
    `executor_name`   varchar(512)        NOT NULL DEFAULT '' COMMENT '执行器名称',
    -- jackson 兼容历史数据 预计1.8.0默认改为fury
    `serializer_name` varchar(32)         NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
    `args_str`        text                NOT NULL COMMENT '执行方法参数',
    `ext_attrs`       text                NOT NULL COMMENT '扩展字段',
    `create_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`),
    KEY `idx_idempotent_id` (`idempotent_id`),
    KEY `idx_biz_no` (`biz_no`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='死信队列表';

CREATE TABLE `sj_retry`
(
    `id`              bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`    varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`      varchar(64)         NOT NULL COMMENT '组名称',
    `group_id`        bigint(20)          NOT NULL COMMENT '组Id',
    `scene_name`      varchar(64)         NOT NULL COMMENT '场景名称',
    `scene_id`        bigint(20)          NOT NULL COMMENT '场景ID',
    `idempotent_id`   varchar(64)         NOT NULL COMMENT '幂等id',
    `biz_no`          varchar(64)         NOT NULL DEFAULT '' COMMENT '业务编号',
    `executor_name`   varchar(512)        NOT NULL DEFAULT '' COMMENT '执行器名称',
    `args_str`        text                NOT NULL COMMENT '执行方法参数',
    `ext_attrs`       text                NOT NULL COMMENT '扩展字段',
    -- jackson 兼容历史数据 预计1.8.0默认改为fury
    `serializer_name` varchar(32)         NOT NULL DEFAULT 'jackson' COMMENT '执行方法参数序列化器名称',
    `next_trigger_at` bigint(13)          NOT NULL COMMENT '下次触发时间',
    `retry_count`     int(11)             NOT NULL DEFAULT 0 COMMENT '重试次数',
    `retry_status`    tinyint(4)          NOT NULL DEFAULT 0 COMMENT '重试状态 0、重试中 1、成功 2、最大重试次数',
    `task_type`       tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、重试数据 2、回调数据',
    `bucket_index`    int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `parent_id`       bigint(20)          NOT NULL DEFAULT 0 COMMENT '父节点id',
    `deleted`         bigint(20)          NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `create_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`       datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_biz_no` (`biz_no`),
    KEY `idx_idempotent_id` (`idempotent_id`),
    KEY `idx_retry_status_bucket_index` (`retry_status`, `bucket_index`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_create_dt` (`create_dt`),
    UNIQUE KEY `uk_scene_tasktype_idempotentid_deleted` (`scene_id`, `task_type`, `idempotent_id`, `deleted`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='重试信息表';

CREATE TABLE `sj_retry_task`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `scene_name`       varchar(64)         NOT NULL COMMENT '场景名称',
    `retry_id`         bigint(20)          NOT NULL COMMENT '重试信息Id',
    `ext_attrs`        text                NOT NULL COMMENT '扩展字段',
    `task_status`      tinyint(4)          NOT NULL DEFAULT 1 COMMENT '重试状态',
    `task_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、重试数据 2、回调数据',
    `operation_reason` tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `client_info`      varchar(128)        DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`),
    KEY `task_status` (`task_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_retry_id` (`retry_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='重试任务表';

CREATE TABLE `sj_retry_task_log_message`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `retry_id`      bigint(20)          NOT NULL COMMENT '重试信息Id',
    `retry_task_id` bigint(20)          NOT NULL COMMENT '重试任务Id',
    `message`       longtext            NOT NULL COMMENT '异常信息',
    `log_num`       int(11)             NOT NULL DEFAULT 1 COMMENT '日志数量',
    `real_time`     bigint(13)          NOT NULL DEFAULT 0 COMMENT '上报时间',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_retry_task_id` (`namespace_id`, `group_name`, `retry_task_id`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务调度日志信息记录表';

CREATE TABLE `sj_retry_scene_config`
(
    `id`                  bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`        varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `scene_name`          varchar(64)         NOT NULL COMMENT '场景名称',
    `group_name`          varchar(64)         NOT NULL COMMENT '组名称',
    `scene_status`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '组状态 0、未启用 1、启用',
    `max_retry_count`     int(11)             NOT NULL DEFAULT 5 COMMENT '最大重试次数',
    `back_off`            tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
    `trigger_interval`    varchar(16)         NOT NULL DEFAULT '' COMMENT '间隔时长',
    `notify_ids`          varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `deadline_request`    bigint(20) unsigned NOT NULL DEFAULT 60000 COMMENT 'Deadline Request 调用链超时 单位毫秒',
    `executor_timeout`    int(11) unsigned    NOT NULL DEFAULT 5 COMMENT '任务执行超时时间，单位秒',
    `route_key`           tinyint(4)          NOT NULL DEFAULT 4 COMMENT '路由策略',
    `block_strategy`      tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
    `cb_status`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '回调状态 0、不开启 1、开启',
    `cb_trigger_type`     tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、默认等级 2、固定间隔时间 3、CRON 表达式',
    `cb_max_count`        int(11)             NOT NULL DEFAULT 16 COMMENT '回调的最大执行次数',
    `cb_trigger_interval` varchar(16)         NOT NULL DEFAULT '' COMMENT '回调的最大执行次数',
    `owner_id`            bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `labels`              varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `description`         varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `create_dt`           datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`           datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name_scene_name` (`namespace_id`, `group_name`, `scene_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='场景配置';

CREATE TABLE `sj_server_node`
(
    `id`           bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id` varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`   varchar(64)         NOT NULL COMMENT '组名称',
    `host_id`      varchar(64)         NOT NULL COMMENT '主机id',
    `host_ip`      varchar(64)         NOT NULL COMMENT '机器ip',
    `host_port`    int(16)             NOT NULL COMMENT '机器端口',
    `expire_at`    datetime            NOT NULL COMMENT '过期时间',
    `node_type`    tinyint(4)          NOT NULL COMMENT '节点类型 1、客户端 2、是服务端',
    `ext_attrs`    varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `labels`       varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `create_dt`    datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`    datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_expire_at_node_type` (`expire_at`, `node_type`),
    UNIQUE KEY `uk_host_id_host_ip` (`host_id`, `host_ip`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='服务器节点';

CREATE TABLE `sj_distributed_lock`
(
    `name`       varchar(64)         NOT NULL COMMENT '锁名称',
    `lock_until` timestamp(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '锁定时长',
    `locked_at`  timestamp(3)        NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '锁定时间',
    `locked_by`  varchar(255)        NOT NULL COMMENT '锁定者',
    `create_dt`  datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`  datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='锁定表';

CREATE TABLE `sj_system_user`
(
    `id`        bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`  varchar(64)         NOT NULL COMMENT '账号',
    `password`  varchar(128)        NOT NULL COMMENT '密码',
    `role`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '角色：1-普通用户、2-管理员',
    `create_dt` datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt` datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`) USING BTREE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统用户表';

-- pwd: admin
INSERT INTO `sj_system_user` (username, password, role)
VALUES ('admin', '465c194afb65670f38322df087f0a9bb225cc257e43eb4ac5a0c98ef5b3173ac', 2);

CREATE TABLE `sj_system_user_permission`
(
    `id`             bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `group_name`     varchar(64)         NOT NULL COMMENT '组名称',
    `namespace_id`   varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `system_user_id` bigint(20)          NOT NULL COMMENT '系统用户id',
    `create_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_namespace_id_group_name_system_user_id` (`namespace_id`, `group_name`, `system_user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统用户权限表';

-- 分布式调度DDL
CREATE TABLE `sj_job`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `biz_id`           varchar(64)         NOT NULL COMMENT '业务ID',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `job_name`         varchar(64)         NOT NULL COMMENT '名称',
    `args_str`         text                         DEFAULT NULL COMMENT '执行方法参数',
    `args_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '参数类型 ',
    `next_trigger_at`  bigint(13)          NOT NULL COMMENT '下次触发时间',
    `job_status`       tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务状态 0、关闭、1、开启',
    `task_type`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '任务类型 1、集群 2、广播 3、切片',
    `route_key`        tinyint(4)          NOT NULL DEFAULT 4 COMMENT '路由策略',
    `executor_type`    tinyint(4)          NOT NULL DEFAULT 1 COMMENT '执行器类型',
    `executor_info`    varchar(255)                 DEFAULT NULL COMMENT '执行器名称',
    `trigger_type`     tinyint(4)          NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
    `trigger_interval` varchar(255)        NOT NULL COMMENT '间隔时长',
    `block_strategy`   tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行 4、恢复',
    `executor_timeout` int(11)             NOT NULL DEFAULT 0 COMMENT '任务执行超时时间，单位秒',
    `max_retry_times`  int(11)             NOT NULL DEFAULT 0 COMMENT '最大重试次数',
    `parallel_num`     int(11)             NOT NULL DEFAULT 1 COMMENT '并行数',
    `retry_interval`   int(11)             NOT NULL DEFAULT 0 COMMENT '重试间隔(s)',
    `bucket_index`     int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `resident`         tinyint(4)          NOT NULL DEFAULT 0 COMMENT '是否是常驻任务',
    `notify_ids`       varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `owner_id`         bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `labels`           varchar(512)        NULL     DEFAULT '' COMMENT '标签',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `ext_attrs`        varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_job_status_bucket_index` (`job_status`, `bucket_index`),
    KEY `idx_create_dt` (`create_dt`),
    UNIQUE KEY `uk_sj_job_01` (`namespace_id`, `biz_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务信息';

-- [基础数据库] 演示任务数据仅在 全量数据库(full/) 中, 此处不导入

CREATE TABLE `sj_job_log_message`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`        bigint(20)          NOT NULL COMMENT '任务信息id',
    `task_batch_id` bigint(20)          NOT NULL COMMENT '任务批次id',
    `task_id`       bigint(20)          NOT NULL COMMENT '调度任务id',
    `message`       longtext            NOT NULL COMMENT '调度信息',
    `log_num`       int(11)             NOT NULL DEFAULT 1 COMMENT '日志数量',
    `real_time`     bigint(13)          NOT NULL DEFAULT 0 COMMENT '上报时间',
    `ext_attrs`     varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_batch_id_task_id` (`task_batch_id`, `task_id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='调度日志';

CREATE TABLE `sj_job_task`
(
    `id`             bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`   varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`     varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`         bigint(20)          NOT NULL COMMENT '任务信息id',
    `task_batch_id`  bigint(20)          NOT NULL COMMENT '调度任务id',
    `parent_id`      bigint(20)          NOT NULL DEFAULT 0 COMMENT '父执行器id',
    `task_status`    tinyint             NOT NULL DEFAULT 0 COMMENT '执行的状态 0、失败 1、成功',
    `retry_count`    int(11)             NOT NULL DEFAULT 0 COMMENT '重试次数',
    `mr_stage`       tinyint                      DEFAULT NULL COMMENT '动态分片所处阶段 1:map 2:reduce 3:mergeReduce',
    `leaf`           tinyint             NOT NULL DEFAULT '1' COMMENT '叶子节点',
    `task_name`      varchar(255)        NOT NULL DEFAULT '' COMMENT '任务名称',
    `client_info`    varchar(128)                 DEFAULT NULL COMMENT '客户端地址 clientId#ip:port',
    `wf_context`     text                         DEFAULT NULL COMMENT '工作流全局上下文',
    `result_message` text                NOT NULL COMMENT '执行结果',
    `args_str`       text                         DEFAULT NULL COMMENT '执行方法参数',
    `args_type`      tinyint             NOT NULL DEFAULT 1 COMMENT '参数类型 ',
    `ext_attrs`      varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `create_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`      datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_batch_id_task_status` (`task_batch_id`, `task_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务实例';

CREATE TABLE `sj_job_task_batch`
(
    `id`                      bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`            varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`              varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`                  bigint(20)          NOT NULL COMMENT '任务id',
    `workflow_node_id`        bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流节点id',
    `parent_workflow_node_id` bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流任务父批次id',
    `workflow_task_batch_id`  bigint(20)          NOT NULL DEFAULT 0 COMMENT '工作流任务批次id',
    `task_batch_status`       tinyint(4)          NOT NULL DEFAULT 0 COMMENT '任务批次状态 0、失败 1、成功',
    `operation_reason`        tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `execution_at`            bigint(13)          NOT NULL DEFAULT 0 COMMENT '任务执行时间',
    `system_task_type`        tinyint(4)          NOT NULL DEFAULT 3 COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
    `parent_id`               varchar(64)         NOT NULL DEFAULT '' COMMENT '父节点',
    `ext_attrs`               varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`                 tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`               datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`               datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_job_id_task_batch_status` (`job_id`, `task_batch_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_workflow_task_batch_id_workflow_node_id` (`workflow_task_batch_id`, `workflow_node_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务批次';

CREATE TABLE `sj_job_summary`
(
    `id`               bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`     VARCHAR(64)     NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`       VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '组名称',
    `business_id`      bigint          NOT NULL COMMENT '业务id (job_id或workflow_id)',
    `system_task_type` tinyint(4)      NOT NULL DEFAULT 3 COMMENT '任务类型 3、JOB任务 4、WORKFLOW任务',
    `trigger_at`       datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
    `success_num`      int             NOT NULL DEFAULT 0 COMMENT '执行成功-日志数量',
    `fail_num`         int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `fail_reason`      varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `stop_num`         int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `stop_reason`      varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `cancel_num`       int             NOT NULL DEFAULT 0 COMMENT '执行失败-日志数量',
    `cancel_reason`    varchar(512)    NOT NULL DEFAULT '' COMMENT '失败原因',
    `create_dt`        datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name_business_id` (`namespace_id`, `group_name`, business_id),
    UNIQUE KEY `uk_trigger_at_system_task_type_business_id` (`trigger_at`, `system_task_type`, `business_id`) USING BTREE
) ENGINE = InnoDB
  AUTO_INCREMENT = 1
  DEFAULT CHARSET = utf8mb4 COMMENT ='DashBoard_Job';

CREATE TABLE `sj_retry_summary`
(
    `id`            bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  VARCHAR(64)     NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '组名称',
    `scene_name`    VARCHAR(64)     NOT NULL DEFAULT '' COMMENT '场景名称',
    `trigger_at`    datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '统计时间',
    `running_num`   int             NOT NULL DEFAULT 0 COMMENT '重试中-日志数量',
    `finish_num`    int             NOT NULL DEFAULT 0 COMMENT '重试完成-日志数量',
    `max_count_num` int             NOT NULL DEFAULT 0 COMMENT '重试到达最大次数-日志数量',
    `suspend_num`   int             NOT NULL DEFAULT 0 COMMENT '暂停重试-日志数量',
    `create_dt`     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`     datetime        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_trigger_at` (`trigger_at`),
    UNIQUE KEY `uk_scene_name_trigger_at` (`namespace_id`, `group_name`, `scene_name`, `trigger_at`) USING BTREE
) ENGINE = InnoDB
  AUTO_INCREMENT = 1
  DEFAULT CHARSET = utf8mb4 COMMENT ='DashBoard_Retry';

CREATE TABLE `sj_workflow`
(
    `id`               bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `workflow_name`    varchar(64)         NOT NULL COMMENT '工作流名称',
    `namespace_id`     varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `biz_id`           varchar(64)         NOT NULL COMMENT '业务ID',
    `group_name`       varchar(64)         NOT NULL COMMENT '组名称',
    `workflow_status`  tinyint(4)          NOT NULL DEFAULT 1 COMMENT '工作流状态 0、关闭、1、开启',
    `trigger_type`     tinyint(4)          NOT NULL COMMENT '触发类型 1.CRON 表达式 2. 固定时间',
    `trigger_interval` varchar(255)        NOT NULL COMMENT '间隔时长',
    `next_trigger_at`  bigint              NOT NULL COMMENT '下次触发时间',
    `block_strategy`   tinyint(4)          NOT NULL DEFAULT 1 COMMENT '阻塞策略 1、丢弃 2、覆盖 3、并行',
    `executor_timeout` int(11)             NOT NULL DEFAULT 0 COMMENT '任务执行超时时间，单位秒',
    `description`      varchar(256)        NOT NULL DEFAULT '' COMMENT '描述',
    `flow_info`        text                         DEFAULT NULL COMMENT '流程信息',
    `wf_context`       text                         DEFAULT NULL COMMENT '上下文',
    `notify_ids`       varchar(128)        NOT NULL DEFAULT '' COMMENT '通知告警场景配置id列表',
    `bucket_index`     int(11)             NOT NULL DEFAULT 0 COMMENT 'bucket',
    `version`          int(11)             NOT NULL COMMENT '版本号',
    `owner_id`         bigint(20)          NULL     DEFAULT NULL COMMENT '负责人id',
    `ext_attrs`        varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`          tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`        datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    UNIQUE KEY `uk_sj_workflow_01` (`namespace_id`, `biz_id`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流';

CREATE TABLE `sj_workflow_node`
(
    `id`                   bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`         varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `node_name`            varchar(64)         NOT NULL COMMENT '节点名称',
    `group_name`           varchar(64)         NOT NULL COMMENT '组名称',
    `job_id`               bigint(20)          NOT NULL COMMENT '任务信息id',
    `workflow_id`          bigint(20)          NOT NULL COMMENT '工作流ID',
    `node_type`            tinyint(4)          NOT NULL DEFAULT 1 COMMENT '1、任务节点 2、条件节点',
    `expression_type`      tinyint(4)          NOT NULL DEFAULT 0 COMMENT '1、SpEl、2、Aviator 3、QL',
    `fail_strategy`        tinyint(4)          NOT NULL DEFAULT 1 COMMENT '失败策略 1、跳过 2、阻塞',
    `workflow_node_status` tinyint(4)          NOT NULL DEFAULT 1 COMMENT '工作流节点状态 0、关闭、1、开启',
    `priority_level`       int(11)             NOT NULL DEFAULT 1 COMMENT '优先级',
    `node_info`            text                         DEFAULT NULL COMMENT '节点信息 ',
    `version`              int(11)             NOT NULL COMMENT '版本号',
    `ext_attrs`            varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `deleted`              tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`            datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`            datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流节点';

CREATE TABLE `sj_workflow_task_batch`
(
    `id`                bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`      varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`        varchar(64)         NOT NULL COMMENT '组名称',
    `workflow_id`       bigint(20)          NOT NULL COMMENT '工作流任务id',
    `task_batch_status` tinyint(4)          NOT NULL DEFAULT 0 COMMENT '任务批次状态 0、失败 1、成功',
    `operation_reason`  tinyint(4)          NOT NULL DEFAULT 0 COMMENT '操作原因',
    `flow_info`         text                         DEFAULT NULL COMMENT '流程信息',
    `wf_context`        text                         DEFAULT NULL COMMENT '全局上下文',
    `execution_at`      bigint(13)          NOT NULL DEFAULT 0 COMMENT '任务执行时间',
    `ext_attrs`         varchar(256)        NULL     DEFAULT '' COMMENT '扩展字段',
    `version`           int(11)             NOT NULL DEFAULT 1 COMMENT '版本号',
    `deleted`           tinyint(4)          NOT NULL DEFAULT 0 COMMENT '逻辑删除 1、删除',
    `create_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`         datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_job_id_task_batch_status` (`workflow_id`, `task_batch_status`),
    KEY `idx_create_dt` (`create_dt`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='工作流批次';

CREATE TABLE `sj_job_executor`
(
    `id`            bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `namespace_id`  varchar(64)         NOT NULL DEFAULT '764d604ec6fc45f68cd92514c40e9e1a' COMMENT '命名空间id',
    `group_name`    varchar(64)         NOT NULL COMMENT '组名称',
    `executor_info` varchar(256)        NOT NULL COMMENT '任务执行器名称',
    `executor_type` varchar(3)          NOT NULL COMMENT '1:java 2:python 3:go',
    `create_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_dt`     datetime            NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_namespace_id_group_name` (`namespace_id`, `group_name`),
    KEY `idx_create_dt` (`create_dt`)
) ENGINE = InnoDB
  AUTO_INCREMENT = 0
  DEFAULT CHARSET = utf8mb4 COMMENT ='任务执行器信息';

-- ============================================================
-- 定制菜单与授权（两库共用）
-- ============================================================

-- ----------------------------
-- 图灵软件工厂多租户平台 - 定制菜单（基于 RuoYi-Vue-Plus 5.6.2 表结构）
-- 已并入 base/ 与 full/ 主脚本末尾, 无需单独导入
-- ----------------------------

-- 1. 工作台首页（路径 /home，组件 dashboard/workspace/index，排在最前）
insert into sys_menu values('7', '工作台', '0', '-1', 'home', 'dashboard/workspace/index', '', 1, 0, 'C', '0', '0', '', 'dashboard', 103, 1, sysdate(), null, null, '工作台首页');

-- 2. 移除已废弃的隐藏路由菜单：
--    130 分配用户（改为角色管理页内弹窗，见 views/system/role/index.vue）
--    131 分配角色（改为用户管理页内弹窗，见 views/system/user/index.vue）
--    132 字典数据（字典数据在字典管理弹窗内维护，无独立页面）
delete from sys_role_menu where menu_id in (130, 131, 132);
delete from sys_menu where menu_id in (130, 131, 132);

-- 3. 缓存列表隐藏路由（缓存监控页「缓存列表」按钮跳转 /monitor/cacheList）
insert into sys_menu
select '114', '缓存列表', '2', '4', 'cacheList', 'monitor/cache/list', '', '1', '0', 'C', '0', '0', 'monitor:cache:list', 'redis-list', 103, 1, sysdate(), null, null, '缓存列表菜单'
from dual where not exists (select 1 from sys_menu where menu_id = 114);
insert ignore into sys_role_menu select role_id, 114 from sys_role_menu where menu_id = 113;

-- 4. 测试菜单扩展(多复杂度场景演示)
update sys_menu set icon = 'test-flask' where menu_id = 5;
update sys_menu set icon = 'test-table', order_num = 1 where menu_id = 1500;
update sys_menu set icon = 'test-tree', order_num = 2 where menu_id = 1506;

-- 测试搜索(多查询条件场景)
insert ignore into sys_menu values ('1520', '测试搜索', '5', '3', 'search', 'demo/search/index', '', 1, 0, 'C', '0', '0', 'demo:search:list', 'test-search', 103, 1, sysdate(), null, null, '多查询条件测试页');
insert ignore into sys_menu values ('1521', '测试搜索查询', '1520', '1', '#', '', '', 1, 0, 'F', '0', '0', 'demo:search:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1522', '测试搜索新增', '1520', '2', '#', '', '', 1, 0, 'F', '0', '0', 'demo:search:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1523', '测试搜索修改', '1520', '3', '#', '', '', 1, 0, 'F', '0', '0', 'demo:search:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1524', '测试搜索删除', '1520', '4', '#', '', '', 1, 0, 'F', '0', '0', 'demo:search:remove', '#', 103, 1, sysdate(), null, null, '');

-- 测试主从(主子表 + 抽屉/弹窗嵌套子表)
insert ignore into sys_menu values ('1525', '测试主从', '5', '4', 'order', 'demo/order/index', '', 1, 0, 'C', '0', '0', 'demo:order:list', 'test-order', 103, 1, sysdate(), null, null, '主子表复杂测试页');
insert ignore into sys_menu values ('1526', '测试主从查询', '1525', '1', '#', '', '', 1, 0, 'F', '0', '0', 'demo:order:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1527', '测试主从新增', '1525', '2', '#', '', '', 1, 0, 'F', '0', '0', 'demo:order:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1528', '测试主从修改', '1525', '3', '#', '', '', 1, 0, 'F', '0', '0', 'demo:order:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1529', '测试主从删除', '1525', '4', '#', '', '', 1, 0, 'F', '0', '0', 'demo:order:remove', '#', 103, 1, sysdate(), null, null, '');

-- 测试复杂表单(独立详情页,33 字段 4 列布局)
insert ignore into sys_menu values ('1530', '测试复杂表单', '5', '5', 'form', 'demo/form/index', '', 1, 0, 'C', '0', '0', 'demo:contract:list', 'test-form', 103, 1, sysdate(), null, null, '复杂表单列表页');
insert ignore into sys_menu values ('1531', '合同查询', '1530', '1', '#', '', '', 1, 0, 'F', '0', '0', 'demo:contract:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1532', '合同新增', '1530', '2', '#', '', '', 1, 0, 'F', '0', '0', 'demo:contract:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1533', '合同修改', '1530', '3', '#', '', '', 1, 0, 'F', '0', '0', 'demo:contract:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1534', '合同删除', '1530', '4', '#', '', '', 1, 0, 'F', '0', '0', 'demo:contract:remove', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values ('1535', '复杂表单详情', '5', '6', 'form-detail', 'demo/form/detail', '', 1, 0, 'C', '1', '0', 'demo:contract:query', '#', 103, 1, sysdate(), null, null, 'URL 可访问的独立详情页');

-- 测试交互(弹窗分档/抽屉/反馈等纯前端场景)
insert ignore into sys_menu values ('1536', '测试交互', '5', '7', 'interaction', 'demo/interaction/index', '', 1, 0, 'C', '0', '0', '', 'test-interaction', 103, 1, sysdate(), null, null, '交互容器场景演示页');

-- 授权给内置角色(3 项目经理 / 4 开发者)
insert ignore into sys_role_menu (role_id, menu_id)
select r.role_id, m.menu_id
from sys_role r
         join sys_menu m on m.menu_id in (5, 1520, 1521, 1522, 1523, 1524, 1525, 1526, 1527, 1528, 1529, 1530, 1531, 1532, 1533, 1534, 1535, 1536)
where r.role_id in (3, 4);

-- 已配置测试菜单的租户套餐同步追加
update sys_tenant_package
set menu_ids = concat(menu_ids, ',1520,1521,1522,1523,1524,1525,1526,1527,1528,1529,1530,1531,1532,1533,1534,1535,1536')
where find_in_set('5', menu_ids)
  and not find_in_set('1520', menu_ids);
-- ============================================================
-- Flowable 流程菜单与迁移（两库共用）
-- ============================================================

-- ----------------------------
-- Flowable 工作流重建脚本(替换 warm-flow)
-- 顺序: 新增 Flowable 菜单 → 迁移旧菜单授权/租户套餐 → 删除 warm-flow 菜单与表
-- ACT_* 表由 Flowable 启动时自动创建(database-schema-update: true)
-- ----------------------------

-- ----------------------------
-- Flowable 菜单
-- ----------------------------
insert into sys_menu values ('2001', '流程管理', '0', '6', 'flow', '', '', '1', '0', 'M', '0', '0', '', 'workflow', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2002', '流程模型', '2001', '1', 'model', 'flowable/model/index', '', '1', '0', 'C', '0', '0', 'flow:model:list', 'model', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2003', '模型查询', '2002', '1', '#', '', '', '1', '0', 'F', '0', '0', 'flow:model:query', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2004', '模型新增', '2002', '2', '#', '', '', '1', '0', 'F', '0', '0', 'flow:model:add', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2005', '模型修改', '2002', '3', '#', '', '', '1', '0', 'F', '0', '0', 'flow:model:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2006', '模型部署', '2002', '4', '#', '', '', '1', '0', 'F', '0', '0', 'flow:model:deploy', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2007', '模型删除', '2002', '5', '#', '', '', '1', '0', 'F', '0', '0', 'flow:model:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2008', '流程定义', '2001', '2', 'definition', 'flowable/definition/index', '', '1', '0', 'C', '0', '0', 'flow:definition:list', 'process-definition', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2009', '定义查询', '2008', '1', '#', '', '', '1', '0', 'F', '0', '0', 'flow:definition:query', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2010', '挂起激活', '2008', '2', '#', '', '', '1', '0', 'F', '0', '0', 'flow:definition:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2011', '定义删除', '2008', '3', '#', '', '', '1', '0', 'F', '0', '0', 'flow:definition:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2012', '流程实例', '2001', '3', 'instance', 'flowable/instance/index', '', '1', '0', 'C', '0', '0', 'flow:instance:list', 'instance', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2013', '实例查询', '2012', '1', '#', '', '', '1', '0', 'F', '0', '0', 'flow:instance:query', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2014', '发起流程', '2012', '2', '#', '', '', '1', '0', 'F', '0', '0', 'flow:instance:start', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2015', '终止实例', '2012', '3', '#', '', '', '1', '0', 'F', '0', '0', 'flow:instance:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2018', '流程设计器', '2001', '4', 'designer', 'flowable/designer/index', '', '1', '1', 'C', '1', '0', 'flow:model:edit', '#', 103, 1, sysdate(), NULL, NULL, '/flow/model');
insert into sys_menu values ('2022', '我的流程', '0', '7', 'myflow', '', '', '1', '0', 'M', '0', '0', '', 'my-task', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2016', '待办任务', '2022', '1', 'task-todo', 'flowable/task/todo', '', '1', '0', 'C', '0', '0', 'flow:task:todo', 'waiting', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2017', '已办任务', '2022', '2', 'task-done', 'flowable/task/done', '', '1', '0', 'C', '0', '0', 'flow:task:done', 'finish', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2023', '已发任务', '2022', '3', 'task-my', 'flowable/task/my', '', '1', '0', 'C', '0', '0', 'flow:instance:list', 'send', 103, 1, sysdate(), NULL, NULL, '');

-- 旧工作流菜单的授权角色/租户套餐, 迁移到新菜单(须在删除旧菜单前执行)
insert into sys_role_menu (role_id, menu_id)
select distinct rm.role_id, m.menu_id
from sys_role_menu rm
         join sys_menu m on m.menu_id between 2001 and 2023
where rm.menu_id = 11616;

update sys_tenant_package
set menu_ids = concat(menu_ids, ',2001,2002,2003,2004,2005,2006,2007,2008,2009,2010,2011,2012,2013,2014,2015,2016,2017,2018,2022,2023')
where find_in_set('11616', menu_ids);

-- 删除 warm-flow 菜单与授权(含隐藏的角色分配用户详情页 130)
delete from sys_role_menu where menu_id between 11616 and 11701 or menu_id in (11801, 130);
delete from sys_menu where menu_id between 11616 and 11701 or menu_id in (11801, 130);

-- 删除 warm-flow 业务表
drop table if exists flow_definition;
drop table if exists flow_node;
drop table if exists flow_skip;
drop table if exists flow_instance;
drop table if exists flow_task;
drop table if exists flow_his_task;
drop table if exists flow_user;
drop table if exists flow_category;
drop table if exists flow_spel;
drop table if exists flow_instance_biz_ext;
drop table if exists test_leave;
-- ============================================================
-- 采购审批业务（多租户标准流程范式：业务表 + Flowable 审批链）
-- ============================================================

-- ----------------------------
-- 采购申请(业务单据驱动审批流程演示)
-- ----------------------------
drop table if exists biz_purchase_request;
create table biz_purchase_request (
  id                   bigint(20)      not null auto_increment    comment '主键',
  tenant_id            varchar(20)     default '000000'          comment '租户编号',
  request_no           varchar(32)     not null                   comment '采购单号',
  title                varchar(100)    not null                   comment '标题',
  category             varchar(20)     default null               comment '采购类别',
  amount               decimal(12,2)   not null default 0.00      comment '采购金额(元)',
  supplier             varchar(100)    default null               comment '供应商',
  reason               varchar(500)    default null               comment '申请事由',
  applicant_id         bigint(20)      default null               comment '申请人ID',
  applicant_name       varchar(64)     default null               comment '申请人',
  dept_name            varchar(64)     default null               comment '申请部门',
  process_instance_id  varchar(64)     default null               comment '流程实例ID',
  status               char(1)         default '0'                comment '状态(0草稿 1审批中 2已通过 3已终止)',
  budget_opinion       varchar(500)    default null               comment '财务核减意见(可写页签)',
  budget_check_by      varchar(64)     default null               comment '财务确认人用户ID',
  budget_check_time    datetime        default null               comment '财务确认时间',
  del_flag             char(1)         default '0'                comment '删除标志(0存在 2删除)',
  create_dept          bigint(20)      default null               comment '创建部门',
  create_by            bigint(20)      default null               comment '创建者',
  create_time          datetime                                   comment '创建时间',
  update_by            bigint(20)      default null               comment '更新者',
  update_time          datetime                                   comment '更新时间',
  remark               varchar(500)    default null               comment '备注',
  primary key (id),
  unique key uk_biz_purchase_request_no (tenant_id, request_no),
  key idx_biz_purchase_process (process_instance_id)
) engine=innodb auto_increment=1 comment = '采购申请';

-- ----------------------------
-- 流程抄送(任务级抄送记录,一人一条)
-- ----------------------------
drop table if exists flow_cc;
create table flow_cc (
  id            bigint(20)      not null auto_increment    comment '主键',
  tenant_id     varchar(20)     default '000000'          comment '租户编号',
  instance_id   varchar(64)     not null                   comment '流程实例ID',
  process_name  varchar(128)    default null               comment '流程名称(发送时快照)',
  business_key  varchar(64)     default null               comment '业务单号(发送时快照)',
  task_id       varchar(64)     default null               comment '来源任务ID',
  node_name     varchar(128)    default null               comment '抄送节点名称',
  sender        varchar(64)     not null                   comment '发送人用户ID',
  receiver      varchar(64)     not null                   comment '接收人用户ID',
  content       varchar(500)    default null               comment '抄送说明',
  read_flag     char(1)         default '0'                comment '已读标志(0未读 1已读)',
  read_time     datetime        default null               comment '阅读时间',
  create_time   datetime        default null               comment '抄送时间',
  primary key (id),
  key idx_flow_cc_receiver (tenant_id, receiver, read_flag),
  key idx_flow_cc_instance (instance_id)
) engine=innodb auto_increment=1 comment = '流程抄送';

-- ----------------------------
-- 流程通知(催办消息,一人一条)
-- ----------------------------
drop table if exists flow_notify;
create table flow_notify (
  id            bigint(20)      not null auto_increment    comment '主键',
  tenant_id     varchar(20)     default '000000'          comment '租户编号',
  instance_id   varchar(64)     not null                   comment '流程实例ID',
  process_name  varchar(128)    default null               comment '流程名称(发送时快照)',
  business_key  varchar(64)     default null               comment '业务单号(发送时快照)',
  node_name     varchar(128)    default null               comment '节点名称(多节点逗号分隔)',
  sender        varchar(64)     not null                   comment '发送人(催办人)用户ID',
  receiver      varchar(64)     not null                   comment '接收人用户ID',
  content       varchar(500)    default null               comment '通知内容',
  read_flag     char(1)         default '0'                comment '已读标志(0未读 1已读)',
  read_time     datetime        default null               comment '阅读时间',
  create_time   datetime        default null               comment '发送时间',
  primary key (id),
  key idx_flow_notify_receiver (tenant_id, receiver, read_flag),
  key idx_flow_notify_instance (instance_id)
) engine=innodb auto_increment=1 comment = '流程通知(催办)';

-- ----------------------------
-- 流程审批附件(任务级上传,实例级共享,本地磁盘存储)
-- ----------------------------
drop table if exists flow_attachment;
create table flow_attachment (
  id            bigint(20)      not null auto_increment    comment '主键',
  tenant_id     varchar(20)     default '000000'          comment '租户编号',
  instance_id   varchar(64)     not null                   comment '流程实例ID',
  task_id       varchar(64)     default null               comment '来源任务ID',
  process_name  varchar(128)    default null               comment '流程名称(上传时快照)',
  business_key  varchar(64)     default null               comment '业务单号(上传时快照)',
  node_name     varchar(128)    default null               comment '节点名称',
  file_name     varchar(255)    not null                   comment '原始文件名',
  file_path     varchar(500)    not null                   comment '存储相对路径',
  file_size     bigint(20)      default 0                  comment '文件大小(字节)',
  content_type  varchar(128)    default null               comment '文件类型(MIME)',
  uploader      varchar(64)     not null                   comment '上传人用户ID',
  create_time   datetime        default null               comment '上传时间',
  primary key (id),
  key idx_flow_attachment_instance (instance_id)
) engine=innodb auto_increment=1 comment = '流程审批附件';

-- ----------------------------
-- 采购业务角色(多租户采购审批矩阵: 部门经理/财务/法务/总经理/采购/总裁)
-- ----------------------------
insert into sys_role values(5, '000000', '部门经理', 'dept_manager',    5, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '部门审批负责人');
insert into sys_role values(6, '000000', '财务专员', 'finance_clerk',   6, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '财务备案与财务会签');
insert into sys_role values(7, '000000', '财务经理', 'finance_manager', 7, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '财务审批负责人');
insert into sys_role values(8, '000000', '法务',     'legal',           8, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '法务合规审查');
insert into sys_role values(9, '000000', '总经理',   'gm',              9, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '经营审批负责人');
insert into sys_role values(10, '000000', '采购专员', 'buyer',          10, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '采购申请发起与采购执行');
insert into sys_role values(11, '000000', '总裁',    'ceo',            11, 1, 1, 1, '0', '0', 103, 1, sysdate(), null, null, '终审负责人');

-- ----------------------------
-- 采购演示账号(统一密码 admin123)
-- ----------------------------
insert into sys_user values(2, '000000', 100, 'cook',    '库克',      'sys_user', 'cook@turingfactory.com',    '13853103311', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);
insert into sys_user values(5, '000000', 106, 'buffett', '巴菲特',    'sys_user', 'buffett@turingfactory.com', '13953105522', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);
insert into sys_user values(6, '000000', 106, 'munger',  '芒格',      'sys_user', 'munger@turingfactory.com',  '18653107733', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);
insert into sys_user values(7, '000000', 106, 'graham',  '格雷厄姆',  'sys_user', 'graham@turingfactory.com',  '18653109944', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);
insert into sys_user values(8, '000000', 109, 'luoxiang','罗翔',      'sys_user', 'luoxiang@turingfactory.com','13853111155', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);
insert into sys_user values(9, '000000', 108, 'bezos',   '贝索斯',    'sys_user', 'bezos@turingfactory.com',   '13953112266', '0', null, '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', '127.0.0.1', sysdate(), 103, 1, sysdate(), null, null, null);

-- 采购账号角色: admin 兼总裁, 黄仁勋/马斯克 兼部门经理
insert into sys_user_role values (1, 11);
insert into sys_user_role values (3, 5);
insert into sys_user_role values (4, 5);
insert into sys_user_role values (2, 9);
insert into sys_user_role values (5, 7);
insert into sys_user_role values (6, 6);
insert into sys_user_role values (7, 6);
insert into sys_user_role values (8, 8);
insert into sys_user_role values (9, 10);

-- ----------------------------
-- 采购管理菜单(2060-2079, 2062 缺号)
-- ----------------------------
insert into sys_menu values ('2060', '采购管理', '0', '2', 'purchase', '', '', '1', '0', 'M', '0', '0', '', 'purchase', 103, 1, sysdate(), NULL, NULL, '采购业务与审批流程联动演示');
insert into sys_menu values ('2061', '采购申请', '2060', '1', 'apply', 'business/purchase/index', '', '1', '0', 'C', '0', '0', 'business:purchase:list', 'purchase-apply', 103, 1, sysdate(), NULL, NULL, '业务单据提交并驱动审批流程');
insert into sys_menu values ('2063', '采购查询', '2061', '1', '#', '', '', '1', '0', 'F', '0', '0', 'business:purchase:query', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2064', '采购新增', '2061', '2', '#', '', '', '1', '0', 'F', '0', '0', 'business:purchase:add', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2065', '采购修改', '2061', '3', '#', '', '', '1', '0', 'F', '0', '0', 'business:purchase:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2066', '采购删除', '2061', '4', '#', '', '', '1', '0', 'F', '0', '0', 'business:purchase:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2067', '采购提交', '2061', '5', '#', '', '', '1', '0', 'F', '0', '0', 'business:purchase:submit', '#', 103, 1, sysdate(), NULL, NULL, '提交/重新提交采购申请');
insert into sys_menu values ('2068', '任务转办', '2016', '1', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:transfer', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2069', '任务委派', '2016', '2', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:delegate', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2070', '任务加签', '2016', '3', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:addsign', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2071', '任务指派', '2016', '4', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:assign', '#', 103, 1, sysdate(), NULL, NULL, '仅管理员可用');
insert into sys_menu values ('2072', '任务驳回', '2016', '5', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:reject', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2073', '流程撤回', '2023', '1', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:withdraw', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2074', '流程催办', '2023', '2', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:remind', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2075', '任务详情', '2022', '4', 'task-detail', 'flowable/task/detail', '', '1', '0', 'C', '1', '0', '', '#', 103, 1, sysdate(), NULL, NULL, '流程任务统一详情页');
insert into sys_menu values ('2076', '任务减签', '2016', '6', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:removesign', '#', 103, 1, sysdate(), NULL, NULL, '会签节点移除参与人');
insert into sys_menu values ('2077', '抄送我的', '2022', '5', 'task-cc', 'flowable/cc/index', '', '1', '0', 'C', '0', '0', 'flow:cc:list', 'collab', 103, 1, sysdate(), NULL, NULL, '抄送给我的流程');
insert into sys_menu values ('2078', '流程抄送', '2016', '7', '#', '', '', '1', '0', 'F', '0', '0', 'flow:task:cc', '#', 103, 1, sysdate(), NULL, NULL, '');
insert into sys_menu values ('2079', '我的消息', '2022', '6', 'task-notify', 'flowable/notify/index', '', '1', '0', 'C', '0', '0', 'flow:notify:list', 'notice', 103, 1, sysdate(), NULL, NULL, '流程催办消息');

-- 授权: 超级管理员/项目经理/开发者 全量流程与采购菜单
insert into sys_role_menu (role_id, menu_id)
  select r.role_id, m.menu_id from sys_role r cross join sys_menu m
  where r.role_id in (1, 3, 4) and r.del_flag = '0'
    and (m.menu_id between 2001 and 2023 or m.menu_id between 2060 and 2079);
-- 授权: 业务审批角色(部门经理/财务专员/财务经理/法务/总经理/总裁)
insert into sys_role_menu (role_id, menu_id)
  select r.role_id, m.menu_id from sys_role r cross join sys_menu m
  where r.role_id in (5, 6, 7, 8, 9, 11) and r.del_flag = '0'
    and m.menu_id in (7, 2001, 2012, 2013, 2016, 2017, 2022, 2023,
                      2060, 2061, 2063,
                      2068, 2069, 2070, 2072, 2073, 2074, 2075,
                      2076, 2077, 2078, 2079);
-- 授权: 采购专员(审批角色菜单 + 采购单据维护)
insert into sys_role_menu (role_id, menu_id)
  select r.role_id, m.menu_id from sys_role r cross join sys_menu m
  where r.role_id = 10 and r.del_flag = '0'
    and m.menu_id in (7, 2001, 2012, 2013, 2016, 2017, 2022, 2023,
                      2060, 2061, 2063, 2064, 2065, 2066, 2067,
                      2068, 2069, 2070, 2072, 2073, 2074, 2075,
                      2076, 2077, 2078, 2079);

-- 菜单自增起点后移,避免与显式 ID 冲突
alter table sys_menu auto_increment = 2080;

-- 租户套餐补齐流程管理与采购菜单(含 2002-2018 流程管理按钮)
update sys_tenant_package
set menu_ids = concat(menu_ids, ',2002,2003,2004,2005,2006,2007,2008,2009,2010,2011,2012,2013,2014,2015,2016,2017,2018,2060,2061,2063,2064,2065,2066,2067,2068,2069,2070,2071,2072,2073,2074,2075,2076,2077,2078,2079')
where find_in_set('2001', menu_ids) and find_in_set('2060', menu_ids) = 0;
-- =====================================================================
-- 焦点业务（AI-IEP 康教业务平台）ruoyi-focus 模块：DDL + 菜单 + 字典 + 参数 + 套餐 + 000000 母版种子
-- 依据：docs/开发标准文档/03_系统设计文档_SDD_v1.0.xml 第 3 章 / 第 3.8 节
-- =====================================================================

-- ---------- 1. 业务表 DDL（32 张） ----------

create table focus_org_profile (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  org_name      varchar(100) not null comment '机构名称',
  org_type      char(1)      not null default '5' comment '机构类型（1特教学校 2定点康复机构 3康复医院 4康复医疗中心 5其他）',
  level_code    char(1)      default '0' comment '定点等级（0非定点 1一级 2二级 3三级）',
  license_no    varchar(50)  default null comment '执业/办学许可证号',
  agreement_no  varchar(50)  default null comment '定点协议编号',
  agreement_start date       default null comment '协议开始日期',
  agreement_end date         default null comment '协议结束日期',
  legal_person  varchar(50)  default null comment '负责人',
  contact_name  varchar(50)  default null comment '联系人',
  contact_phone varchar(30)  default null comment '联系电话',
  address       varchar(200) default null comment '地址',
  intro         varchar(500) default null comment '简介',
  init_status   char(1)      not null default '0' comment '初始化状态（0未初始化 1已初始化 2失败）',
  init_time     datetime     default null comment '初始化时间',
  init_msg      varchar(500) default null comment '初始化结果说明',
  del_flag      char(1)      not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_org_tenant (tenant_id)
) engine=innodb comment='机构资料';



create table focus_child (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  child_no      varchar(20)  not null comment '儿童编号（C-000001）',
  name          varchar(50)  not null comment '姓名',
  gender        char(1)      not null default '0' comment '性别（0未知 1男 2女）',
  birth_date    date         not null comment '出生日期',
  cert_type     char(1)      default null comment '证件类型（1身份证 2残疾证 3诊断证明 4其他）',
  cert_no_enc   varchar(255) default null comment '证件号（加密）',
  disability_tags varchar(100) default null comment '障碍类别标签（字典 focus_disability_type，逗号分隔）',
  guardian_name_enc  varchar(200) default null comment '监护人姓名（加密）',
  guardian_relation  varchar(20)  default null comment '与儿童关系',
  guardian_phone_enc varchar(255) default null comment '监护人手机号（加密）',
  dept_id       bigint       default null comment '归属部门/班级ID',
  class_name    varchar(50)  default null comment '班级名称',
  primary_user_id bigint     default null comment '主责教师/治疗师用户ID',
  status        char(1)      not null default '1' comment '状态（1在训 2暂停 3结案 4归档 0作废）',
  consent_status char(1)     not null default '0' comment '同意状态（0无 1有效 2已过期 3已撤回）',
  rescue_eligible char(1)    not null default '0' comment '救助资格（0否 1是 2待申请）',
  intake_date   date         default null comment '入训日期',
  source        char(1)      not null default '1' comment '来源（1机构登记 2转介转入）',
  close_reason  varchar(200) default null comment '结案原因',
  close_time    datetime     default null comment '结案时间',
  archive_time  datetime     default null comment '归档时间',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_child_no (tenant_id, child_no),
  key idx_child_name (tenant_id, name, birth_date),
  key idx_child_dept (tenant_id, dept_id),
  key idx_child_primary (tenant_id, primary_user_id)
) engine=innodb comment='儿童主档';



create table focus_child_member (
  id          bigint      not null comment '主键ID',
  tenant_id   varchar(20) not null default '000000' comment '租户编号',
  child_id    bigint      not null comment '儿童ID',
  user_id     bigint      not null comment '用户ID',
  member_role char(1)     not null default '1' comment '成员角色（1教师 2治疗师 3医师 4其他）',
  is_primary  char(1)     not null default '0' comment '是否主责（0否 1是）',
  remark      varchar(200) default null comment '备注',
  del_flag    char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_member (tenant_id, child_id, user_id),
  key idx_member_user (tenant_id, user_id)
) engine=innodb comment='儿童负责关系（个案团队）';

create table focus_consent_record (
  id          bigint      not null comment '主键ID',
  tenant_id   varchar(20) not null default '000000' comment '租户编号',
  consent_no  varchar(20) not null comment '同意书编号（CT-YYMM-0001）',
  child_id    bigint      not null comment '儿童ID',
  consent_type char(1)    not null default '1' comment '类型（1初始 2续签 3范围变更）',
  scope       smallint    not null default 0 comment '同意范围位串（1评估训练数据 2影像眼动 4对外共享）',
  version_no  varchar(20) default null comment '同意书模板版本',
  signer_name varchar(50) not null comment '签署人姓名',
  signer_relation varchar(20) default null comment '与儿童关系',
  sign_type   char(1)     not null default '1' comment '签署方式（1电子 2纸质扫描）',
  sign_time   datetime    not null comment '签署时间',
  expire_date date        not null comment '有效期至',
  status      char(1)     not null default '1' comment '状态（1有效 2已撤回 3已过期 4已变更）',
  withdraw_reason varchar(200) default null comment '撤回原因',
  withdraw_time   datetime default null comment '撤回时间',
  attachment_id   bigint default null comment '同意书扫描件附件ID',
  remark      varchar(500) default null comment '备注',
  del_flag    char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_consent_no (tenant_id, consent_no),
  key idx_consent_child (tenant_id, child_id, status)
) engine=innodb comment='知情同意记录';



create table focus_data_grant (
  id             bigint      not null comment '主键ID',
  grant_no       varchar(20) not null comment '授权编号（GR-YYMM-0001）',
  child_id       bigint      not null comment '儿童ID',
  from_tenant_id varchar(20) not null comment '授权方租户编号',
  to_tenant_id   varchar(20) not null comment '接收方租户编号',
  scopes         smallint    not null default 0 comment '范围位串（1档案摘要 2评估 4计划 8报告）',
  start_time     datetime    not null comment '开始时间',
  expire_time    datetime    not null comment '到期时间',
  status         char(1)     not null default '1' comment '状态（1有效 2已撤销 3已过期）',
  reason         varchar(200) default null comment '授权原因',
  revoke_reason  varchar(200) default null comment '撤销原因',
  revoke_time    datetime    default null comment '撤销时间',
  del_flag       char(1)     not null default '0' comment '删除标志',
  create_dept    bigint default null,
  create_by      bigint default null,
  create_time    datetime default null,
  update_by      bigint default null,
  update_time    datetime default null,
  primary key (id),
  unique key uk_grant_no (grant_no),
  key idx_grant_to (to_tenant_id, child_id, status),
  key idx_grant_from (from_tenant_id, child_id)
) engine=innodb comment='跨机构只读授权';



create table focus_assessment (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  assessment_no varchar(20) not null comment '评估编号（AS-YYMM-0001）',
  child_id      bigint      not null comment '儿童ID',
  assess_type   char(1)     not null default '1' comment '类型（1基线 2阶段 3复评）',
  assess_date   date        not null comment '评估日期',
  assessor_id   bigint      not null comment '评估人用户ID',
  status        char(1)     not null default '0' comment '状态（0待开始 1进行中 2待复核 3已完成 4已作废）',
  threshold_version_id bigint default null comment '阈值版本ID',
  framework_version varchar(20) default 'v1' comment '评估框架版本',
  dim_scores_json  json     default null comment '维度得分（{dimCode:score}）',
  total_score   decimal(6,2) default null comment '总分',
  strengths     varchar(500) default null comment '优势项（中性措辞）',
  concerns      varchar(500) default null comment '关注项（中性措辞）',
  observation_note varchar(2000) default null comment '专业观察补充',
  reviewer_id   bigint      default null comment '复核人',
  review_comment varchar(500) default null comment '复核意见',
  review_time   datetime    default null comment '复核时间',
  data_source   char(1)     not null default '1' comment '来源（1设备采集 2专业观察 3模拟数据）',
  start_time    datetime    default null comment '开始时间',
  submit_time   datetime    default null comment '提交时间',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_assessment_no (tenant_id, assessment_no),
  key idx_assessment_child (tenant_id, child_id, assess_type, status)
) engine=innodb comment='评估';

create table focus_assessment_item (
  id           bigint      not null comment '主键ID',
  tenant_id    varchar(20) not null default '000000' comment '租户编号',
  assessment_id bigint     not null comment '评估ID',
  dimension_code varchar(20) not null comment '维度编码（S-SC 等）',
  task_id      bigint      default null comment '评估任务ID',
  task_version varchar(20) default null comment '任务版本',
  item_key     varchar(50) not null comment '明细键（同一评估内唯一，如 taskCode:001）',
  item_name    varchar(100) not null comment '表现项名称',
  result_level char(1)     not null default '4' comment '结果（1独立完成 2提示下完成 3未能完成 4未评估）',
  prompt_level char(1)     not null default '0' comment '提示等级（0无 1语言 2手势 3肢体辅助）',
  reaction_ms  int         default null comment '反应时（毫秒）',
  rounds       int         default null comment '回合数',
  score        decimal(6,2) default null comment '得分',
  data_source  char(1)     not null default '1' comment '来源（1设备采集 2专业观察）',
  recorder_id  bigint      default null comment '记录人',
  record_time  datetime    default null comment '记录时间',
  remark       varchar(500) default null comment '备注',
  create_dept  bigint default null,
  create_by    bigint default null,
  create_time  datetime default null,
  update_by    bigint default null,
  update_time  datetime default null,
  primary key (id),
  unique key uk_item_key (assessment_id, item_key),
  key idx_item_assess (assessment_id)
) engine=innodb comment='评估明细';



create table focus_iep_plan (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  plan_no       varchar(20) not null comment '计划编号（IEP/IRP/SJ-YY-0001）',
  child_id      bigint      not null comment '儿童ID',
  plan_type     char(1)     not null default '1' comment '类型（1 IEP 2 IRP 3送教上门教育康复方案）',
  version_no    int         not null default 1 comment '版本号',
  parent_plan_id bigint     default null comment '上一版本计划ID',
  is_current    char(1)     not null default '1' comment '是否当前版本（0否 1是）',
  cycle_start   date        not null comment '周期开始',
  cycle_end     date        not null comment '周期结束',
  status        char(1)     not null default '0' comment '状态（0草稿 1待审议 2待签字 3已生效 4执行中 5待复评 6已结案 7已修订）',
  source_assessment_id bigint not null comment '评估依据ID（须为已完成评估）',
  summary       varchar(2000) default null comment '现状与需求摘要（带入评估）',
  revise_reason varchar(200) default null comment '修订原因',
  reject_reason varchar(500) default null comment '退回原因',
  effective_at  datetime    default null comment '生效时间',
  next_review_date date     default null comment '下次复评日期',
  sign_record_json json     default null comment '签字记录（监护人与机构签发）',
  close_summary varchar(2000) default null comment '结案总结',
  close_time    datetime    default null comment '结案时间',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_plan_no (tenant_id, plan_no),
  key idx_plan_child (tenant_id, child_id, plan_type, status),
  key idx_plan_parent (parent_plan_id)
) engine=innodb comment='个别化计划（IEP/IRP）';

create table focus_iep_goal (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  plan_id       bigint      not null comment '计划ID',
  goal_no       varchar(20) default null comment '目标编号',
  goal_type     char(1)     not null default '2' comment '类型（1长期 2短期）',
  dimension_code varchar(20) default null comment '关联维度',
  goal_desc     varchar(500) not null comment '目标描述',
  baseline_value varchar(100) default null comment '基线值（短期必填）',
  target_value  varchar(100) default null comment '目标值（短期必填）',
  measure_method char(1)     default null comment '测量方式（1观察量表 2次数记录 3测试 4其他）',
  measure_freq  varchar(50) default null comment '评量频次',
  start_date    date        default null comment '开始日期',
  end_date      date        default null comment '结束日期',
  owner_user_id bigint      default null comment '责任人',
  status        char(1)     not null default '1' comment '状态（1未开始 2进行中 3已达成 4未达成 5已调整 6已取消）',
  sort_order    int         default 0 comment '排序',
  remark        varchar(200) default null,
  del_flag      char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  key idx_goal_plan (plan_id)
) engine=innodb comment='计划目标';

create table focus_iep_service (
  id           bigint      not null comment '主键ID',
  tenant_id    varchar(20) not null default '000000' comment '租户编号',
  plan_id      bigint      not null comment '计划ID',
  service_type char(1)     not null default '1' comment '服务类型（1教育训练 2康复训练 3康复医疗 4辅助器具 5心理支持 6家庭支持 7其他）',
  service_name varchar(100) not null comment '服务名称',
  freq_desc    varchar(50) default null comment '频次描述',
  duration_min int         default null comment '单次时长（分钟）',
  provider     varchar(100) default null comment '提供方',
  place        varchar(50) default null comment '场所',
  start_date   date        default null,
  end_date     date        default null,
  remark       varchar(200) default null,
  del_flag     char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  key idx_service_plan (plan_id)
) engine=innodb comment='计划支持服务';



create table focus_stage_review (
  id           bigint      not null comment '主键ID',
  tenant_id    varchar(20) not null default '000000' comment '租户编号',
  review_no    varchar(20) not null comment '评量编号（SM-YYMM-0001）',
  plan_id      bigint      not null comment '计划ID',
  plan_version int         not null comment '计划版本',
  child_id     bigint      not null comment '儿童ID',
  review_date  date        not null comment '评量日期',
  reviewer_id  bigint      default null comment '评量人',
  status       char(1)     not null default '0' comment '状态（0待评 1待复核 2已确认 3已作废）',
  overall_rate decimal(5,2) default null comment '达成率参考值（%）',
  comment      varchar(1000) default null comment '评量说明',
  auditor_id   bigint      default null comment '复核人',
  audit_time   datetime    default null comment '复核时间',
  audit_comment varchar(500) default null comment '复核意见',
  remark       varchar(200) default null,
  del_flag     char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_review_no (tenant_id, review_no),
  key idx_review_plan (plan_id, status)
) engine=innodb comment='阶段评量';

create table focus_stage_review_item (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  review_id     bigint      not null comment '评量ID',
  goal_id       bigint      not null comment '目标ID',
  goal_desc     varchar(500) not null comment '目标描述（快照）',
  achieve_level char(1)     default null comment '达成（1达成 2部分达成 3未达成 4不再适用）',
  basis         varchar(500) default null comment '依据',
  suggestion    varchar(500) default null comment '调整建议',
  data_snapshot_json json   default null comment '训练参考数据快照',
  sort_order    int         default 0,
  create_dept   bigint default null,
  create_by     bigint default null,
  create_time   datetime default null,
  update_by     bigint default null,
  update_time   datetime default null,
  primary key (id),
  key idx_review_item (review_id)
) engine=innodb comment='阶段评量明细';



create table focus_training_plan (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  plan_item_no  varchar(20) default null comment '计划项编号',
  plan_id       bigint      not null comment '所属个别化计划ID',
  plan_version  int         not null default 1 comment '所属计划版本',
  goal_id       bigint      not null default 0 comment '关联目标ID（0 表示非目标类活动）',
  activity_desc varchar(200) default null comment '非目标类活动说明',
  child_id      bigint      not null comment '儿童ID',
  level_id      bigint      not null comment '关卡ID',
  weekly_times  tinyint     not null default 2 comment '每周次数（1–14）',
  minutes       smallint    not null default 15 comment '单次时长（分钟）',
  implementer_id bigint     default null comment '实施人',
  place         varchar(50) default null comment '场所',
  start_date    date        not null comment '开始日期',
  end_date      date        not null comment '结束日期',
  status        char(1)     not null default '1' comment '状态（1生效 2停用 3已作废）',
  exec_status   char(1)     not null default '0' comment '执行状态（0未开始 1进行中 2已完成）',
  change_flag   char(1)     not null default '0' comment '目标变更待确认（0否 1是）',
  remark        varchar(200) default null,
  del_flag      char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  key idx_tp_child (tenant_id, child_id, status),
  key idx_tp_goal (goal_id),
  key idx_tp_plan (plan_id, plan_version)
) engine=innodb comment='训练计划项';

create table focus_level (
  id           bigint      not null comment '主键ID',
  tenant_id    varchar(20) not null default '000000' comment '租户编号',
  level_code   varchar(30) not null comment '关卡编码',
  level_name   varchar(50) not null comment '关卡名称',
  dimensions   varchar(100) default null comment '目标维度（逗号分隔）',
  difficulty   char(1)     not null default '1' comment '难度（1 L1 2 L2 3 L3）',
  play_desc    varchar(500) default null comment '玩法说明',
  duration_sec int         not null default 180 comment '建议时长（秒）',
  age_range    varchar(20) default null comment '适用年龄',
  asset_version varchar(20) default 'v1' comment '素材版本',
  game_type    varchar(30) default '2d_touch' comment '形态（2d_touch / eye / tablet）',
  status       char(1)     not null default '1' comment '状态（1上架 0下架）',
  sort_order   int         default 0,
  remark       varchar(200) default null,
  del_flag     char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_level_code (tenant_id, level_code)
) engine=innodb comment='关卡库';

create table focus_training_session (
  id             bigint      not null comment '主键ID',
  tenant_id      varchar(20) not null default '000000' comment '租户编号',
  session_id     varchar(64) not null comment '场次ID（端侧UUID，幂等键）',
  child_id       bigint      not null comment '儿童ID',
  plan_id        bigint      default null comment '个别化计划ID',
  plan_item_id   bigint      default null comment '训练计划项ID',
  goal_id        bigint      default null comment '目标ID',
  level_id       bigint      default null comment '关卡ID',
  start_time     datetime    not null comment '开始时间',
  end_time       datetime    default null comment '结束时间',
  duration_sec   int         default 0 comment '时长（秒）',
  status         char(1)     not null default '0' comment '状态（0进行中 1完成 2中止）',
  metrics_json   json        default null comment '指标（完成度、正确率、回合数、反应时、提示次数）',
  source         char(1)     not null default '1' comment '来源（1设备采集 2治疗师旁记）',
  operator_id    bigint      default null comment '操作人',
  device_id      varchar(64) default null comment '设备标识',
  offline_flag   char(1)     not null default '0' comment '是否离线补传',
  abort_reason   varchar(200) default null comment '中止原因',
  duration_exceeded char(1)  not null default '0' comment '是否超时长上限',
  data_source    char(1)     not null default '1' comment '来源（1设备采集 2专业观察 3模拟）',
  remark         varchar(200) default null,
  create_dept    bigint default null,
  create_by      bigint default null,
  create_time    datetime default null,
  update_by      bigint default null,
  update_time    datetime default null,
  primary key (id),
  unique key uk_session (tenant_id, session_id),
  key idx_session_child (tenant_id, child_id, start_time),
  key idx_session_item (plan_item_id)
) engine=innodb comment='训练场次';



create table focus_report (
  id            bigint      not null comment '主键ID',
  tenant_id     varchar(20) not null default '000000' comment '租户编号',
  report_no     varchar(24) not null comment '报告编号（RP-YYMM-0001，更正版加 -C1）',
  child_id      bigint      not null comment '儿童ID',
  report_type   char(1)     not null default '1' comment '类型（1阶段 2结案 3评估 4家长版保留）',
  plan_id       bigint      default null comment '计划ID',
  plan_version  int         default null comment '计划版本',
  assessment_ids varchar(200) default null comment '引用评估ID（逗号分隔）',
  review_id     bigint      default null comment '阶段评量ID',
  period_start  date        not null comment '周期开始',
  period_end    date        not null comment '周期结束',
  status        char(1)     not null default '0' comment '状态（0草稿 1待审核 2已签发 3已作废）',
  snapshot_json longtext    default null comment '报告快照JSON（签发后锁定）',
  suggestions   varchar(2000) default null comment '建议（可编辑）',
  ai_flag       char(1)     not null default '0' comment '是否含AI生成内容（0否 1是）',
  signed_by     bigint      default null comment '签发人',
  signed_at     datetime    default null comment '签发时间',
  invalid_reason varchar(500) default null comment '作废原因',
  origin_report_id bigint   default null comment '原报告ID（更正时）',
  export_count  int         not null default 0 comment '导出次数',
  remark        varchar(200) default null,
  del_flag      char(1)     not null default '0' comment '删除标志',
    create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
  primary key (id),
  unique key uk_report_no (tenant_id, report_no),
  key idx_report_child (tenant_id, child_id, period_start)
) engine=innodb comment='阶段报告';

create table focus_number_seq (
  id          bigint      not null comment '主键ID',
  tenant_id   varchar(20) not null default '000000' comment '租户编号',
  prefix      varchar(10) not null comment '前缀（C/AS/IEP/IRP/SJ/RP/SM/CT/GR/RS）',
  period      varchar(8)  not null default '0' comment '周期段（0 不分周期 / YY / YYMM）',
  current_val int         not null default 0 comment '当前值',
  update_time datetime    default null,
  primary key (id),
  unique key uk_seq (tenant_id, prefix, period)
) engine=innodb comment='业务编号序列';

create table focus_audit_log (
  id          bigint      not null comment '主键ID',
  tenant_id   varchar(20) not null default '000000' comment '租户编号',
  user_id     bigint      default null comment '操作人',
  user_name   varchar(50) default null comment '操作人姓名（快照）',
  role_name   varchar(100) default null comment '角色（快照）',
  module      varchar(30) default null comment '模块（child/assessment/plan...）',
  action      varchar(30) default null comment '动作（view_field/add/edit/invalidate/review/sign/revise/export/grant/read_cross/audit_query...）',
  obj_type    varchar(30) default null comment '对象类型',
  obj_id      varchar(64) default null comment '对象ID',
  obj_name    varchar(100) default null comment '对象名称（快照）',
  before_json varchar(2000) default null comment '变更前摘要',
  after_json  varchar(2000) default null comment '变更后摘要',
  ip          varchar(64) default null comment 'IP',
  result      char(1)     not null default '1' comment '结果（1成功 0失败）',
  error_msg   varchar(500) default null comment '失败原因',
  op_time     datetime    not null comment '操作时间',
  create_dept bigint default null,
  create_by   bigint default null,
  create_time datetime default null,
  primary key (id),
  key idx_audit_time (tenant_id, op_time),
  key idx_audit_obj (tenant_id, obj_type, obj_id)
) engine=innodb comment='审计日志（只写）';

create table focus_referral (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  referral_no   varchar(20)  not null comment '转介编号（RF-YYMM-0001）',
  child_id      bigint       not null comment '儿童ID',
  direction     char(1)      not null default '1' comment '方向（1转入 2转出）',
  from_org      varchar(100) default null comment '来源机构',
  to_org        varchar(100) default null comment '去向机构',
  placement_type char(1)     default null comment '安置方式（1随班就读 2特教学校 3送教上门 4康复机构 5其他）',
  reason        varchar(500) default null comment '转介原因',
  materials_json json        default null comment '转介材料清单',
  referral_time datetime     default null comment '转介时间',
  status        char(1)      not null default '1' comment '状态（1已登记 2已完成 3已取消）',
  grant_id      bigint       default null comment '关联跨机构授权ID',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_referral_no (tenant_id, referral_no),
  key idx_referral_child (tenant_id, child_id)
) engine=innodb comment='转介与安置';


create table focus_team_meeting (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  meeting_no    varchar(20)  not null comment '会议编号（MT-YYMM-0001）',
  plan_id       bigint       default null comment '关联计划ID',
  plan_version  int          default null comment '计划版本号',
  child_id      bigint       not null comment '儿童ID',
  meeting_time  datetime     default null comment '会议时间',
  place         varchar(100) default null comment '会议地点',
  host_user_id  bigint       default null comment '主持人用户ID',
  attendees_json json        default null comment '参会人员',
  guardian_attended char(1)  not null default '0' comment '监护人是否参会（0否 1是）',
  minutes       text         comment '会议纪要',
  decision      varchar(1000) default null comment '会议决定',
  attachment_ids varchar(500) default null comment '附件ID列表',
  status        char(1)      not null default '1' comment '状态（1待补充纪要 2已归档）',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_meeting_no (tenant_id, meeting_no),
  key idx_meeting_plan (tenant_id, plan_id)
) engine=innodb comment='团队会议';


create table focus_schedule (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  child_id      bigint       not null comment '儿童ID',
  plan_item_id  bigint       default null comment '训练计划项ID',
  plan_date     date         not null comment '排课日期',
  start_time    varchar(5)   default null comment '开始时间 HH:mm',
  end_time      varchar(5)   default null comment '结束时间 HH:mm',
  implementer_id bigint      default null comment '实施人用户ID',
  place         varchar(50)  default null comment '地点',
  attendance    char(1)      not null default '0' comment '考勤（0未到 1到场 2迟到 3请假 4缺勤）',
  check_time    datetime     default null comment '点名时间',
  session_id    varchar(64)  default null comment '关联训练场次ID',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  key idx_schedule_date (tenant_id, plan_date),
  key idx_schedule_child (tenant_id, child_id)
) engine=innodb comment='排课与考勤';


create table focus_observation (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  child_id      bigint       not null comment '儿童ID',
  scene         char(1)      not null default '1' comment '场景（1课堂 2训练 3家庭）',
  tags          varchar(200) default null comment '观察标签（字典 focus_obs_tag，逗号分隔）',
  content       varchar(2000) not null comment '观察内容',
  obs_time      datetime     not null comment '观察时间',
  session_id    varchar(64)  default null comment '关联训练场次ID',
  recorder_id   bigint       default null comment '记录人用户ID',
  data_source   char(1)      not null default '2' comment '数据来源（1设备采集 2专业观察 3模拟数据）',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  key idx_obs_child (tenant_id, child_id, obs_time)
) engine=innodb comment='观察记录';


create table focus_attachment (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  biz_type      varchar(30)  not null comment '业务类型（consent/plan_sign/report_sign/meeting/other）',
  biz_id        bigint       not null comment '业务ID',
  file_name     varchar(200) not null comment '文件名',
  oss_id        bigint       default null comment 'OSS文件ID',
  file_size     bigint       default null comment '文件大小（字节）',
  file_type     varchar(20)  default null comment '文件类型',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  key idx_attachment_biz (tenant_id, biz_type, biz_id)
) engine=innodb comment='业务附件';


create table focus_dimension (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  dimension_code varchar(20) not null comment '维度编码（S-SC 等）',
  dimension_name varchar(50) not null comment '维度名称',
  sort_order    int          default 0 comment '排序',
  description   varchar(500) default null comment '维度说明',
  status        char(1)      not null default '0' comment '状态（0正常 1停用）',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_dimension_code (tenant_id, dimension_code)
) engine=innodb comment='评估维度';


create table focus_assess_task (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  dimension_code varchar(20) not null comment '维度编码',
  task_code     varchar(50)  not null comment '任务编码',
  task_name     varchar(100) not null comment '任务名称',
  version       varchar(20)  not null default '1.0' comment '版本',
  guide_text    varchar(500) default null comment '指导语',
  result_options varchar(200) default null comment '表现项选项（字典 focus_item_result 码值）',
  score_rule    varchar(50)  default null comment '计分规则编码',
  weight        decimal(5,2) default null comment '权重',
  level_code    varchar(30)  default null comment '适用难度级别',
  status        char(1)      not null default '0' comment '状态（0正常 1停用）',
  sort_order    int          default 0 comment '排序',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_assess_task (tenant_id, task_code, version)
) engine=innodb comment='评估任务配置';


create table focus_threshold_version (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  version_code  varchar(20)  not null comment '版本编码',
  version_name  varchar(100) default null comment '版本名称',
  calibrated    char(1)      not null default '0' comment '是否已校准（0未校准 1已校准）',
  rules_json    json         default null comment '权重、分档、阈值',
  status        char(1)      not null default '0' comment '状态（0正常 1停用）',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_threshold_version (tenant_id, version_code)
) engine=innodb comment='阈值版本';


create table focus_goal_library (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  dimension_code varchar(20) default null comment '维度编码',
  age_range     varchar(20)  default null comment '年龄段',
  difficulty    char(1)      default '1' comment '难度（1 L1 2 L2 3 L3）',
  goal_desc     varchar(500) not null comment '目标描述',
  baseline_hint varchar(200) default null comment '基线提示',
  target_hint   varchar(200) default null comment '目标提示',
  measure_method char(1)     default null comment '测量方法（1观察量表 2次数记录 3测试 4其他）',
  measure_freq  varchar(50)  default null comment '测量频次',
  status        char(1)      not null default '0' comment '状态（0正常 1停用）',
  sort_order    int          default 0 comment '排序',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  key idx_goal_lib_dim (tenant_id, dimension_code)
) engine=innodb comment='目标库';


create table focus_template (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  tpl_type      char(1)      not null comment '模板类型（1 IEP 2 报告 3 评估表 4 同意书 5 家长版报告）',
  tpl_name      varchar(100) not null comment '模板名称',
  version       varchar(20)  not null default '1.0' comment '版本',
  content_json  json         default null comment '模板内容',
  locked_fields varchar(500) default null comment '锁定字段（强制字段，逗号分隔）',
  status        char(1)      not null default '0' comment '状态（0正常 1停用）',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_template (tenant_id, tpl_type, version)
) engine=innodb comment='模板配置';


create table focus_rescue_record (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  rescue_no     varchar(30)  not null comment '救助编号（RS-YYMM-0001）',
  child_id      bigint       not null comment '儿童ID',
  apply_no      varchar(50)  default null comment '申请编号',
  status        char(1)      not null default '0' comment '状态（0待申请 1审核中 2已备案 3服务中 4待结算 5已结算 6已到期 7已作废）',
  rescue_type   char(1)      default null comment '救助类型（1 0-6集中 2 7+机构社区家庭 3 7+集中 4视力）',
  disability_type varchar(20) default null comment '残疾类别',
  disability_level char(1)   default null comment '残疾等级',
  start_date    date         default null comment '服务开始日期',
  end_date      date         default null comment '服务结束日期',
  agreement_no  varchar(50)  default null comment '定点协议编号',
  agreement_start date       default null comment '协议开始日期',
  agreement_end date         default null comment '协议结束日期',
  filing_no     varchar(50)  default null comment '备案号',
  standard_id   bigint       default null comment '救助标准ID',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_rescue_no (tenant_id, rescue_no),
  key idx_rescue_child (tenant_id, child_id)
) engine=innodb comment='救助对象';


create table focus_service_log (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  rescue_id     bigint       not null comment '救助对象ID',
  child_id      bigint       not null comment '儿童ID',
  service_date  date         not null comment '服务日期',
  service_item  varchar(100) not null comment '服务项目',
  duration_min  int          default null comment '时长（分钟）',
  implementer_id bigint      default null comment '实施人用户ID',
  guardian_confirmed char(1) not null default '0' comment '监护人是否确认（0否 1是）',
  confirm_time  datetime     default null comment '确认时间',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  key idx_service_log_rescue (tenant_id, rescue_id)
) engine=innodb comment='服务记录';


create table focus_settlement (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  settlement_no varchar(24)  not null comment '结算编号',
  rescue_id     bigint       not null comment '救助对象ID',
  child_id      bigint       not null comment '儿童ID',
  period        varchar(6)   not null comment '结算周期 YYYYMM',
  service_count int          default 0 comment '服务次数',
  total_minutes int          default 0 comment '服务总时长（分钟）',
  amount        decimal(10,2) default null comment '金额',
  status        char(1)      not null default '0' comment '状态（0待确认 1已确认 2已作废）',
  confirm_time  datetime     default null comment '确认时间',
  remark        varchar(500) default null comment '备注',
  del_flag      char(1)      not null default '0' comment '删除标志',
  create_dept   bigint      default null comment '创建部门',
  create_by     bigint      default null comment '创建者',
  create_time   datetime    default null comment '创建时间',
  update_by     bigint      default null comment '更新者',
  update_time   datetime    default null comment '更新时间',
    primary key (id),
  unique key uk_settlement (tenant_id, rescue_id, period)
) engine=innodb comment='月度结算';


create table focus_ai_generation_log (
  id            bigint       not null comment '主键ID',
  tenant_id     varchar(20)  not null default '000000' comment '租户编号',
  user_id       bigint       default null comment '使用者用户ID',
  scene         char(1)      not null comment '场景（1计划建议 2报告解读 3知识问答）',
  input_digest  varchar(500) default null comment '输入摘要（脱敏）',
  output_json   longtext     comment '输出内容',
  model_version varchar(50)  default null comment '模型版本',
  adopted       char(1)      not null default '0' comment '是否采纳（0否 1是）',
  adopted_time  datetime     default null comment '采纳时间',
  create_dept   bigint       default null comment '创建部门',
  create_by     bigint       default null comment '创建者',
  create_time   datetime     default null comment '创建时间',
  update_by     bigint       default null comment '更新者',
  update_time   datetime     default null comment '更新时间',
    primary key (id),
  key idx_ai_log_user (tenant_id, user_id, create_time)
) engine=innodb comment='AI 生成记录';


-- ---------- 2. sys_menu（康教业务目录 / 菜单，20000–20093 段） ----------

insert into sys_menu values('20000', '康教业务', '0', 2, 'focus', null, '', 1, 0, 'M', '0', '0', '', 'kinder', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20001', '康教工作台', '0', 1, '/focus/workbench', 'focus/workbench/index', '', 1, 0, 'C', '0', '0', 'focus:workbench:view', 'dashboard', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20002', '机构资料', '20000', 999, 'org', 'focus/org/index', '', 1, 0, 'C', '1', '0', 'focus:org:edit', '#', 103, 1, sysdate(), null, null, '机构资料（隐藏页；入口：工作台 编辑机构资料）');
insert into sys_menu values('20011', '儿童档案', '20000', 10, 'child/index', 'focus/child/index', '', 1, 0, 'C', '0', '0', 'focus:child:list', 'person', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20012', '儿童档案详情', '20000', 910, 'child/detail', 'focus/child/detail', '', 1, 0, 'C', '1', '0', 'focus:child:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20013', '知情同意', '20000', 20, 'child/consent', 'focus/consent/index', '', 1, 0, 'C', '0', '0', 'focus:consent:list', 'form', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20014', '转介与安置', '20000', 30, 'child/referral', 'focus/referral/index', '', 1, 0, 'C', '0', '0', 'focus:referral:list', 'referral', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20015', '跨机构授权', '20000', 40, 'child/grant', 'focus/dataGrant/index', '', 1, 0, 'C', '0', '0', 'focus:dataGrant:list', 'collab', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20021', '评估列表', '20000', 110, 'assessment/index', 'focus/assessment/index', '', 1, 0, 'C', '0', '0', 'focus:assessment:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20022', '评估详情', '20000', 920, 'assessment/detail', 'focus/assessment/detail', '', 1, 0, 'C', '1', '0', 'focus:assessment:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20023', '复评对比', '20000', 921, 'assessment/compare', 'focus/assessment/compare', '', 1, 0, 'C', '1', '0', 'focus:assessment:compare', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20031', '计划列表', '20000', 210, 'plan/index', 'focus/plan/index', '', 1, 0, 'C', '0', '0', 'focus:plan:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20032', '计划编辑器', '20000', 930, 'plan/edit', 'focus/plan/edit', '', 1, 0, 'C', '1', '0', 'focus:plan:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20033', '计划详情', '20000', 931, 'plan/detail', 'focus/plan/detail', '', 1, 0, 'C', '1', '0', 'focus:plan:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20034', '阶段评量', '20000', 220, 'plan/review', 'focus/plan/review', '', 1, 0, 'C', '1', '0', 'focus:stageReview:list', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20035', '团队会议', '20000', 230, 'plan/meeting', 'focus/meeting/index', '', 1, 0, 'C', '0', '0', 'focus:meeting:list', 'collab', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20041', '训练计划', '20000', 310, 'train/plan', 'focus/trainPlan/index', '', 1, 0, 'C', '0', '0', 'focus:trainPlan:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20042', '排课与考勤', '20000', 320, 'train/schedule', 'focus/schedule/index', '', 1, 0, 'C', '0', '0', 'focus:schedule:list', 'tree-table', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20043', '训练记录', '20000', 330, 'train/session', 'focus/session/index', '', 1, 0, 'C', '0', '0', 'focus:session:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20044', '观察记录', '20000', 340, 'train/observation', 'focus/observation/index', '', 1, 0, 'C', '0', '0', 'focus:observation:list', 'edit', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20051', '阶段报告', '20000', 410, 'report/index', 'focus/report/index', '', 1, 0, 'C', '0', '0', 'focus:report:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20052', '报告详情', '20000', 940, 'report/detail', 'focus/report/detail', '', 1, 0, 'C', '1', '0', 'focus:report:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20061', '救助对象', '20000', 510, 'rescue/record', 'focus/rescue/record/index', '', 1, 0, 'C', '0', '0', 'focus:rescue:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20062', '服务记录', '20000', 520, 'rescue/serviceLog', 'focus/rescue/serviceLog/index', '', 1, 0, 'C', '0', '0', 'focus:serviceLog:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20063', '月度结算', '20000', 530, 'rescue/settlement', 'focus/rescue/settlement/index', '', 1, 0, 'C', '0', '0', 'focus:settlement:list', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20071', '机构看板', '20000', 610, 'dashboard/org', 'focus/dashboard/org', '', 1, 0, 'C', '0', '0', 'focus:dashboard:org', 'chart', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20072', '教师工作量', '20000', 620, 'dashboard/workload', 'focus/dashboard/workload', '', 1, 0, 'C', '0', '0', 'focus:dashboard:workload', 'chart', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20081', '维度与任务', '20000', 710, 'config/dimension', 'focus/config/dimension', '', 1, 0, 'C', '0', '0', 'focus:config:dimension', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20082', '阈值版本', '20000', 720, 'config/threshold', 'focus/config/threshold', '', 1, 0, 'C', '0', '0', 'focus:config:threshold', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20083', '关卡库', '20000', 730, 'config/level', 'focus/config/level', '', 1, 0, 'C', '0', '0', 'focus:config:level', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20084', '目标库', '20000', 740, 'config/goalLibrary', 'focus/config/goalLibrary', '', 1, 0, 'C', '0', '0', 'focus:config:goal', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20085', '模板配置', '20000', 750, 'config/template', 'focus/config/template', '', 1, 0, 'C', '0', '0', 'focus:config:template', 'list', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20091', '审计日志', '20000', 810, 'audit/index', 'focus/audit/index', '', 1, 0, 'C', '0', '0', 'focus:audit:list', 'audit', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20092', 'AI 辅助（P1）', '20000', 820, 'audit/ai', 'focus/ai/index', '', 1, 0, 'C', '0', '0', 'focus:ai:use', 'tool', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('20093', 'AI 使用记录（P1）', '20000', 830, 'audit/aiLog', 'focus/ai/log', '', 1, 0, 'C', '0', '0', 'focus:ai:log', 'list', 103, 1, sysdate(), null, null, '');

-- 按钮权限（menu_type='F'，menu_id 30001 起）
insert into sys_menu values('30001', '查询', '20011', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:child:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30002', '新增', '20011', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:child:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30003', '编辑', '20011', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:child:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30004', '导出', '20011', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:child:export', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30005', '新增同意', '20013', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:consent:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30006', '撤回同意', '20013', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:consent:withdraw', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30007', '新增转介', '20014', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:referral:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30008', '编辑转介', '20014', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:referral:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30009', '完成转介', '20014', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:referral:complete', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30010', '新增授权', '20015', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:dataGrant:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30011', '撤销授权', '20015', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:dataGrant:revoke', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30012', '发起评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:start', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30013', '编辑评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30014', '提交评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:submit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30015', '复核评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:review', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30016', '作废评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:invalidate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30017', '导出评估', '20021', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:assessment:export', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30018', '新建计划', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30019', '编辑计划', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30020', '提交审议', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:submit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30021', '审议计划', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:review', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30022', '签字确认', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:sign', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30023', '修订计划', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:revise', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30024', '结案', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:close', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30025', '导出计划', '20031', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:plan:export', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30026', '新增会议', '20035', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:meeting:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30027', '编辑会议', '20035', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:meeting:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30028', '归档会议', '20035', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:meeting:archive', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30029', '发起评量', '20034', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:stageReview:create', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30030', '评价目标', '20034', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:stageReview:rate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30031', '提交评量', '20034', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:stageReview:submit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30032', '审核评量', '20034', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:stageReview:audit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30033', '新增训练计划', '20041', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:trainPlan:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30034', '编辑训练计划', '20041', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:trainPlan:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30035', '停用训练计划', '20041', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:trainPlan:disable', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30036', '目标决议', '20041', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:trainPlan:resolve', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30037', '新增排课', '20042', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:schedule:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30038', '编辑排课', '20042', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:schedule:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30039', '考勤点名', '20042', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:schedule:attendance', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30040', '查看场次', '20043', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:session:query', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30041', '更正场次', '20043', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:session:correct', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30042', '新增观察', '20044', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:observation:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30043', '编辑观察', '20044', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:observation:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30044', '删除观察', '20044', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:observation:remove', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30045', '生成报告', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:generate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30046', '编辑报告', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30047', '提交审核', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:submit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30048', '签发报告', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:sign', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30049', '作废报告', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:invalidate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30050', '导出报告', '20051', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:report:export', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30051', '新增救助', '20061', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:rescue:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30052', '编辑救助', '20061', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:rescue:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30053', '审核救助', '20061', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:rescue:audit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30054', '新增服务记录', '20062', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:serviceLog:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30055', '编辑服务记录', '20062', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:serviceLog:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30056', '确认服务记录', '20062', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:serviceLog:confirm', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30057', '生成结算', '20063', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:settlement:generate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30058', '确认结算', '20063', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:settlement:confirm', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30059', '新增维度', '20081', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:dimension:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30060', '编辑维度', '20081', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:dimension:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30061', '新增阈值版本', '20082', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:threshold:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30062', '校准阈值', '20082', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:threshold:calibrate', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30063', '新增关卡', '20083', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:level:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30064', '编辑关卡', '20083', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:level:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30065', '上下架关卡', '20083', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:level:status', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30066', '新增目标', '20084', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:goal:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30067', '编辑目标', '20084', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:goal:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30068', '删除目标', '20084', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:goal:remove', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30069', '新增模板', '20085', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:template:add', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30070', '编辑模板', '20085', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:config:template:edit', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30071', '导出审计日志', '20091', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:audit:export', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30072', '使用 AI 辅助', '20092', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:ai:use', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30073', '查看 AI 使用记录', '20093', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:ai:log', '#', 103, 1, sysdate(), null, null, '');
insert into sys_menu values('30074', '编辑机构资料', '20001', 0, '', null, '', 1, 0, 'F', '0', '0', 'focus:org:edit', '#', 103, 1, sysdate(), null, null, '');

-- ---------- 3. 字典（38 类，000000 母版） ----------
insert into sys_dict_type values(20001, '000000', '儿童状态', 'focus_child_status', 103, 1, sysdate(), null, null, '儿童状态');
insert into sys_dict_data values(20001, '000000', 1, '在训', '1', 'focus_child_status', '' , '', "Y", 103, 1, sysdate(), null, null, '在训');
insert into sys_dict_data values(20002, '000000', 2, '暂停', '2', 'focus_child_status', '' , '', "N", 103, 1, sysdate(), null, null, '暂停');
insert into sys_dict_data values(20003, '000000', 3, '结案', '3', 'focus_child_status', '' , '', "N", 103, 1, sysdate(), null, null, '结案');
insert into sys_dict_data values(20004, '000000', 4, '归档', '4', 'focus_child_status', '' , '', "N", 103, 1, sysdate(), null, null, '归档');
insert into sys_dict_data values(20005, '000000', 5, '作废', '0', 'focus_child_status', '' , '', "N", 103, 1, sysdate(), null, null, '作废');
insert into sys_dict_type values(20002, '000000', '儿童同意状态', 'focus_consent_status', 103, 1, sysdate(), null, null, '儿童同意状态');
insert into sys_dict_data values(20006, '000000', 1, '无', '0', 'focus_consent_status', '' , '', "Y", 103, 1, sysdate(), null, null, '无');
insert into sys_dict_data values(20007, '000000', 2, '有效', '1', 'focus_consent_status', '' , '', "N", 103, 1, sysdate(), null, null, '有效');
insert into sys_dict_data values(20008, '000000', 3, '已过期', '2', 'focus_consent_status', '' , '', "N", 103, 1, sysdate(), null, null, '已过期');
insert into sys_dict_data values(20009, '000000', 4, '已撤回', '3', 'focus_consent_status', '' , '', "N", 103, 1, sysdate(), null, null, '已撤回');
insert into sys_dict_type values(20003, '000000', '同意书记录状态', 'focus_consent_record_status', 103, 1, sysdate(), null, null, '同意书记录状态');
insert into sys_dict_data values(20010, '000000', 1, '有效', '1', 'focus_consent_record_status', '' , '', "Y", 103, 1, sysdate(), null, null, '有效');
insert into sys_dict_data values(20011, '000000', 2, '已撤回', '2', 'focus_consent_record_status', '' , '', "N", 103, 1, sysdate(), null, null, '已撤回');
insert into sys_dict_data values(20012, '000000', 3, '已过期', '3', 'focus_consent_record_status', '' , '', "N", 103, 1, sysdate(), null, null, '已过期');
insert into sys_dict_data values(20013, '000000', 4, '已变更', '4', 'focus_consent_record_status', '' , '', "N", 103, 1, sysdate(), null, null, '已变更');
insert into sys_dict_type values(20004, '000000', '同意类型', 'focus_consent_type', 103, 1, sysdate(), null, null, '同意类型');
insert into sys_dict_data values(20014, '000000', 1, '初始', '1', 'focus_consent_type', '' , '', "Y", 103, 1, sysdate(), null, null, '初始');
insert into sys_dict_data values(20015, '000000', 2, '续签', '2', 'focus_consent_type', '' , '', "N", 103, 1, sysdate(), null, null, '续签');
insert into sys_dict_data values(20016, '000000', 3, '范围变更', '3', 'focus_consent_type', '' , '', "N", 103, 1, sysdate(), null, null, '范围变更');
insert into sys_dict_type values(20005, '000000', '同意范围', 'focus_consent_scope', 103, 1, sysdate(), null, null, '同意范围');
insert into sys_dict_data values(20017, '000000', 1, '评估与训练数据', '1', 'focus_consent_scope', '' , '', "Y", 103, 1, sysdate(), null, null, '评估与训练数据');
insert into sys_dict_data values(20018, '000000', 2, '影像与眼动数据', '2', 'focus_consent_scope', '' , '', "N", 103, 1, sysdate(), null, null, '影像与眼动数据');
insert into sys_dict_data values(20019, '000000', 3, '向转介机构共享', '4', 'focus_consent_scope', '' , '', "N", 103, 1, sysdate(), null, null, '向转介机构共享');
insert into sys_dict_type values(20006, '000000', '儿童性别', 'focus_gender', 103, 1, sysdate(), null, null, '儿童性别');
insert into sys_dict_data values(20020, '000000', 1, '未知', '0', 'focus_gender', '' , '', "Y", 103, 1, sysdate(), null, null, '未知');
insert into sys_dict_data values(20021, '000000', 2, '男', '1', 'focus_gender', '' , '', "N", 103, 1, sysdate(), null, null, '男');
insert into sys_dict_data values(20022, '000000', 3, '女', '2', 'focus_gender', '' , '', "N", 103, 1, sysdate(), null, null, '女');
insert into sys_dict_type values(20007, '000000', '障碍类别', 'focus_disability_type', 103, 1, sysdate(), null, null, '障碍类别');
insert into sys_dict_data values(20023, '000000', 1, '视力', '1', 'focus_disability_type', '' , '', "Y", 103, 1, sysdate(), null, null, '视力');
insert into sys_dict_data values(20024, '000000', 2, '听力', '2', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '听力');
insert into sys_dict_data values(20025, '000000', 3, '言语', '3', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '言语');
insert into sys_dict_data values(20026, '000000', 4, '肢体', '4', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '肢体');
insert into sys_dict_data values(20027, '000000', 5, '智力', '5', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '智力');
insert into sys_dict_data values(20028, '000000', 6, '精神', '6', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '精神');
insert into sys_dict_data values(20029, '000000', 7, '多重', '7', 'focus_disability_type', '' , '', "N", 103, 1, sysdate(), null, null, '多重');
insert into sys_dict_type values(20008, '000000', '机构类型', 'focus_org_type', 103, 1, sysdate(), null, null, '机构类型');
insert into sys_dict_data values(20030, '000000', 1, '特教学校', '1', 'focus_org_type', '' , '', "Y", 103, 1, sysdate(), null, null, '特教学校');
insert into sys_dict_data values(20031, '000000', 2, '定点康复机构', '2', 'focus_org_type', '' , '', "N", 103, 1, sysdate(), null, null, '定点康复机构');
insert into sys_dict_data values(20032, '000000', 3, '康复医院', '3', 'focus_org_type', '' , '', "N", 103, 1, sysdate(), null, null, '康复医院');
insert into sys_dict_data values(20033, '000000', 4, '康复医疗中心', '4', 'focus_org_type', '' , '', "N", 103, 1, sysdate(), null, null, '康复医疗中心');
insert into sys_dict_data values(20034, '000000', 5, '其他', '5', 'focus_org_type', '' , '', "N", 103, 1, sysdate(), null, null, '其他');
insert into sys_dict_type values(20009, '000000', '定点等级', 'focus_org_level', 103, 1, sysdate(), null, null, '定点等级');
insert into sys_dict_data values(20035, '000000', 1, '非定点', '0', 'focus_org_level', '' , '', "Y", 103, 1, sysdate(), null, null, '非定点');
insert into sys_dict_data values(20036, '000000', 2, '一级', '1', 'focus_org_level', '' , '', "N", 103, 1, sysdate(), null, null, '一级');
insert into sys_dict_data values(20037, '000000', 3, '二级', '2', 'focus_org_level', '' , '', "N", 103, 1, sysdate(), null, null, '二级');
insert into sys_dict_data values(20038, '000000', 4, '三级', '3', 'focus_org_level', '' , '', "N", 103, 1, sysdate(), null, null, '三级');
insert into sys_dict_type values(20010, '000000', '安置方式', 'focus_placement_type', 103, 1, sysdate(), null, null, '安置方式');
insert into sys_dict_data values(20039, '000000', 1, '随班就读', '1', 'focus_placement_type', '' , '', "Y", 103, 1, sysdate(), null, null, '随班就读');
insert into sys_dict_data values(20040, '000000', 2, '特教学校', '2', 'focus_placement_type', '' , '', "N", 103, 1, sysdate(), null, null, '特教学校');
insert into sys_dict_data values(20041, '000000', 3, '送教上门', '3', 'focus_placement_type', '' , '', "N", 103, 1, sysdate(), null, null, '送教上门');
insert into sys_dict_data values(20042, '000000', 4, '康复机构', '4', 'focus_placement_type', '' , '', "N", 103, 1, sysdate(), null, null, '康复机构');
insert into sys_dict_data values(20043, '000000', 5, '其他', '5', 'focus_placement_type', '' , '', "N", 103, 1, sysdate(), null, null, '其他');
insert into sys_dict_type values(20011, '000000', '转介方向', 'focus_referral_direction', 103, 1, sysdate(), null, null, '转介方向');
insert into sys_dict_data values(20044, '000000', 1, '转入', '1', 'focus_referral_direction', '' , '', "Y", 103, 1, sysdate(), null, null, '转入');
insert into sys_dict_data values(20045, '000000', 2, '转出', '2', 'focus_referral_direction', '' , '', "N", 103, 1, sysdate(), null, null, '转出');
insert into sys_dict_type values(20012, '000000', '转介状态', 'focus_referral_status', 103, 1, sysdate(), null, null, '转介状态');
insert into sys_dict_data values(20046, '000000', 1, '已登记', '1', 'focus_referral_status', '' , '', "Y", 103, 1, sysdate(), null, null, '已登记');
insert into sys_dict_data values(20047, '000000', 2, '已完成', '2', 'focus_referral_status', '' , '', "N", 103, 1, sysdate(), null, null, '已完成');
insert into sys_dict_data values(20048, '000000', 3, '已取消', '3', 'focus_referral_status', '' , '', "N", 103, 1, sysdate(), null, null, '已取消');
insert into sys_dict_type values(20013, '000000', '授权状态', 'focus_grant_status', 103, 1, sysdate(), null, null, '授权状态');
insert into sys_dict_data values(20049, '000000', 1, '有效', '1', 'focus_grant_status', '' , '', "Y", 103, 1, sysdate(), null, null, '有效');
insert into sys_dict_data values(20050, '000000', 2, '已撤销', '2', 'focus_grant_status', '' , '', "N", 103, 1, sysdate(), null, null, '已撤销');
insert into sys_dict_data values(20051, '000000', 3, '已过期', '3', 'focus_grant_status', '' , '', "N", 103, 1, sysdate(), null, null, '已过期');
insert into sys_dict_type values(20014, '000000', '授权范围', 'focus_grant_scope', 103, 1, sysdate(), null, null, '授权范围');
insert into sys_dict_data values(20052, '000000', 1, '档案摘要', '1', 'focus_grant_scope', '' , '', "Y", 103, 1, sysdate(), null, null, '档案摘要');
insert into sys_dict_data values(20053, '000000', 2, '评估', '2', 'focus_grant_scope', '' , '', "N", 103, 1, sysdate(), null, null, '评估');
insert into sys_dict_data values(20054, '000000', 3, '计划', '4', 'focus_grant_scope', '' , '', "N", 103, 1, sysdate(), null, null, '计划');
insert into sys_dict_data values(20055, '000000', 4, '报告', '8', 'focus_grant_scope', '' , '', "N", 103, 1, sysdate(), null, null, '报告');
insert into sys_dict_type values(20015, '000000', '评估类型', 'focus_assess_type', 103, 1, sysdate(), null, null, '评估类型');
insert into sys_dict_data values(20056, '000000', 1, '基线', '1', 'focus_assess_type', '' , '', "Y", 103, 1, sysdate(), null, null, '基线');
insert into sys_dict_data values(20057, '000000', 2, '阶段', '2', 'focus_assess_type', '' , '', "N", 103, 1, sysdate(), null, null, '阶段');
insert into sys_dict_data values(20058, '000000', 3, '复评', '3', 'focus_assess_type', '' , '', "N", 103, 1, sysdate(), null, null, '复评');
insert into sys_dict_type values(20016, '000000', '评估状态', 'focus_assess_status', 103, 1, sysdate(), null, null, '评估状态');
insert into sys_dict_data values(20059, '000000', 1, '待开始', '0', 'focus_assess_status', '' , '', "Y", 103, 1, sysdate(), null, null, '待开始');
insert into sys_dict_data values(20060, '000000', 2, '进行中', '1', 'focus_assess_status', '' , '', "N", 103, 1, sysdate(), null, null, '进行中');
insert into sys_dict_data values(20061, '000000', 3, '待复核', '2', 'focus_assess_status', '' , '', "N", 103, 1, sysdate(), null, null, '待复核');
insert into sys_dict_data values(20062, '000000', 4, '已完成', '3', 'focus_assess_status', '' , '', "N", 103, 1, sysdate(), null, null, '已完成');
insert into sys_dict_data values(20063, '000000', 5, '已作废', '4', 'focus_assess_status', '' , '', "N", 103, 1, sysdate(), null, null, '已作废');
insert into sys_dict_type values(20017, '000000', '表现项结果', 'focus_item_result', 103, 1, sysdate(), null, null, '表现项结果');
insert into sys_dict_data values(20064, '000000', 1, '独立完成', '1', 'focus_item_result', '' , '', "Y", 103, 1, sysdate(), null, null, '独立完成');
insert into sys_dict_data values(20065, '000000', 2, '提示下完成', '2', 'focus_item_result', '' , '', "N", 103, 1, sysdate(), null, null, '提示下完成');
insert into sys_dict_data values(20066, '000000', 3, '未能完成', '3', 'focus_item_result', '' , '', "N", 103, 1, sysdate(), null, null, '未能完成');
insert into sys_dict_data values(20067, '000000', 4, '未评估', '4', 'focus_item_result', '' , '', "N", 103, 1, sysdate(), null, null, '未评估');
insert into sys_dict_type values(20018, '000000', '提示级别', 'focus_prompt_level', 103, 1, sysdate(), null, null, '提示级别');
insert into sys_dict_data values(20068, '000000', 1, '无提示', '0', 'focus_prompt_level', '' , '', "Y", 103, 1, sysdate(), null, null, '无提示');
insert into sys_dict_data values(20069, '000000', 2, '语言提示', '1', 'focus_prompt_level', '' , '', "N", 103, 1, sysdate(), null, null, '语言提示');
insert into sys_dict_data values(20070, '000000', 3, '手势提示', '2', 'focus_prompt_level', '' , '', "N", 103, 1, sysdate(), null, null, '手势提示');
insert into sys_dict_data values(20071, '000000', 4, '肢体辅助', '3', 'focus_prompt_level', '' , '', "N", 103, 1, sysdate(), null, null, '肢体辅助');
insert into sys_dict_type values(20019, '000000', '数据来源', 'focus_data_source', 103, 1, sysdate(), null, null, '数据来源');
insert into sys_dict_data values(20072, '000000', 1, '设备采集', '1', 'focus_data_source', '' , '', "Y", 103, 1, sysdate(), null, null, '设备采集');
insert into sys_dict_data values(20073, '000000', 2, '专业观察', '2', 'focus_data_source', '' , '', "N", 103, 1, sysdate(), null, null, '专业观察');
insert into sys_dict_data values(20074, '000000', 3, '模拟数据', '3', 'focus_data_source', '' , '', "N", 103, 1, sysdate(), null, null, '模拟数据');
insert into sys_dict_type values(20020, '000000', '计划类型', 'focus_plan_type', 103, 1, sysdate(), null, null, '计划类型');
insert into sys_dict_data values(20075, '000000', 1, 'IEP', '1', 'focus_plan_type', '' , '', "Y", 103, 1, sysdate(), null, null, 'IEP');
insert into sys_dict_data values(20076, '000000', 2, 'IRP', '2', 'focus_plan_type', '' , '', "N", 103, 1, sysdate(), null, null, 'IRP');
insert into sys_dict_data values(20077, '000000', 3, '送教上门教育康复方案', '3', 'focus_plan_type', '' , '', "N", 103, 1, sysdate(), null, null, '送教上门教育康复方案');
insert into sys_dict_type values(20021, '000000', '计划状态', 'focus_plan_status', 103, 1, sysdate(), null, null, '计划状态');
insert into sys_dict_data values(20078, '000000', 1, '草稿', '0', 'focus_plan_status', '' , '', "Y", 103, 1, sysdate(), null, null, '草稿');
insert into sys_dict_data values(20079, '000000', 2, '待审议', '1', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '待审议');
insert into sys_dict_data values(20080, '000000', 3, '待签字', '2', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '待签字');
insert into sys_dict_data values(20081, '000000', 4, '已生效', '3', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '已生效');
insert into sys_dict_data values(20082, '000000', 5, '执行中', '4', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '执行中');
insert into sys_dict_data values(20083, '000000', 6, '待复评', '5', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '待复评');
insert into sys_dict_data values(20084, '000000', 7, '已结案', '6', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '已结案');
insert into sys_dict_data values(20085, '000000', 8, '已修订', '7', 'focus_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '已修订');
insert into sys_dict_type values(20022, '000000', '目标类型', 'focus_goal_type', 103, 1, sysdate(), null, null, '目标类型');
insert into sys_dict_data values(20086, '000000', 1, '长期', '1', 'focus_goal_type', '' , '', "Y", 103, 1, sysdate(), null, null, '长期');
insert into sys_dict_data values(20087, '000000', 2, '短期', '2', 'focus_goal_type', '' , '', "N", 103, 1, sysdate(), null, null, '短期');
insert into sys_dict_type values(20023, '000000', '目标状态', 'focus_goal_status', 103, 1, sysdate(), null, null, '目标状态');
insert into sys_dict_data values(20088, '000000', 1, '未开始', '1', 'focus_goal_status', '' , '', "Y", 103, 1, sysdate(), null, null, '未开始');
insert into sys_dict_data values(20089, '000000', 2, '进行中', '2', 'focus_goal_status', '' , '', "N", 103, 1, sysdate(), null, null, '进行中');
insert into sys_dict_data values(20090, '000000', 3, '已达成', '3', 'focus_goal_status', '' , '', "N", 103, 1, sysdate(), null, null, '已达成');
insert into sys_dict_data values(20091, '000000', 4, '未达成', '4', 'focus_goal_status', '' , '', "N", 103, 1, sysdate(), null, null, '未达成');
insert into sys_dict_data values(20092, '000000', 5, '已调整', '5', 'focus_goal_status', '' , '', "N", 103, 1, sysdate(), null, null, '已调整');
insert into sys_dict_data values(20093, '000000', 6, '已取消', '6', 'focus_goal_status', '' , '', "N", 103, 1, sysdate(), null, null, '已取消');
insert into sys_dict_type values(20024, '000000', '测量方法', 'focus_measure_method', 103, 1, sysdate(), null, null, '测量方法');
insert into sys_dict_data values(20094, '000000', 1, '观察量表', '1', 'focus_measure_method', '' , '', "Y", 103, 1, sysdate(), null, null, '观察量表');
insert into sys_dict_data values(20095, '000000', 2, '次数记录', '2', 'focus_measure_method', '' , '', "N", 103, 1, sysdate(), null, null, '次数记录');
insert into sys_dict_data values(20096, '000000', 3, '测试', '3', 'focus_measure_method', '' , '', "N", 103, 1, sysdate(), null, null, '测试');
insert into sys_dict_data values(20097, '000000', 4, '其他', '4', 'focus_measure_method', '' , '', "N", 103, 1, sysdate(), null, null, '其他');
insert into sys_dict_type values(20025, '000000', '服务类型', 'focus_service_type', 103, 1, sysdate(), null, null, '服务类型');
insert into sys_dict_data values(20098, '000000', 1, '教育训练', '1', 'focus_service_type', '' , '', "Y", 103, 1, sysdate(), null, null, '教育训练');
insert into sys_dict_data values(20099, '000000', 2, '康复训练', '2', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '康复训练');
insert into sys_dict_data values(20100, '000000', 3, '康复医疗', '3', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '康复医疗');
insert into sys_dict_data values(20101, '000000', 4, '辅助器具', '4', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '辅助器具');
insert into sys_dict_data values(20102, '000000', 5, '心理支持', '5', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '心理支持');
insert into sys_dict_data values(20103, '000000', 6, '家庭支持', '6', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '家庭支持');
insert into sys_dict_data values(20104, '000000', 7, '其他', '7', 'focus_service_type', '' , '', "N", 103, 1, sysdate(), null, null, '其他');
insert into sys_dict_type values(20026, '000000', '评量状态', 'focus_review_status', 103, 1, sysdate(), null, null, '评量状态');
insert into sys_dict_data values(20105, '000000', 1, '待评', '0', 'focus_review_status', '' , '', "Y", 103, 1, sysdate(), null, null, '待评');
insert into sys_dict_data values(20106, '000000', 2, '待复核', '1', 'focus_review_status', '' , '', "N", 103, 1, sysdate(), null, null, '待复核');
insert into sys_dict_data values(20107, '000000', 3, '已确认', '2', 'focus_review_status', '' , '', "N", 103, 1, sysdate(), null, null, '已确认');
insert into sys_dict_data values(20108, '000000', 4, '已作废', '3', 'focus_review_status', '' , '', "N", 103, 1, sysdate(), null, null, '已作废');
insert into sys_dict_type values(20027, '000000', '达成程度', 'focus_achieve_level', 103, 1, sysdate(), null, null, '达成程度');
insert into sys_dict_data values(20109, '000000', 1, '达成', '1', 'focus_achieve_level', '' , '', "Y", 103, 1, sysdate(), null, null, '达成');
insert into sys_dict_data values(20110, '000000', 2, '部分达成', '2', 'focus_achieve_level', '' , '', "N", 103, 1, sysdate(), null, null, '部分达成');
insert into sys_dict_data values(20111, '000000', 3, '未达成', '3', 'focus_achieve_level', '' , '', "N", 103, 1, sysdate(), null, null, '未达成');
insert into sys_dict_data values(20112, '000000', 4, '不再适用', '4', 'focus_achieve_level', '' , '', "N", 103, 1, sysdate(), null, null, '不再适用');
insert into sys_dict_type values(20028, '000000', '训练计划状态', 'focus_train_plan_status', 103, 1, sysdate(), null, null, '训练计划状态');
insert into sys_dict_data values(20113, '000000', 1, '生效', '1', 'focus_train_plan_status', '' , '', "Y", 103, 1, sysdate(), null, null, '生效');
insert into sys_dict_data values(20114, '000000', 2, '停用', '2', 'focus_train_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '停用');
insert into sys_dict_data values(20115, '000000', 3, '已作废', '3', 'focus_train_plan_status', '' , '', "N", 103, 1, sysdate(), null, null, '已作废');
insert into sys_dict_type values(20029, '000000', '执行状态', 'focus_exec_status', 103, 1, sysdate(), null, null, '执行状态');
insert into sys_dict_data values(20116, '000000', 1, '未开始', '0', 'focus_exec_status', '' , '', "Y", 103, 1, sysdate(), null, null, '未开始');
insert into sys_dict_data values(20117, '000000', 2, '进行中', '1', 'focus_exec_status', '' , '', "N", 103, 1, sysdate(), null, null, '进行中');
insert into sys_dict_data values(20118, '000000', 3, '已完成', '2', 'focus_exec_status', '' , '', "N", 103, 1, sysdate(), null, null, '已完成');
insert into sys_dict_type values(20030, '000000', '场次状态', 'focus_session_status', 103, 1, sysdate(), null, null, '场次状态');
insert into sys_dict_data values(20119, '000000', 1, '进行中', '0', 'focus_session_status', '' , '', "Y", 103, 1, sysdate(), null, null, '进行中');
insert into sys_dict_data values(20120, '000000', 2, '完成', '1', 'focus_session_status', '' , '', "N", 103, 1, sysdate(), null, null, '完成');
insert into sys_dict_data values(20121, '000000', 3, '中止', '2', 'focus_session_status', '' , '', "N", 103, 1, sysdate(), null, null, '中止');
insert into sys_dict_type values(20031, '000000', '考勤状态', 'focus_attendance', 103, 1, sysdate(), null, null, '考勤状态');
insert into sys_dict_data values(20122, '000000', 1, '未到', '0', 'focus_attendance', '' , '', "Y", 103, 1, sysdate(), null, null, '未到');
insert into sys_dict_data values(20123, '000000', 2, '到场', '1', 'focus_attendance', '' , '', "N", 103, 1, sysdate(), null, null, '到场');
insert into sys_dict_data values(20124, '000000', 3, '迟到', '2', 'focus_attendance', '' , '', "N", 103, 1, sysdate(), null, null, '迟到');
insert into sys_dict_data values(20125, '000000', 4, '请假', '3', 'focus_attendance', '' , '', "N", 103, 1, sysdate(), null, null, '请假');
insert into sys_dict_data values(20126, '000000', 5, '缺勤', '4', 'focus_attendance', '' , '', "N", 103, 1, sysdate(), null, null, '缺勤');
insert into sys_dict_type values(20032, '000000', '观察场景', 'focus_obs_scene', 103, 1, sysdate(), null, null, '观察场景');
insert into sys_dict_data values(20127, '000000', 1, '课堂', '1', 'focus_obs_scene', '' , '', "Y", 103, 1, sysdate(), null, null, '课堂');
insert into sys_dict_data values(20128, '000000', 2, '训练', '2', 'focus_obs_scene', '' , '', "N", 103, 1, sysdate(), null, null, '训练');
insert into sys_dict_data values(20129, '000000', 3, '家庭', '3', 'focus_obs_scene', '' , '', "N", 103, 1, sysdate(), null, null, '家庭');
insert into sys_dict_type values(20033, '000000', '观察标签', 'focus_obs_tag', 103, 1, sysdate(), null, null, '观察标签');
insert into sys_dict_data values(20130, '000000', 1, '注意力', '1', 'focus_obs_tag', '' , '', "Y", 103, 1, sysdate(), null, null, '注意力');
insert into sys_dict_data values(20131, '000000', 2, '情绪', '2', 'focus_obs_tag', '' , '', "N", 103, 1, sysdate(), null, null, '情绪');
insert into sys_dict_data values(20132, '000000', 3, '配合度', '3', 'focus_obs_tag', '' , '', "N", 103, 1, sysdate(), null, null, '配合度');
insert into sys_dict_data values(20133, '000000', 4, '主动沟通', '4', 'focus_obs_tag', '' , '', "N", 103, 1, sysdate(), null, null, '主动沟通');
insert into sys_dict_data values(20134, '000000', 5, '运动表现', '5', 'focus_obs_tag', '' , '', "N", 103, 1, sysdate(), null, null, '运动表现');
insert into sys_dict_data values(20135, '000000', 6, '其他', '6', 'focus_obs_tag', '' , '', "N", 103, 1, sysdate(), null, null, '其他');
insert into sys_dict_type values(20034, '000000', '关卡难度', 'focus_level_difficulty', 103, 1, sysdate(), null, null, '关卡难度');
insert into sys_dict_data values(20136, '000000', 1, 'L1', '1', 'focus_level_difficulty', '' , '', "Y", 103, 1, sysdate(), null, null, 'L1');
insert into sys_dict_data values(20137, '000000', 2, 'L2', '2', 'focus_level_difficulty', '' , '', "N", 103, 1, sysdate(), null, null, 'L2');
insert into sys_dict_data values(20138, '000000', 3, 'L3', '3', 'focus_level_difficulty', '' , '', "N", 103, 1, sysdate(), null, null, 'L3');
insert into sys_dict_type values(20035, '000000', '报告类型', 'focus_report_type', 103, 1, sysdate(), null, null, '报告类型');
insert into sys_dict_data values(20139, '000000', 1, '阶段', '1', 'focus_report_type', '' , '', "Y", 103, 1, sysdate(), null, null, '阶段');
insert into sys_dict_data values(20140, '000000', 2, '结案', '2', 'focus_report_type', '' , '', "N", 103, 1, sysdate(), null, null, '结案');
insert into sys_dict_data values(20141, '000000', 3, '评估', '3', 'focus_report_type', '' , '', "N", 103, 1, sysdate(), null, null, '评估');
insert into sys_dict_data values(20142, '000000', 4, '家长版', '4', 'focus_report_type', '' , '', "N", 103, 1, sysdate(), null, null, '家长版');
insert into sys_dict_type values(20036, '000000', '报告状态', 'focus_report_status', 103, 1, sysdate(), null, null, '报告状态');
insert into sys_dict_data values(20143, '000000', 1, '草稿', '0', 'focus_report_status', '' , '', "Y", 103, 1, sysdate(), null, null, '草稿');
insert into sys_dict_data values(20144, '000000', 2, '待审核', '1', 'focus_report_status', '' , '', "N", 103, 1, sysdate(), null, null, '待审核');
insert into sys_dict_data values(20145, '000000', 3, '已签发', '2', 'focus_report_status', '' , '', "N", 103, 1, sysdate(), null, null, '已签发');
insert into sys_dict_data values(20146, '000000', 4, '已作废', '3', 'focus_report_status', '' , '', "N", 103, 1, sysdate(), null, null, '已作废');
insert into sys_dict_type values(20037, '000000', '救助状态', 'focus_rescue_status', 103, 1, sysdate(), null, null, '救助状态');
insert into sys_dict_data values(20147, '000000', 1, '待申请', '0', 'focus_rescue_status', '' , '', "Y", 103, 1, sysdate(), null, null, '待申请');
insert into sys_dict_data values(20148, '000000', 2, '审核中', '1', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '审核中');
insert into sys_dict_data values(20149, '000000', 3, '已备案', '2', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '已备案');
insert into sys_dict_data values(20150, '000000', 4, '服务中', '3', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '服务中');
insert into sys_dict_data values(20151, '000000', 5, '待结算', '4', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '待结算');
insert into sys_dict_data values(20152, '000000', 6, '已结算', '5', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '已结算');
insert into sys_dict_data values(20153, '000000', 7, '已到期', '6', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '已到期');
insert into sys_dict_data values(20154, '000000', 8, '已作废', '7', 'focus_rescue_status', '' , '', "N", 103, 1, sysdate(), null, null, '已作废');
insert into sys_dict_type values(20038, '000000', '救助类型', 'focus_rescue_type', 103, 1, sysdate(), null, null, '救助类型');
insert into sys_dict_data values(20155, '000000', 1, '0-6 集中', '1', 'focus_rescue_type', '' , '', "Y", 103, 1, sysdate(), null, null, '0-6 集中');
insert into sys_dict_data values(20156, '000000', 2, '7+ 机构社区家庭', '2', 'focus_rescue_type', '' , '', "N", 103, 1, sysdate(), null, null, '7+ 机构社区家庭');
insert into sys_dict_data values(20157, '000000', 3, '7+ 集中', '3', 'focus_rescue_type', '' , '', "N", 103, 1, sysdate(), null, null, '7+ 集中');
insert into sys_dict_data values(20158, '000000', 4, '视力', '4', 'focus_rescue_type', '' , '', "N", 103, 1, sysdate(), null, null, '视力');

-- ---------- 4. sys_config（focus.* 参数，000000 母版） ----------
insert into sys_config values(20001, '000000', '单次训练默认上限（分钟）', 'focus.training.max.minutes', '15', 'Y', 103, 1, sysdate(), null, null, '单次训练默认上限（分钟）');
insert into sys_config values(20002, '000000', '单次训练硬上限（分钟）', 'focus.training.max.limit', '30', 'Y', 103, 1, sysdate(), null, null, '单次训练硬上限（分钟）');
insert into sys_config values(20003, '000000', '同意书到期前提醒天数', 'focus.consent.remind.days', '30', 'Y', 103, 1, sysdate(), null, null, '同意书到期前提醒天数');
insert into sys_config values(20004, '000000', '计划到期提醒天数', 'focus.plan.due.remind.days', '14', 'Y', 103, 1, sysdate(), null, null, '计划到期提醒天数');
insert into sys_config values(20005, '000000', '短期目标到期提醒天数', 'focus.goal.due.remind.days', '7', 'Y', 103, 1, sysdate(), null, null, '短期目标到期提醒天数');
insert into sys_config values(20006, '000000', '跨机构授权最长天数', 'focus.grant.max.days', '30', 'Y', 103, 1, sysdate(), null, null, '跨机构授权最长天数');
insert into sys_config values(20007, '000000', '定点协议到期提醒天数', 'focus.agreement.remind.days', '30', 'Y', 103, 1, sysdate(), null, null, '定点协议到期提醒天数');
insert into sys_config values(20008, '000000', '救助周期到期提醒天数', 'focus.rescue.remind.days', '90', 'Y', 103, 1, sysdate(), null, null, '救助周期到期提醒天数');
insert into sys_config values(20009, '000000', '导出水印模板', 'focus.report.watermark', '{orgName} {operator} {date}', 'Y', 103, 1, sysdate(), null, null, '导出水印模板');
insert into sys_config values(20010, '000000', '审计日志保留月数', 'focus.audit.retain.months', '6', 'Y', 103, 1, sysdate(), null, null, '审计日志保留月数');
insert into sys_config values(20011, '000000', '档案服务结束后保留年数', 'focus.archive.retain.years', '3', 'Y', 103, 1, sysdate(), null, null, '档案服务结束后保留年数');
insert into sys_config values(20012, '000000', '允许评估/评量自审', 'focus.review.self.allow', 'true', 'Y', 103, 1, sysdate(), null, null, '允许评估/评量自审');
insert into sys_config values(20013, '000000', 'AI 辅助机构级开关', 'focus.ai.enabled', 'false', 'Y', 103, 1, sysdate(), null, null, 'AI 辅助机构级开关');

-- ---------- 5. sys_tenant_package（3001–3004） ----------
insert into sys_tenant_package values(3001, '特教学校版', '20000,20001,20002,20011,20012,20013,20014,20015,20021,20022,20023,20031,20032,20033,20034,20035,20041,20042,20043,20044,20051,20052,20071,20072,20081,20082,20083,20084,20085,20091,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074', '特教学校版：康教业务不含救助与 AI 占位', 1, '0', '0', 103, 1, sysdate(), null, null);
insert into sys_tenant_package values(3002, '康复医院版', '20000,20001,20002,20011,20012,20013,20014,20015,20021,20022,20023,20031,20032,20033,20034,20035,20041,20042,20043,20044,20051,20052,20071,20072,20081,20082,20083,20084,20085,20091,20061,20062,20063,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074', '康复医院版：特教学校版 + 救助管理', 1, '0', '0', 103, 1, sysdate(), null, null);
insert into sys_tenant_package values(3003, '定点康复机构版', '20000,20001,20002,20011,20012,20013,20014,20015,20021,20022,20023,20031,20032,20033,20034,20035,20041,20042,20043,20044,20051,20052,20071,20072,20081,20082,20083,20084,20085,20091,20061,20062,20063,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074', '定点康复机构版：同康复医院版', 1, '0', '0', 103, 1, sysdate(), null, null);
insert into sys_tenant_package values(3004, '全功能试点版', '20000,20001,20002,20011,20012,20013,20014,20015,20021,20022,20023,20031,20032,20033,20034,20035,20041,20042,20043,20044,20051,20052,20061,20062,20063,20071,20072,20081,20082,20083,20084,20085,20091,20092,20093,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30072,30073,30074', '全功能试点版：全部菜单与按钮（含 P1 占位）', 1, '0', '0', 103, 1, sysdate(), null, null);

-- ---------- 6. 000000 母版种子配置 ----------
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20001, '000000', 'S-SC', '平衡与姿势控制', 1, '平衡与姿势控制维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20002, '000000', 'S-CO', '动作协调', 2, '动作协调维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20003, '000000', 'S-PR', '本体觉', 3, '本体觉维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20004, '000000', 'S-TC', '触觉反应', 4, '触觉反应维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20005, '000000', 'S-SP', '空间方位', 5, '空间方位维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20006, '000000', 'P-EY', '眼神关注', 6, '眼神关注维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20007, '000000', 'P-TN', '轮流与等待', 7, '轮流与等待维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20008, '000000', 'P-EM', '情绪识别', 8, '情绪识别维度', '0', '0', 103, 1, sysdate());
insert into focus_dimension (id, tenant_id, dimension_code, dimension_name, sort_order, description, status, del_flag, create_dept, create_by, create_time) values(20009, '000000', 'P-SI', '情景互动', 9, '情景互动维度', '0', '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20101, '000000', 'S-SC', 'S-SC-01', '平衡与姿势控制观察任务', '1.0', '按指导语完成平衡与姿势控制观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 12.00, 'L1', '0', 1, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20102, '000000', 'S-CO', 'S-CO-01', '动作协调观察任务', '1.0', '按指导语完成动作协调观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 12.00, 'L1', '0', 2, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20103, '000000', 'S-PR', 'S-PR-01', '本体觉观察任务', '1.0', '按指导语完成本体觉观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 12.00, 'L1', '0', 3, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20104, '000000', 'S-TC', 'S-TC-01', '触觉反应观察任务', '1.0', '按指导语完成触觉反应观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 10.00, 'L1', '0', 4, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20105, '000000', 'S-SP', 'S-SP-01', '空间方位观察任务', '1.0', '按指导语完成空间方位观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 12.00, 'L1', '0', 5, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20106, '000000', 'P-EY', 'P-EY-01', '眼神关注观察任务', '1.0', '按指导语完成眼神关注观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 12.00, 'L1', '0', 6, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20107, '000000', 'P-TN', 'P-TN-01', '轮流与等待观察任务', '1.0', '按指导语完成轮流与等待观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 10.00, 'L1', '0', 7, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20108, '000000', 'P-EM', 'P-EM-01', '情绪识别观察任务', '1.0', '按指导语完成情绪识别观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 10.00, 'L1', '0', 8, '0', 103, 1, sysdate());
insert into focus_assess_task (id, tenant_id, dimension_code, task_code, task_name, version, guide_text, result_options, score_rule, weight, level_code, status, sort_order, del_flag, create_dept, create_by, create_time) values(20109, '000000', 'P-SI', 'P-SI-01', '情景互动观察任务', '1.0', '按指导语完成情景互动观察任务，按表现项记录结果', '1,2,3,4', 'LEVEL', 10.00, 'L1', '0', 9, '0', 103, 1, sysdate());
insert into focus_threshold_version (id, tenant_id, version_code, version_name, calibrated, rules_json, status, del_flag, create_dept, create_by, create_time) values(20201, '000000', 'v1', '表现分布阈值 v1（未校准）', '0', '{"bands":["需支持","发展中","较稳定"],"calibrated":false}', '0', '0', 103, 1, sysdate());
insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_dept, create_by, create_time) values(20301, '000000', 'LV-01', '云端飞行·热身关', 'S-SC,P-EY', '1', '云端飞行游戏化训练关卡：云端飞行·热身关', 180, 'L1', 'v1', '2d_touch', '1', 1, '0', 103, 1, sysdate());
insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_dept, create_by, create_time) values(20302, '000000', 'LV-02', '云端飞行·平稳飞行', 'S-CO,P-TN', '1', '云端飞行游戏化训练关卡：云端飞行·平稳飞行', 210, 'L1', 'v1', '2d_touch', '1', 2, '0', 103, 1, sysdate());
insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_dept, create_by, create_time) values(20303, '000000', 'LV-03', '云端飞行·云层穿越', 'S-PR,P-EM,S-SP', '2', '云端飞行游戏化训练关卡：云端飞行·云层穿越', 240, 'L2', 'v1', '2d_touch', '1', 3, '0', 103, 1, sysdate());
insert into focus_level (id, tenant_id, level_code, level_name, dimensions, difficulty, play_desc, duration_sec, age_range, asset_version, game_type, status, sort_order, del_flag, create_dept, create_by, create_time) values(20304, '000000', 'LV-04', '云端飞行·风暴收官', 'S-TC,P-SI', '3', '云端飞行游戏化训练关卡：云端飞行·风暴收官', 300, 'L3', 'v1', '2d_touch', '1', 4, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20401, '000000', 'S-SC', '4-6', '1', '能在平衡木上独立站立 10 秒不扶物', '扶物站立 3 秒', '独立站立 10 秒', '2', '每周 2 次', '0', 1, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20402, '000000', 'S-SC', '7-9', '2', '能在单脚站立中保持 8 秒以上', '单脚站立 3 秒', '单脚站立 8 秒', '2', '每周 2 次', '0', 2, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20403, '000000', 'S-CO', '4-6', '1', '能连续完成 5 次抛接球', '抛接 2 次', '连续抛接 5 次', '2', '每周 2 次', '0', 3, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20404, '000000', 'S-CO', '7-9', '2', '能按节拍完成 8 拍动作模仿', '模仿 4 拍', '模仿 8 拍', '1', '每周 1 次', '0', 4, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20405, '000000', 'S-PR', '4-6', '1', '能闭眼指认鼻尖 3 次准确', '指认 1 次', '指认 3 次', '2', '每周 2 次', '0', 5, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20406, '000000', 'S-PR', '7-9', '2', '能完成 6 步位置记忆复现', '复现 3 步', '复现 6 步', '3', '每两周 1 次', '0', 6, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20407, '000000', 'S-TC', '4-6', '1', '能接受 3 种常见材质触摸不回避', '接受 1 种', '接受 3 种', '1', '每周 2 次', '0', 7, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20408, '000000', 'S-TC', '7-9', '2', '能在触摸辨认中正确配对 4 组材质', '配对 2 组', '配对 4 组', '3', '每两周 1 次', '0', 8, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20409, '000000', 'S-SP', '4-6', '1', '能按指令取出左/右前方 2 个位置的物品', '完成 1 个位置', '完成 2 个位置', '2', '每周 2 次', '0', 9, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20410, '000000', 'S-SP', '7-9', '2', '能完成 3×3 方格方位复制', '3×2 方格', '3×3 方格', '1', '每周 1 次', '0', 10, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20411, '000000', 'P-EY', '4-6', '1', '能在 30 秒追踪移动目标 5 次', '追踪 2 次', '追踪 5 次', '2', '每周 2 次', '0', 11, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20412, '000000', 'P-EY', '7-9', '2', '能在干扰背景中注视目标 10 秒', '注视 5 秒', '注视 10 秒', '2', '每周 2 次', '0', 12, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20413, '000000', 'P-TN', '4-6', '1', '能在轮流游戏中等待 3 个回合', '等待 1 回合', '等待 3 回合', '1', '每周 2 次', '0', 13, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20414, '000000', 'P-TN', '7-9', '2', '能在集体活动中轮流 5 次不抢跑', '轮流 2 次', '轮流 5 次', '1', '每周 1 次', '0', 14, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20415, '000000', 'P-EM', '4-6', '1', '能辨认 4 种基本表情并说出名称', '辨认 2 种', '辨认 4 种', '3', '每周 1 次', '0', 15, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20416, '000000', 'P-EM', '7-9', '2', '能在情境图中选出对应情绪 6 题正确 5 题', '6 题正确 3 题', '6 题正确 5 题', '3', '每两周 1 次', '0', 16, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20417, '000000', 'P-SI', '4-6', '1', '能在情景互动中主动发起 2 次回应', '发起 0 次', '发起 2 次', '1', '每周 2 次', '0', 17, '0', 103, 1, sysdate());
insert into focus_goal_library (id, tenant_id, dimension_code, age_range, difficulty, goal_desc, baseline_hint, target_hint, measure_method, measure_freq, status, sort_order, del_flag, create_dept, create_by, create_time) values(20418, '000000', 'P-SI', '7-9', '2', '能在角色扮演中完成 3 轮对话', '完成 1 轮', '完成 3 轮', '1', '每周 1 次', '0', 18, '0', 103, 1, sysdate());
insert into focus_template (id, tenant_id, tpl_type, tpl_name, version, content_json, locked_fields, status, del_flag, create_dept, create_by, create_time) values(20501, '000000', '1', 'IEP 个别化教育计划模板 v1.0', '1.0', '{"engine":"html","sections":[]}', 'plan_no,child_name,plan_type,start_date,end_date,team_members,goals,services,review_cycle', '0', '0', 103, 1, sysdate());
insert into focus_template (id, tenant_id, tpl_type, tpl_name, version, content_json, locked_fields, status, del_flag, create_dept, create_by, create_time) values(20502, '000000', '2', '阶段报告模板 v1.0', '1.0', '{"engine":"html","sections":[]}', 'report_no,child_name,period,assess_summary,goal_progress,training_summary,next_suggest,disclaimer', '0', '0', 103, 1, sysdate());
insert into focus_template (id, tenant_id, tpl_type, tpl_name, version, content_json, locked_fields, status, del_flag, create_dept, create_by, create_time) values(20503, '000000', '3', '评估表模板 v1.0', '1.0', '{"engine":"html","sections":[]}', 'assessment_no,child_name,assess_type,dimension_scores,observations,disclaimer', '0', '0', 103, 1, sysdate());
insert into focus_template (id, tenant_id, tpl_type, tpl_name, version, content_json, locked_fields, status, del_flag, create_dept, create_by, create_time) values(20504, '000000', '4', '知情同意书模板 v1.0', '1.0', '{"engine":"html","sections":[]}', 'consent_no,child_name,scope,expire_date,signer,disclaimer', '0', '0', 103, 1, sysdate());
insert into focus_template (id, tenant_id, tpl_type, tpl_name, version, content_json, locked_fields, status, del_flag, create_dept, create_by, create_time) values(20505, '000000', '5', '家长版报告模板 v1.0', '1.0', '{"engine":"html","sections":[]}', 'child_name,period,summary,home_suggest,disclaimer', '0', '0', 103, 1, sysdate());

-- 菜单自增起点后移，避免与显式 ID 冲突
alter table sys_menu auto_increment = 31000;

-- ===================== focus 模块 SQL 结束 =====================

-- ===== 2026-12-22 菜单模块拆分 / 训练科目库与工具库 / 14 关卡（同步自 upgrade 脚本） =====
-- 2026-12-22 菜单拍平为两级：工作台作为一级菜单置顶；康教业务为一级大菜单，所有业务页面直接挂在 20000 下。
-- 适用于已在运行的库；新库由 base/full SQL 直接初始化。

UPDATE sys_menu SET parent_id = 0, path = '/focus/workbench', component = 'focus/workbench/index', order_num = 1 WHERE menu_id = 20001;
UPDATE sys_menu SET order_num = 2 WHERE menu_id = 20000;
UPDATE sys_menu SET parent_id = 20000, path = 'org', order_num = 999 WHERE menu_id = 20002;
UPDATE sys_menu SET parent_id = 20000, path = 'child/index', order_num = 10 WHERE menu_id = 20011;
UPDATE sys_menu SET parent_id = 20000, path = 'child/detail', order_num = 910 WHERE menu_id = 20012;
UPDATE sys_menu SET parent_id = 20000, path = 'child/consent', order_num = 20 WHERE menu_id = 20013;
UPDATE sys_menu SET parent_id = 20000, path = 'child/referral', order_num = 30 WHERE menu_id = 20014;
UPDATE sys_menu SET parent_id = 20000, path = 'child/grant', order_num = 40 WHERE menu_id = 20015;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/index', order_num = 110 WHERE menu_id = 20021;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/detail', order_num = 920 WHERE menu_id = 20022;
UPDATE sys_menu SET parent_id = 20000, path = 'assessment/compare', order_num = 921 WHERE menu_id = 20023;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/index', order_num = 210 WHERE menu_id = 20031;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/edit', order_num = 930 WHERE menu_id = 20032;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/detail', order_num = 931 WHERE menu_id = 20033;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/review', order_num = 220 WHERE menu_id = 20034;
UPDATE sys_menu SET parent_id = 20000, path = 'plan/meeting', order_num = 230 WHERE menu_id = 20035;
UPDATE sys_menu SET parent_id = 20000, path = 'train/plan', order_num = 310 WHERE menu_id = 20041;
UPDATE sys_menu SET parent_id = 20000, path = 'train/schedule', order_num = 320 WHERE menu_id = 20042;
UPDATE sys_menu SET parent_id = 20000, path = 'train/session', order_num = 330 WHERE menu_id = 20043;
UPDATE sys_menu SET parent_id = 20000, path = 'train/observation', order_num = 340 WHERE menu_id = 20044;
UPDATE sys_menu SET parent_id = 20000, path = 'report/index', order_num = 410 WHERE menu_id = 20051;
UPDATE sys_menu SET parent_id = 20000, path = 'report/detail', order_num = 940 WHERE menu_id = 20052;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/record', order_num = 510 WHERE menu_id = 20061;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/serviceLog', order_num = 520 WHERE menu_id = 20062;
UPDATE sys_menu SET parent_id = 20000, path = 'rescue/settlement', order_num = 530 WHERE menu_id = 20063;
UPDATE sys_menu SET parent_id = 20000, path = 'dashboard/org', order_num = 610 WHERE menu_id = 20071;
UPDATE sys_menu SET parent_id = 20000, path = 'dashboard/workload', order_num = 620 WHERE menu_id = 20072;
UPDATE sys_menu SET parent_id = 20000, path = 'config/dimension', order_num = 710 WHERE menu_id = 20081;
UPDATE sys_menu SET parent_id = 20000, path = 'config/threshold', order_num = 720 WHERE menu_id = 20082;
UPDATE sys_menu SET parent_id = 20000, path = 'config/level', order_num = 730 WHERE menu_id = 20083;
UPDATE sys_menu SET parent_id = 20000, path = 'config/goalLibrary', order_num = 740 WHERE menu_id = 20084;
UPDATE sys_menu SET parent_id = 20000, path = 'config/template', order_num = 750 WHERE menu_id = 20085;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/index', order_num = 810 WHERE menu_id = 20091;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/ai', order_num = 820 WHERE menu_id = 20092;
UPDATE sys_menu SET parent_id = 20000, path = 'audit/aiLog', order_num = 830 WHERE menu_id = 20093;

-- 删除原分组菜单节点及其角色授权引用，并同步清理套餐菜单清单中的分组编号。
DELETE FROM sys_role_menu WHERE menu_id IN (20010,20020,20030,20040,20050,20060,20070,20080,20090);
DELETE FROM sys_menu WHERE menu_id IN (20010,20020,20030,20040,20050,20060,20070,20080,20090);
UPDATE sys_tenant_package SET menu_ids = REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(menu_ids, ',20010', ''), ',20020', ''), ',20030', ''), ',20040', ''), ',20050', ''), ',20060', ''), ',20070', ''), ',20080', ''), ',20090', '');

-- 2026-12-22 康教业务菜单按模块拆分为一级模块 + 二级页面，并新增训练科目库 / 训练工具库菜单与按钮权限。
-- 适用于已在运行的库；执行前请备份 sys_menu / sys_role_menu / sys_tenant_package。

-- 1. 置顶工作台，修正隐藏的机构资料直达入口
UPDATE sys_menu SET menu_name='工作台', parent_id=0, order_num=1, path='/focus/workbench', component='focus/workbench/index', menu_type='C', visible='0', status='0', icon='dashboard', perms='focus:workbench:view' WHERE menu_id=20001;
UPDATE sys_menu SET parent_id=0, order_num=999, path='/focus/org', component='focus/org/index', menu_type='C', visible='1', status='0', icon='#' WHERE menu_id=20002;

-- 2. 新增 9 个一级模块（替代原“康教业务”大菜单）
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20010,'儿童档案',0,2,'focus/child',NULL,'',1,0,'M','0','0','','focus-child',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20020,'评估管理',0,3,'focus/assessment',NULL,'',1,0,'M','0','0','','focus-assess',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20030,'计划管理',0,4,'focus/plan',NULL,'',1,0,'M','0','0','','focus-plan',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20040,'训练管理',0,5,'focus/train',NULL,'',1,0,'M','0','0','','focus-train',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20050,'报告管理',0,6,'focus/report',NULL,'',1,0,'M','0','0','','focus-report',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20060,'救助与结算',0,7,'focus/rescue',NULL,'',1,0,'M','0','0','','focus-rescue',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20070,'数据看板',0,8,'focus/dashboard',NULL,'',1,0,'M','0','0','','focus-dashboard',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20080,'配置中心',0,9,'focus/config',NULL,'',1,0,'M','0','0','','focus-config',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20090,'审计与 AI',0,10,'focus/audit',NULL,'',1,0,'M','0','0','','focus-audit',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=0,order_num=VALUES(order_num),path=VALUES(path),component=NULL,menu_type='M',visible='0',status='0',icon=VALUES(icon),update_time=NOW();

-- 3. 二级页面挂到对应一级模块下，保留原 URL 结构
UPDATE sys_menu SET menu_name='儿童档案', parent_id=20010, order_num=10, path='index', component='focus/child/index', menu_type='C', visible='0', status='0', icon='child-file', perms='focus:child:list' WHERE menu_id=20011;
UPDATE sys_menu SET menu_name='儿童档案详情', parent_id=20010, order_num=90, path='detail', component='focus/child/detail', menu_type='C', visible='1', status='0', icon='#', perms='focus:child:query' WHERE menu_id=20012;
UPDATE sys_menu SET menu_name='知情同意', parent_id=20010, order_num=20, path='consent', component='focus/consent/index', menu_type='C', visible='0', status='0', icon='consent', perms='focus:consent:list' WHERE menu_id=20013;
UPDATE sys_menu SET menu_name='转介与安置', parent_id=20010, order_num=30, path='referral', component='focus/referral/index', menu_type='C', visible='0', status='0', icon='referral', perms='focus:referral:list' WHERE menu_id=20014;
UPDATE sys_menu SET menu_name='跨机构授权', parent_id=20010, order_num=40, path='grant', component='focus/dataGrant/index', menu_type='C', visible='0', status='0', icon='grant', perms='focus:dataGrant:list' WHERE menu_id=20015;
UPDATE sys_menu SET menu_name='评估列表', parent_id=20020, order_num=10, path='index', component='focus/assessment/index', menu_type='C', visible='0', status='0', icon='assessment-list', perms='focus:assessment:list' WHERE menu_id=20021;
UPDATE sys_menu SET menu_name='评估详情', parent_id=20020, order_num=90, path='detail', component='focus/assessment/detail', menu_type='C', visible='1', status='0', icon='#', perms='focus:assessment:query' WHERE menu_id=20022;
UPDATE sys_menu SET menu_name='复评对比', parent_id=20020, order_num=91, path='compare', component='focus/assessment/compare', menu_type='C', visible='1', status='0', icon='#', perms='focus:assessment:compare' WHERE menu_id=20023;
UPDATE sys_menu SET menu_name='计划列表', parent_id=20030, order_num=10, path='index', component='focus/plan/index', menu_type='C', visible='0', status='0', icon='plan-list', perms='focus:plan:list' WHERE menu_id=20031;
UPDATE sys_menu SET menu_name='计划编辑器', parent_id=20030, order_num=90, path='edit', component='focus/plan/edit', menu_type='C', visible='1', status='0', icon='#', perms='focus:plan:edit' WHERE menu_id=20032;
UPDATE sys_menu SET menu_name='计划详情', parent_id=20030, order_num=91, path='detail', component='focus/plan/detail', menu_type='C', visible='1', status='0', icon='#', perms='focus:plan:query' WHERE menu_id=20033;
UPDATE sys_menu SET menu_name='阶段评量', parent_id=20030, order_num=20, path='review', component='focus/plan/review', menu_type='C', visible='0', status='0', icon='stage-review', perms='focus:stageReview:list' WHERE menu_id=20034;
UPDATE sys_menu SET menu_name='团队会议', parent_id=20030, order_num=30, path='meeting', component='focus/meeting/index', menu_type='C', visible='0', status='0', icon='meeting', perms='focus:meeting:list' WHERE menu_id=20035;
UPDATE sys_menu SET menu_name='训练计划', parent_id=20040, order_num=10, path='plan', component='focus/trainPlan/index', menu_type='C', visible='0', status='0', icon='train-plan', perms='focus:trainPlan:list' WHERE menu_id=20041;
UPDATE sys_menu SET menu_name='排课与考勤', parent_id=20040, order_num=20, path='schedule', component='focus/schedule/index', menu_type='C', visible='0', status='0', icon='schedule', perms='focus:schedule:list' WHERE menu_id=20042;
UPDATE sys_menu SET menu_name='训练记录', parent_id=20040, order_num=30, path='session', component='focus/session/index', menu_type='C', visible='0', status='0', icon='session', perms='focus:session:list' WHERE menu_id=20043;
UPDATE sys_menu SET menu_name='观察记录', parent_id=20040, order_num=40, path='observation', component='focus/observation/index', menu_type='C', visible='0', status='0', icon='observation', perms='focus:observation:list' WHERE menu_id=20044;
UPDATE sys_menu SET menu_name='阶段报告', parent_id=20050, order_num=10, path='index', component='focus/report/index', menu_type='C', visible='0', status='0', icon='report-file', perms='focus:report:list' WHERE menu_id=20051;
UPDATE sys_menu SET menu_name='报告详情', parent_id=20050, order_num=90, path='detail', component='focus/report/detail', menu_type='C', visible='1', status='0', icon='#', perms='focus:report:query' WHERE menu_id=20052;
UPDATE sys_menu SET menu_name='救助对象', parent_id=20060, order_num=10, path='record', component='focus/rescue/record/index', menu_type='C', visible='0', status='0', icon='rescue-record', perms='focus:rescue:list' WHERE menu_id=20061;
UPDATE sys_menu SET menu_name='服务记录', parent_id=20060, order_num=20, path='serviceLog', component='focus/rescue/serviceLog/index', menu_type='C', visible='0', status='0', icon='service-log', perms='focus:serviceLog:list' WHERE menu_id=20062;
UPDATE sys_menu SET menu_name='月度结算', parent_id=20060, order_num=30, path='settlement', component='focus/rescue/settlement/index', menu_type='C', visible='0', status='0', icon='settlement', perms='focus:settlement:list' WHERE menu_id=20063;
UPDATE sys_menu SET menu_name='机构看板', parent_id=20070, order_num=10, path='org', component='focus/dashboard/org', menu_type='C', visible='0', status='0', icon='org-dashboard', perms='focus:dashboard:org' WHERE menu_id=20071;
UPDATE sys_menu SET menu_name='教师工作量', parent_id=20070, order_num=20, path='workload', component='focus/dashboard/workload', menu_type='C', visible='0', status='0', icon='workload', perms='focus:dashboard:workload' WHERE menu_id=20072;
UPDATE sys_menu SET menu_name='维度与任务', parent_id=20080, order_num=10, path='dimension', component='focus/config/dimension', menu_type='C', visible='0', status='0', icon='dimension', perms='focus:config:dimension' WHERE menu_id=20081;
UPDATE sys_menu SET menu_name='阈值版本', parent_id=20080, order_num=20, path='threshold', component='focus/config/threshold', menu_type='C', visible='0', status='0', icon='threshold', perms='focus:config:threshold' WHERE menu_id=20082;
UPDATE sys_menu SET menu_name='关卡库', parent_id=20080, order_num=30, path='level', component='focus/config/level', menu_type='C', visible='0', status='0', icon='level', perms='focus:config:level' WHERE menu_id=20083;
UPDATE sys_menu SET menu_name='目标库', parent_id=20080, order_num=40, path='goalLibrary', component='focus/config/goalLibrary', menu_type='C', visible='0', status='0', icon='goal', perms='focus:config:goal' WHERE menu_id=20084;
UPDATE sys_menu SET menu_name='模板配置', parent_id=20080, order_num=50, path='template', component='focus/config/template', menu_type='C', visible='0', status='0', icon='template', perms='focus:config:template' WHERE menu_id=20085;
UPDATE sys_menu SET menu_name='训练科目库', parent_id=20080, order_num=60, path='subject', component='focus/config/subject', menu_type='C', visible='0', status='0', icon='subject', perms='focus:config:subject' WHERE menu_id=20086;
UPDATE sys_menu SET menu_name='训练工具库', parent_id=20080, order_num=70, path='tool', component='focus/config/tool', menu_type='C', visible='0', status='0', icon='toolbox', perms='focus:config:tool' WHERE menu_id=20087;
UPDATE sys_menu SET menu_name='审计日志', parent_id=20090, order_num=10, path='index', component='focus/audit/index', menu_type='C', visible='0', status='0', icon='audit', perms='focus:audit:list' WHERE menu_id=20091;
UPDATE sys_menu SET menu_name='AI 辅助', parent_id=20090, order_num=20, path='ai', component='focus/ai/index', menu_type='C', visible='0', status='0', icon='ai', perms='focus:ai:use' WHERE menu_id=20092;
UPDATE sys_menu SET menu_name='AI 使用记录', parent_id=20090, order_num=30, path='aiLog', component='focus/ai/log', menu_type='C', visible='0', status='0', icon='ai-log', perms='focus:ai:log' WHERE menu_id=20093;

-- 4. 新增训练科目库 / 训练工具库页面与按钮
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20086,'训练科目库',20080,60,'subject','focus/config/subject',NULL,1,0,'C','0','0','focus:config:subject','subject',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),order_num=VALUES(order_num),path=VALUES(path),component=VALUES(component),menu_type='C',visible='0',status='0',perms=VALUES(perms),icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (20087,'训练工具库',20080,70,'tool','focus/config/tool',NULL,1,0,'C','0','0','focus:config:tool','toolbox',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),order_num=VALUES(order_num),path=VALUES(path),component=VALUES(component),menu_type='C',visible='0',status='0',perms=VALUES(perms),icon=VALUES(icon),update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30075,'新增科目',20086,1,'','',NULL,1,0,'F','0','0','focus:config:subject:add','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30076,'编辑科目',20086,2,'','',NULL,1,0,'F','0','0','focus:config:subject:edit','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30077,'启停科目',20086,3,'','',NULL,1,0,'F','0','0','focus:config:subject:status','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30078,'新增训练工具',20087,1,'','',NULL,1,0,'F','0','0','focus:config:tool:add','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30079,'编辑训练工具',20087,2,'','',NULL,1,0,'F','0','0','focus:config:tool:edit','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();
INSERT INTO sys_menu (menu_id,menu_name,parent_id,order_num,path,component,query_param,is_frame,is_cache,menu_type,visible,status,perms,icon,create_dept,create_by,create_time,remark) VALUES (30080,'启停训练工具',20087,3,'','',NULL,1,0,'F','0','0','focus:config:tool:status','#',103,1,NOW(),'') ON DUPLICATE KEY UPDATE menu_name=VALUES(menu_name),parent_id=VALUES(parent_id),perms=VALUES(perms),menu_type='F',status='0',update_time=NOW();

-- 5. 为已授权原大菜单下任一子页面的角色补齐新模块父节点授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT DISTINCT rm.role_id, m.parent_id FROM sys_role_menu rm
JOIN (
SELECT 20011 AS child_id, 20010 AS parent_id UNION ALL SELECT 20012 AS child_id, 20010 AS parent_id UNION ALL SELECT 20013 AS child_id, 20010 AS parent_id UNION ALL SELECT 20014 AS child_id, 20010 AS parent_id UNION ALL SELECT 20015 AS child_id, 20010 AS parent_id UNION ALL SELECT 20021 AS child_id, 20020 AS parent_id UNION ALL SELECT 20022 AS child_id, 20020 AS parent_id UNION ALL SELECT 20023 AS child_id, 20020 AS parent_id UNION ALL SELECT 20031 AS child_id, 20030 AS parent_id UNION ALL SELECT 20032 AS child_id, 20030 AS parent_id UNION ALL SELECT 20033 AS child_id, 20030 AS parent_id UNION ALL SELECT 20034 AS child_id, 20030 AS parent_id UNION ALL SELECT 20035 AS child_id, 20030 AS parent_id UNION ALL SELECT 20041 AS child_id, 20040 AS parent_id UNION ALL SELECT 20042 AS child_id, 20040 AS parent_id UNION ALL SELECT 20043 AS child_id, 20040 AS parent_id UNION ALL SELECT 20044 AS child_id, 20040 AS parent_id UNION ALL SELECT 20051 AS child_id, 20050 AS parent_id UNION ALL SELECT 20052 AS child_id, 20050 AS parent_id UNION ALL SELECT 20061 AS child_id, 20060 AS parent_id UNION ALL SELECT 20062 AS child_id, 20060 AS parent_id UNION ALL SELECT 20063 AS child_id, 20060 AS parent_id UNION ALL SELECT 20071 AS child_id, 20070 AS parent_id UNION ALL SELECT 20072 AS child_id, 20070 AS parent_id UNION ALL SELECT 20081 AS child_id, 20080 AS parent_id UNION ALL SELECT 20082 AS child_id, 20080 AS parent_id UNION ALL SELECT 20083 AS child_id, 20080 AS parent_id UNION ALL SELECT 20084 AS child_id, 20080 AS parent_id UNION ALL SELECT 20085 AS child_id, 20080 AS parent_id UNION ALL SELECT 20086 AS child_id, 20080 AS parent_id UNION ALL SELECT 20087 AS child_id, 20080 AS parent_id UNION ALL SELECT 20091 AS child_id, 20090 AS parent_id UNION ALL SELECT 20092 AS child_id, 20090 AS parent_id UNION ALL SELECT 20093 AS child_id, 20090 AS parent_id
) m ON rm.menu_id = m.child_id;

-- 6. 管理员角色补充训练科目库 / 训练工具库页面与按钮授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id FROM sys_role r
CROSS JOIN (SELECT 20086 AS menu_id UNION ALL SELECT 20087 UNION ALL SELECT 30075 UNION ALL SELECT 30076 UNION ALL SELECT 30077 UNION ALL SELECT 30078 UNION ALL SELECT 30079 UNION ALL SELECT 30080) m
WHERE r.role_key = 'admin' OR r.role_id = 1;

-- 7. 清理教师/治疗师/医师角色中不应拥有的审计导出权限，移除旧“康教业务”大菜单
DELETE rm FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE r.role_key IN ('focus_teacher','focus_therapist','focus_doctor') AND rm.menu_id = 30071;
DELETE FROM sys_role_menu WHERE menu_id = 20000;
DELETE FROM sys_menu WHERE menu_id = 20000;

-- 8. 同步更新租户套餐菜单清单（替换旧大菜单为模块父节点，并追加科目库 / 工具库及按钮）
UPDATE sys_tenant_package SET menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' WHERE package_id = 3001;
UPDATE sys_tenant_package SET menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' WHERE package_id = 3002;
UPDATE sys_tenant_package SET menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' WHERE package_id = 3003;
UPDATE sys_tenant_package SET menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,20092,20093,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30072,30073,30074,30075,30076,30077,30078,30079,30080' WHERE package_id = 3004;


-- 2026-12-22 训练科目库 / 训练工具库 / 关卡库扩展
-- 适用于已运行库：新增表、母版种子、演示租户种子，并扩展关卡为 5 类训练工具 14 个关卡。

CREATE TABLE IF NOT EXISTS `focus_subject` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` varchar(20) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '000000' COMMENT '租户编号',
  `subject_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '科目编码',
  `subject_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '科目名称',
  `category` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '能力分类（注意/记忆/感知/执行/社交/放松）',
  `dimension_codes` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关联训练维度（逗号分隔）',
  `age_range` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '适用年龄',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '科目说明',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '1' COMMENT '状态（1启用 0停用）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `del_flag` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志',
  `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subject_code` (`tenant_id`,`subject_code`)
) ENGINE=InnoDB AUTO_INCREMENT=20700 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练科目库';

CREATE TABLE IF NOT EXISTS `focus_train_tool` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `tenant_id` varchar(20) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '000000' COMMENT '租户编号',
  `tool_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '工具编码（与关卡 game_type 对应）',
  `tool_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '工具名称',
  `subject_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '所属科目编码',
  `play_guide` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '玩法说明',
  `train_hint` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '训练目标提示',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '1' COMMENT '状态（1启用 0停用）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `del_flag` char(1) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志',
  `create_dept` bigint DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tool_code` (`tenant_id`,`tool_code`)
) ENGINE=InnoDB AUTO_INCREMENT=20700 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='训练工具库';

-- 母版科目（000000）
INSERT INTO `focus_subject` (`id`,`tenant_id`,`subject_code`,`subject_name`,`category`,`dimension_codes`,`age_range`,`description`,`status`,`sort_order`,`del_flag`,`create_time`) VALUES
(20501,'000000','ATT-FIND','视觉搜寻','注意','P-EY,S-SP','4-9','在较多干扰图案中快速找到目标，训练视觉注意与空间扫描。','1',1,'0',NOW()),
(20502,'000000','ATT-SCHULTE','注意稳定性','注意','P-EY,S-SP','4-10','按照数字顺序持续寻找目标，训练注意稳定性与手眼协调。','1',2,'0',NOW()),
(20503,'000000','MEM-GRID','工作记忆','记忆','P-EM,S-SP','4-10','观察并记住目标卡片的位置，再逐一复现，训练短时工作记忆。','1',3,'0',NOW()),
(20504,'000000','SENSORY-SOUND','听觉辨别','感知','P-EY,P-SI','4-9','听辨常见物品的语音名称并找到对应图片，训练听觉辨别与词图匹配。','1',4,'0',NOW()),
(20505,'000000','REACT-RHYTHM','反应抑制','执行','S-SC,P-EM','4-9','根据红绿灯信号做出点击或等待反应，训练抑制控制与规则理解。','1',5,'0',NOW()),
(20506,'000000','BODY-BALANCE','身体平衡','感知','S-SC,S-PR','4-10','通过重心转移与姿势控制训练身体平衡和本体觉。','1',6,'0',NOW()),
(20507,'000000','TACTILE-TOUCH','触觉辨识','感知','S-TC','4-9','通过触摸不同材质与形状进行辨别，降低触觉敏感并提升辨识力。','1',7,'0',NOW()),
(20508,'000000','SOCIAL-PLAY','情景社交','社交','P-SI,P-TN','4-10','在情景游戏中练习轮流、等待与互动回应，提升社交沟通能力。','1',8,'0',NOW())
ON DUPLICATE KEY UPDATE `subject_name`=VALUES(`subject_name`),`category`=VALUES(`category`),`dimension_codes`=VALUES(`dimension_codes`),`age_range`=VALUES(`age_range`),`description`=VALUES(`description`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);

-- 母版工具（000000）
INSERT INTO `focus_train_tool` (`id`,`tenant_id`,`tool_code`,`tool_name`,`subject_code`,`play_guide`,`train_hint`,`status`,`sort_order`,`del_flag`,`create_time`) VALUES
(20601,'000000','find_symbol','找一找·目标搜寻','ATT-FIND','观察示例目标图案，在一组卡片中找出相同图案并点击；难度越高干扰卡片越多。','先让儿童看清目标，再开始寻找；点击错误时温和提示，不催促。','1',1,'0',NOW()),
(20602,'000000','memory_grid','记忆方格','MEM-GRID','九宫格中会先亮起若干目标卡片，记住它们的位置，再逐一找出刚才亮起的卡片。','引导儿童先看完整轮展示再动手，可轻声复述位置帮助记忆。','1',2,'0',NOW()),
(20603,'000000','schulte_grid','舒尔特方格','ATT-SCHULTE','按 1、2、3……的顺序依次点击数字方格；L1 为 2×2，L2/L3 为 3×3。','提醒儿童按顺序找数字，可先指出下一个数字的位置。','1',3,'0',NOW()),
(20604,'000000','sound_match','听音辨图','SENSORY-SOUND','听语音说出的物品名称，在图片卡片中找出对应物品并点击。','可重复播放语音；必要时展示文字提示，确认儿童听清后再选择。','1',4,'0',NOW()),
(20605,'000000','go_nogo','节奏红绿灯','REACT-RHYTHM','屏幕会随机亮起绿灯或红灯；绿灯亮时点击按钮，红灯亮时停一停不点击。','强调红灯时手放好不点击；儿童等待成功也要及时表扬。','1',5,'0',NOW())
ON DUPLICATE KEY UPDATE `tool_name`=VALUES(`tool_name`),`subject_code`=VALUES(`subject_code`),`play_guide`=VALUES(`play_guide`),`train_hint`=VALUES(`train_hint`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);

-- 其余租户复制母版科目 / 工具
INSERT INTO `focus_subject` (`tenant_id`,`subject_code`,`subject_name`,`category`,`dimension_codes`,`age_range`,`description`,`status`,`sort_order`,`del_flag`,`create_time`)
SELECT t.tenant_id, m.subject_code, m.subject_name, m.category, m.dimension_codes, m.age_range, m.description, m.status, m.sort_order, '0', NOW()
FROM sys_tenant t JOIN focus_subject m ON m.tenant_id='000000' AND m.del_flag='0'
WHERE t.tenant_id <> '000000'
  AND NOT EXISTS (SELECT 1 FROM focus_subject x WHERE x.tenant_id=t.tenant_id AND x.subject_code=m.subject_code);

INSERT INTO `focus_train_tool` (`tenant_id`,`tool_code`,`tool_name`,`subject_code`,`play_guide`,`train_hint`,`status`,`sort_order`,`del_flag`,`create_time`)
SELECT t.tenant_id, m.tool_code, m.tool_name, m.subject_code, m.play_guide, m.train_hint, m.status, m.sort_order, '0', NOW()
FROM sys_tenant t JOIN focus_train_tool m ON m.tenant_id='000000' AND m.del_flag='0'
WHERE t.tenant_id <> '000000'
  AND NOT EXISTS (SELECT 1 FROM focus_train_tool x WHERE x.tenant_id=t.tenant_id AND x.tool_code=m.tool_code);

-- 母版关卡库扩展为 14 个关卡，覆盖 5 类训练工具
UPDATE focus_level SET level_name='找一找·森林伙伴', dimensions='P-EY,S-SP', difficulty='1', game_type='find_symbol', duration_sec=180, age_range='4-8', sort_order=1,
  play_desc='森林伙伴卡片中藏着一个和示例相同的图案，仔细找一找，找到就轻轻点一下它。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-01';
UPDATE focus_level SET level_name='找一找·海洋寻宝', dimensions='P-EY,S-SP', difficulty='2', game_type='find_symbol', duration_sec=210, age_range='4-9', sort_order=2,
  play_desc='海洋里藏着许多宝贝，看清目标图案，在一组卡片里把它找出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-02';
UPDATE focus_level SET level_name='找一找·星空密码', dimensions='S-SP,P-EM', difficulty='3', game_type='find_symbol', duration_sec=240, age_range='5-10', sort_order=3,
  play_desc='星星卡片变多了，看清目标图案，耐心地把它从星空中找出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-03';
UPDATE focus_level SET level_name='记忆方格·水果篮', dimensions='P-EM,S-SP', difficulty='1', game_type='memory_grid', duration_sec=180, age_range='4-8', sort_order=4,
  play_desc='先记住哪些水果卡片亮起来，等它们藏好后，再一张一张点出来。', asset_version='v2' WHERE tenant_id='000000' AND level_code='LV-04';
INSERT INTO focus_level (`id`,`tenant_id`,`level_code`,`level_name`,`dimensions`,`difficulty`,`play_desc`,`duration_sec`,`age_range`,`asset_version`,`game_type`,`status`,`sort_order`,`remark`,`del_flag`,`create_time`) VALUES
(20305,'000000','LV-05','记忆方格·动物回家','P-EM,S-SP','2','小动物们亮起来啦，记住它们的位置，等藏好后帮它们一张张回家。',210,'4-9','v2','memory_grid','1',5,'','0',NOW()),
(20306,'000000','LV-06','记忆方格·彩虹挑战','P-EM,S-SP','3','彩虹卡片亮起更多啦，仔细记住每一张的位置，再按顺序找出来。',240,'5-10','v2','memory_grid','1',6,'','0',NOW()),
(20307,'000000','LV-07','舒尔特方格·数字小火车','S-SP,P-EY','1','从数字 1 开始，按顺序轻轻点数字，把数字小火车慢慢开起来。',180,'4-8','v2','schulte_grid','1',7,'','0',NOW()),
(20308,'000000','LV-08','舒尔特方格·彩色星球','S-SP,P-EY','2','数字藏在彩色星球方格中，按 1 到 9 的顺序把它们一一点亮。',210,'4-9','v2','schulte_grid','1',8,'','0',NOW()),
(20309,'000000','LV-09','舒尔特方格·数字冲刺','S-SP,P-EY','3','方格里的数字更多了，保持专注，按顺序又快又准地点完它们。',240,'5-10','v2','schulte_grid','1',9,'','0',NOW()),
(20310,'000000','LV-10','听音辨图·农场音乐会','P-EY,S-CO','1','听一听语音说的是什么，在农场图片卡片中找出对应的物品并点击。',180,'4-8','v2','sound_match','1',10,'','0',NOW()),
(20311,'000000','LV-11','听音辨图·乐器小乐队','P-EY,P-SI','2','小乐队开始演奏啦，听清物品名称，再找出对应的图片卡片。',210,'4-9','v2','sound_match','1',11,'','0',NOW()),
(20312,'000000','LV-12','听音辨图·森林音乐会','P-EY,P-SI','3','森林音乐会里声音更多了，仔细听清楚再选择对应的图片。',240,'5-10','v2','sound_match','1',12,'','0',NOW()),
(20313,'000000','LV-13','节奏红绿灯·稳稳出发','S-SC,P-EM','1','看到绿灯亮起就轻轻点一下，看到红灯亮起就停一停，手放好先不点。',180,'4-8','v2','go_nogo','1',13,'','0',NOW()),
(20314,'000000','LV-14','节奏红绿灯·森林小路','S-SC,P-EM','2','走过森林小路，绿灯亮时点一下前进，红灯亮时停下来等一等。',210,'4-9','v2','go_nogo','1',14,'','0',NOW())
ON DUPLICATE KEY UPDATE `level_name`=VALUES(`level_name`),`dimensions`=VALUES(`dimensions`),`difficulty`=VALUES(`difficulty`),`play_desc`=VALUES(`play_desc`),`duration_sec`=VALUES(`duration_sec`),`age_range`=VALUES(`age_range`),`asset_version`=VALUES(`asset_version`),`game_type`=VALUES(`game_type`),`status`=VALUES(`status`),`sort_order`=VALUES(`sort_order`);


-- ===== 追加同步结束 =====


-- ===== 2.0 T25 增量（2026-12-23）：库表/字典/参数/菜单/套餐/角色模板 =====
-- 2.0 新增 37 张表（10 张核心表按 SDD 3.3 原文 + 27 张按 SDD 3.4 字段清单落地）
-- 1 早期筛查记录
create table if not exists focus_screen_record (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  screen_no varchar(24) not null comment '筛查编号（SCR-YYYYMMDD-0001）',
  child_id bigint default null comment '儿童ID（筛查先于建档，可空）',
  temp_child_name_enc varchar(200) default null comment '临时儿童姓名（加密）',
  temp_guardian_phone_enc varchar(255) default null comment '临时监护人手机号（加密）',
  temp_guardian_phone_hash varchar(64) default null comment '临时手机号哈希（匹配用）',
  birth_date date default null comment '出生日期',
  guardian_user_id bigint not null comment '家长账号ID（focus_family_guardian.id）',
  consent_id bigint not null comment '筛查视频单独同意ID',
  guardian_consent_snapshot_json json default null comment '同意快照（模板版本、签署时间、范围位）',
  status char(1) not null default '0' comment '状态（0待分析 1分析中 2已完成 3分析失败 4已作废）',
  upload_duration_sec int not null default 0 comment '上传视频时长（秒）',
  model_version_id bigint default null comment '筛查模型版本ID',
  result_level char(1) default null comment '提示档位（1建议关注 2建议进一步了解 3建议寻求专业评估）',
  dim_scores_json json default null comment '维度得分（仅维度码与分数，不含病名）',
  clips_json json default null comment '关键片段（时间区间+标签+描述，不含路径）',
  next_steps varchar(1000) default null comment '下一步建议（经 DS16 无诊断词校验）',
  analysis_started_at datetime default null comment '分析开始时间',
  analysis_finished_at datetime default null comment '分析完成时间',
  fail_reason varchar(500) default null comment '失败原因',
  retry_count tinyint not null default 0 comment '重试次数',
  video_deleted_at datetime default null comment '视频删除时间',
  video_delete_reason char(1) default null comment '视频删除原因（1分析完成 2家长手动 3到期 4撤回同意 5作废）',
  data_source char(1) not null default '1' comment '来源（focus_data_source_2，1筛查）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_screen_no (tenant_id, screen_no),
  key idx_screen_guardian (guardian_user_id, create_time),
  key idx_screen_child (child_id),
  key idx_screen_status (tenant_id, status, create_time)
) engine=innodb comment='早期筛查记录';

-- 2 筛查视频存储任务
create table if not exists focus_screen_video_job (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  job_id varchar(64) not null comment '任务ID（UUID）',
  screen_id bigint not null comment '筛查记录ID',
  bucket varchar(100) not null comment '对象存储桶（私有）',
  object_key_enc varchar(500) not null comment '对象键（加密，列表不返回）',
  file_size bigint not null default 0 comment '文件大小（字节）',
  duration_sec int not null default 0 comment '视频时长（秒）',
  upload_status char(1) not null default '0' comment '上传状态（0待上传 1已上传）',
  store_status char(1) not null default '1' comment '存储状态（1已存 2已删除 3待删除）',
  retention_days_snapshot tinyint not null default 0 comment '留存天数快照（0–7）',
  expire_at datetime default null comment '到期时间（0 表示分析完成后立即）',
  delete_reason char(1) default null comment '删除原因（1分析完成 2家长手动 3到期 4撤回同意 5作废）',
  deleted_at datetime default null comment '删除时间',
  delete_audit_id bigint default null comment '删除审计ID',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_video_job (job_id),
  key idx_video_screen (screen_id),
  key idx_video_purge (store_status, expire_at)
) engine=innodb comment='筛查视频存储任务';

-- 3 辅助检查单
create table if not exists focus_assist_exam (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  exam_no varchar(24) not null comment '辅助检查编号（AE-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  assessment_id bigint not null comment '关联评估ID',
  exam_type char(1) not null comment '类型（1眼动 2脑电 3行为标注 4其他）',
  initiator_id bigint not null comment '发起人ID',
  exam_date date not null comment '检查日期',
  device_id bigint default null comment '设备ID（可空）',
  consent_id bigint not null comment '辅助检查单独同意ID',
  status char(1) not null default '0' comment '状态（0待采集 1采集中 2待解读 3已确认 4已作废）',
  quality_flag char(1) not null default '0' comment '质控标记（0正常 1需重采 2待补录 3需复核）',
  quality_note varchar(500) default null comment '质控说明',
  quality_resolved_flag char(1) not null default '0' comment '质控是否已处置（0否 1是）',
  eye_metrics_json json default null comment '眼动指标（fix_latency/stability/target_ratio/revisit/calibration_passed/sample_sec）',
  eeg_json json default null comment '脑电结构化字段（device_org/report_date/bands/indicators/report_file_id）',
  annotation_file_id bigint default null comment '行为标注视频文件ID',
  kappa decimal(4,2) default null comment '双人标注一致性κ',
  doctor_opinion varchar(4000) default null comment '医师综合意见（AI 草稿不得写入）',
  review_conclusion char(1) default null comment '复核结论（1认可 2部分认可 3不认可）',
  doctor_id bigint default null comment '确认医师ID',
  sign_json json default null comment '电子签名（签名值、时间、证书指纹）',
  ai_draft_json json default null comment 'AI 草稿（只读展示，带 AI 标识）',
  ai_draft_flag char(1) not null default '0' comment '是否 AI 草稿（0否 1是）',
  confirmed_at datetime default null comment '医师确认时间',
  data_source char(1) not null default '4' comment '来源（focus_data_source_2，4辅助检查/10模拟数据）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_exam_no (tenant_id, exam_no),
  key idx_exam_assess (assessment_id, exam_type, status),
  key idx_exam_child (child_id, exam_date)
) engine=innodb comment='辅助检查单';

-- 4 数字疗法处方
create table if not exists focus_dtx_prescription (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  rx_no varchar(24) not null comment '处方编号（RX-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint not null comment '个别化计划ID',
  iep_version int not null comment 'IEP 版本号',
  goal_ids_json json not null comment '短期目标ID数组（≥1）',
  frequency_per_week tinyint not null default 3 comment '每周次数',
  duration_limit_min smallint not null default 15 comment '单次时长上限（分钟，≤30）',
  cycle_start date not null comment '周期开始',
  cycle_end date not null comment '周期结束',
  status char(1) not null default '0' comment '状态（0草稿 1执行中 2已完成 3已停用）',
  prescriber_id bigint not null comment '开方人ID',
  stop_reason varchar(500) default null comment '停用原因',
  ai_suggest_flag char(1) not null default '0' comment '是否 AI 建议草稿',
  data_source char(1) not null default '5' comment '来源（focus_data_source_2，5数字疗法）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_rx_no (tenant_id, rx_no),
  key idx_rx_child (child_id, status),
  key idx_rx_plan (iep_plan_id, status)
) engine=innodb comment='数字疗法处方';

-- 5 数字疗法场次
create table if not exists focus_dtx_session (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  session_id varchar(64) not null comment '端侧会话ID（幂等键，租户内唯一）',
  rx_id bigint not null comment '处方ID',
  child_id bigint not null comment '儿童ID',
  scene_id bigint not null comment '场景ID',
  scene_version varchar(20) not null comment '场景版本快照',
  started_at datetime not null comment '开始时间',
  ended_at datetime default null comment '结束时间',
  duration_sec int not null default 0 comment '时长（秒，服务端按上限截断）',
  duration_limit_snapshot int not null comment '单次上限快照（秒）',
  completion_rate decimal(5,2) default null comment '完成度（%）',
  interaction_rounds int not null default 0 comment '互动轮次',
  target_hits_json json default null comment '目标行为命中（目标码、次数、时间点）',
  avg_reaction_ms int default null comment '平均反应时（毫秒）',
  initiative_count int not null default 0 comment '主动发起次数',
  end_reason char(1) default null comment '结束原因（1正常完成 2达到时长上限 3一键中止 4安全词 5异常中断）',
  safety_confirm_json json default null comment '开始前确认（成人陪同、晕动提示）',
  device_mode char(1) not null default '1' comment '设备模式（1桌面 2PICO WebXR 3平板）',
  sync_status char(1) not null default '1' comment '同步状态（1已同步）',
  data_source char(1) not null default '5' comment '来源（focus_data_source_2，5数字疗法/10模拟）',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_session_id (tenant_id, session_id),
  key idx_session_rx (rx_id),
  key idx_session_child (child_id, started_at)
) engine=innodb comment='数字疗法场次';

-- 6 家庭训练任务
create table if not exists focus_home_task (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_no varchar(24) not null comment '任务编号（HT-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint default null comment '个别化计划ID（学校简版任务可空）',
  goal_id bigint default null comment '短期目标ID（学校简版任务可空）',
  issuer_id bigint not null comment '下发人ID',
  source_type char(1) not null default '1' comment '来源（1治疗师/医师 2学校教师简版）',
  title varchar(200) not null comment '任务名称',
  description varchar(2000) default null comment '任务说明',
  media_ids_json json default null comment '示范图文/短视频文件ID数组',
  frequency varchar(100) default null comment '建议频次描述',
  suggest_duration_min smallint default null comment '建议时长（分钟）',
  due_date date default null comment '截止日期',
  checkin_require varchar(500) default null comment '打卡要求',
  status char(1) not null default '0' comment '状态（0待打卡 1待点评 2已点评 3已过期 4已关闭）',
  batch_id varchar(64) default null comment '批量下发批次号',
  template_id bigint default null comment '来源模板ID',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2，6家庭）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_task_no (tenant_id, task_no),
  key idx_task_child (child_id, status),
  key idx_task_goal (goal_id, status),
  key idx_task_batch (batch_id)
) engine=innodb comment='家庭训练任务';

-- 7 课堂快评
create table if not exists focus_classroom_observation (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（学校租户）',
  obs_no varchar(24) not null comment '快评编号（CO-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  school_tenant_id varchar(20) not null comment '学校租户编号',
  observer_id bigint not null comment '观察教师ID',
  scene char(1) not null comment '场景（1课堂 2课间 3活动）',
  score_attention tinyint not null comment '注意力（1–5）',
  score_emotion tinyint not null comment '情绪（1–5）',
  score_peer tinyint not null comment '同伴交往（1–5）',
  score_task tinyint not null comment '任务完成（1–5）',
  score_rule tinyint not null comment '规则遵循（1–5）',
  note varchar(1000) default null comment '备注',
  observed_at datetime not null comment '观察时间',
  mode char(1) not null default '1' comment '模式（1在线 2离线暂存）',
  status char(1) not null default '0' comment '状态（0草稿 1已提交 2已复核）',
  sync_key varchar(64) not null comment '端侧幂等键',
  submitted_at datetime default null comment '提交时间',
  reviewer_id bigint default null comment '复核人ID',
  review_comment varchar(500) default null comment '复核意见',
  data_source char(1) not null default '7' comment '来源（focus_data_source_2，7学校）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_classroom_sync (tenant_id, sync_key),
  unique key uk_classroom_no (tenant_id, obs_no),
  key idx_classroom_child (child_id, observed_at),
  key idx_classroom_school (school_tenant_id, status)
) engine=innodb comment='课堂快评';

-- 8 跨机构转介闭环
create table if not exists focus_cross_org_referral (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（发起租户）',
  referral_no varchar(24) not null comment '转介编号（RL-YYMM-0001）',
  child_id bigint default null comment '儿童ID（筛查转介可空）',
  global_id bigint default null comment '主索引ID（可空）',
  from_tenant_id varchar(20) not null comment '发起租户',
  to_tenant_id varchar(20) not null comment '接收租户',
  source_type char(1) not null default '2' comment '来源（1筛查转介 2机构转介 3手动）',
  source_screen_id bigint default null comment '来源筛查记录ID',
  source_referral_id bigint default null comment '来源 v1.0 转介ID（只读兼容）',
  share_scope char(1) not null default '1' comment '共享范围（1仅报告摘要 2报告全文 3评估 4计划）',
  share_days smallint not null default 30 comment '共享天数（筛查默认30，可配上限90；机构间1–30）',
  purpose varchar(500) not null comment '转介用途',
  status char(1) not null default '0' comment '状态（0草稿 1待家长确认 2待接收 3已接案 4服务中 5已完成 6已关闭）',
  close_type char(1) default null comment '关闭类型（1家长拒绝 2接收拒绝 3超时过期 4发起方撤回 5其他）',
  close_reason varchar(500) default null comment '关闭原因',
  expire_at datetime default null comment '当前阶段到期时间',
  remind_at datetime default null comment '提醒时间（到期前24小时）',
  remind_sent_at datetime default null comment '提醒发送时间（SDD 增补，幂等）',
  parent_guardian_id bigint default null comment '确认家长ID',
  parent_confirmed_at datetime default null comment '家长确认时间',
  reject_reason varchar(500) default null comment '拒收原因',
  accepted_by bigint default null comment '接案人ID',
  accepted_at datetime default null comment '接案时间',
  service_started_at datetime default null comment '开始服务时间',
  finished_at datetime default null comment '完成时间',
  grant_id bigint default null comment '共享授权ID',
  parent_referral_id bigint default null comment '重发来源旧单ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_referral_loop_no (referral_no),
  key idx_ref_loop_to (to_tenant_id, status),
  key idx_ref_loop_from (from_tenant_id, status),
  key idx_ref_loop_screen (source_screen_id, status),
  key idx_ref_loop_expire (status, expire_at),
  key idx_ref_loop_parent (parent_referral_id)
) engine=innodb comment='跨机构转介闭环';

-- 9 跨机构共享授权
create table if not exists focus_data_share_grant (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000，平台级）',
  grant_no varchar(24) not null comment '授权编号（SG-YYMM-0001）',
  child_id bigint not null comment '儿童ID',
  global_id bigint default null comment '主索引ID',
  from_tenant_id varchar(20) not null comment '授权方租户',
  to_tenant_id varchar(20) not null comment '接收方租户',
  source_referral_id bigint default null comment '来源转介单ID',
  scopes_json json not null comment '授权范围（档案摘要/评估/报告/计划 + 字段范围）',
  share_days smallint not null comment '授权天数（1–30）',
  start_time datetime not null comment '开始时间',
  expire_at datetime not null comment '到期时间',
  purpose varchar(500) not null comment '用途',
  status char(1) not null default '1' comment '状态（1有效 2已撤销 3已过期）',
  parent_guardian_id bigint not null comment '授权家长ID（主监护人）',
  receiver_confirmed_by bigint default null comment '接收机构确认人',
  receiver_confirmed_at datetime default null comment '接收机构确认时间',
  renew_count tinyint not null default 0 comment '续期次数',
  last_renew_at datetime default null comment '最近续期时间',
  revoked_by bigint default null comment '撤回人',
  revoke_reason varchar(500) default null comment '撤回原因',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_grant_no (grant_no),
  key idx_grant_target (child_id, to_tenant_id, status),
  key idx_grant_guardian (parent_guardian_id, status),
  key idx_grant_expire (status, expire_at)
) engine=innodb comment='跨机构共享授权';

-- 10 全域儿童主索引
create table if not exists focus_child_global_index (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000，平台级）',
  global_no varchar(24) not null comment '主索引编号（GL-YYYY-######）',
  name_enc varchar(200) not null comment '姓名（加密）',
  name_hash varchar(64) not null comment '姓名哈希（匹配键）',
  phone_hash varchar(64) default null comment '监护人手机号哈希（匹配键）',
  guardian_phone_enc varchar(255) default null comment '监护人手机号（加密）',
  guardian_name varchar(50) default null comment '监护人姓名',
  guardian_id_tail4 char(4) default null comment '监护人证件尾号4位',
  birth_date date not null comment '出生日期',
  region_code varchar(20) default null comment '行政区划码',
  status char(1) not null default '1' comment '状态（1正常 2已合并 3已停用）',
  duplicate_candidate_flag char(1) not null default '0' comment '是否存在疑似重复候选（只提示不合并）',
  merged_into_id bigint default null comment '合并入主索引ID',
  merged_at datetime default null comment '合并时间',
  remark varchar(500) default null comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint, create_by bigint, create_time datetime, update_by bigint, update_time datetime,
  primary key (id),
  unique key uk_global_no (global_no),
  key idx_global_match (name_hash, phone_hash, birth_date),
  key idx_global_region (region_code, status)
) engine=innodb comment='全域儿童主索引（平台级）';

create table if not exists focus_screen_lead (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  lead_no varchar(24) not null comment '线索编号（LD-YYYYMMDD-0001）',
  screen_id bigint comment '来源筛查记录ID',
  child_name varchar(50) comment '儿童姓名（脱敏展示）',
  guardian_phone_enc varchar(255) comment '监护人手机号（加密）',
  guardian_phone_hash varchar(64) comment '监护人手机号哈希',
  source char(1) not null default '1' comment '来源（1筛查转介 2手动）',
  owner_user_id bigint comment '归属线索负责人',
  status char(1) not null default '0' comment '状态（0待联系 1已预约 2已到店 3已评估 4已关闭）',
  last_follow_at datetime comment '最近跟进时间',
  closed_reason char(1) comment '关闭原因（1已建档 2家长放弃 3联系不上 4重复线索 5其他）',
  converted_child_id bigint comment '转建档后的儿童ID',
  data_source char(1) not null default '1' comment '来源（focus_data_source_2：1筛查 9AI 10模拟）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_screen_lead_no (tenant_id, lead_no),
  key idx_lead_screen (tenant_id, screen_id),
  key idx_lead_status_owner (tenant_id, status, owner_user_id)
) engine=innodb comment='机构筛查线索';

create table if not exists focus_screen_lead_follow (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  lead_id bigint not null comment '线索ID',
  from_status char(1) comment '原状态',
  to_status char(1) not null comment '新状态',
  note varchar(500) comment '跟进说明',
  operator_id bigint not null comment '操作人ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_lead_follow (lead_id, create_time),
  key idx_lead_follow_operator (operator_id)
) engine=innodb comment='筛查线索跟进记录（只追加）';

create table if not exists focus_screen_model_version (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  version_no varchar(20) not null comment '模型版本号',
  name varchar(100) not null comment '模型版本名称',
  online_date date comment '上线日期',
  age_range_min tinyint comment '适用年龄下限',
  age_range_max tinyint comment '适用年龄上限',
  threshold_json json comment '阈值配置',
  model_desc varchar(500) comment '模型说明',
  status char(1) not null default '0' comment '状态（0草稿 1已上线 2已下线 3已回滚）',
  is_current char(1) not null default '0' comment '是否当前生效版本（0否 1是）',
  rollback_from_id bigint comment '回滚来源版本ID',
  published_by bigint comment '发布人ID',
  published_at datetime comment '发布时间',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_screen_model_ver (tenant_id, version_no),
  key idx_screen_model_current (tenant_id, is_current),
  key idx_screen_model_status (tenant_id, status)
) engine=innodb comment='筛查模型与阈值版本';

create table if not exists focus_assist_annotation (
  id bigint not null comment '主键ID（annotation_id）',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  exam_id bigint not null comment '辅助检查单ID',
  start_ms int not null comment '开始毫秒',
  end_ms int not null comment '结束毫秒',
  behavior_tag char(1) not null comment '行为标签（focus_behavior_tag）',
  annotator char(1) not null comment '标注人（1A 2B）',
  confidence decimal(4,2) comment '置信度/一致度',
  note varchar(200) comment '标注备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_annot_exam_annotator (exam_id, annotator),
  key idx_annot_exam_tag (exam_id, behavior_tag)
) engine=innodb comment='行为标注明细';

create table if not exists focus_device (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  device_no varchar(50) not null comment '设备编号',
  name varchar(100) not null comment '设备名称',
  device_type char(1) not null default '4' comment '设备类型（1眼动仪 2脑电仪 3平板 4其他）',
  model varchar(100) comment '设备型号',
  calibrate_date date comment '校准日期',
  status char(1) not null default '1' comment '状态（1启用 2停用 3维护）',
  last_used_at datetime comment '最近使用时间',
  remark varchar(500) comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_device_no (tenant_id, device_no),
  key idx_device_status_type (tenant_id, status, device_type)
) engine=innodb comment='设备台账';

create table if not exists focus_dtx_scene (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  scene_code varchar(30) not null comment '场景编码',
  name varchar(100) not null comment '场景名称',
  version_no varchar(20) not null comment '版本号',
  scene_type char(1) not null comment '场景类型（1 VR社交情景 2 互动游戏化 3 大模型对话）',
  target_skills_json json comment '目标技能',
  carrier char(1) not null default '1' comment '载体（1 WebXR 2 桌面降级 3 平板）',
  age_range varchar(20) comment '适用年龄',
  duration_min tinyint comment '建议时长（分钟）',
  script_json json comment '场景脚本',
  difficulty_json json comment '难度配置',
  completion_rule varchar(500) comment '完成规则',
  assets_license_json json comment '素材授权信息',
  accessibility_json json comment '无障碍配置（四项布尔）',
  sensitivity_version varchar(20) comment '敏感词版本',
  status char(1) not null default '0' comment '状态（0草稿 1待审 2已上架 3已下架）',
  review_record_json json comment '审核记录',
  template_id bigint comment '来源模板ID',
  is_simulated char(1) not null default '0' comment '是否模拟数据（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_dtx_scene_ver (tenant_id, scene_code, version_no),
  key idx_dtx_scene_status (tenant_id, status, scene_type)
) engine=innodb comment='数字疗法场景库';

create table if not exists focus_dtx_rx_scene (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  rx_id bigint not null comment '处方ID',
  scene_id bigint not null comment '场景ID',
  scene_version varchar(20) not null comment '场景版本快照',
  sort_order tinyint not null default 0 comment '排序',
  target_goal_id bigint comment '对应目标ID',
  params_json json comment '难度/时长覆盖参数',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_rx_scene (rx_id, scene_id),
  key idx_rx_scene_sort (rx_id, sort_order)
) engine=innodb comment='数字疗法处方场景明细';

create table if not exists focus_dtx_dialog_summary (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  session_id varchar(64) not null comment '场次ID',
  turn_count int not null default 0 comment '对话轮次',
  summary_text varchar(1000) comment '对话摘要（不含原文/音频）',
  safety_flag char(1) not null default '0' comment '安全标记（0正常 1敏感词 2家长求助 3需人工介入）',
  engine_type char(1) not null default '1' comment '引擎类型（1预置 2大模型）',
  model_version varchar(50) comment '模型版本',
  reviewed_flag char(1) not null default '0' comment '是否已抽检（0否 1是）',
  reviewer_id bigint comment '抽检人',
  review_time datetime comment '抽检时间',
  ai_flag char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_dialog_session_turn (session_id, turn_count),
  key idx_dialog_safety_review (safety_flag, reviewed_flag)
) engine=innodb comment='数字疗法对话摘要与抽检';

create table if not exists focus_family_guardian (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000）',
  phone_enc varchar(255) not null comment '手机号（加密）',
  phone_hash varchar(64) not null comment '手机号哈希',
  name varchar(50) comment '姓名（脱敏存储）',
  relation char(1) comment '与儿童关系（1父 2母 3祖辈 4其他）',
  status char(1) not null default '1' comment '状态（1正常 2已注销）',
  privacy_agreed_at datetime comment '隐私政策同意时间',
  last_login_at datetime comment '最近登录时间',
  notify_pref_json json comment '通知偏好',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_guardian_phone (phone_hash),
  key idx_guardian_status (status)
) engine=innodb comment='家长账号（跨租户）';

create table if not exists focus_family_binding (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（儿童所属机构）',
  guardian_id bigint not null comment '家长账号ID',
  child_id bigint not null comment '儿童ID',
  bind_source char(1) not null comment '绑定来源（1邀请码 2二维码 3治疗师派发）',
  is_primary char(1) not null default '0' comment '是否主监护人（0否 1是）',
  status char(1) not null default '1' comment '状态（1已绑定 2已解绑）',
  bind_at datetime comment '绑定时间',
  unbind_at datetime comment '解绑时间',
  unbind_reason varchar(500) comment '解绑原因',
  permissions_json json comment '权限集合',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_bind_guardian (guardian_id, status),
  key idx_bind_tenant_child (tenant_id, child_id, status),
  key idx_bind_child_primary (child_id, is_primary)
) engine=innodb comment='家长-儿童绑定（跨租户）';

create table if not exists focus_home_task_checkin (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_id bigint not null comment '任务ID',
  guardian_id bigint not null comment '打卡家长ID',
  content_text varchar(1000) comment '打卡文字内容',
  media_ids_json json comment '打卡媒体文件ID数组',
  media_duration_sec int not null default 0 comment '媒体时长（秒）',
  checkin_at datetime not null comment '打卡时间',
  is_late char(1) not null default '0' comment '是否超期（0否 1是）',
  late_flag char(1) not null default '0' comment '迟到标记（0否 1是）',
  audit_remark varchar(200) comment '审核备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_checkin_task (task_id),
  key idx_checkin_guardian (guardian_id, checkin_at)
) engine=innodb comment='家庭任务打卡';

create table if not exists focus_home_task_comment (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  task_id bigint not null comment '任务ID',
  checkin_id bigint comment '打卡ID',
  author_id bigint not null comment '点评人ID',
  content varchar(1000) comment '点评内容',
  voice_file_id bigint comment '语音点评文件ID',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_comment_task_time (task_id, create_time),
  key idx_comment_author (author_id)
) engine=innodb comment='家庭任务点评（只追加）';

create table if not exists focus_supervision_appointment (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  guardian_id bigint not null comment '家长ID',
  child_id bigint not null comment '儿童ID',
  prefer_slots_json json comment '期望时段',
  question_desc varchar(1000) comment '问题描述',
  status char(1) not null default '0' comment '状态（0待确认 1已确认 2已完成 3已取消）',
  confirm_time datetime comment '确认时间',
  way char(1) comment '方式（1电话 2到店 3线上）',
  therapist_id bigint comment '治疗师ID',
  cancel_reason varchar(500) comment '取消原因',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_sup_guardian (tenant_id, guardian_id, status),
  key idx_sup_therapist (therapist_id, status)
) engine=innodb comment='远程督导预约';

create table if not exists focus_guidance_content (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  content_no varchar(24) not null comment '内容编号',
  title varchar(200) not null comment '标题',
  dimension varchar(20) not null comment '维度（专注/情绪/社交/语言/生活自理）',
  age_min tinyint comment '年龄下限',
  age_max tinyint comment '年龄上限',
  scene_tags_json json comment '场景标签',
  content_type char(1) not null comment '类型（1图文 2短视频）',
  media_ids_json json comment '媒体文件ID数组',
  body longtext comment '正文内容',
  status char(1) not null default '0' comment '状态（0草稿 1待审 2已上架 3已下架）',
  author_id bigint comment '作者ID',
  reviewer_id bigint comment '审核人ID',
  view_count int not null default 0 comment '浏览次数',
  is_ai_generated char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_guidance_no (tenant_id, content_no),
  key idx_guidance_status_dim (tenant_id, status, dimension, age_min)
) engine=innodb comment='居家干预指导库';

create table if not exists focus_family_observation (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  child_id bigint not null comment '儿童ID',
  guardian_id bigint not null comment '家长ID',
  scene char(1) not null comment '场景（1家庭 2外出）',
  behavior_tags_json json comment '行为标签',
  freq_or_duration varchar(100) comment '频次或时长',
  context_desc varchar(1000) comment '情境描述',
  photo_file_ids_json json comment '照片文件ID数组',
  status char(1) not null default '1' comment '状态（1已提交 2已复核 3已退回）',
  reviewer_id bigint comment '复核人',
  review_comment varchar(500) comment '复核意见',
  mirror_observation_id bigint comment '对应专业观察镜像ID',
  data_source char(1) not null default '6' comment '来源（focus_data_source_2，6家庭）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_famobs_child_time (tenant_id, child_id, create_time),
  key idx_famobs_guardian (guardian_id),
  key idx_famobs_mirror (mirror_observation_id)
) engine=innodb comment='家庭观察记录';

create table if not exists focus_strategy_template (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  tpl_no varchar(24) not null comment '模板编号',
  category char(1) not null comment '分类（1视觉支持 2任务分解 3社交故事 4代币强化 5感统调节 6沟通支持）',
  title varchar(200) not null comment '标题',
  scene_desc varchar(500) comment '适用场景',
  steps_json json comment '步骤',
  materials_json json comment '材料',
  caution varchar(500) comment '注意事项',
  is_system char(1) not null default '0' comment '是否系统内置（0否 1是）',
  status char(1) not null default '0' comment '状态（0草稿 1已上架 2已下架）',
  is_ai_generated char(1) not null default '0' comment '是否 AI 生成（0否 1是）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_strategy_tpl_no (tenant_id, tpl_no),
  key idx_strategy_tpl_cat (tenant_id, category, status)
) engine=innodb comment='支持策略模板库';

create table if not exists focus_support_strategy_card (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  card_no varchar(24) not null comment '策略卡编号',
  child_id bigint not null comment '儿童ID',
  iep_plan_id bigint comment 'IEP计划ID',
  iep_version int comment 'IEP版本',
  goal_id bigint comment '目标ID',
  school_tenant_id varchar(20) comment '学校租户编号',
  created_by bigint comment '创建人',
  source char(1) not null comment '来源（1模板 2目标一键生成 3AI生成 4自定义）',
  template_id bigint comment '模板ID',
  visual_support text comment '视觉支持',
  task_breakdown text comment '任务分解',
  seat_env text comment '座位与环境',
  reinforcement text comment '强化方式',
  exit_criteria text comment '退出标准',
  quick_eval_suggest text comment '快评建议',
  status char(1) not null default '0' comment '状态（0草稿 1已确认 2已停用）',
  ai_flag char(1) not null default '0' comment '是否带 AI 标识（0否 1是）',
  confirmed_by bigint comment '确认人',
  confirmed_at datetime comment '确认时间',
  used_count int not null default 0 comment '使用次数',
  last_used_at datetime comment '最近使用时间',
  version_no int not null default 1 comment '版本号',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_strategy_card_no (tenant_id, card_no),
  key idx_card_child_goal (child_id, goal_id, status),
  key idx_card_plan_ver (iep_plan_id, iep_version)
) engine=innodb comment='课堂适配策略卡';

create table if not exists focus_itinerant_record (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  record_no varchar(24) not null comment '巡回记录编号',
  itinerant_teacher_id bigint not null comment '巡回教师ID',
  school_tenant_id varchar(20) not null comment '学校租户编号',
  child_id bigint comment '儿童ID（可空，校级记录）',
  visit_at datetime not null comment '到访时间',
  problem varchar(1000) comment '问题描述',
  suggestion varchar(1000) comment '指导建议',
  next_plan varchar(1000) comment '下一步计划',
  purpose_tag varchar(100) comment '目的标签',
  status char(1) not null default '1' comment '状态（1已提交 2已阅）',
  append_json json comment '追加跟进记录数组',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_itinerant_no (tenant_id, record_no),
  key idx_itinerant_teacher (itinerant_teacher_id, visit_at),
  key idx_itinerant_school (school_tenant_id, visit_at)
) engine=innodb comment='巡回指导记录';

create table if not exists focus_child_index_link (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  global_id bigint not null comment '主索引ID',
  child_id bigint not null comment '儿童ID',
  source_type char(1) not null comment '来源（1筛查 2机构建档 3学校）',
  link_status char(1) not null default '1' comment '状态（1有效 2已拆分 3已回滚）',
  linked_at datetime not null comment '挂接时间',
  unlinked_at datetime comment '解除挂接时间',
  operator_id bigint comment '操作人',
  remark varchar(500) comment '备注',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_link_global (global_id, link_status),
  key idx_link_tenant_child (tenant_id, child_id, link_status)
) engine=innodb comment='主索引挂接（平台级）';

create table if not exists focus_referral_event (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  referral_id bigint not null comment '转介单ID',
  action varchar(20) not null comment '动作（draft/submit/confirm/reject/accept/start/complete/close/expire/withdraw/resend）',
  operator_id bigint comment '操作人',
  note varchar(500) comment '事件说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_ref_event_time (referral_id, create_time),
  key idx_ref_event_operator (operator_id)
) engine=innodb comment='转介事件（只追加）';

create table if not exists focus_data_access_log (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（访问方）',
  grant_id bigint not null comment '授权ID',
  child_id bigint not null comment '儿童ID',
  to_tenant_id varchar(20) not null comment '访问租户',
  user_id bigint comment '访问用户',
  scope_key varchar(30) comment '访问范围键',
  access_time datetime not null comment '访问时间',
  access_desc varchar(200) comment '访问说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  primary key (id),
  key idx_access_grant_time (grant_id, access_time),
  key idx_access_tenant_time (to_tenant_id, access_time),
  key idx_access_user (user_id)
) engine=innodb comment='授权访问日志（只追加）';

create table if not exists focus_eval_reference (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（引用方）',
  ref_no varchar(24) not null comment '复用引用编号',
  grant_id bigint not null comment '共享授权ID',
  source_tenant_id varchar(20) not null comment '来源租户',
  to_tenant_id varchar(20) not null comment '引用租户',
  source_assessment_id bigint not null comment '源评估ID',
  source_assessment_no varchar(24) comment '源评估编号',
  source_date date comment '源评估日期',
  source_scores_json json comment '源评估只读快照',
  referenced_by bigint comment '引用人',
  referenced_at datetime comment '引用时间',
  purpose varchar(500) comment '引用用途',
  is_reassessment char(1) not null default '0' comment '是否复评（0否 1是）',
  new_assessment_id bigint comment '复评新建评估ID',
  status char(1) not null default '1' comment '状态（1有效 2已失效）',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_eval_ref_no (ref_no),
  key idx_eval_ref_grant (grant_id),
  key idx_eval_ref_source (source_assessment_id),
  key idx_eval_ref_to (to_tenant_id, status)
) engine=innodb comment='评估复用引用（跨租户）';

create table if not exists focus_collab_team (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（主责机构）',
  child_id bigint not null comment '儿童ID',
  name varchar(200) not null comment '团队名称',
  status char(1) not null default '1' comment '状态（1进行中 2已解散）',
  created_by bigint comment '创建人',
  created_at datetime comment '创建时间',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_team_child_status (child_id, status),
  key idx_team_tenant (tenant_id)
) engine=innodb comment='五维协同团队（P1）';

create table if not exists focus_collab_member (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  role_dim char(1) not null comment '角色维度（1医 2教 3康 4家 5社）',
  member_type char(1) not null comment '成员类型（1平台用户 2家长）',
  member_id_ref bigint not null comment '成员ID引用',
  scope_json json comment '授权范围',
  join_at datetime comment '加入时间',
  leave_at datetime comment '离开时间',
  invited_by bigint comment '邀请人',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_member_team (team_id),
  key idx_member_ref (member_type, member_id_ref),
  key idx_member_role (role_dim)
) engine=innodb comment='协同成员（P1）';

create table if not exists focus_collab_task (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  title varchar(200) not null comment '任务标题',
  assignee_member_id bigint comment '经办成员ID',
  due_date date comment '截止日期',
  status char(1) not null default '0' comment '状态（0待办 1进行中 2已完成 3已取消）',
  description varchar(1000) comment '任务说明',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_ctask_team_status (team_id, status),
  key idx_ctask_assignee (assignee_member_id),
  key idx_ctask_due (due_date)
) engine=innodb comment='协同任务（P1）';

create table if not exists focus_collab_meeting (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号',
  team_id bigint not null comment '团队ID',
  meeting_at datetime not null comment '会议时间',
  form char(1) comment '形式（1线上 2线下）',
  participants_json json comment '参会人员',
  minutes longtext comment '会议纪要',
  next_follow varchar(1000) comment '后续跟进',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  key idx_cmeeting_team_time (team_id, meeting_at)
) engine=innodb comment='协同会议（P1）';

create table if not exists focus_metric_definition (
  id bigint not null comment '主键ID',
  tenant_id varchar(20) not null default '000000' comment '租户编号（固定000000）',
  metric_code varchar(50) not null comment '指标编码',
  name varchar(100) not null comment '指标名称',
  definition_text varchar(1000) comment '口径定义',
  formula_json json comment '计算公式',
  unit varchar(20) comment '单位',
  format varchar(20) comment '展示格式',
  source_hint varchar(200) comment '数据来源提示',
  status char(1) not null default '0' comment '状态（0草稿 1已发布 2停用）',
  version_no varchar(20) not null comment '版本号',
  published_at datetime comment '发布时间',
  published_by bigint comment '发布人',
  owner varchar(50) comment '口径负责人',
  del_flag char(1) not null default '0' comment '删除标志',
  create_dept bigint default null comment '创建部门',
  create_by bigint default null comment '创建者',
  create_time datetime default null comment '创建时间',
  update_by bigint default null comment '更新者',
  update_time datetime default null comment '更新时间',
  primary key (id),
  unique key uk_metric_ver (metric_code, version_no),
  key idx_metric_status (metric_code, status),
  key idx_metric_published (published_at)
) engine=innodb comment='标准指标口径（平台级，P1）';

-- 2.0 既有表增量改造（12 张表；幂等：information_schema 判断后再 ALTER）
drop procedure if exists sp_focus_2_add_col;
delimiter $$
create procedure sp_focus_2_add_col(in p_table varchar(64), in p_col varchar(64), in p_ddl text)
begin
  if not exists (select 1 from information_schema.columns where table_schema = database() and table_name = p_table and column_name = p_col) then
    set @s = concat('alter table `', p_table, '` add column ', p_ddl);
    prepare stmt from @s; execute stmt; deallocate prepare stmt;
  end if;
end$$
drop procedure if exists sp_focus_2_add_idx$$
create procedure sp_focus_2_add_idx(in p_table varchar(64), in p_idx varchar(64), in p_cols varchar(255))
begin
  if not exists (select 1 from information_schema.statistics where table_schema = database() and table_name = p_table and index_name = p_idx) then
    set @s = concat('alter table `', p_table, '` add index `', p_idx, '` (', p_cols, ')');
    prepare stmt from @s; execute stmt; deallocate prepare stmt;
  end if;
end$$
delimiter ;
call sp_focus_2_add_col('focus_child', 'gl_id', 'gl_id bigint default null comment ''全域儿童主索引ID''');
call sp_focus_2_add_col('focus_child', 'index_link_status', 'index_link_status char(1) not null default ''0'' comment ''主索引挂接状态（0未挂接 1已挂接 2已拆分 3待复核）''');
call sp_focus_2_add_col('focus_child', 'primary_guardian_id', 'primary_guardian_id bigint default null comment ''主监护人ID''');
call sp_focus_2_add_col('focus_consent_record', 'scope_withdraw_json', 'scope_withdraw_json json default null comment ''单项撤回记录（scopeBit、时间、原因）''');
call sp_focus_2_add_col('focus_referral', 'cross_org_referral_id', 'cross_org_referral_id bigint default null comment ''对应 2.0 跨机构转介ID（只读兼容回填）''');
call sp_focus_2_add_col('focus_assessment', 'assist_summary_json', 'assist_summary_json json default null comment ''辅助检查只读快照''');
call sp_focus_2_add_col('focus_assessment', 'source_eval_ref_id', 'source_eval_ref_id bigint default null comment ''评估复用引用ID''');
call sp_focus_2_add_col('focus_assessment', 'is_reassessment', 'is_reassessment char(1) not null default ''0'' comment ''是否复评（0否 1是）''');
call sp_focus_2_add_col('focus_stage_review', 'reference_basis_json', 'reference_basis_json json default null comment ''课堂快评/策略卡/家庭训练只读快照''');
call sp_focus_2_add_col('focus_observation', 'mirror_from_type', 'mirror_from_type char(1) default null comment ''镜像来源类型（4家庭 5学校）''');
call sp_focus_2_add_col('focus_observation', 'mirror_from_id', 'mirror_from_id bigint default null comment ''镜像来源记录ID''');
call sp_focus_2_add_col('focus_schedule', 'resource_type', 'resource_type char(1) not null default ''1'' comment ''资源类型（1常规 2资源教室）''');
call sp_focus_2_add_col('focus_schedule', 'room_id', 'room_id bigint default null comment ''资源教室ID''');
call sp_focus_2_add_col('focus_schedule', 'is_pullout', 'is_pullout char(1) not null default ''0'' comment ''是否抽离（0否 1是）''');
call sp_focus_2_add_col('focus_training_session', 'resource_type', 'resource_type char(1) not null default ''1'' comment ''资源类型（1常规 2资源教室）''');
call sp_focus_2_add_col('focus_training_session', 'room_id', 'room_id bigint default null comment ''资源教室ID''');
call sp_focus_2_add_col('focus_training_session', 'is_pullout', 'is_pullout char(1) not null default ''0'' comment ''是否抽离（0否 1是）''');
call sp_focus_2_add_col('focus_report', 'section_meta_json', 'section_meta_json json default null comment ''v2报告区块元数据''');
call sp_focus_2_add_col('focus_report', 'snapshot_version', 'snapshot_version tinyint not null default ''1'' comment ''报告快照版本（2.0写2）''');
call sp_focus_2_add_col('focus_data_grant', 'migrated_grant_id', 'migrated_grant_id bigint default null comment ''迁移后的共享授权ID''');
call sp_focus_2_add_col('focus_data_grant', 'migrated_at', 'migrated_at datetime default null comment ''迁移时间''');
call sp_focus_2_add_col('focus_ai_generation_log', 'sample_flag', 'sample_flag char(1) not null default ''0'' comment ''是否抽检样本（0否 1是）''');
call sp_focus_2_add_col('focus_ai_generation_log', 'review_status', 'review_status char(1) not null default ''0'' comment ''抽检状态（0未抽检 1合格 2需整改）''');
call sp_focus_2_add_col('focus_ai_generation_log', 'reviewer_id', 'reviewer_id bigint default null comment ''抽检人''');
call sp_focus_2_add_col('focus_ai_generation_log', 'review_time', 'review_time datetime default null comment ''抽检时间''');
call sp_focus_2_add_col('focus_audit_log', 'reason', 'reason varchar(500) default null comment ''强制原因（VIDEO_DELETE/INDEX_MERGE/INDEX_SPLIT/GRANT_REVOKE/SAFETY_EVENT/LEAD_CLOSE/REFERRAL_CLOSE等）''');
call sp_focus_2_add_idx('focus_child', 'idx_child_gl', 'tenant_id, gl_id');
call sp_focus_2_add_idx('focus_assessment', 'idx_assess_eval_ref', 'source_eval_ref_id');
call sp_focus_2_add_idx('focus_observation', 'idx_obs_mirror', 'mirror_from_type, mirror_from_id');
call sp_focus_2_add_idx('focus_schedule', 'idx_sched_room', 'tenant_id, resource_type, room_id, plan_date');
call sp_focus_2_add_idx('focus_ai_generation_log', 'idx_ai_review', 'tenant_id, review_status, create_time');
drop procedure if exists sp_focus_2_add_col;
drop procedure if exists sp_focus_2_add_idx;

-- 2.0 字典：52 类新增（000000 母版）
insert ignore into sys_dict_type values(21001, '000000', '筛查记录状态', 'focus_screen_status', 103, 1, sysdate(), null, null, '筛查记录状态');
insert ignore into sys_dict_data values(22001, '000000', 1, '待分析', '0', 'focus_screen_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待分析');
insert ignore into sys_dict_data values(22002, '000000', 2, '分析中', '1', 'focus_screen_status', '' , '', 'N', 103, 1, sysdate(), null, null, '分析中');
insert ignore into sys_dict_data values(22003, '000000', 3, '已完成', '2', 'focus_screen_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已完成');
insert ignore into sys_dict_data values(22004, '000000', 4, '分析失败', '3', 'focus_screen_status', '' , '', 'N', 103, 1, sysdate(), null, null, '分析失败');
insert ignore into sys_dict_data values(22005, '000000', 5, '已作废', '4', 'focus_screen_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已作废');
insert ignore into sys_dict_type values(21002, '000000', '筛查结果提示档位', 'focus_screen_result_level', 103, 1, sysdate(), null, null, '筛查结果提示档位');
insert ignore into sys_dict_data values(22006, '000000', 1, '建议关注', '1', 'focus_screen_result_level', '' , '', 'Y', 103, 1, sysdate(), null, null, '建议关注');
insert ignore into sys_dict_data values(22007, '000000', 2, '建议进一步了解', '2', 'focus_screen_result_level', '' , '', 'N', 103, 1, sysdate(), null, null, '建议进一步了解');
insert ignore into sys_dict_data values(22008, '000000', 3, '建议寻求专业评估', '3', 'focus_screen_result_level', '' , '', 'N', 103, 1, sysdate(), null, null, '建议寻求专业评估');
insert ignore into sys_dict_type values(21003, '000000', '筛查视频存储状态', 'focus_screen_video_store_status', 103, 1, sysdate(), null, null, '筛查视频存储状态');
insert ignore into sys_dict_data values(22009, '000000', 1, '已存', '1', 'focus_screen_video_store_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '已存');
insert ignore into sys_dict_data values(22010, '000000', 2, '已删除', '2', 'focus_screen_video_store_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已删除');
insert ignore into sys_dict_data values(22011, '000000', 3, '待删除', '3', 'focus_screen_video_store_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待删除');
insert ignore into sys_dict_type values(21004, '000000', '筛查视频删除原因', 'focus_screen_video_delete_reason', 103, 1, sysdate(), null, null, '筛查视频删除原因');
insert ignore into sys_dict_data values(22012, '000000', 1, '分析完成', '1', 'focus_screen_video_delete_reason', '' , '', 'Y', 103, 1, sysdate(), null, null, '分析完成');
insert ignore into sys_dict_data values(22013, '000000', 2, '家长手动', '2', 'focus_screen_video_delete_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '家长手动');
insert ignore into sys_dict_data values(22014, '000000', 3, '到期', '3', 'focus_screen_video_delete_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '到期');
insert ignore into sys_dict_data values(22015, '000000', 4, '撤回同意', '4', 'focus_screen_video_delete_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '撤回同意');
insert ignore into sys_dict_data values(22016, '000000', 5, '作废', '5', 'focus_screen_video_delete_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '作废');
insert ignore into sys_dict_type values(21005, '000000', '筛查线索状态', 'focus_screen_lead_status', 103, 1, sysdate(), null, null, '筛查线索状态');
insert ignore into sys_dict_data values(22017, '000000', 1, '待联系', '0', 'focus_screen_lead_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待联系');
insert ignore into sys_dict_data values(22018, '000000', 2, '已预约', '1', 'focus_screen_lead_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已预约');
insert ignore into sys_dict_data values(22019, '000000', 3, '已到店', '2', 'focus_screen_lead_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已到店');
insert ignore into sys_dict_data values(22020, '000000', 4, '已评估', '3', 'focus_screen_lead_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已评估');
insert ignore into sys_dict_data values(22021, '000000', 5, '已关闭', '4', 'focus_screen_lead_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已关闭');
insert ignore into sys_dict_type values(21006, '000000', '筛查线索来源', 'focus_screen_lead_source', 103, 1, sysdate(), null, null, '筛查线索来源');
insert ignore into sys_dict_data values(22022, '000000', 1, '筛查转介', '1', 'focus_screen_lead_source', '' , '', 'Y', 103, 1, sysdate(), null, null, '筛查转介');
insert ignore into sys_dict_data values(22023, '000000', 2, '手动', '2', 'focus_screen_lead_source', '' , '', 'N', 103, 1, sysdate(), null, null, '手动');
insert ignore into sys_dict_type values(21007, '000000', '筛查线索关闭原因', 'focus_screen_lead_closed_reason', 103, 1, sysdate(), null, null, '筛查线索关闭原因');
insert ignore into sys_dict_data values(22024, '000000', 1, '已建档', '1', 'focus_screen_lead_closed_reason', '' , '', 'Y', 103, 1, sysdate(), null, null, '已建档');
insert ignore into sys_dict_data values(22025, '000000', 2, '家长放弃', '2', 'focus_screen_lead_closed_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '家长放弃');
insert ignore into sys_dict_data values(22026, '000000', 3, '联系不上', '3', 'focus_screen_lead_closed_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '联系不上');
insert ignore into sys_dict_data values(22027, '000000', 4, '重复线索', '4', 'focus_screen_lead_closed_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '重复线索');
insert ignore into sys_dict_data values(22028, '000000', 5, '其他', '5', 'focus_screen_lead_closed_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21008, '000000', '筛查模型版本状态', 'focus_screen_model_status', 103, 1, sysdate(), null, null, '筛查模型版本状态');
insert ignore into sys_dict_data values(22029, '000000', 1, '草稿', '0', 'focus_screen_model_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22030, '000000', 2, '已上线', '1', 'focus_screen_model_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已上线');
insert ignore into sys_dict_data values(22031, '000000', 3, '已下线', '2', 'focus_screen_model_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已下线');
insert ignore into sys_dict_data values(22032, '000000', 4, '已回滚', '3', 'focus_screen_model_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已回滚');
insert ignore into sys_dict_type values(21009, '000000', '辅助检查类型', 'focus_assist_exam_type', 103, 1, sysdate(), null, null, '辅助检查类型');
insert ignore into sys_dict_data values(22033, '000000', 1, '眼动', '1', 'focus_assist_exam_type', '' , '', 'Y', 103, 1, sysdate(), null, null, '眼动');
insert ignore into sys_dict_data values(22034, '000000', 2, '脑电', '2', 'focus_assist_exam_type', '' , '', 'N', 103, 1, sysdate(), null, null, '脑电');
insert ignore into sys_dict_data values(22035, '000000', 3, '行为标注', '3', 'focus_assist_exam_type', '' , '', 'N', 103, 1, sysdate(), null, null, '行为标注');
insert ignore into sys_dict_data values(22036, '000000', 4, '其他', '4', 'focus_assist_exam_type', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21010, '000000', '辅助检查状态', 'focus_assist_exam_status', 103, 1, sysdate(), null, null, '辅助检查状态');
insert ignore into sys_dict_data values(22037, '000000', 1, '待采集', '0', 'focus_assist_exam_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待采集');
insert ignore into sys_dict_data values(22038, '000000', 2, '采集中', '1', 'focus_assist_exam_status', '' , '', 'N', 103, 1, sysdate(), null, null, '采集中');
insert ignore into sys_dict_data values(22039, '000000', 3, '待解读', '2', 'focus_assist_exam_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待解读');
insert ignore into sys_dict_data values(22040, '000000', 4, '已确认', '3', 'focus_assist_exam_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已确认');
insert ignore into sys_dict_data values(22041, '000000', 5, '已作废', '4', 'focus_assist_exam_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已作废');
insert ignore into sys_dict_type values(21011, '000000', '辅助检查质控标记', 'focus_assist_quality_flag', 103, 1, sysdate(), null, null, '辅助检查质控标记');
insert ignore into sys_dict_data values(22042, '000000', 1, '正常', '0', 'focus_assist_quality_flag', '' , '', 'Y', 103, 1, sysdate(), null, null, '正常');
insert ignore into sys_dict_data values(22043, '000000', 2, '需重采', '1', 'focus_assist_quality_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '需重采');
insert ignore into sys_dict_data values(22044, '000000', 3, '待补录', '2', 'focus_assist_quality_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '待补录');
insert ignore into sys_dict_data values(22045, '000000', 4, '需复核', '3', 'focus_assist_quality_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '需复核');
insert ignore into sys_dict_type values(21012, '000000', '辅助检查复核结论', 'focus_assist_review_conclusion', 103, 1, sysdate(), null, null, '辅助检查复核结论');
insert ignore into sys_dict_data values(22046, '000000', 1, '认可', '1', 'focus_assist_review_conclusion', '' , '', 'Y', 103, 1, sysdate(), null, null, '认可');
insert ignore into sys_dict_data values(22047, '000000', 2, '部分认可', '2', 'focus_assist_review_conclusion', '' , '', 'N', 103, 1, sysdate(), null, null, '部分认可');
insert ignore into sys_dict_data values(22048, '000000', 3, '不认可', '3', 'focus_assist_review_conclusion', '' , '', 'N', 103, 1, sysdate(), null, null, '不认可');
insert ignore into sys_dict_type values(21013, '000000', '行为标注标签', 'focus_behavior_tag', 103, 1, sysdate(), null, null, '行为标注标签');
insert ignore into sys_dict_data values(22049, '000000', 1, '目光接触', '1', 'focus_behavior_tag', '' , '', 'Y', 103, 1, sysdate(), null, null, '目光接触');
insert ignore into sys_dict_data values(22050, '000000', 2, '共同注意', '2', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '共同注意');
insert ignore into sys_dict_data values(22051, '000000', 3, '轮流', '3', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '轮流');
insert ignore into sys_dict_data values(22052, '000000', 4, '情绪调节', '4', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '情绪调节');
insert ignore into sys_dict_data values(22053, '000000', 5, '重复行为', '5', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '重复行为');
insert ignore into sys_dict_data values(22054, '000000', 6, '语言回应', '6', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '语言回应');
insert ignore into sys_dict_data values(22055, '000000', 7, '其他', '7', 'focus_behavior_tag', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21014, '000000', '设备类型', 'focus_device_type', 103, 1, sysdate(), null, null, '设备类型');
insert ignore into sys_dict_data values(22056, '000000', 1, '眼动仪', '1', 'focus_device_type', '' , '', 'Y', 103, 1, sysdate(), null, null, '眼动仪');
insert ignore into sys_dict_data values(22057, '000000', 2, '脑电仪', '2', 'focus_device_type', '' , '', 'N', 103, 1, sysdate(), null, null, '脑电仪');
insert ignore into sys_dict_data values(22058, '000000', 3, '平板', '3', 'focus_device_type', '' , '', 'N', 103, 1, sysdate(), null, null, '平板');
insert ignore into sys_dict_data values(22059, '000000', 4, '其他', '4', 'focus_device_type', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21015, '000000', '设备状态', 'focus_device_status', 103, 1, sysdate(), null, null, '设备状态');
insert ignore into sys_dict_data values(22060, '000000', 1, '启用', '1', 'focus_device_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '启用');
insert ignore into sys_dict_data values(22061, '000000', 2, '停用', '2', 'focus_device_status', '' , '', 'N', 103, 1, sysdate(), null, null, '停用');
insert ignore into sys_dict_data values(22062, '000000', 3, '维护', '3', 'focus_device_status', '' , '', 'N', 103, 1, sysdate(), null, null, '维护');
insert ignore into sys_dict_type values(21016, '000000', '数疗场景类型', 'focus_dtx_scene_type', 103, 1, sysdate(), null, null, '数疗场景类型');
insert ignore into sys_dict_data values(22063, '000000', 1, 'VR 社交情景', '1', 'focus_dtx_scene_type', '' , '', 'Y', 103, 1, sysdate(), null, null, 'VR 社交情景');
insert ignore into sys_dict_data values(22064, '000000', 2, '互动游戏化', '2', 'focus_dtx_scene_type', '' , '', 'N', 103, 1, sysdate(), null, null, '互动游戏化');
insert ignore into sys_dict_data values(22065, '000000', 3, '大模型对话', '3', 'focus_dtx_scene_type', '' , '', 'N', 103, 1, sysdate(), null, null, '大模型对话');
insert ignore into sys_dict_type values(21017, '000000', '数疗场景载体', 'focus_dtx_scene_carrier', 103, 1, sysdate(), null, null, '数疗场景载体');
insert ignore into sys_dict_data values(22066, '000000', 1, 'WebXR', '1', 'focus_dtx_scene_carrier', '' , '', 'Y', 103, 1, sysdate(), null, null, 'WebXR');
insert ignore into sys_dict_data values(22067, '000000', 2, '桌面降级', '2', 'focus_dtx_scene_carrier', '' , '', 'N', 103, 1, sysdate(), null, null, '桌面降级');
insert ignore into sys_dict_data values(22068, '000000', 3, '平板', '3', 'focus_dtx_scene_carrier', '' , '', 'N', 103, 1, sysdate(), null, null, '平板');
insert ignore into sys_dict_type values(21018, '000000', '数疗场景状态', 'focus_dtx_scene_status', 103, 1, sysdate(), null, null, '数疗场景状态');
insert ignore into sys_dict_data values(22069, '000000', 1, '草稿', '0', 'focus_dtx_scene_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22070, '000000', 2, '待审', '1', 'focus_dtx_scene_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待审');
insert ignore into sys_dict_data values(22071, '000000', 3, '已上架', '2', 'focus_dtx_scene_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已上架');
insert ignore into sys_dict_data values(22072, '000000', 4, '已下架', '3', 'focus_dtx_scene_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已下架');
insert ignore into sys_dict_type values(21019, '000000', '数疗处方状态', 'focus_dtx_rx_status', 103, 1, sysdate(), null, null, '数疗处方状态');
insert ignore into sys_dict_data values(22073, '000000', 1, '草稿', '0', 'focus_dtx_rx_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22074, '000000', 2, '执行中', '1', 'focus_dtx_rx_status', '' , '', 'N', 103, 1, sysdate(), null, null, '执行中');
insert ignore into sys_dict_data values(22075, '000000', 3, '已完成', '2', 'focus_dtx_rx_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已完成');
insert ignore into sys_dict_data values(22076, '000000', 4, '已停用', '3', 'focus_dtx_rx_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已停用');
insert ignore into sys_dict_type values(21020, '000000', '数疗场次结束原因', 'focus_dtx_end_reason', 103, 1, sysdate(), null, null, '数疗场次结束原因');
insert ignore into sys_dict_data values(22077, '000000', 1, '正常完成', '1', 'focus_dtx_end_reason', '' , '', 'Y', 103, 1, sysdate(), null, null, '正常完成');
insert ignore into sys_dict_data values(22078, '000000', 2, '达到时长上限', '2', 'focus_dtx_end_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '达到时长上限');
insert ignore into sys_dict_data values(22079, '000000', 3, '一键中止', '3', 'focus_dtx_end_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '一键中止');
insert ignore into sys_dict_data values(22080, '000000', 4, '安全词', '4', 'focus_dtx_end_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '安全词');
insert ignore into sys_dict_data values(22081, '000000', 5, '异常中断', '5', 'focus_dtx_end_reason', '' , '', 'N', 103, 1, sysdate(), null, null, '异常中断');
insert ignore into sys_dict_type values(21021, '000000', '数疗对话安全标记', 'focus_dtx_safety_flag', 103, 1, sysdate(), null, null, '数疗对话安全标记');
insert ignore into sys_dict_data values(22082, '000000', 1, '正常', '0', 'focus_dtx_safety_flag', '' , '', 'Y', 103, 1, sysdate(), null, null, '正常');
insert ignore into sys_dict_data values(22083, '000000', 2, '触发敏感词', '1', 'focus_dtx_safety_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '触发敏感词');
insert ignore into sys_dict_data values(22084, '000000', 3, '家长求助', '2', 'focus_dtx_safety_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '家长求助');
insert ignore into sys_dict_data values(22085, '000000', 4, '需人工介入', '3', 'focus_dtx_safety_flag', '' , '', 'N', 103, 1, sysdate(), null, null, '需人工介入');
insert ignore into sys_dict_type values(21022, '000000', '数疗引擎类型', 'focus_dtx_engine_type', 103, 1, sysdate(), null, null, '数疗引擎类型');
insert ignore into sys_dict_data values(22086, '000000', 1, '预置话术', '1', 'focus_dtx_engine_type', '' , '', 'Y', 103, 1, sysdate(), null, null, '预置话术');
insert ignore into sys_dict_data values(22087, '000000', 2, '大模型', '2', 'focus_dtx_engine_type', '' , '', 'N', 103, 1, sysdate(), null, null, '大模型');
insert ignore into sys_dict_type values(21023, '000000', '家庭关系', 'focus_family_relation', 103, 1, sysdate(), null, null, '家庭关系');
insert ignore into sys_dict_data values(22088, '000000', 1, '父', '1', 'focus_family_relation', '' , '', 'Y', 103, 1, sysdate(), null, null, '父');
insert ignore into sys_dict_data values(22089, '000000', 2, '母', '2', 'focus_family_relation', '' , '', 'N', 103, 1, sysdate(), null, null, '母');
insert ignore into sys_dict_data values(22090, '000000', 3, '祖辈', '3', 'focus_family_relation', '' , '', 'N', 103, 1, sysdate(), null, null, '祖辈');
insert ignore into sys_dict_data values(22091, '000000', 4, '其他', '4', 'focus_family_relation', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21024, '000000', '家长账号状态', 'focus_family_guardian_status', 103, 1, sysdate(), null, null, '家长账号状态');
insert ignore into sys_dict_data values(22092, '000000', 1, '正常', '1', 'focus_family_guardian_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '正常');
insert ignore into sys_dict_data values(22093, '000000', 2, '已注销', '2', 'focus_family_guardian_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已注销');
insert ignore into sys_dict_type values(21025, '000000', '家庭绑定来源', 'focus_family_binding_source', 103, 1, sysdate(), null, null, '家庭绑定来源');
insert ignore into sys_dict_data values(22094, '000000', 1, '邀请码', '1', 'focus_family_binding_source', '' , '', 'Y', 103, 1, sysdate(), null, null, '邀请码');
insert ignore into sys_dict_data values(22095, '000000', 2, '二维码', '2', 'focus_family_binding_source', '' , '', 'N', 103, 1, sysdate(), null, null, '二维码');
insert ignore into sys_dict_data values(22096, '000000', 3, '治疗师派发', '3', 'focus_family_binding_source', '' , '', 'N', 103, 1, sysdate(), null, null, '治疗师派发');
insert ignore into sys_dict_type values(21026, '000000', '家庭绑定状态', 'focus_family_binding_status', 103, 1, sysdate(), null, null, '家庭绑定状态');
insert ignore into sys_dict_data values(22097, '000000', 1, '已绑定', '1', 'focus_family_binding_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '已绑定');
insert ignore into sys_dict_data values(22098, '000000', 2, '已解绑', '2', 'focus_family_binding_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已解绑');
insert ignore into sys_dict_type values(21027, '000000', '家庭任务来源', 'focus_home_task_source', 103, 1, sysdate(), null, null, '家庭任务来源');
insert ignore into sys_dict_data values(22099, '000000', 1, '治疗师或医师', '1', 'focus_home_task_source', '' , '', 'Y', 103, 1, sysdate(), null, null, '治疗师或医师');
insert ignore into sys_dict_data values(22100, '000000', 2, '学校教师简版', '2', 'focus_home_task_source', '' , '', 'N', 103, 1, sysdate(), null, null, '学校教师简版');
insert ignore into sys_dict_type values(21028, '000000', '家庭任务状态', 'focus_home_task_status', 103, 1, sysdate(), null, null, '家庭任务状态');
insert ignore into sys_dict_data values(22101, '000000', 1, '待打卡', '0', 'focus_home_task_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待打卡');
insert ignore into sys_dict_data values(22102, '000000', 2, '待点评', '1', 'focus_home_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待点评');
insert ignore into sys_dict_data values(22103, '000000', 3, '已点评', '2', 'focus_home_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已点评');
insert ignore into sys_dict_data values(22104, '000000', 4, '已过期', '3', 'focus_home_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已过期');
insert ignore into sys_dict_data values(22105, '000000', 5, '已关闭', '4', 'focus_home_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已关闭');
insert ignore into sys_dict_type values(21029, '000000', '远程督导状态', 'focus_supervision_status', 103, 1, sysdate(), null, null, '远程督导状态');
insert ignore into sys_dict_data values(22106, '000000', 1, '待确认', '0', 'focus_supervision_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待确认');
insert ignore into sys_dict_data values(22107, '000000', 2, '已确认', '1', 'focus_supervision_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已确认');
insert ignore into sys_dict_data values(22108, '000000', 3, '已完成', '2', 'focus_supervision_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已完成');
insert ignore into sys_dict_data values(22109, '000000', 4, '已取消', '3', 'focus_supervision_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已取消');
insert ignore into sys_dict_type values(21030, '000000', '远程督导方式', 'focus_supervision_way', 103, 1, sysdate(), null, null, '远程督导方式');
insert ignore into sys_dict_data values(22110, '000000', 1, '电话', '1', 'focus_supervision_way', '' , '', 'Y', 103, 1, sysdate(), null, null, '电话');
insert ignore into sys_dict_data values(22111, '000000', 2, '到店', '2', 'focus_supervision_way', '' , '', 'N', 103, 1, sysdate(), null, null, '到店');
insert ignore into sys_dict_data values(22112, '000000', 3, '线上', '3', 'focus_supervision_way', '' , '', 'N', 103, 1, sysdate(), null, null, '线上');
insert ignore into sys_dict_type values(21031, '000000', '指导内容状态', 'focus_guidance_status', 103, 1, sysdate(), null, null, '指导内容状态');
insert ignore into sys_dict_data values(22113, '000000', 1, '草稿', '0', 'focus_guidance_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22114, '000000', 2, '待审', '1', 'focus_guidance_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待审');
insert ignore into sys_dict_data values(22115, '000000', 3, '已上架', '2', 'focus_guidance_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已上架');
insert ignore into sys_dict_data values(22116, '000000', 4, '已下架', '3', 'focus_guidance_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已下架');
insert ignore into sys_dict_type values(21032, '000000', '指导内容维度', 'focus_guidance_dimension', 103, 1, sysdate(), null, null, '指导内容维度');
insert ignore into sys_dict_data values(22117, '000000', 1, '专注', '专注', 'focus_guidance_dimension', '' , '', 'Y', 103, 1, sysdate(), null, null, '专注');
insert ignore into sys_dict_data values(22118, '000000', 2, '情绪', '情绪', 'focus_guidance_dimension', '' , '', 'N', 103, 1, sysdate(), null, null, '情绪');
insert ignore into sys_dict_data values(22119, '000000', 3, '社交', '社交', 'focus_guidance_dimension', '' , '', 'N', 103, 1, sysdate(), null, null, '社交');
insert ignore into sys_dict_data values(22120, '000000', 4, '语言', '语言', 'focus_guidance_dimension', '' , '', 'N', 103, 1, sysdate(), null, null, '语言');
insert ignore into sys_dict_data values(22121, '000000', 5, '生活自理', '生活自理', 'focus_guidance_dimension', '' , '', 'N', 103, 1, sysdate(), null, null, '生活自理');
insert ignore into sys_dict_type values(21033, '000000', '家庭观察状态', 'focus_family_obs_status', 103, 1, sysdate(), null, null, '家庭观察状态');
insert ignore into sys_dict_data values(22122, '000000', 1, '已提交', '1', 'focus_family_obs_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '已提交');
insert ignore into sys_dict_data values(22123, '000000', 2, '已复核', '2', 'focus_family_obs_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已复核');
insert ignore into sys_dict_data values(22124, '000000', 3, '已退回', '3', 'focus_family_obs_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已退回');
insert ignore into sys_dict_type values(21034, '000000', '课堂快评状态', 'focus_classroom_status', 103, 1, sysdate(), null, null, '课堂快评状态');
insert ignore into sys_dict_data values(22125, '000000', 1, '草稿离线', '0', 'focus_classroom_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿离线');
insert ignore into sys_dict_data values(22126, '000000', 2, '已提交', '1', 'focus_classroom_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已提交');
insert ignore into sys_dict_data values(22127, '000000', 3, '已复核', '2', 'focus_classroom_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已复核');
insert ignore into sys_dict_type values(21035, '000000', '课堂快评场景', 'focus_classroom_scene', 103, 1, sysdate(), null, null, '课堂快评场景');
insert ignore into sys_dict_data values(22128, '000000', 1, '课堂', '1', 'focus_classroom_scene', '' , '', 'Y', 103, 1, sysdate(), null, null, '课堂');
insert ignore into sys_dict_data values(22129, '000000', 2, '课间', '2', 'focus_classroom_scene', '' , '', 'N', 103, 1, sysdate(), null, null, '课间');
insert ignore into sys_dict_data values(22130, '000000', 3, '活动', '3', 'focus_classroom_scene', '' , '', 'N', 103, 1, sysdate(), null, null, '活动');
insert ignore into sys_dict_type values(21036, '000000', '策略模板分类', 'focus_strategy_template_category', 103, 1, sysdate(), null, null, '策略模板分类');
insert ignore into sys_dict_data values(22131, '000000', 1, '视觉支持', '1', 'focus_strategy_template_category', '' , '', 'Y', 103, 1, sysdate(), null, null, '视觉支持');
insert ignore into sys_dict_data values(22132, '000000', 2, '任务分解', '2', 'focus_strategy_template_category', '' , '', 'N', 103, 1, sysdate(), null, null, '任务分解');
insert ignore into sys_dict_data values(22133, '000000', 3, '社交故事', '3', 'focus_strategy_template_category', '' , '', 'N', 103, 1, sysdate(), null, null, '社交故事');
insert ignore into sys_dict_data values(22134, '000000', 4, '代币强化', '4', 'focus_strategy_template_category', '' , '', 'N', 103, 1, sysdate(), null, null, '代币强化');
insert ignore into sys_dict_data values(22135, '000000', 5, '感统调节', '5', 'focus_strategy_template_category', '' , '', 'N', 103, 1, sysdate(), null, null, '感统调节');
insert ignore into sys_dict_data values(22136, '000000', 6, '沟通支持', '6', 'focus_strategy_template_category', '' , '', 'N', 103, 1, sysdate(), null, null, '沟通支持');
insert ignore into sys_dict_type values(21037, '000000', '策略模板状态', 'focus_strategy_template_status', 103, 1, sysdate(), null, null, '策略模板状态');
insert ignore into sys_dict_data values(22137, '000000', 1, '草稿', '0', 'focus_strategy_template_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22138, '000000', 2, '已上架', '1', 'focus_strategy_template_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已上架');
insert ignore into sys_dict_data values(22139, '000000', 3, '已下架', '2', 'focus_strategy_template_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已下架');
insert ignore into sys_dict_type values(21038, '000000', '策略卡来源', 'focus_strategy_card_source', 103, 1, sysdate(), null, null, '策略卡来源');
insert ignore into sys_dict_data values(22140, '000000', 1, '模板', '1', 'focus_strategy_card_source', '' , '', 'Y', 103, 1, sysdate(), null, null, '模板');
insert ignore into sys_dict_data values(22141, '000000', 2, '目标一键生成', '2', 'focus_strategy_card_source', '' , '', 'N', 103, 1, sysdate(), null, null, '目标一键生成');
insert ignore into sys_dict_data values(22142, '000000', 3, 'AI 生成', '3', 'focus_strategy_card_source', '' , '', 'N', 103, 1, sysdate(), null, null, 'AI 生成');
insert ignore into sys_dict_data values(22143, '000000', 4, '自定义', '4', 'focus_strategy_card_source', '' , '', 'N', 103, 1, sysdate(), null, null, '自定义');
insert ignore into sys_dict_type values(21039, '000000', '策略卡状态', 'focus_strategy_card_status', 103, 1, sysdate(), null, null, '策略卡状态');
insert ignore into sys_dict_data values(22144, '000000', 1, '草稿', '0', 'focus_strategy_card_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22145, '000000', 2, '已确认', '1', 'focus_strategy_card_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已确认');
insert ignore into sys_dict_data values(22146, '000000', 3, '已停用', '2', 'focus_strategy_card_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已停用');
insert ignore into sys_dict_type values(21040, '000000', '巡回指导状态', 'focus_itinerant_status', 103, 1, sysdate(), null, null, '巡回指导状态');
insert ignore into sys_dict_data values(22147, '000000', 1, '已提交', '1', 'focus_itinerant_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '已提交');
insert ignore into sys_dict_data values(22148, '000000', 2, '已阅', '2', 'focus_itinerant_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已阅');
insert ignore into sys_dict_type values(21041, '000000', '主索引状态', 'focus_global_index_status', 103, 1, sysdate(), null, null, '主索引状态');
insert ignore into sys_dict_data values(22149, '000000', 1, '正常', '1', 'focus_global_index_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '正常');
insert ignore into sys_dict_data values(22150, '000000', 2, '已合并', '2', 'focus_global_index_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已合并');
insert ignore into sys_dict_data values(22151, '000000', 3, '已停用', '3', 'focus_global_index_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已停用');
insert ignore into sys_dict_type values(21042, '000000', '主索引挂接状态', 'focus_index_link_status', 103, 1, sysdate(), null, null, '主索引挂接状态');
insert ignore into sys_dict_data values(22152, '000000', 1, '有效', '1', 'focus_index_link_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '有效');
insert ignore into sys_dict_data values(22153, '000000', 2, '已拆分', '2', 'focus_index_link_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已拆分');
insert ignore into sys_dict_data values(22154, '000000', 3, '已回滚', '3', 'focus_index_link_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已回滚');
insert ignore into sys_dict_type values(21043, '000000', '转介闭环状态', 'focus_referral_loop_status', 103, 1, sysdate(), null, null, '转介闭环状态');
insert ignore into sys_dict_data values(22155, '000000', 1, '草稿', '0', 'focus_referral_loop_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22156, '000000', 2, '待家长确认', '1', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待家长确认');
insert ignore into sys_dict_data values(22157, '000000', 3, '待接收', '2', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '待接收');
insert ignore into sys_dict_data values(22158, '000000', 4, '已接案', '3', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已接案');
insert ignore into sys_dict_data values(22159, '000000', 5, '服务中', '4', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '服务中');
insert ignore into sys_dict_data values(22160, '000000', 6, '已完成', '5', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已完成');
insert ignore into sys_dict_data values(22161, '000000', 7, '已关闭', '6', 'focus_referral_loop_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已关闭');
insert ignore into sys_dict_type values(21044, '000000', '转介关闭类型', 'focus_referral_close_type', 103, 1, sysdate(), null, null, '转介关闭类型');
insert ignore into sys_dict_data values(22162, '000000', 1, '家长拒绝', '1', 'focus_referral_close_type', '' , '', 'Y', 103, 1, sysdate(), null, null, '家长拒绝');
insert ignore into sys_dict_data values(22163, '000000', 2, '接收拒绝', '2', 'focus_referral_close_type', '' , '', 'N', 103, 1, sysdate(), null, null, '接收拒绝');
insert ignore into sys_dict_data values(22164, '000000', 3, '超时过期', '3', 'focus_referral_close_type', '' , '', 'N', 103, 1, sysdate(), null, null, '超时过期');
insert ignore into sys_dict_data values(22165, '000000', 4, '发起方撤回', '4', 'focus_referral_close_type', '' , '', 'N', 103, 1, sysdate(), null, null, '发起方撤回');
insert ignore into sys_dict_data values(22166, '000000', 5, '其他', '5', 'focus_referral_close_type', '' , '', 'N', 103, 1, sysdate(), null, null, '其他');
insert ignore into sys_dict_type values(21045, '000000', '转介来源类型', 'focus_referral_source_type', 103, 1, sysdate(), null, null, '转介来源类型');
insert ignore into sys_dict_data values(22167, '000000', 1, '筛查转介', '1', 'focus_referral_source_type', '' , '', 'Y', 103, 1, sysdate(), null, null, '筛查转介');
insert ignore into sys_dict_data values(22168, '000000', 2, '机构转介', '2', 'focus_referral_source_type', '' , '', 'N', 103, 1, sysdate(), null, null, '机构转介');
insert ignore into sys_dict_data values(22169, '000000', 3, '手动', '3', 'focus_referral_source_type', '' , '', 'N', 103, 1, sysdate(), null, null, '手动');
insert ignore into sys_dict_type values(21046, '000000', '共享授权状态', 'focus_share_grant_status', 103, 1, sysdate(), null, null, '共享授权状态');
insert ignore into sys_dict_data values(22170, '000000', 1, '有效', '1', 'focus_share_grant_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '有效');
insert ignore into sys_dict_data values(22171, '000000', 2, '已撤销', '2', 'focus_share_grant_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已撤销');
insert ignore into sys_dict_data values(22172, '000000', 3, '已过期', '3', 'focus_share_grant_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已过期');
insert ignore into sys_dict_type values(21047, '000000', '评估复用引用状态', 'focus_eval_ref_status', 103, 1, sysdate(), null, null, '评估复用引用状态');
insert ignore into sys_dict_data values(22173, '000000', 1, '有效', '1', 'focus_eval_ref_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '有效');
insert ignore into sys_dict_data values(22174, '000000', 2, '已失效', '2', 'focus_eval_ref_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已失效');
insert ignore into sys_dict_type values(21048, '000000', '协同角色维度', 'focus_collab_role_dim', 103, 1, sysdate(), null, null, '协同角色维度');
insert ignore into sys_dict_data values(22175, '000000', 1, '医', '1', 'focus_collab_role_dim', '' , '', 'Y', 103, 1, sysdate(), null, null, '医');
insert ignore into sys_dict_data values(22176, '000000', 2, '教', '2', 'focus_collab_role_dim', '' , '', 'N', 103, 1, sysdate(), null, null, '教');
insert ignore into sys_dict_data values(22177, '000000', 3, '康', '3', 'focus_collab_role_dim', '' , '', 'N', 103, 1, sysdate(), null, null, '康');
insert ignore into sys_dict_data values(22178, '000000', 4, '家', '4', 'focus_collab_role_dim', '' , '', 'N', 103, 1, sysdate(), null, null, '家');
insert ignore into sys_dict_data values(22179, '000000', 5, '社', '5', 'focus_collab_role_dim', '' , '', 'N', 103, 1, sysdate(), null, null, '社');
insert ignore into sys_dict_type values(21049, '000000', '协同团队状态', 'focus_collab_team_status', 103, 1, sysdate(), null, null, '协同团队状态');
insert ignore into sys_dict_data values(22180, '000000', 1, '进行中', '1', 'focus_collab_team_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '进行中');
insert ignore into sys_dict_data values(22181, '000000', 2, '已解散', '2', 'focus_collab_team_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已解散');
insert ignore into sys_dict_type values(21050, '000000', '协同任务状态', 'focus_collab_task_status', 103, 1, sysdate(), null, null, '协同任务状态');
insert ignore into sys_dict_data values(22182, '000000', 1, '待办', '0', 'focus_collab_task_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '待办');
insert ignore into sys_dict_data values(22183, '000000', 2, '进行中', '1', 'focus_collab_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '进行中');
insert ignore into sys_dict_data values(22184, '000000', 3, '已完成', '2', 'focus_collab_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已完成');
insert ignore into sys_dict_data values(22185, '000000', 4, '已取消', '3', 'focus_collab_task_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已取消');
insert ignore into sys_dict_type values(21051, '000000', '指标口径状态', 'focus_metric_status', 103, 1, sysdate(), null, null, '指标口径状态');
insert ignore into sys_dict_data values(22186, '000000', 1, '草稿', '0', 'focus_metric_status', '' , '', 'Y', 103, 1, sysdate(), null, null, '草稿');
insert ignore into sys_dict_data values(22187, '000000', 2, '已发布', '1', 'focus_metric_status', '' , '', 'N', 103, 1, sysdate(), null, null, '已发布');
insert ignore into sys_dict_data values(22188, '000000', 3, '停用', '2', 'focus_metric_status', '' , '', 'N', 103, 1, sysdate(), null, null, '停用');
insert ignore into sys_dict_type values(21052, '000000', '2.0数据来源', 'focus_data_source_2', 103, 1, sysdate(), null, null, '2.0数据来源');
insert ignore into sys_dict_data values(22189, '000000', 1, '筛查', '1', 'focus_data_source_2', '' , '', 'Y', 103, 1, sysdate(), null, null, '筛查');
insert ignore into sys_dict_data values(22190, '000000', 2, '机构评估', '2', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '机构评估');
insert ignore into sys_dict_data values(22191, '000000', 3, '机构训练', '3', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '机构训练');
insert ignore into sys_dict_data values(22192, '000000', 4, '辅助检查', '4', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '辅助检查');
insert ignore into sys_dict_data values(22193, '000000', 5, '数字疗法', '5', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '数字疗法');
insert ignore into sys_dict_data values(22194, '000000', 6, '家庭', '6', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '家庭');
insert ignore into sys_dict_data values(22195, '000000', 7, '学校', '7', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '学校');
insert ignore into sys_dict_data values(22196, '000000', 8, '转介', '8', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '转介');
insert ignore into sys_dict_data values(22197, '000000', 9, 'AI 生成', '9', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, 'AI 生成');
insert ignore into sys_dict_data values(22198, '000000', 10, '模拟数据', '10', 'focus_data_source_2', '' , '', 'N', 103, 1, sysdate(), null, null, '模拟数据');

-- 既有字典扩展（5 类；v1.0 缺失类型时补齐母版）
insert ignore into sys_dict_type values(21053, '000000', '同意范围', 'focus_consent_scope', 103, 1, sysdate(), null, null, '同意范围');
insert ignore into sys_dict_data values(22501, '000000', 1, '筛查视频', '8', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '筛查视频');
insert ignore into sys_dict_data values(22502, '000000', 2, '辅助检查', '16', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '辅助检查');
insert ignore into sys_dict_data values(22503, '000000', 3, '数字疗法与AI对话', '32', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '数字疗法与AI对话');
insert ignore into sys_dict_data values(22504, '000000', 4, '家庭任务与打卡', '64', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '家庭任务与打卡');
insert ignore into sys_dict_data values(22505, '000000', 5, '课堂观察与融合教育', '128', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '课堂观察与融合教育');
insert ignore into sys_dict_data values(22506, '000000', 6, '跨机构共享升级', '256', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '跨机构共享升级');
insert ignore into sys_dict_data values(22507, '000000', 7, '远程督导', '512', 'focus_consent_scope', '' , '', 'N', 103, 1, sysdate(), null, null, '远程督导');
insert ignore into sys_dict_type values(21054, '000000', '机构类型', 'focus_org_type', 103, 1, sysdate(), null, null, '机构类型');
insert ignore into sys_dict_data values(22508, '000000', 1, '普通学校', '6', 'focus_org_type', '' , '', 'N', 103, 1, sysdate(), null, null, '普通学校');
insert ignore into sys_dict_type values(21055, '000000', '观察来源', 'focus_observation_source', 103, 1, sysdate(), null, null, '观察来源');
insert ignore into sys_dict_data values(22509, '000000', 1, '设备采集', '1', 'focus_observation_source', '' , '', 'N', 103, 1, sysdate(), null, null, '设备采集');
insert ignore into sys_dict_data values(22510, '000000', 2, '专业观察', '2', 'focus_observation_source', '' , '', 'N', 103, 1, sysdate(), null, null, '专业观察');
insert ignore into sys_dict_data values(22511, '000000', 3, '模拟数据', '3', 'focus_observation_source', '' , '', 'N', 103, 1, sysdate(), null, null, '模拟数据');
insert ignore into sys_dict_data values(22512, '000000', 4, '家庭', '4', 'focus_observation_source', '' , '', 'N', 103, 1, sysdate(), null, null, '家庭');
insert ignore into sys_dict_data values(22513, '000000', 5, '学校', '5', 'focus_observation_source', '' , '', 'N', 103, 1, sysdate(), null, null, '学校');
insert ignore into sys_dict_type values(21056, '000000', '儿童来源', 'focus_child_source', 103, 1, sysdate(), null, null, '儿童来源');
insert ignore into sys_dict_data values(22514, '000000', 1, '机构登记', '1', 'focus_child_source', '' , '', 'N', 103, 1, sysdate(), null, null, '机构登记');
insert ignore into sys_dict_data values(22515, '000000', 2, '转介转入', '2', 'focus_child_source', '' , '', 'N', 103, 1, sysdate(), null, null, '转介转入');
insert ignore into sys_dict_data values(22516, '000000', 3, '筛查', '3', 'focus_child_source', '' , '', 'N', 103, 1, sysdate(), null, null, '筛查');
insert ignore into sys_dict_data values(22517, '000000', 4, '学校', '4', 'focus_child_source', '' , '', 'N', 103, 1, sysdate(), null, null, '学校');
insert ignore into sys_dict_type values(21057, '000000', '模板类型', 'focus_template_type', 103, 1, sysdate(), null, null, '模板类型');
insert ignore into sys_dict_data values(22518, '000000', 1, 'IEP', '1', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, 'IEP');
insert ignore into sys_dict_data values(22519, '000000', 2, '报告', '2', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, '报告');
insert ignore into sys_dict_data values(22520, '000000', 3, '评估表', '3', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, '评估表');
insert ignore into sys_dict_data values(22521, '000000', 4, '同意书', '4', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, '同意书');
insert ignore into sys_dict_data values(22522, '000000', 5, '家长版报告', '5', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, '家长版报告');
insert ignore into sys_dict_data values(22523, '000000', 6, '筛查视频单独同意', '6', 'focus_template_type', '' , '', 'N', 103, 1, sysdate(), null, null, '筛查视频单独同意');


-- 2.0 系统参数（28 项，000000 母版；focus.ai.enabled 复用既有 20013 并更新为 true）
update sys_config set config_value = 'true', update_time = sysdate() where tenant_id = '000000' and config_key = 'focus.ai.enabled';
insert ignore into sys_config values(21001, '000000', '筛查视频留存天数', 'focus.screen.video.retention.days', '0', 'Y', 103, 1, sysdate(), null, null, '筛查视频留存天数；0 即分析完成即删；上限 7 硬编码，读取时 min(配置,7)');
insert ignore into sys_config values(21002, '000000', '拍摄时长目标 3 分钟', 'focus.screen.video.max-duration-seconds', '180', 'Y', 103, 1, sysdate(), null, null, '拍摄时长目标 3 分钟；前端允许 150–210 秒，超过 210 本地拦截');
insert ignore into sys_config values(21003, '000000', '筛查分析失败最大重试次数', 'focus.screen.analysis.max-retry', '3', 'Y', 103, 1, sysdate(), null, null, '筛查分析失败最大重试次数；超过提示重新采集');
insert ignore into sys_config values(21004, '000000', '筛查转介默认共享天数', 'focus.screen.referral.share-days.default', '30', 'Y', 103, 1, sysdate(), null, null, '筛查转介默认共享天数');
insert ignore into sys_config values(21005, '000000', '筛查转介共享天数上限', 'focus.screen.referral.share-days.max', '90', 'Y', 103, 1, sysdate(), null, null, '筛查转介共享天数上限');
insert ignore into sys_config values(21006, '000000', '线索自动分配：ROUND_ROBIN 轮询 / FIXED 指定人', 'focus.screen.lead.assign.mode', 'ROUND_ROBIN', 'Y', 103, 1, sysdate(), null, null, '线索自动分配：ROUND_ROBIN 轮询 / FIXED 指定人');
insert ignore into sys_config values(21007, '000000', 'FIXED 模式下的指定人用户ID', 'focus.screen.lead.assign.user-id', '', 'Y', 103, 1, sysdate(), null, null, 'FIXED 模式下的指定人用户ID');
insert ignore into sys_config values(21008, '000000', '眼动注视采集时长', 'focus.assist.eye.sample-seconds', '60', 'Y', 103, 1, sysdate(), null, null, '眼动注视采集时长（秒）');
insert ignore into sys_config values(21009, '000000', '眼动校准点数', 'focus.assist.eye.calibration-points', '5', 'Y', 103, 1, sysdate(), null, null, '眼动校准点数（默认 5 点云朵）');
insert ignore into sys_config values(21010, '000000', '行为标注双人一致性阈值', 'focus.assist.kappa.threshold', '0.60', 'Y', 103, 1, sysdate(), null, null, '行为标注双人一致性阈值；低于该值置需复核');
insert ignore into sys_config values(21011, '000000', '辅助检查 AI 草稿开关', 'focus.assist.ai-draft.enabled', 'true', 'Y', 103, 1, sysdate(), null, null, '辅助检查 AI 草稿开关；草稿只读且带 AI 标识');
insert ignore into sys_config values(21012, '000000', '数字疗法 NPC 引擎：PRESET 预置话术 / LLM 大模型', 'focus.dtx.engine', 'PRESET', 'Y', 103, 1, sysdate(), null, null, '数字疗法 NPC 引擎：PRESET 预置话术 / LLM 大模型');
insert ignore into sys_config values(21013, '000000', '处方单次时长默认值', 'focus.dtx.session.default-minutes', '15', 'Y', 103, 1, sysdate(), null, null, '处方单次时长默认值');
insert ignore into sys_config values(21014, '000000', '处方单次时长硬上限', 'focus.dtx.session.max-minutes', '30', 'Y', 103, 1, sysdate(), null, null, '处方单次时长硬上限（≤30）');
insert ignore into sys_config values(21015, '000000', 'AI 对话抽检比例', 'focus.dtx.sampling.rate', '100', 'Y', 103, 1, sysdate(), null, null, 'AI 对话抽检比例（%）；试点 100，稳定后 ≥10');
insert ignore into sys_config values(21016, '000000', '敏感词库版本号', 'focus.dtx.npc.sensitive-version', 'v1', 'Y', 103, 1, sysdate(), null, null, '敏感词库版本号；变更需发布新版本并留痕');
insert ignore into sys_config values(21017, '000000', '转介待家长确认 / 待接收分别计时天数', 'focus.referral.expire.days', '7', 'Y', 103, 1, sysdate(), null, null, '转介待家长确认 / 待接收分别计时天数');
insert ignore into sys_config values(21018, '000000', '转介到期前提醒小时数', 'focus.referral.remind-hours', '24', 'Y', 103, 1, sysdate(), null, null, '转介到期前提醒小时数');
insert ignore into sys_config values(21019, '000000', '共享授权最长天数', 'focus.share-grant.max-days', '30', 'Y', 103, 1, sysdate(), null, null, '共享授权最长天数（续期总跨度≤30）');
insert ignore into sys_config values(21020, '000000', '超期后允许补卡的小时数', 'focus.hometask.late-hours', '48', 'Y', 103, 1, sysdate(), null, null, '超期后允许补卡的小时数；超过自动关闭');
insert ignore into sys_config values(21021, '000000', '家庭打卡视频最大时长', 'focus.hometask.video.max-seconds', '30', 'Y', 103, 1, sysdate(), null, null, '家庭打卡视频最大时长（秒）');
insert ignore into sys_config values(21022, '000000', '课堂快评每生每周建议次数', 'focus.classroom.weekly-limit', '1', 'Y', 103, 1, sysdate(), null, null, '课堂快评每生每周建议次数；仅软提示不阻断（C24）');
insert ignore into sys_config values(21023, '000000', '是否允许在有效授权下引用已完成评估', 'focus.eval-reuse.allow', 'true', 'Y', 103, 1, sysdate(), null, null, '是否允许在有效授权下引用已完成评估');
insert ignore into sys_config values(21024, '000000', '主索引辅助匹配键', 'focus.global-index.assist-keys.enabled', 'true', 'Y', 103, 1, sysdate(), null, null, '主索引辅助匹配键（监护人姓名、证件尾号4、区域码）是否启用');
insert ignore into sys_config values(21025, '000000', '区域看板 / 筛查看板小样本抑制阈值', 'focus.region.min-sample', '10', 'Y', 103, 1, sysdate(), null, null, '区域看板 / 筛查看板小样本抑制阈值');
insert ignore into sys_config values(21026, '000000', '区域上报导出模板版本', 'focus.region.export.template', 'REGION_V1', 'Y', 103, 1, sysdate(), null, null, '区域上报导出模板版本');
insert ignore into sys_config values(21027, '000000', '家长端模板消息静默时段', 'focus.family.msg.quiet-hours', '21:00-08:00', 'Y', 103, 1, sysdate(), null, null, '家长端模板消息静默时段；站内信不受限');


-- 2.0 业务编号前缀初始行（9 类；实际周期行由 BizNoGenerator 原子 upsert 生成）
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21101, '000000', 'SCR', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21102, '000000', 'GL', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21103, '000000', 'AE', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21104, '000000', 'RX', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21105, '000000', 'RL', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21106, '000000', 'SG', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21107, '000000', 'ER', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21108, '000000', 'HT', '0', 0, sysdate());
insert ignore into focus_number_seq (id, tenant_id, prefix, period, current_val, update_time) values (21109, '000000', 'CO', '0', 0, sysdate());

-- 2.0 菜单：7 目录 + 32 页面（8 隐藏）
insert ignore into sys_menu values('20100', '早期筛查', '0', 20, 'screen', null, '', 1, 0, 'M', '0', '0', 'focus:screenLead:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20101', '筛查线索列表', '20100', 1, 'lead', 'focus/screen/lead/index', '', 1, 0, 'C', '0', '0', 'focus:screenLead:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20102', '筛查线索详情', '20100', 2, 'lead-detail/:id', 'focus/screen/lead/detail', '', 1, 0, 'C', '1', '0', 'focus:screenLead:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20110', '辅助检查', '0', 21, 'assist', null, '', 1, 0, 'M', '0', '0', 'focus:assist:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20111', '辅助检查列表', '20110', 1, 'exam', 'focus/assist/index', '', 1, 0, 'C', '0', '0', 'focus:assist:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20112', '辅助检查详情', '20110', 2, 'exam-detail/:id', 'focus/assist/detail', '', 1, 0, 'C', '1', '0', 'focus:assist:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20113', '设备台账', '20110', 3, 'device', 'focus/device/index', '', 1, 0, 'C', '0', '0', 'focus:device:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20120', '数字疗法', '0', 22, 'dtx', null, '', 1, 0, 'M', '0', '0', 'focus:dtxRx:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20121', '数字疗法场景库', '20120', 1, 'scene', 'focus/dtx/scene/index', '', 1, 0, 'C', '0', '0', 'focus:dtxScene:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20122', '数字疗法处方列表', '20120', 2, 'rx', 'focus/dtx/rx/index', '', 1, 0, 'C', '0', '0', 'focus:dtxRx:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20123', '处方详情 / 开方', '20120', 3, 'rx-detail/:id', 'focus/dtx/rx/detail', '', 1, 0, 'C', '1', '0', 'focus:dtxRx:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20124', '数字疗法场次', '20120', 4, 'session', 'focus/dtx/session/index', '', 1, 0, 'C', '0', '0', 'focus:dtxSession:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20125', 'AI 对话抽检', '20120', 5, 'review', 'focus/dtx/review/index', '', 1, 0, 'C', '0', '0', 'focus:dtxReview:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20126', '情景编辑器', '20120', 6, 'editor', 'focus/dtx/editor', '', 1, 0, 'C', '1', '0', 'focus:dtxScene:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20130', '家庭支持', '0', 23, 'family', null, '', 1, 0, 'M', '0', '0', 'focus:homeTask:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20131', '家庭任务列表', '20130', 1, 'task', 'focus/family/task/index', '', 1, 0, 'C', '0', '0', 'focus:homeTask:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20132', '家庭任务详情 / 点评', '20130', 2, 'task-detail/:id', 'focus/family/task/detail', '', 1, 0, 'C', '1', '0', 'focus:homeTask:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20133', '居家干预指导库', '20130', 3, 'library', 'focus/family/library/index', '', 1, 0, 'C', '0', '0', 'focus:guidance:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20134', '家庭观察记录', '20130', 4, 'observation', 'focus/family/observation/index', '', 1, 0, 'C', '0', '0', 'focus:familyObs:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20140', '融合教育', '0', 24, 'inclusive', null, '', 1, 0, 'M', '0', '0', 'focus:classroomObs:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20141', '课堂快评列表', '20140', 1, 'observation', 'focus/inclusive/observation/index', '', 1, 0, 'C', '0', '0', 'focus:classroomObs:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20142', '课堂适配策略卡', '20140', 2, 'adapt', 'focus/inclusive/adapt/index', '', 1, 0, 'C', '0', '0', 'focus:strategyCard:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20143', '支持策略模板库', '20140', 3, 'strategy', 'focus/inclusive/strategy/index', '', 1, 0, 'C', '0', '0', 'focus:strategyTemplate:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20144', '课堂支持工具包', '20140', 4, 'kit', 'focus/inclusive/kit/index', '', 1, 0, 'C', '0', '0', 'focus:inclusiveKit:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20145', '资源教室排课', '20140', 5, 'room', 'focus/inclusive/room/index', '', 1, 0, 'C', '0', '0', 'focus:inclusiveRoom:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20146', '巡回指导记录', '20140', 6, 'itinerant', 'focus/inclusive/itinerant/index', '', 1, 0, 'C', '0', '0', 'focus:itinerant:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20150', '全生命周期', '0', 25, 'lifecycle', null, '', 1, 0, 'M', '0', '0', 'focus:timeline:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20151', '儿童 360 时间轴', '20150', 1, 'timeline/:childId', 'focus/lifecycle/timeline', '', 1, 0, 'C', '1', '0', 'focus:timeline:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20152', '转介闭环列表', '20150', 2, 'loop', 'focus/referral/loop/index', '', 1, 0, 'C', '0', '0', 'focus:referralLoop:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20153', '转介闭环详情', '20150', 3, 'loop-detail/:id', 'focus/referral/loop/detail', '', 1, 0, 'C', '1', '0', 'focus:referralLoop:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20154', '共享与评估复用记录', '20150', 4, 'share', 'focus/share/index', '', 1, 0, 'C', '0', '0', 'focus:shareGrant:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20155', '五维协同工作台', '20150', 5, 'collab', 'focus/collab/index', '', 1, 0, 'C', '0', '0', 'focus:collab:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20156', '数据中台 / 指标口径', '20150', 6, 'data-hub', 'focus/dataHub/index', '', 1, 0, 'C', '0', '0', 'focus:metric:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20157', '区域看板', '20150', 7, 'region', 'focus/dashboard/region', '', 1, 0, 'C', '0', '0', 'focus:regionDashboard:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20160', '平台治理', '0', 90, 'platform-govern', null, '', 1, 0, 'M', '0', '0', 'focus:globalIndex:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20161', '主索引管理（平台端）', '20160', 1, 'child-index', 'platform/childIndex/index', '', 1, 0, 'C', '0', '0', 'focus:globalIndex:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20162', '主索引详情（平台端）', '20160', 2, 'child-index-detail/:id', 'platform/childIndex/detail', '', 1, 0, 'C', '1', '0', 'focus:globalIndex:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20163', '筛查模型版本（平台端）', '20160', 3, 'screen-model', 'platform/screenModel/index', '', 1, 0, 'C', '0', '0', 'focus:screenModel:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20164', '开放接口配置（平台端）', '20160', 4, 'open-api', 'platform/openApi/index', '', 1, 0, 'C', '0', '0', 'focus:openApi:query', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20200', '筛查线索-分配线索', '20101', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenLead:assign', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20201', '筛查线索-跟进', '20101', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenLead:follow', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20202', '筛查线索-转建档', '20101', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenLead:convert', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20203', '筛查线索-关闭', '20101', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenLead:close', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20204', '筛查线索-重开', '20101', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenLead:reopen', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20205', '筛查记录-作废', '20101', 6, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenRecord:invalidate', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20206', '筛查记录-重试分析', '20101', 7, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenRecord:retry', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20207', '筛查模型-新增', '20163', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenModel:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20208', '筛查模型-编辑', '20163', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenModel:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20209', '筛查模型-发布', '20163', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenModel:publish', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20210', '筛查模型-回滚', '20163', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenModel:rollback', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20211', '筛查模型-下线', '20163', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:screenModel:offline', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20212', '辅助检查-新增', '20111', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20213', '辅助检查-编辑', '20111', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20214', '辅助检查-开始', '20111', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:start', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20215', '辅助检查-提交', '20111', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:submit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20216', '辅助检查-复核', '20111', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:review', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20217', '辅助检查-确认', '20111', 6, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:confirm', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20218', '辅助检查-作废', '20111', 7, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:invalidate', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20219', '辅助检查-导出', '20111', 8, '', null, '', 1, 0, 'F', '0', '0', 'focus:assist:export', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20220', '设备-新增', '20113', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:device:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20221', '设备-编辑', '20113', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:device:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20222', '设备-启用', '20113', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:device:enable', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20223', '设备-停用', '20113', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:device:disable', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20224', '设备-维护', '20113', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:device:maintenance', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20225', '数疗场景-新增', '20121', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20226', '数疗场景-编辑', '20121', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20227', '数疗场景-提交', '20121', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:submit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20228', '数疗场景-审核通过', '20121', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:approve', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20229', '数疗场景-下线', '20121', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:offline', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20230', '数疗场景-新建版本', '20121', 6, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxScene:newVersion', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20231', '数疗处方-新增', '20122', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxRx:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20232', '数疗处方-编辑', '20122', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxRx:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20233', '数疗处方-开始', '20122', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxRx:start', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20234', '数疗处方-停用', '20122', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxRx:stop', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20235', '数疗处方-完成', '20122', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxRx:complete', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20236', '数疗场次-导出', '20124', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxSession:export', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20237', '对话抽检-标记抽检', '20125', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:dtxReview:mark', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20238', '家庭任务-新增', '20131', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:homeTask:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20239', '家庭任务-编辑', '20131', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:homeTask:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20240', '家庭任务-关闭', '20131', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:homeTask:close', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20241', '家庭任务-点评', '20131', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:homeTask:comment', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20242', '家庭任务-预约督导', '20131', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:homeTask:supervision', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20243', '指导库-新增', '20133', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:guidance:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20244', '指导库-编辑', '20133', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:guidance:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20245', '指导库-提交', '20133', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:guidance:submit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20246', '指导库-审核通过', '20133', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:guidance:approve', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20247', '指导库-下线', '20133', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:guidance:offline', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20248', '家庭观察-复核', '20134', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:familyObs:review', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20249', '课堂快评-复核', '20141', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:classroomObs:review', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20250', '策略卡-新增', '20142', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyCard:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20251', '策略卡-编辑', '20142', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyCard:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20252', '策略卡-生成', '20142', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyCard:generate', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20253', '策略卡-确认', '20142', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyCard:confirm', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20254', '策略卡-停用', '20142', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyCard:stop', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20255', '策略模板-新增', '20143', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyTemplate:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20256', '策略模板-编辑', '20143', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyTemplate:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20257', '策略模板-发布', '20143', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyTemplate:publish', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20258', '策略模板-下线', '20143', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:strategyTemplate:offline', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20259', '支持工具包-导出', '20144', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:inclusiveKit:export', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20260', '资源教室排课-编辑', '20145', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:inclusiveRoom:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20261', '巡回指导-新增', '20146', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:itinerant:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20262', '巡回指导-编辑', '20146', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:itinerant:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20263', '巡回指导-标记已阅', '20146', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:itinerant:read', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20264', '融合教育范围-编辑', '20140', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:inclusiveScope:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20265', '转介闭环-新增', '20152', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20266', '转介闭环-提交', '20152', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:submit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20267', '转介闭环-撤回', '20152', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:withdraw', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20268', '转介闭环-重发', '20152', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:resend', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20269', '转介闭环-接案', '20152', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:accept', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20270', '转介闭环-拒收', '20152', 6, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:reject', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20271', '转介闭环-开始', '20152', 7, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:start', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20272', '转介闭环-完成', '20152', 8, '', null, '', 1, 0, 'F', '0', '0', 'focus:referralLoop:complete', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20273', '共享授权-确认', '20154', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:shareGrant:confirm', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20274', '共享授权-revoke', '20154', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:shareGrant:revoke', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20275', '共享授权-续期', '20154', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:shareGrant:renew', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20276', '共享授权-查看访问日志', '20154', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:shareGrant:accessLog', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20277', '评估复用-新增', '20154', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:evalRef:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20278', '评估复用-发起复评', '20154', 6, '', null, '', 1, 0, 'F', '0', '0', 'focus:evalRef:reassessment', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20279', '五维协同-新增', '20155', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:collab:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20280', '五维协同-编辑', '20155', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:collab:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20281', '五维协同-协同任务', '20155', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:collab:task', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20282', '五维协同-协同会议', '20155', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:collab:meeting', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20283', '五维协同-解散', '20155', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:collab:dissolve', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20284', '指标口径-新增', '20156', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:metric:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20285', '指标口径-编辑', '20156', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:metric:edit', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20286', '指标口径-发布', '20156', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:metric:publish', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20287', '指标口径-下线', '20156', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:metric:offline', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20288', '指标口径-指标数据查询', '20156', 5, '', null, '', 1, 0, 'F', '0', '0', 'focus:metric:dataQuery', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20289', '区域看板-导出', '20157', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:regionDashboard:export', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20290', '筛查看板-导出', '20157', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:regionScreen:export', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20291', '主索引-新增', '20161', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:globalIndex:add', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20292', '主索引-合并', '20161', 2, '', null, '', 1, 0, 'F', '0', '0', 'focus:globalIndex:merge', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20293', '主索引-拆分', '20161', 3, '', null, '', 1, 0, 'F', '0', '0', 'focus:globalIndex:split', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20294', '主索引-回滚', '20161', 4, '', null, '', 1, 0, 'F', '0', '0', 'focus:globalIndex:rollback', '#', 103, 1, sysdate(), null, null, '');
insert ignore into sys_menu values('20295', '开放接口-编辑', '20164', 1, '', null, '', 1, 0, 'F', '0', '0', 'focus:openApi:edit', '#', 103, 1, sysdate(), null, null, '');


-- 2.0 租户套餐：3001–3004 追加 2.0 菜单/按钮；新增 3005 融合教育（普通学校）
update sys_tenant_package set menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,20100,20101,20102,20130,20131,20132,20133,20134,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20200,20201,20202,20203,20204,20205,20206,20238,20239,20240,20241,20242,20243,20244,20245,20246,20247,20248,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263,20264,20265,20266,20267,20268,20269,20270,20271,20272,20273,20274,20275,20276,20277,20278,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' where package_id = 3001;
update sys_tenant_package set menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,20100,20101,20102,20110,20111,20112,20113,20120,20121,20122,20123,20124,20125,20126,20130,20131,20132,20133,20134,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20155,20156,20157,20200,20201,20202,20203,20204,20205,20206,20212,20213,20214,20215,20216,20217,20218,20219,20220,20221,20222,20223,20224,20225,20226,20227,20228,20229,20230,20231,20232,20233,20234,20235,20236,20237,20238,20239,20240,20241,20242,20243,20244,20245,20246,20247,20248,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263,20264,20265,20266,20267,20268,20269,20270,20271,20272,20273,20274,20275,20276,20277,20278,20279,20280,20281,20282,20283,20284,20285,20286,20287,20288,20289,20290,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' where package_id = 3002;
update sys_tenant_package set menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,20100,20101,20102,20110,20111,20112,20113,20120,20121,20122,20123,20124,20125,20126,20130,20131,20132,20133,20134,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20155,20156,20157,20200,20201,20202,20203,20204,20205,20206,20212,20213,20214,20215,20216,20217,20218,20219,20220,20221,20222,20223,20224,20225,20226,20227,20228,20229,20230,20231,20232,20233,20234,20235,20236,20237,20238,20239,20240,20241,20242,20243,20244,20245,20246,20247,20248,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263,20264,20265,20266,20267,20268,20269,20270,20271,20272,20273,20274,20275,20276,20277,20278,20279,20280,20281,20282,20283,20284,20285,20286,20287,20288,20289,20290,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30074,30075,30076,30077,30078,30079,30080' where package_id = 3003;
update sys_tenant_package set menu_ids = '20001,20002,20010,20011,20012,20013,20014,20015,20020,20021,20022,20023,20030,20031,20032,20033,20034,20035,20040,20041,20042,20043,20044,20050,20051,20052,20060,20061,20062,20063,20070,20071,20072,20080,20081,20082,20083,20084,20085,20086,20087,20090,20091,20092,20093,20100,20101,20102,20110,20111,20112,20113,20120,20121,20122,20123,20124,20125,20126,20130,20131,20132,20133,20134,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20155,20156,20157,20200,20201,20202,20203,20204,20205,20206,20212,20213,20214,20215,20216,20217,20218,20219,20220,20221,20222,20223,20224,20225,20226,20227,20228,20229,20230,20231,20232,20233,20234,20235,20236,20237,20238,20239,20240,20241,20242,20243,20244,20245,20246,20247,20248,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263,20264,20265,20266,20267,20268,20269,20270,20271,20272,20273,20274,20275,20276,20277,20278,20279,20280,20281,20282,20283,20284,20285,20286,20287,20288,20289,20290,30001,30002,30003,30004,30005,30006,30007,30008,30009,30010,30011,30012,30013,30014,30015,30016,30017,30018,30019,30020,30021,30022,30023,30024,30025,30026,30027,30028,30029,30030,30031,30032,30033,30034,30035,30036,30037,30038,30039,30040,30041,30042,30043,30044,30045,30046,30047,30048,30049,30050,30051,30052,30053,30054,30055,30056,30057,30058,30059,30060,30061,30062,30063,30064,30065,30066,30067,30068,30069,30070,30071,30072,30073,30074,30075,30076,30077,30078,30079,30080' where package_id = 3004;
insert ignore into sys_tenant_package values(3005, '融合教育（普通学校）', '20130,20131,20132,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20238,20239,20240,20241,20242,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263', '2.0 融合教育普通学校版：简版家庭任务 + 融合教育 + 转介/共享只读', 1, '0', '0', 103, 1, sysdate(), null, null);
update sys_tenant_package set package_name = '融合教育（普通学校）', menu_ids = '20130,20131,20132,20140,20141,20142,20143,20144,20145,20146,20150,20151,20152,20153,20154,20238,20239,20240,20241,20242,20249,20250,20251,20252,20253,20254,20255,20256,20257,20258,20259,20260,20261,20262,20263', remark = '2.0 融合教育普通学校版：简版家庭任务 + 融合教育 + 转介/共享只读', status = '0' where package_id = 3005;

-- 2.0 V2_0_04：租户角色模板与 2.0 菜单绑定（幂等）
-- 3 个学校角色：资源教师 / 班主任 / 巡回指导师（套餐 3005 时由 TenantProvisioningService 同源创建）
insert ignore into sys_role (role_id, tenant_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_dept, create_by, create_time, update_by, update_time, remark) select 21101, '100002', '资源教师', 'focus_resource_teacher', 5, '1', 1, 1, '0', '0', 103, 1, sysdate(), null, null, '2.0 学校租户默认业务角色' from dual where exists (select 1 from sys_tenant where tenant_id = '100002');
insert ignore into sys_role_menu (role_id, menu_id) select 21101, m.menu_id from (select 20140 as menu_id union all select 20141 union all select 20142 union all select 20143 union all select 20144 union all select 20145 union all select 20146 union all select 20249 union all select 20250 union all select 20251 union all select 20252 union all select 20253 union all select 20254 union all select 20255 union all select 20256 union all select 20257 union all select 20258 union all select 20259 union all select 20260 union all select 20261 union all select 20262 union all select 20263 union all select 20264) m where exists (select 1 from sys_role where role_id = 21101);
insert ignore into sys_role (role_id, tenant_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_dept, create_by, create_time, update_by, update_time, remark) select 21102, '100002', '班主任', 'focus_class_teacher', 6, '1', 1, 1, '0', '0', 103, 1, sysdate(), null, null, '2.0 学校租户默认业务角色' from dual where exists (select 1 from sys_tenant where tenant_id = '100002');
insert ignore into sys_role_menu (role_id, menu_id) select 21102, m.menu_id from (select 20140 as menu_id union all select 20141 union all select 20142 union all select 20143 union all select 20144 union all select 20250 union all select 20251 union all select 20252 union all select 20253 union all select 20254 union all select 20255 union all select 20256 union all select 20257 union all select 20258 union all select 20259) m where exists (select 1 from sys_role where role_id = 21102);
insert ignore into sys_role (role_id, tenant_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_dept, create_by, create_time, update_by, update_time, remark) select 21103, '100002', '巡回指导师', 'focus_itinerant_teacher', 7, '1', 1, 1, '0', '0', 103, 1, sysdate(), null, null, '2.0 学校租户默认业务角色' from dual where exists (select 1 from sys_tenant where tenant_id = '100002');
insert ignore into sys_role_menu (role_id, menu_id) select 21103, m.menu_id from (select 20140 as menu_id union all select 20141 union all select 20142 union all select 20143 union all select 20144 union all select 20146 union all select 20250 union all select 20251 union all select 20252 union all select 20253 union all select 20254 union all select 20255 union all select 20256 union all select 20257 union all select 20258 union all select 20259 union all select 20261 union all select 20262 union all select 20263) m where exists (select 1 from sys_role where role_id = 21103);
-- v1.0 既有角色追授 2.0 菜单/按钮（仅非平台治理菜单）
insert ignore into sys_role_menu (role_id, menu_id) select r.role_id, m.menu_id from sys_role r join (select 20100 as menu_id union all select 20101 union all select 20102 union all select 20130 union all select 20131 union all select 20132 union all select 20133 union all select 20134 union all select 20140 union all select 20141 union all select 20142 union all select 20143 union all select 20144 union all select 20145 union all select 20146 union all select 20150 union all select 20151 union all select 20152 union all select 20153 union all select 20154 union all select 20200 union all select 20201 union all select 20202 union all select 20203 union all select 20204 union all select 20205 union all select 20206 union all select 20238 union all select 20239 union all select 20240 union all select 20241 union all select 20242 union all select 20243 union all select 20244 union all select 20245 union all select 20246 union all select 20247 union all select 20248 union all select 20249 union all select 20250 union all select 20251 union all select 20252 union all select 20253 union all select 20254 union all select 20255 union all select 20256 union all select 20257 union all select 20258 union all select 20259 union all select 20260 union all select 20261 union all select 20262 union all select 20263 union all select 20264 union all select 20265 union all select 20266 union all select 20267 union all select 20268 union all select 20269 union all select 20270 union all select 20271 union all select 20272 union all select 20273 union all select 20274 union all select 20275 union all select 20276 union all select 20277 union all select 20278) m where r.role_key = 'focus_teacher' and r.del_flag = '0';
insert ignore into sys_role_menu (role_id, menu_id) select r.role_id, m.menu_id from sys_role r join (select 20100 as menu_id union all select 20101 union all select 20110 union all select 20111 union all select 20112 union all select 20113 union all select 20120 union all select 20121 union all select 20122 union all select 20123 union all select 20124 union all select 20125 union all select 20126 union all select 20130 union all select 20131 union all select 20132 union all select 20133 union all select 20134 union all select 20150 union all select 20151 union all select 20152 union all select 20153 union all select 20154 union all select 20200 union all select 20201 union all select 20202 union all select 20203 union all select 20204 union all select 20205 union all select 20206 union all select 20212 union all select 20213 union all select 20214 union all select 20215 union all select 20216 union all select 20217 union all select 20218 union all select 20219 union all select 20220 union all select 20221 union all select 20222 union all select 20223 union all select 20224 union all select 20225 union all select 20226 union all select 20227 union all select 20228 union all select 20229 union all select 20230 union all select 20231 union all select 20232 union all select 20233 union all select 20234 union all select 20235 union all select 20236 union all select 20237 union all select 20238 union all select 20239 union all select 20240 union all select 20241 union all select 20242 union all select 20243 union all select 20244 union all select 20245 union all select 20246 union all select 20247 union all select 20248 union all select 20265 union all select 20266 union all select 20267 union all select 20268 union all select 20269 union all select 20270 union all select 20271 union all select 20272 union all select 20273 union all select 20274 union all select 20275 union all select 20276 union all select 20277 union all select 20278) m where r.role_key = 'focus_therapist' and r.del_flag = '0';
insert ignore into sys_role_menu (role_id, menu_id) select r.role_id, m.menu_id from sys_role r join (select 20100 as menu_id union all select 20101 union all select 20110 union all select 20111 union all select 20112 union all select 20113 union all select 20120 union all select 20121 union all select 20122 union all select 20123 union all select 20124 union all select 20125 union all select 20126 union all select 20150 union all select 20151 union all select 20152 union all select 20153 union all select 20154 union all select 20200 union all select 20201 union all select 20202 union all select 20203 union all select 20204 union all select 20205 union all select 20206 union all select 20212 union all select 20213 union all select 20214 union all select 20215 union all select 20216 union all select 20217 union all select 20218 union all select 20219 union all select 20220 union all select 20221 union all select 20222 union all select 20223 union all select 20224 union all select 20225 union all select 20226 union all select 20227 union all select 20228 union all select 20229 union all select 20230 union all select 20231 union all select 20232 union all select 20233 union all select 20234 union all select 20235 union all select 20236 union all select 20237 union all select 20265 union all select 20266 union all select 20267 union all select 20268 union all select 20269 union all select 20270 union all select 20271 union all select 20272 union all select 20273 union all select 20274 union all select 20275 union all select 20276 union all select 20277 union all select 20278) m where r.role_key = 'focus_doctor' and r.del_flag = '0';
