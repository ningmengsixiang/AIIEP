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
