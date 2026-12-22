-- ============================================================
-- 全量数据库(包含演示/业务数据): 表结构 + 必须数据 + 演示/业务数据
-- 与本地数据库等价, 用于开发/测试/演示环境; 生产环境请使用 基础数据库 (base/ry_vue_5.X.sql)
-- 导入方式(在 backend/script/sql 目录执行): 直接导入本文件; SnailJob/定制菜单/流程脚本、Flowable 引擎表
-- (ACT_*/FLW_*)与运行期日志(sys_oper_log/sys_logininfor)均已全量并入, 零排除项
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
-- 初始化-租户套餐表数据(本地全量库)
-- ----------------------------
insert into sys_tenant_package values(2129762859684974594, '全量套餐', '7,1,2,3,4,5,2001,2022,1520,1521,1522,1523,1524,1525,1526,1527,1528,1529,1530,1531,1532,1533,1534,1535,1536', '', 1, '0', '0', 103, 1, sysdate(), 1, sysdate());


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

INSERT INTO test_demo VALUES (1, '000000', 102, 4, 1, '测试数据权限', '测试', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (2, '000000', 102, 3, 2, '子节点1', '111', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (3, '000000', 102, 3, 3, '子节点2', '222', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (4, '000000', 108, 4, 4, '测试数据', 'demo', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (5, '000000', 108, 3, 13, '子节点11', '1111', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (6, '000000', 108, 3, 12, '子节点22', '2222', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (7, '000000', 108, 3, 11, '子节点33', '3333', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (8, '000000', 108, 3, 10, '子节点44', '4444', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (9, '000000', 108, 3, 9, '子节点55', '5555', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (10, '000000', 108, 3, 8, '子节点66', '6666', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (11, '000000', 108, 3, 7, '子节点77', '7777', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (12, '000000', 108, 3, 6, '子节点88', '8888', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_demo VALUES (13, '000000', 108, 3, 5, '子节点99', '9999', 0, 103, sysdate(), 1, NULL, NULL, 0);

INSERT INTO test_tree VALUES (1, '000000', 0, 102, 4, '测试数据权限', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (2, '000000', 1, 102, 3, '子节点1', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (3, '000000', 2, 102, 3, '子节点2', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (4, '000000', 0, 108, 4, '测试树1', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (5, '000000', 4, 108, 3, '子节点11', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (6, '000000', 4, 108, 3, '子节点22', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (7, '000000', 4, 108, 3, '子节点33', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (8, '000000', 5, 108, 3, '子节点44', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (9, '000000', 6, 108, 3, '子节点55', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (10, '000000', 7, 108, 3, '子节点66', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (11, '000000', 7, 108, 3, '子节点77', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (12, '000000', 10, 108, 3, '子节点88', 0, 103, sysdate(), 1, NULL, NULL, 0);
INSERT INTO test_tree VALUES (13, '000000', 10, 108, 3, '子节点99', 0, 103, sysdate(), 1, NULL, NULL, 0);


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
INSERT INTO test_search VALUES (1, '000000', 'TS202612001', '齐鲁制药票据打印偏移', 'service', '2', '1', 'phone', '华东', 103, 3, 3600.00, 92, '1', '票据打印', 103, date_sub(sysdate(), interval 1 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (2, '000000', 'TS202612002', '山东能源协同门户登录异常', 'service', '1', '0', 'portal', '华北', 103, 4, 0.00, 88, '1', '协同办公', 103, date_sub(sysdate(), interval 2 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (3, '000000', 'TS202612003', '青岛港务数据中台报表超时', 'service', '2', '1', 'email', '华东', 104, 3, 8200.50, 76, '1', '数据中台', 103, date_sub(sysdate(), interval 3 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (4, '000000', 'TS202612004', '济南地铁移动审批附件丢失', 'service', '0', '2', 'phone', '华东', 108, 4, 1200.00, 95, '0', '移动办公', 103, date_sub(sysdate(), interval 5 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (5, '000000', 'TS202612005', '总部机房巡检工具采购', 'purchase', '1', '0', 'import', '华东', 107, 3, 15800.00, 60, '0', '运维', 103, date_sub(sysdate(), interval 6 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (6, '000000', 'TS202612006', '三季度云资源费用报销', 'finance', '0', '2', 'portal', '华北', 106, 4, 24600.00, 91, '0', '财务', 103, date_sub(sysdate(), interval 8 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (7, '000000', 'TS202612007', '潍坊银行信创改造方案评审', 'collab', '1', '1', 'email', '华北', 104, 3, 0.00, 84, '0', '信创', 103, date_sub(sysdate(), interval 9 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (8, '000000', 'TS202612008', '烟台港闸口系统对接联调', 'service', '2', '3', 'portal', '华东', 108, 4, 5200.00, 70, '0', '系统集成', 103, date_sub(sysdate(), interval 11 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (9, '000000', 'TS202612009', '滨州纺织生产看板指标口径', 'collab', '0', '0', 'import', '华北', 103, 3, 0.00, 79, '0', '数据治理', 103, date_sub(sysdate(), interval 13 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (10, '000000', 'TS202612010', '青岛机场贵宾厅预约模块报价', 'purchase', '0', '1', 'phone', '华东', 109, 4, 9800.00, 86, '0', '报价', 103, date_sub(sysdate(), interval 15 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (11, '000000', 'TS202612011', '华南区域代理商培训物料采购', 'purchase', '1', '2', 'portal', '华南', 109, 3, 4300.00, 89, '0', '培训', 103, date_sub(sysdate(), interval 17 day), 1, NULL, NULL, 0);
INSERT INTO test_search VALUES (12, '000000', 'TS202612012', '兰州数据中心迁移风险评估', 'collab', '2', '0', 'email', '西北', 107, 4, 0.00, 93, '1', '迁移', 103, date_sub(sysdate(), interval 20 day), 1, NULL, NULL, 0);

-- 测试主从种子数据(订单)
INSERT INTO test_order VALUES (1, '000000', 'PO202612001', '办公终端与显示器采购', '浪潮信息', '2026-11-18', '2', 71980.00, '研发中心三季度终端换新', 103, date_sub(sysdate(), interval 19 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (2, '000000', 'PO202612002', '园区网络设备采购', '锐捷网络', '2026-11-25', '1', 140000.00, '济南总部办公区网络改造', 103, date_sub(sysdate(), interval 12 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (3, '000000', 'PO202612003', '数据中心机柜及配电采购', '华为数字能源', '2026-12-01', '1', 50400.00, '机房二期扩容', 103, date_sub(sysdate(), interval 6 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (4, '000000', 'PO202612004', '研发测试服务器采购', '新华三', '2026-12-03', '0', 85500.00, '性能压测环境', 103, date_sub(sysdate(), interval 4 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (5, '000000', 'PO202612005', '会议平板与音视频采购', '海信商用', '2026-12-04', '0', 30996.00, '会议室升级', 103, date_sub(sysdate(), interval 3 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (6, '000000', 'PO202612006', '运维备件采购', '浪潮信息', '2026-12-05', '2', 50970.00, '内存与硬盘备件', 103, date_sub(sysdate(), interval 2 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (7, '000000', 'PO202612007', '移动办公平板采购', '华为终端', '2026-12-06', '1', 31788.00, '交付团队现场巡检使用', 103, date_sub(sysdate(), interval 1 day), 1, NULL, NULL, 0);
INSERT INTO test_order VALUES (8, '000000', 'PO202612008', '档案室密集架采购', '震旦家具', '2026-12-07', '3', 38400.00, '合同归档室改造,因预算调整取消', 103, sysdate(), 1, NULL, NULL, 0);

-- 测试主从种子数据(订单明细)
INSERT INTO test_order_item VALUES (1, '000000', 1, '商用笔记本', 'MateBook B3-420 i7/16G/512G', 10, 5899.00, 58990.00, 1, 103, date_sub(sysdate(), interval 19 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (2, '000000', 1, '显示器', '戴尔 27 英寸 2K IPS', 10, 1299.00, 12990.00, 2, 103, date_sub(sysdate(), interval 19 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (3, '000000', 2, '核心交换机', 'RG-S6510-48VS8CQ', 2, 46800.00, 93600.00, 1, 103, date_sub(sysdate(), interval 12 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (4, '000000', 2, '千兆接入交换机', 'RG-S2910-24GT4SFP', 8, 5800.00, 46400.00, 2, 103, date_sub(sysdate(), interval 12 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (5, '000000', 3, '标准机柜', '华为 IT21ES 42U', 6, 3200.00, 19200.00, 1, 103, date_sub(sysdate(), interval 6 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (6, '000000', 3, '列头配电柜', '华为 PDU-160A', 2, 15600.00, 31200.00, 2, 103, date_sub(sysdate(), interval 6 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (7, '000000', 4, '机架式服务器', 'H3C UniServer R4900 G5', 3, 28500.00, 85500.00, 1, 103, date_sub(sysdate(), interval 4 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (8, '000000', 5, '会议平板', '海信 75 英寸触控一体机', 2, 12999.00, 25998.00, 1, 103, date_sub(sysdate(), interval 3 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (9, '000000', 5, '全向麦克风', '海信 M300', 2, 2499.00, 4998.00, 2, 103, date_sub(sysdate(), interval 3 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (10, '000000', 6, '服务器内存条', 'DDR4 64G ECC', 20, 1899.00, 37980.00, 1, 103, date_sub(sysdate(), interval 2 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (11, '000000', 6, '企业级硬盘', 'SATA 8T 7200转', 10, 1299.00, 12990.00, 2, 103, date_sub(sysdate(), interval 2 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (12, '000000', 7, '商务平板', '华为 MatePad Pro 13.2', 6, 4299.00, 25794.00, 1, 103, date_sub(sysdate(), interval 1 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (13, '000000', 7, '磁吸键盘', '华为智能磁吸键盘', 6, 999.00, 5994.00, 2, 103, date_sub(sysdate(), interval 1 day), 1, NULL, NULL, 0);
INSERT INTO test_order_item VALUES (14, '000000', 8, '档案密集架', '震旦 六列双面', 12, 3200.00, 38400.00, 1, 103, sysdate(), 1, NULL, NULL, 0);

-- 测试复杂表单种子数据(合同)
INSERT INTO test_contract VALUES (1, '000000', 'HT2026-001', '图灵智慧园区平台建设合同', 'sales', '2', '2026-03-12', '2026-03-20', '2027-03-19', 104, 3, '13805311234', '山东能源集团信息技术有限公司', '王建国', '13805311235', 'bid', 2860000.00, 6.00, 3031600.00, 'transfer', 'quarterly', 30.00, 5.00, 'special', '1', 4, '智慧园区二期', 'phase', '1', NULL, NULL, '0', '2027-02-19', '合同正本扫描件、技术协议附件', '按阶段验收付款', 103, date_sub(sysdate(), interval 260 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (2, '000000', 'HT2026-002', '协同办公系统年度运维服务合同', 'service', '4', '2025-12-20', '2026-01-01', '2026-12-31', 103, 4, '13954112233', '齐鲁制药有限公司', '李慧敏', '13954112234', 'renew', 480000.00, 6.00, 508800.00, 'transfer', 'monthly', 25.00, 0.00, 'special', '2', 4, '协同办公运维', 'service', '0', 'GD-2026-001', '2026-01-08', '1', '2026-11-30', '运维服务 SLA 附件', '即将到期,已启动续签评估', 103, date_sub(sysdate(), interval 340 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (3, '000000', 'HT2026-003', '数据中台数据治理咨询服务合同', 'tech', '2', '2026-06-05', '2026-06-10', '2026-12-31', 104, 3, '13606398877', '青岛港务局信息中心', '张启明', '13606398878', 'negotiation', 960000.00, 6.00, 1017600.00, 'transfer', 'once', 40.00, 10.00, 'special', '1', 4, '港务数据中台', 'phase', '1', NULL, NULL, '0', NULL, '咨询方案与验收标准', '数据标准梳理与主数据治理', 103, date_sub(sysdate(), interval 180 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (4, '000000', 'HT2026-004', '信创服务器采购合同', 'purchase', '1', '2026-12-01', '2026-12-15', '2027-12-14', 107, 4, '13791006655', '浪潮电子信息产业股份有限公司', '赵志强', '13791006656', 'bid', 1680000.00, 13.00, 1898400.00, 'acceptance', 'installment', 30.00, 5.00, 'special', '0', 3, '机房二期扩容', 'delivery', '1', NULL, NULL, '0', NULL, '采购清单与质保承诺函', '信创目录产品,等待审批', 103, date_sub(sysdate(), interval 6 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (5, '000000', 'HT2026-005', '济南地铁移动审批平台实施合同', 'sales', '2', '2026-09-10', '2026-09-15', '2027-03-14', 108, 4, '13656407788', '济南轨道交通集团运营有限公司', '孙静', '13656407789', 'bid', 780000.00, 6.00, 826800.00, 'transfer', 'quarterly', 30.00, 5.00, 'normal', '1', 3, '地铁移动办公', 'phase', '0', NULL, NULL, '0', NULL, '实施方案与里程碑计划', '移动审批与附件预览', 103, date_sub(sysdate(), interval 90 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (6, '000000', 'HT2026-006', '青岛机场贵宾厅智能预约系统合同', 'sales', '0', '2026-12-06', '2027-01-01', '2027-12-31', 109, 3, '13853219900', '青岛国际机场集团有限公司', '周涛', '13853219901', 'negotiation', 350000.00, 6.00, 371000.00, 'transfer', 'once', 50.00, 10.00, 'electronic', '0', 4, '贵宾厅预约', 'phase', '2', NULL, NULL, '0', NULL, '需求确认单', '含小程序端与后台管理', 103, date_sub(sysdate(), interval 1 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (7, '000000', 'HT2026-007', '机房精密空调维保合同', 'service', '2', '2026-05-18', '2026-06-01', '2027-05-31', 107, 4, '13562014455', '潍柴动力股份有限公司', '马俊', '13562014456', 'renew', 120000.00, 6.00, 127200.00, 'transfer', 'yearly', 100.00, 0.00, 'special', '1', 3, '机房运维', 'service', '1', NULL, NULL, '0', NULL, '维保范围与响应时效', '每季度巡检一次', 103, date_sub(sysdate(), interval 200 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (8, '000000', 'HT2026-008', '华南区域办公场地租赁合同', 'lease', '3', '2025-11-01', '2026-01-01', '2026-10-31', 109, 3, '13802536677', '广州天河科技园管理委员会', '陈志远', '13802536678', 'negotiation', 540000.00, 9.00, 588600.00, 'transfer', 'quarterly', 25.00, 0.00, 'normal', '3', 4, '华南区域办公室', 'service', '2', 'GD-2026-008', '2026-11-05', '0', NULL, '租赁合同解约协议', '因办公场地调整提前终止', 103, date_sub(sysdate(), interval 400 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (9, '000000', 'HT2026-009', '图灵云课堂内容制作框架协议', 'tech', '2', '2026-02-14', '2026-02-20', '2027-02-19', 104, 3, '13963678899', '歌尔股份有限公司', '林晓', '13963678890', 'framework', 1200000.00, 6.00, 1272000.00, 'installment', 'quarterly', 30.00, 10.00, 'special', '1', 4, '云课堂', 'phase', '1', NULL, NULL, '1', '2027-01-20', '框架协议与课程清单', '按季度结算课程制作量', 103, date_sub(sysdate(), interval 300 day), 1, NULL, NULL, 0);
INSERT INTO test_contract VALUES (10, '000000', 'HT2026-010', '数据中心迁移服务合同', 'service', '1', '2026-12-05', '2026-12-20', '2027-06-19', 107, 4, '13609317788', '兰州新区大数据产业园运营有限公司', '高翔', '13609317789', 'bid', 880000.00, 6.00, 932800.00, 'transfer', 'once', 30.00, 5.00, 'special', '0', 3, '数据中心迁移', 'phase', '2', NULL, NULL, '0', NULL, '迁移方案与回退预案', '涉及异地机房割接窗口', 103, date_sub(sysdate(), interval 3 day), 1, NULL, NULL, 0);

-- ============================================================
-- SnailJob 调度平台表与配置（两库共用，含演示任务；演示任务仅在 full/）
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

INSERT INTO `sj_job` VALUES (1, 'dev', 'demo-job', 'ruoyi_group', 'demo-job', null, 1, 1710344035622, 1, 1, 4, 1, 'testJobExecutor', 2, '60', 1, 60, 3, 1, 1, 116, 0, '', 1, '','', '', 0 , now(), now());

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
-- Flowable 引擎表(本地全量库导出: 结构 + 数据, 零排除)

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `act_evt_log`
--

DROP TABLE IF EXISTS `act_evt_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_evt_log` (
  `LOG_NR_` bigint NOT NULL AUTO_INCREMENT,
  `TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TIME_STAMP_` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DATA_` longblob,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `LOCK_TIME_` timestamp(3) NULL DEFAULT NULL,
  `IS_PROCESSED_` tinyint DEFAULT '0',
  PRIMARY KEY (`LOG_NR_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_evt_log`
--

LOCK TABLES `act_evt_log` WRITE;
/*!40000 ALTER TABLE `act_evt_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_evt_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ge_bytearray`
--

DROP TABLE IF EXISTS `act_ge_bytearray`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ge_bytearray` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DEPLOYMENT_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BYTES_` longblob,
  `GENERATED_` tinyint DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_BYTEAR_DEPL` (`DEPLOYMENT_ID_`),
  CONSTRAINT `ACT_FK_BYTEARR_DEPL` FOREIGN KEY (`DEPLOYMENT_ID_`) REFERENCES `act_re_deployment` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ge_bytearray`
--

LOCK TABLES `act_ge_bytearray` WRITE;
/*!40000 ALTER TABLE `act_ge_bytearray` DISABLE KEYS */;
INSERT INTO `act_ge_bytearray` VALUES ('18a03bfc-f43e-11f1-a19c-826fb3d69a51',2,'source',NULL,0x3C3F786D6C2076657273696F6E3D22312E302220656E636F64696E673D225554462D38223F3E0A3C646566696E6974696F6E7320786D6C6E733D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4D4F44454C220A2020786D6C6E733A7873693D22687474703A2F2F7777772E77332E6F72672F323030312F584D4C536368656D612D696E7374616E6365220A2020786D6C6E733A666C6F7761626C653D22687474703A2F2F666C6F7761626C652E6F72672F62706D6E220A2020786D6C6E733A62706D6E64693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4449220A2020786D6C6E733A6F6D6764633D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4443220A2020786D6C6E733A6F6D6764693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4449220A20207461726765744E616D6573706163653D22687474703A2F2F7777772E747572696E672E636F6D2F7075726368617365223E0A20203C70726F636573732069643D2270757263686173655F617070726F76616C22206E616D653D22E98787E8B4ADE794B3E8AFB7E5AEA1E689B92220697345786563757461626C653D2274727565223E0A202020203C73746172744576656E742069643D22737461727422206E616D653D22E5BC80E5A78B2220666C6F7761626C653A696E69746961746F723D22696E69746961746F72222F3E0A202020203C757365725461736B2069643D227375626D69744170706C7922206E616D653D22E68F90E4BAA4E794B3E8AFB72220666C6F7761626C653A61737369676E65653D22247B696E69746961746F727D222F3E0A202020203C757365725461736B2069643D2264657074417070726F766522206E616D653D22E983A8E997A8E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827646570745F6D616E6167657227297D222F3E0A202020203C626F756E646172794576656E742069643D226465707454696D656F757422206E616D653D22E8B685E697B6E68F90E986922833E58886E9929FE6BC94E7A4BA2922206174746163686564546F5265663D2264657074417070726F7665222063616E63656C41637469766974793D2266616C7365223E0A2020202020203C74696D65724576656E74446566696E6974696F6E3E0A20202020202020203C74696D654475726174696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E5054334D3C2F74696D654475726174696F6E3E0A2020202020203C2F74696D65724576656E74446566696E6974696F6E3E0A202020203C2F626F756E646172794576656E743E0A202020203C736572766963655461736B2069643D2274696D656F757452656D696E6422206E616D653D22E8B685E697B6E887AAE58AA8E68F90E986922220666C6F7761626C653A64656C656761746545787072657373696F6E3D22247B74696D656F757452656D696E64657244656C65676174657D222F3E0A202020203C656E644576656E742069643D2272656D696E64456E6422206E616D653D22E68F90E98692E7BB93E69D9F222F3E0A202020203C6578636C7573697665476174657761792069643D22616D6F756E744761746577617922206E616D653D22E98791E9A29DE58886E6B581222064656661756C743D22666C6F774D6964222F3E0A202020203C757365725461736B2069643D2266696E616E63655265636F726422206E616D653D22E8B4A2E58AA1E5A487E6A1882220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C65282766696E616E63655F636C65726B27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D2C226564697461626C65223A747275657D5D272F3E0A202020203C656E644576656E742069643D22656E64536D616C6C22206E616D653D22E7BB93E69D9F28E5A487E6A188E5AE8CE6889029222F3E0A202020203C757365725461736B2069643D2266696E616E63654D616E6167657222206E616D653D22E8B4A2E58AA1E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C65282766696E616E63655F6D616E6167657227297D2220666C6F7761626C653A72656A65637453747261746567793D2270726576696F75732220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C7472616E736665722C64656C65676174652220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D7D5D272F3E0A202020203C706172616C6C656C476174657761792069643D22666F726B22206E616D653D22E5B9B6E8A18CE5AEA1E689B9222F3E0A202020203C757365725461736B2069643D2266696E616E6365436F756E7465727369676E22206E616D653D22E8B4A2E58AA1E4BC9AE7ADBE2220666C6F7761626C653A61737369676E65653D22247B66696E616E6365417070726F7665727D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C7472616E736665722C64656C65676174652C6164645369676E2C72656D6F76655369676E2220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D2C226564697461626C65223A747275657D5D273E0A2020202020203C6D756C7469496E7374616E63654C6F6F7043686172616374657269737469637320697353657175656E7469616C3D2266616C73652220666C6F7761626C653A636F6C6C656374696F6E3D22247B666C6F7741737369676E65652E75736572734F66526F6C654C697374282766696E616E63655F636C65726B27297D2220666C6F7761626C653A656C656D656E745661726961626C653D2266696E616E6365417070726F766572223E0A20202020202020203C636F6D706C6574696F6E436F6E646974696F6E3E247B6E724F66436F6D706C65746564496E7374616E636573203D3D206E724F66496E7374616E6365737D3C2F636F6D706C6574696F6E436F6E646974696F6E3E0A2020202020203C2F6D756C7469496E7374616E63654C6F6F704368617261637465726973746963733E0A202020203C2F757365725461736B3E0A202020203C757365725461736B2069643D226C6567616C52657669657722206E616D653D22E6B395E58AA1E5AEA1E69FA52220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C6528276C6567616C27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A656374222F3E0A202020203C706172616C6C656C476174657761792069643D226A6F696E22206E616D653D22E4BC9AE7ADBEE6B187E680BB222F3E0A202020203C757365725461736B2069643D22676D417070726F766522206E616D653D22E680BBE7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827676D27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C6164645369676E222F3E0A202020203C6578636C7573697665476174657761792069643D22626967416D6F756E744761746577617922206E616D653D22E5A4A7E9A29DE58886E6B581222064656661756C743D22666C6F774E6F726D616C222F3E0A202020203C757365725461736B2069643D2263656F417070726F766522206E616D653D22E680BBE8A381E5AEA1E689B92220666C6F7761626C653A61737369676E65653D22247B666C6F7741737369676E65652E6669727374557365724F66526F6C65282763656F27297D222F3E0A202020203C757365725461736B2069643D2270757263686173654578656322206E616D653D22E98787E8B4ADE689A7E8A18C2220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827627579657227297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A656374222F3E0A202020203C656E644576656E742069643D22656E644D61696E22206E616D653D22E7BB93E69D9F222F3E0A0A202020203C73657175656E6365466C6F772069643D2266312220736F757263655265663D22737461727422207461726765745265663D227375626D69744170706C79222F3E0A202020203C73657175656E6365466C6F772069643D2266322220736F757263655265663D227375626D69744170706C7922207461726765745265663D2264657074417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D2266332220736F757263655265663D2264657074417070726F766522207461726765745265663D22616D6F756E7447617465776179222F3E0A202020203C73657175656E6365466C6F772069643D226654696D656F75742220736F757263655265663D226465707454696D656F757422207461726765745265663D2274696D656F757452656D696E64222F3E0A202020203C73657175656E6365466C6F772069643D226654696D656F7574456E642220736F757263655265663D2274696D656F757452656D696E6422207461726765745265663D2272656D696E64456E64222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77536D616C6C2220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D2266696E616E63655265636F7264223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203C20353030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D22666C6F774D69642220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D2266696E616E63654D616E61676572222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F774C617267652220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D22666F726B223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203E3D2035303030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D2266536D616C6C456E642220736F757263655265663D2266696E616E63655265636F726422207461726765745265663D22656E64536D616C6C222F3E0A202020203C73657175656E6365466C6F772069643D22664D6964457865632220736F757263655265663D2266696E616E63654D616E6167657222207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D22666F726B436F756E7465727369676E2220736F757263655265663D22666F726B22207461726765745265663D2266696E616E6365436F756E7465727369676E222F3E0A202020203C73657175656E6365466C6F772069643D22666F726B4C6567616C2220736F757263655265663D22666F726B22207461726765745265663D226C6567616C526576696577222F3E0A202020203C73657175656E6365466C6F772069643D22636F756E7465727369676E4A6F696E2220736F757263655265663D2266696E616E6365436F756E7465727369676E22207461726765745265663D226A6F696E222F3E0A202020203C73657175656E6365466C6F772069643D226C6567616C4A6F696E2220736F757263655265663D226C6567616C52657669657722207461726765745265663D226A6F696E222F3E0A202020203C73657175656E6365466C6F772069643D226A6F696E476D2220736F757263655265663D226A6F696E22207461726765745265663D22676D417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D22676D4269672220736F757263655265663D22676D417070726F766522207461726765745265663D22626967416D6F756E7447617465776179222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F7743656F2220736F757263655265663D22626967416D6F756E744761746577617922207461726765745265663D2263656F417070726F7665223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203E3D203230303030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D22666C6F774E6F726D616C2220736F757263655265663D22626967416D6F756E744761746577617922207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D2263656F457865632220736F757263655265663D2263656F417070726F766522207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D226645786563456E642220736F757263655265663D2270757263686173654578656322207461726765745265663D22656E644D61696E222F3E0A20203C2F70726F636573733E0A20203C62706D6E64693A42504D4E4469616772616D2069643D2242504D4E4469616772616D5F7075726368617365223E0A202020203C62706D6E64693A42504D4E506C616E652069643D2242504D4E506C616E655F7075726368617365222062706D6E456C656D656E743D2270757263686173655F617070726F76616C223E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2273746172745F6469222062706D6E456C656D656E743D227374617274223E3C6F6D6764633A426F756E647320783D223130302220793D22323032222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D227375626D69744170706C795F6469222062706D6E456C656D656E743D227375626D69744170706C79223E3C6F6D6764633A426F756E647320783D223138302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2264657074417070726F76655F6469222062706D6E456C656D656E743D2264657074417070726F7665223E3C6F6D6764633A426F756E647320783D223334302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226465707454696D656F75745F6469222062706D6E456C656D656E743D226465707454696D656F7574223E3C6F6D6764633A426F756E647320783D223337322220793D22323432222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2274696D656F757452656D696E645F6469222062706D6E456C656D656E743D2274696D656F757452656D696E64223E3C6F6D6764633A426F756E647320783D223334302220793D22333230222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2272656D696E64456E645F6469222062706D6E456C656D656E743D2272656D696E64456E64223E3C6F6D6764633A426F756E647320783D223438302220793D22333234222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22616D6F756E74476174657761795F6469222062706D6E456C656D656E743D22616D6F756E7447617465776179222069734D61726B657256697369626C653D2274727565223E3C6F6D6764633A426F756E647320783D223530302220793D22313935222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E63655265636F72645F6469222062706D6E456C656D656E743D2266696E616E63655265636F7264223E3C6F6D6764633A426F756E647320783D223632302220793D223738222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E64536D616C6C5F6469222062706D6E456C656D656E743D22656E64536D616C6C223E3C6F6D6764633A426F756E647320783D223738302220793D223832222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E63654D616E616765725F6469222062706D6E456C656D656E743D2266696E616E63654D616E61676572223E3C6F6D6764633A426F756E647320783D223632302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22666F726B5F6469222062706D6E456C656D656E743D22666F726B223E3C6F6D6764633A426F756E647320783D223632302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E6365436F756E7465727369676E5F6469222062706D6E456C656D656E743D2266696E616E6365436F756E7465727369676E223E3C6F6D6764633A426F756E647320783D223732302220793D22333030222077696474683D2231303022206865696768743D223830222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226C6567616C5265766965775F6469222062706D6E456C656D656E743D226C6567616C526576696577223E3C6F6D6764633A426F756E647320783D223732302220793D22343330222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226A6F696E5F6469222062706D6E456C656D656E743D226A6F696E223E3C6F6D6764633A426F756E647320783D223932302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22676D417070726F76655F6469222062706D6E456C656D656E743D22676D417070726F7665223E3C6F6D6764633A426F756E647320783D22313032302220793D22333138222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22626967416D6F756E74476174657761795F6469222062706D6E456C656D656E743D22626967416D6F756E7447617465776179222069734D61726B657256697369626C653D2274727565223E3C6F6D6764633A426F756E647320783D22313137302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2263656F417070726F76655F6469222062706D6E456C656D656E743D2263656F417070726F7665223E3C6F6D6764633A426F756E647320783D22313236302220793D22333935222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D227075726368617365457865635F6469222062706D6E456C656D656E743D22707572636861736545786563223E3C6F6D6764633A426F756E647320783D22313432302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E644D61696E5F6469222062706D6E456C656D656E743D22656E644D61696E223E3C6F6D6764633A426F756E647320783D22313630302220793D22323032222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A0A2020202020203C62706D6E64693A42504D4E456467652069643D2266315F6469222062706D6E456C656D656E743D226631223E3C6F6D6764693A776179706F696E7420783D223133362220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223138302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266325F6469222062706D6E456C656D656E743D226632223E3C6F6D6764693A776179706F696E7420783D223238302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223334302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266335F6469222062706D6E456C656D656E743D226633223E3C6F6D6764693A776179706F696E7420783D223434302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223530302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226654696D656F75745F6469222062706D6E456C656D656E743D226654696D656F7574223E3C6F6D6764693A776179706F696E7420783D223339302220793D22323738222F3E3C6F6D6764693A776179706F696E7420783D223339302220793D22333230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226654696D656F7574456E645F6469222062706D6E456C656D656E743D226654696D656F7574456E64223E3C6F6D6764693A776179706F696E7420783D223434302220793D22333432222F3E3C6F6D6764693A776179706F696E7420783D223438302220793D22333432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77536D616C6C5F6469222062706D6E456C656D656E743D22666C6F77536D616C6C223E3C6F6D6764693A776179706F696E7420783D223532352220793D22313935222F3E3C6F6D6764693A776179706F696E7420783D223532352220793D22313030222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22313030222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774D69645F6469222062706D6E456C656D656E743D22666C6F774D6964223E3C6F6D6764693A776179706F696E7420783D223535302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774C617267655F6469222062706D6E456C656D656E743D22666C6F774C61726765223E3C6F6D6764693A776179706F696E7420783D223532352220793D22323435222F3E3C6F6D6764693A776179706F696E7420783D223532352220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266536D616C6C456E645F6469222062706D6E456C656D656E743D2266536D616C6C456E64223E3C6F6D6764693A776179706F696E7420783D223732302220793D22313030222F3E3C6F6D6764693A776179706F696E7420783D223738302220793D22313030222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22664D6964457865635F6469222062706D6E456C656D656E743D22664D696445786563223E3C6F6D6764693A776179706F696E7420783D223732302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D22313432302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666F726B436F756E7465727369676E5F6469222062706D6E456C656D656E743D22666F726B436F756E7465727369676E223E3C6F6D6764693A776179706F696E7420783D223637302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223732302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666F726B4C6567616C5F6469222062706D6E456C656D656E743D22666F726B4C6567616C223E3C6F6D6764693A776179706F696E7420783D223634352220793D22333635222F3E3C6F6D6764693A776179706F696E7420783D223634352220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223732302220793D22343532222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22636F756E7465727369676E4A6F696E5F6469222062706D6E456C656D656E743D22636F756E7465727369676E4A6F696E223E3C6F6D6764693A776179706F696E7420783D223832302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223932302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226C6567616C4A6F696E5F6469222062706D6E456C656D656E743D226C6567616C4A6F696E223E3C6F6D6764693A776179706F696E7420783D223832302220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223934352220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223934352220793D22333635222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226A6F696E476D5F6469222062706D6E456C656D656E743D226A6F696E476D223E3C6F6D6764693A776179706F696E7420783D223937302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313032302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22676D4269675F6469222062706D6E456C656D656E743D22676D426967223E3C6F6D6764693A776179706F696E7420783D22313132302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313137302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F7743656F5F6469222062706D6E456C656D656E743D22666C6F7743656F223E3C6F6D6764693A776179706F696E7420783D22313232302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313234302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313234302220793D22343137222F3E3C6F6D6764693A776179706F696E7420783D22313236302220793D22343137222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774E6F726D616C5F6469222062706D6E456C656D656E743D22666C6F774E6F726D616C223E3C6F6D6764693A776179706F696E7420783D22313139352220793D22333635222F3E3C6F6D6764693A776179706F696E7420783D22313139352220793D22343730222F3E3C6F6D6764693A776179706F696E7420783D22313434302220793D22343730222F3E3C6F6D6764693A776179706F696E7420783D22313434302220793D22323432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2263656F457865635F6469222062706D6E456C656D656E743D2263656F45786563223E3C6F6D6764693A776179706F696E7420783D22313331302220793D22333935222F3E3C6F6D6764693A776179706F696E7420783D22313331302220793D22323930222F3E3C6F6D6764693A776179706F696E7420783D22313437302220793D22323930222F3E3C6F6D6764693A776179706F696E7420783D22313437302220793D22323432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226645786563456E645F6469222062706D6E456C656D656E743D226645786563456E64223E3C6F6D6764693A776179706F696E7420783D22313532302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D22313630302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A202020203C2F62706D6E64693A42504D4E506C616E653E0A20203C2F62706D6E64693A42504D4E4469616772616D3E0A3C2F646566696E6974696F6E733E0A0A0A,NULL),('210fa87e-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval.bpmn20.xml','210fa87d-f43e-11f1-a19c-826fb3d69a51',0x3C3F786D6C2076657273696F6E3D22312E302220656E636F64696E673D225554462D38223F3E0A3C646566696E6974696F6E7320786D6C6E733D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4D4F44454C220A2020786D6C6E733A7873693D22687474703A2F2F7777772E77332E6F72672F323030312F584D4C536368656D612D696E7374616E6365220A2020786D6C6E733A666C6F7761626C653D22687474703A2F2F666C6F7761626C652E6F72672F62706D6E220A2020786D6C6E733A62706D6E64693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4449220A2020786D6C6E733A6F6D6764633D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4443220A2020786D6C6E733A6F6D6764693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4449220A20207461726765744E616D6573706163653D22687474703A2F2F7777772E747572696E672E636F6D2F7075726368617365223E0A20203C70726F636573732069643D2270757263686173655F617070726F76616C22206E616D653D22E98787E8B4ADE794B3E8AFB7E5AEA1E689B92220697345786563757461626C653D2274727565223E0A202020203C73746172744576656E742069643D22737461727422206E616D653D22E5BC80E5A78B2220666C6F7761626C653A696E69746961746F723D22696E69746961746F72222F3E0A202020203C757365725461736B2069643D227375626D69744170706C7922206E616D653D22E68F90E4BAA4E794B3E8AFB72220666C6F7761626C653A61737369676E65653D22247B696E69746961746F727D222F3E0A202020203C757365725461736B2069643D2264657074417070726F766522206E616D653D22E983A8E997A8E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827646570745F6D616E6167657227297D222F3E0A202020203C626F756E646172794576656E742069643D226465707454696D656F757422206E616D653D22E8B685E697B6E68F90E986922833E58886E9929FE6BC94E7A4BA2922206174746163686564546F5265663D2264657074417070726F7665222063616E63656C41637469766974793D2266616C7365223E0A2020202020203C74696D65724576656E74446566696E6974696F6E3E0A20202020202020203C74696D654475726174696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E5054334D3C2F74696D654475726174696F6E3E0A2020202020203C2F74696D65724576656E74446566696E6974696F6E3E0A202020203C2F626F756E646172794576656E743E0A202020203C736572766963655461736B2069643D2274696D656F757452656D696E6422206E616D653D22E8B685E697B6E887AAE58AA8E68F90E986922220666C6F7761626C653A64656C656761746545787072657373696F6E3D22247B74696D656F757452656D696E64657244656C65676174657D222F3E0A202020203C656E644576656E742069643D2272656D696E64456E6422206E616D653D22E68F90E98692E7BB93E69D9F222F3E0A202020203C6578636C7573697665476174657761792069643D22616D6F756E744761746577617922206E616D653D22E98791E9A29DE58886E6B581222064656661756C743D22666C6F774D6964222F3E0A202020203C757365725461736B2069643D2266696E616E63655265636F726422206E616D653D22E8B4A2E58AA1E5A487E6A1882220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C65282766696E616E63655F636C65726B27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D2C226564697461626C65223A747275657D5D272F3E0A202020203C656E644576656E742069643D22656E64536D616C6C22206E616D653D22E7BB93E69D9F28E5A487E6A188E5AE8CE6889029222F3E0A202020203C757365725461736B2069643D2266696E616E63654D616E6167657222206E616D653D22E8B4A2E58AA1E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C65282766696E616E63655F6D616E6167657227297D2220666C6F7761626C653A72656A65637453747261746567793D2270726576696F75732220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C7472616E736665722C64656C65676174652220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D7D5D272F3E0A202020203C706172616C6C656C476174657761792069643D22666F726B22206E616D653D22E5B9B6E8A18CE5AEA1E689B9222F3E0A202020203C757365725461736B2069643D2266696E616E6365436F756E7465727369676E22206E616D653D22E8B4A2E58AA1E4BC9AE7ADBE2220666C6F7761626C653A61737369676E65653D22247B66696E616E6365417070726F7665727D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C7472616E736665722C64656C65676174652C6164645369676E2C72656D6F76655369676E2220666C6F7761626C653A6E6F6465546162733D275B7B226B6579223A22627564676574222C22726F6C6573223A5B2266696E616E63655F636C65726B222C2266696E616E63655F6D616E61676572225D2C226564697461626C65223A747275657D5D273E0A2020202020203C6D756C7469496E7374616E63654C6F6F7043686172616374657269737469637320697353657175656E7469616C3D2266616C73652220666C6F7761626C653A636F6C6C656374696F6E3D22247B666C6F7741737369676E65652E75736572734F66526F6C654C697374282766696E616E63655F636C65726B27297D2220666C6F7761626C653A656C656D656E745661726961626C653D2266696E616E6365417070726F766572223E0A20202020202020203C636F6D706C6574696F6E436F6E646974696F6E3E247B6E724F66436F6D706C65746564496E7374616E636573203D3D206E724F66496E7374616E6365737D3C2F636F6D706C6574696F6E436F6E646974696F6E3E0A2020202020203C2F6D756C7469496E7374616E63654C6F6F704368617261637465726973746963733E0A202020203C2F757365725461736B3E0A202020203C757365725461736B2069643D226C6567616C52657669657722206E616D653D22E6B395E58AA1E5AEA1E69FA52220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C6528276C6567616C27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A656374222F3E0A202020203C706172616C6C656C476174657761792069643D226A6F696E22206E616D653D22E4BC9AE7ADBEE6B187E680BB222F3E0A202020203C757365725461736B2069643D22676D417070726F766522206E616D653D22E680BBE7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827676D27297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A6563742C6164645369676E222F3E0A202020203C6578636C7573697665476174657761792069643D22626967416D6F756E744761746577617922206E616D653D22E5A4A7E9A29DE58886E6B581222064656661756C743D22666C6F774E6F726D616C222F3E0A202020203C757365725461736B2069643D2263656F417070726F766522206E616D653D22E680BBE8A381E5AEA1E689B92220666C6F7761626C653A61737369676E65653D22247B666C6F7741737369676E65652E6669727374557365724F66526F6C65282763656F27297D222F3E0A202020203C757365725461736B2069643D2270757263686173654578656322206E616D653D22E98787E8B4ADE689A7E8A18C2220666C6F7761626C653A63616E64696461746555736572733D22247B666C6F7741737369676E65652E63616E64696461746555736572734F66526F6C652827627579657227297D2220666C6F7761626C653A7461736B427574746F6E733D22617070726F76652C72656A656374222F3E0A202020203C656E644576656E742069643D22656E644D61696E22206E616D653D22E7BB93E69D9F222F3E0A0A202020203C73657175656E6365466C6F772069643D2266312220736F757263655265663D22737461727422207461726765745265663D227375626D69744170706C79222F3E0A202020203C73657175656E6365466C6F772069643D2266322220736F757263655265663D227375626D69744170706C7922207461726765745265663D2264657074417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D2266332220736F757263655265663D2264657074417070726F766522207461726765745265663D22616D6F756E7447617465776179222F3E0A202020203C73657175656E6365466C6F772069643D226654696D656F75742220736F757263655265663D226465707454696D656F757422207461726765745265663D2274696D656F757452656D696E64222F3E0A202020203C73657175656E6365466C6F772069643D226654696D656F7574456E642220736F757263655265663D2274696D656F757452656D696E6422207461726765745265663D2272656D696E64456E64222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77536D616C6C2220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D2266696E616E63655265636F7264223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203C20353030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D22666C6F774D69642220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D2266696E616E63654D616E61676572222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F774C617267652220736F757263655265663D22616D6F756E744761746577617922207461726765745265663D22666F726B223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203E3D2035303030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D2266536D616C6C456E642220736F757263655265663D2266696E616E63655265636F726422207461726765745265663D22656E64536D616C6C222F3E0A202020203C73657175656E6365466C6F772069643D22664D6964457865632220736F757263655265663D2266696E616E63654D616E6167657222207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D22666F726B436F756E7465727369676E2220736F757263655265663D22666F726B22207461726765745265663D2266696E616E6365436F756E7465727369676E222F3E0A202020203C73657175656E6365466C6F772069643D22666F726B4C6567616C2220736F757263655265663D22666F726B22207461726765745265663D226C6567616C526576696577222F3E0A202020203C73657175656E6365466C6F772069643D22636F756E7465727369676E4A6F696E2220736F757263655265663D2266696E616E6365436F756E7465727369676E22207461726765745265663D226A6F696E222F3E0A202020203C73657175656E6365466C6F772069643D226C6567616C4A6F696E2220736F757263655265663D226C6567616C52657669657722207461726765745265663D226A6F696E222F3E0A202020203C73657175656E6365466C6F772069643D226A6F696E476D2220736F757263655265663D226A6F696E22207461726765745265663D22676D417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D22676D4269672220736F757263655265663D22676D417070726F766522207461726765745265663D22626967416D6F756E7447617465776179222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F7743656F2220736F757263655265663D22626967416D6F756E744761746577617922207461726765745265663D2263656F417070726F7665223E0A2020202020203C636F6E646974696F6E45787072657373696F6E207873693A747970653D2274466F726D616C45787072657373696F6E223E3C215B43444154415B247B616D6F756E74203E3D203230303030307D5D5D3E3C2F636F6E646974696F6E45787072657373696F6E3E0A202020203C2F73657175656E6365466C6F773E0A202020203C73657175656E6365466C6F772069643D22666C6F774E6F726D616C2220736F757263655265663D22626967416D6F756E744761746577617922207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D2263656F457865632220736F757263655265663D2263656F417070726F766522207461726765745265663D22707572636861736545786563222F3E0A202020203C73657175656E6365466C6F772069643D226645786563456E642220736F757263655265663D2270757263686173654578656322207461726765745265663D22656E644D61696E222F3E0A20203C2F70726F636573733E0A20203C62706D6E64693A42504D4E4469616772616D2069643D2242504D4E4469616772616D5F7075726368617365223E0A202020203C62706D6E64693A42504D4E506C616E652069643D2242504D4E506C616E655F7075726368617365222062706D6E456C656D656E743D2270757263686173655F617070726F76616C223E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2273746172745F6469222062706D6E456C656D656E743D227374617274223E3C6F6D6764633A426F756E647320783D223130302220793D22323032222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D227375626D69744170706C795F6469222062706D6E456C656D656E743D227375626D69744170706C79223E3C6F6D6764633A426F756E647320783D223138302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2264657074417070726F76655F6469222062706D6E456C656D656E743D2264657074417070726F7665223E3C6F6D6764633A426F756E647320783D223334302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226465707454696D656F75745F6469222062706D6E456C656D656E743D226465707454696D656F7574223E3C6F6D6764633A426F756E647320783D223337322220793D22323432222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2274696D656F757452656D696E645F6469222062706D6E456C656D656E743D2274696D656F757452656D696E64223E3C6F6D6764633A426F756E647320783D223334302220793D22333230222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2272656D696E64456E645F6469222062706D6E456C656D656E743D2272656D696E64456E64223E3C6F6D6764633A426F756E647320783D223438302220793D22333234222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22616D6F756E74476174657761795F6469222062706D6E456C656D656E743D22616D6F756E7447617465776179222069734D61726B657256697369626C653D2274727565223E3C6F6D6764633A426F756E647320783D223530302220793D22313935222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E63655265636F72645F6469222062706D6E456C656D656E743D2266696E616E63655265636F7264223E3C6F6D6764633A426F756E647320783D223632302220793D223738222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E64536D616C6C5F6469222062706D6E456C656D656E743D22656E64536D616C6C223E3C6F6D6764633A426F756E647320783D223738302220793D223832222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E63654D616E616765725F6469222062706D6E456C656D656E743D2266696E616E63654D616E61676572223E3C6F6D6764633A426F756E647320783D223632302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22666F726B5F6469222062706D6E456C656D656E743D22666F726B223E3C6F6D6764633A426F756E647320783D223632302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2266696E616E6365436F756E7465727369676E5F6469222062706D6E456C656D656E743D2266696E616E6365436F756E7465727369676E223E3C6F6D6764633A426F756E647320783D223732302220793D22333030222077696474683D2231303022206865696768743D223830222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226C6567616C5265766965775F6469222062706D6E456C656D656E743D226C6567616C526576696577223E3C6F6D6764633A426F756E647320783D223732302220793D22343330222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226A6F696E5F6469222062706D6E456C656D656E743D226A6F696E223E3C6F6D6764633A426F756E647320783D223932302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22676D417070726F76655F6469222062706D6E456C656D656E743D22676D417070726F7665223E3C6F6D6764633A426F756E647320783D22313032302220793D22333138222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22626967416D6F756E74476174657761795F6469222062706D6E456C656D656E743D22626967416D6F756E7447617465776179222069734D61726B657256697369626C653D2274727565223E3C6F6D6764633A426F756E647320783D22313137302220793D22333135222077696474683D22353022206865696768743D223530222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2263656F417070726F76655F6469222062706D6E456C656D656E743D2263656F417070726F7665223E3C6F6D6764633A426F756E647320783D22313236302220793D22333935222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D227075726368617365457865635F6469222062706D6E456C656D656E743D22707572636861736545786563223E3C6F6D6764633A426F756E647320783D22313432302220793D22313938222077696474683D2231303022206865696768743D223434222F3E3C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E644D61696E5F6469222062706D6E456C656D656E743D22656E644D61696E223E3C6F6D6764633A426F756E647320783D22313630302220793D22323032222077696474683D22333622206865696768743D223336222F3E3C2F62706D6E64693A42504D4E53686170653E0A0A2020202020203C62706D6E64693A42504D4E456467652069643D2266315F6469222062706D6E456C656D656E743D226631223E3C6F6D6764693A776179706F696E7420783D223133362220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223138302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266325F6469222062706D6E456C656D656E743D226632223E3C6F6D6764693A776179706F696E7420783D223238302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223334302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266335F6469222062706D6E456C656D656E743D226633223E3C6F6D6764693A776179706F696E7420783D223434302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223530302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226654696D656F75745F6469222062706D6E456C656D656E743D226654696D656F7574223E3C6F6D6764693A776179706F696E7420783D223339302220793D22323738222F3E3C6F6D6764693A776179706F696E7420783D223339302220793D22333230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226654696D656F7574456E645F6469222062706D6E456C656D656E743D226654696D656F7574456E64223E3C6F6D6764693A776179706F696E7420783D223434302220793D22333432222F3E3C6F6D6764693A776179706F696E7420783D223438302220793D22333432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77536D616C6C5F6469222062706D6E456C656D656E743D22666C6F77536D616C6C223E3C6F6D6764693A776179706F696E7420783D223532352220793D22313935222F3E3C6F6D6764693A776179706F696E7420783D223532352220793D22313030222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22313030222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774D69645F6469222062706D6E456C656D656E743D22666C6F774D6964223E3C6F6D6764693A776179706F696E7420783D223535302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774C617267655F6469222062706D6E456C656D656E743D22666C6F774C61726765223E3C6F6D6764693A776179706F696E7420783D223532352220793D22323435222F3E3C6F6D6764693A776179706F696E7420783D223532352220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223632302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2266536D616C6C456E645F6469222062706D6E456C656D656E743D2266536D616C6C456E64223E3C6F6D6764693A776179706F696E7420783D223732302220793D22313030222F3E3C6F6D6764693A776179706F696E7420783D223738302220793D22313030222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22664D6964457865635F6469222062706D6E456C656D656E743D22664D696445786563223E3C6F6D6764693A776179706F696E7420783D223732302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D22313432302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666F726B436F756E7465727369676E5F6469222062706D6E456C656D656E743D22666F726B436F756E7465727369676E223E3C6F6D6764693A776179706F696E7420783D223637302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223732302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666F726B4C6567616C5F6469222062706D6E456C656D656E743D22666F726B4C6567616C223E3C6F6D6764693A776179706F696E7420783D223634352220793D22333635222F3E3C6F6D6764693A776179706F696E7420783D223634352220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223732302220793D22343532222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22636F756E7465727369676E4A6F696E5F6469222062706D6E456C656D656E743D22636F756E7465727369676E4A6F696E223E3C6F6D6764693A776179706F696E7420783D223832302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D223932302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226C6567616C4A6F696E5F6469222062706D6E456C656D656E743D226C6567616C4A6F696E223E3C6F6D6764693A776179706F696E7420783D223832302220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223934352220793D22343532222F3E3C6F6D6764693A776179706F696E7420783D223934352220793D22333635222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226A6F696E476D5F6469222062706D6E456C656D656E743D226A6F696E476D223E3C6F6D6764693A776179706F696E7420783D223937302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313032302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22676D4269675F6469222062706D6E456C656D656E743D22676D426967223E3C6F6D6764693A776179706F696E7420783D22313132302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313137302220793D22333430222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F7743656F5F6469222062706D6E456C656D656E743D22666C6F7743656F223E3C6F6D6764693A776179706F696E7420783D22313232302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313234302220793D22333430222F3E3C6F6D6764693A776179706F696E7420783D22313234302220793D22343137222F3E3C6F6D6764693A776179706F696E7420783D22313236302220793D22343137222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F774E6F726D616C5F6469222062706D6E456C656D656E743D22666C6F774E6F726D616C223E3C6F6D6764693A776179706F696E7420783D22313139352220793D22333635222F3E3C6F6D6764693A776179706F696E7420783D22313139352220793D22343730222F3E3C6F6D6764693A776179706F696E7420783D22313434302220793D22343730222F3E3C6F6D6764693A776179706F696E7420783D22313434302220793D22323432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D2263656F457865635F6469222062706D6E456C656D656E743D2263656F45786563223E3C6F6D6764693A776179706F696E7420783D22313331302220793D22333935222F3E3C6F6D6764693A776179706F696E7420783D22313331302220793D22323930222F3E3C6F6D6764693A776179706F696E7420783D22313437302220793D22323930222F3E3C6F6D6764693A776179706F696E7420783D22313437302220793D22323432222F3E3C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D226645786563456E645F6469222062706D6E456C656D656E743D226645786563456E64223E3C6F6D6764693A776179706F696E7420783D22313532302220793D22323230222F3E3C6F6D6764693A776179706F696E7420783D22313630302220793D22323230222F3E3C2F62706D6E64693A42504D4E456467653E0A202020203C2F62706D6E64693A42504D4E506C616E653E0A20203C2F62706D6E64693A42504D4E4469616772616D3E0A3C2F646566696E6974696F6E733E0A0A0A,0),('21418def-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval.purchase_approval.png','210fa87d-f43e-11f1-a19c-826fb3d69a51',0x89504E470D0A1A0A0000000D494844520000066E000001E4080600000037B2D0B20000800049444154785EECDD07981D65B93870D46BBF5EF55AFFD815BD8AD7ABD772151B88782D2836C2EE092D089244C06C80046952C44251481608B9820804A48428094D92DD0DA14322BD4B4D42202104420991F2FDE71D32F130BB4936C996C99EDFEF79DE67CF99FAED9E6F67CE37EF7CDFACB71E00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000409F4A29BDE2EEBBEF3EF38A2BAEF8475B5B5B9A3A75AAE8E3C8FEEECFCF9831E381F6F6F6EF963F1F0000000000A081DC7DF7DD67CD9831233DF4D04369C9922569E9D2A5A28F23FEEEF1F79F3E7DFA6353A74EDDBCFC190100000000000D227ADA44D2A09C4C107D1FF3E6CD7B78EAD4A957973F230000000000A041C4F0687ADA5423E273983A75EAD3E5CF887F1A3264C81B9A9B9BB76C6A6A1A9BFD6CCBE29E2C9ECA222DFB19EFDB96CDDF32962F6F0300000000002A2B9EB1524E2088FE8BF83CCA9F11EBAD57ABD5BED6DCDC3C298BA5CB9234DD8D587E52AC5FDE260000000000544E7713374F3C3A2FDD7DCD89E9E66907E711AF635A7939B1762171F362B55A6DA3E6E6E62BBB48C8AC495C19DB2BEF0300000000002AA33B899BC717CD4D37FD75FF74FD79A35E14312DE69597176B1E12372F183264C8AB9A9A9A8E696E6E7EBE9C8069696949A79E7A6A9A356B56BAEBAEBBD2C2850B53889FF13EA6C7FC58AEBC6E6C2FB61BDB2FEF130000000000FA5D771237B36F9EDC296953C49C9BA7745A5EAC7948DCACB75E7373F3BB6AB5DAF5F50997C18307A7F1E3C7A73973E6E4499AEE8AE563BD58BF94C0B92EF653DE370000000000F4ABEE246E6EED38B453C2A68898575E5EAC79347AE2A656AB7D388BB9F54996430F3D34CD9E3DBB9C93592DB17E6CA794BC991DFB2B97010000000000FA4D771237374D3DB053C2A68898575E5EAC793472E266594F9BE5499BE8253379F2E4720E66ADC4F64ABD6F66EB790300000000406548DC542B1A357113CF9CA91F1E6D871D7648D75E7B6D39EFD22362BBB1FDBAE4CD759E790300000000402574277173F3B4833B256C8A8879E5E5C59A47A3266E9A9A9A8EA9EF69D35B499B426CBFBEE74DECBF5C260000000000E873DD49DCDC79D9D19D123645C4BCF2F262CDA3111337B55A6DA3E6E6E6E78A24CA942953CA79965E11FBA9EB75F35C94A35C360000000000E853DD49DC2C9C7B43BAE9A2033A256D625ACC2B2F2FD63C1A3171D3DCDC7C65914039F4D043CBF9955E15FBAB4BDE5C592E1B0000000000F4A9EE246E22EE997972A7C44D4C2B2F27D62E1A2D71B3D5565B6D563F44DAECD9B3CBB9955E15FBAB1F322DCA532E230000000000F4996E256E9E7E3ADD79F9B84E899B9816F33A2D2FD6381A2D71D3DCDC3CA9489A8C1F3FBE9C57E913B1DFBA5E3793CA650400000000803EB3AAC4CDE38BE6A63B2E6BED94B42922E6C532E5F5C49A4523256E060F1EFCC6E6E6E6A545D2A4AF7BDB1462BF75899BA551AE7259010000000060AD3437377764B149797AD90A13374F3F9DE6DDD99E6EBC709F4EC99A72C432B1ACDE376B1F032571D39DFA97CDDFB24898B4B4B494F3297D2AF65F97BCD9B25C560000000000582B7517A1577A01BDABC4CDAA7AD9AC28F4BE59FB1840899B55D6BF6C7A6BB1DC840913CAB9943E15FBAF2B736BB9AC0000000000B056EA2E42AFF4027A57899BEEF4B25951C4BAE5ED89EEC7004CDCACB0FED56AB5F662FECC9933CBB9943E15FB2FCA12E5AA2F270000000000ACB52E2E9C777901BDABC44D3919B3BA51DE9EE87E0CE0C44DA7FA97FDBCBF987EF7DD779773297D2AF65F57C6FB4BBF0E0000000000AC9D2E2E989723BF80DE55E246F45F3440E2A6BEFE3D59BC7FE49147CAB9943E15FB2FCA52ABD516977F1F000000008086D2C5455DD14751B5C4CDAC59B3D29C39733A4DFFFBDFFF9E264E9C981E7AE8A14EF3CA71D75D77A5030F3C30DD74D34D9DE67515B7DD765B3AF8E083D3BC79F33ACDEBEB287F3E8D12CF3CF34C3997D2A762FF75E579B67C8C0200000000682871B1B43C8DB553BE305E171DCDAB182AAD3763FEFCF9E9B5AF7D6D7AFDEB5F9FC7BFFDDBBFBD68FEDBDEF6B6F4EB5FFFFA45D3162E5C98BEF8C52FA697BCE425E988238E48C71F7FFCF278FAE9A75FB46C246D3EFAD18F467D4A5FFBDAD7D2F7BFFFFDF49DEF7C278D193366F932B7DC724BFAC217BE9036D964933C3EFEF18FE7CB7FF6B39F5D3E2DF677CD35D7742A7F6F4703F4B8595EFFA2674B315D8F1B00000000800A898BA5E569AC9D955D30AFD7D7899B871F7E384F92B4B4B4A45D77DD35FDCBBFFC4B9A366D5A3AEFBCF3F288C4CDD0A143D315575C919E78E289F4A73FFD69796225123D3FFCE10FD337BEF18D3C89F3CE77BE33DD7AEBADF976EFBFFFFEB4EFBEFBA637BDE94DE9ED6F7F7B5A7FFDF5D3881123D27BDEF39EF4E637BF399D7AEAA9CBCB70E59557A657BFFAD5698F3DF648071C70407AC52B5E913EFFF9CFA7830E3A288F7DF6D927BDF295AFCCCB552E7F6FC7004EDC74AA7FCD9E710300000000504D71B1B43C8DB5B3B20BE6F5FA2B71F3F5AF7F3D4FC044E266975D764983060D4A1B6EB8613EEF139FF844DEEB66C18205F932FBEDB75F9A3E7D7A9E94F9E4273F99DEF296B7A4AF7EF5ABF9FC62BB4B962C49871F7E78DE9B66DCB871E9E52F7F79BEAD8848CE4462A75876CA942969A38D36CA23E6BFFFFDEF4F5FFEF297F3EDC7FBE88D13F3CE39E79C4EE5EFED1880899B15D6BF5AADD65E2C3773E6CC722EA54FC5FE8BB244B9CA650500000000682812373D6F6517CCEBF557E226862F2B123731FDA9A79E5A3EC4D951471D954F8B67DD1C7BECB1790F9C22A9F3DEF7BE37BDEA55AFCA23922DC3860D4B175C70413AF1C413F3A1CEA2274DF4C6D97CF3CDD359679D95BEF5AD6FE5EBC5B40F7CE003A9B5B5757959A2674D2478221114C3AA4559A22E96875FEBCB1840899B55D6BF6C7E6B912C993061423997D2A762FF4559A25CE5B202000000003414899BFED35F899B48A87CF39BDF5C9EB889044D245122F152246E1E7BECB1BCF7CDA73EF5A97C68B548B46CB1C516E9BAEBAECB1330316CDABBDFFDEE7CB8B448DE446F9CD8762C1FF38AF8DCE73E974FFF9FFFF99F3463C68C7C58ACE8E113BD766258B598B7F1C61BE7EFA33C315CDBA851A33A95BD2F62A0246EBA23FBBFDFB24896C4E7DB9F468C18F17C5DE266CB725901000000001A8AC44DFFE9AFC4CD57BEF295BCD74D244ADADBDBF384CD6EBBED96F7A82912371143860CC987558B44CF473EF2917CDDE81D53247EB6DD76DBE5CBB6B5B5E5F3A387CE76DB6D97BFFED18F7E94BF8FD7C5336BA227CF36DB6C9376DF7DF73466CC9874C82187E4F363B8AC4B2FBD34EFC5F3B39FFD2CCD9D3BB753F97B3B1A29713378F0E03766FFFB4B8B84C9ECD9B3CBF9943E11FBAD4BDA2C8D7295CB0A00000000D050246EFA4F5F276EE6CD9B972749DEF7BEF7A5EDB7DF3E7FFD8637BC217DE8431F4A0F3DF450A7C4CD1E7BEC912761B6DE7AEB7CD9F5D75F3F5F2F22D6FBFCE73FBF7CD9780E4E2CF3A52F7D297DE6339FC95FC7FC18522D5E478228962B1235AB8AC30E3BAC53F97B3B1A297113B2FFFD4945D264FCF8F1E59C4A9F88FDD6256E2695CB0800000000D070246EFA4F5F276EE25936175F7C717AED6B5F9B0F7BF6E31FFF381FE2ECDE7BEFCDE797133711D14BA7A9A9294FA69C71C619F9B4780ECD5BDFFAD6BCE74CB15C91B8D97BEFBD63E8ABFC75247EF6DD77DF17256E1E7CF0C174CF3DF7A4D34F3F3DDF463C2F27E647AF9F8F7FFCE379CF9D184E2D1249E5F2F776345AE266ABADB6DAAC489A0C1E3CB8CF7BDDC4FE6AB5DAF261D2A23CE5320200000000341C899BFED3D7899B489A6CB2C92679FCEA57BFCA9325B7DD765B9EB0183D7A74FEFE98638EC9978D61CB22B1F3FAD7BF3EBDEE75AF4BE3C68D4B071C70403EA45AD18BE60F7FF8C3F26D476226A6C5906AD183275EC7CF0D37DC307F5DFCAE279C7042FAF4A73F9D4FDB72CB2DD359679D95BFBEF2CA2BF3E92F7BD9CBF2ED9F79E6999DCADFDBD168899B90FDFF5F59244E0E3DF4D0726EA557C5FEEA7ADB5C592E1B00000000404392B8E93F7D9DB839FEF8E3D3061B6C90F7B079F2C927F35E1637DD7453DE5B268637FBF6B7BF9DEEBCF3CE7CD9DB6FBF3D4FA0FCF297BFCC9F4B53ACFFFDEF7F3F7A46E417DDEBB71D3D653EF0810FA4D34E3B2DFDF9CF7F5E1ED1B326A617CFB839F9E493F3A1D7AEBAEAAAFCFD85175E98DEFEF6B7A7050B16E43D79CE3EFBECBC37D005175CD0A9FCBD1D8D98B8A9D56A1B65C780E78A04CA942953CAF9955E11FBA94BDA3C17E528970D00000000A02149DCF49FBE4EDC443CF1C4139DA68917A2111337A1A9A9E998228912C9BC6BAFBDB69C67E951B1FDFA21D262FFE5320100000000342C899BFED31F891BB1E268D4C4CD9021435E951D07AE2B12293BECB043AF256F62BBD9FE96F7F089FDC6FECB65020000000068581237FD47E2A65AD1A8899B901D07DE95C5ECFA9E3793274F2EE75DD64A6CAFBEA7CDB2FDBDAB5C160000000080862671D37F246EAA158D9CB809B55AEDC3F5C99B887896D1ECD9B3CB3998D512EBC776EAB71BFB89FD95CB0000000000D0F0246EFA8FC44DB5A2D11337217AC034D70D9B1611BD6FC68F1F9FE6CC9953CEC9AC542C1FEB957AD9E4C3A3C57ECAFB0600000000603D899BFE247153AD90B879413C73A6A9A9E998ECD8504EB8A496969674EAA9A7A659B366A5BBEEBA2B2D5CB8304FD2C4CF781FD363FE8811233AAD1BDB8BED7AA60D00000000C04A48DCF41F899B6A85C4CD8BD56AB58DB2E3C3955D2460D624AE8CED95F7010000000040495C542D4FA36F48DC542B246EBA56ABD5BE961D272665B1B48B84CCCA22969F14EB97B70900000000C00A48DCF49FB6B6B6E7972C59D2298120FA3EB2CFE181A953A73E5DFE8CF8A7214386BC213B5E6CD9D4D43436FBD996C53D593CB52C49133FE37DDBB2F95BC6F2E56D0000000000B00A1237FD67C68C190F3CF4D0439D9208A2EFE3BEFBEE3B7DEAD4A957973F230000000000E8531237FDA7BDBDFDBBD3A74F7F6CDEBC790FEB79D33F91FDDDE7DD7BEFBDA74D9D3AF5FE2C362F7F460000000000D0A7246EFA57240BA2A747164BE3192BA2CF23FEEEF1F797B40100000000A0FF49DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D0000000000404548DC0000000000005484C40D000000000040356CBC2C71B37179060000000000007D2792350F65B1E7B29F9237000000000000FDA048DA14C99AF27B0000000080AEA5945E71F7DD779F79C51557FCA3ADAD2D4D9D3A55F471647FF7E767CC98F1407B7BFB77CB9FCF40A7FEF57F3472FDEB252B4AD2AC683ABDC4F1A5FFC3F105008046A1FDD1FFA1FD010C28D949E5ACECA0961E7AE8A1B464C992B474E952D1C7117FF7F8FB4F9F3EFDB1EC44B379F9331AC8D4BFFE8F46AE7FBD6055C99955CDA70739BEF47F38BE0000D028B43FFA3FB43F800125EE0488835AF96027FA3EE6CD9BF7707662B9BAFC190D64EA5F75A211EB5F0FEB6E52A6BBCBB1961C5FAA138E2F00000C74DA1FD509ED0F604088EE9BEE04A846C4E7909D589E2E7F460399FA579D68C4FAD783563719B3BACBB3061C5FAA138E2F00000C74DA1FD509ED8FBE3764C890373437376FD9D4D43436FBD996C53D593C95455AF633DEB72D9BBF652C5FDE06ACF7D8638FFDFBE4C9930F3EFAE8A3AF3FE8A0831EDE6BAFBD960C1F3EFCF9A848C3860D7B66CF3DF75CBCEFBEFBDE7FF0C1074F19356AD437B2555E52DEC640126340960F70A2FF223E8FF2673490A97FD58A46AB7F3D644D93306BBA1EDDE4F852AD707C01006020D3FEA856687FF48D5AADF6B5E6E6E649592C5D96A4E96EC4F29362FDF2366940575D75D5B0A38E3A6AEED0A143D35E7BED95CE3AEBAC346BD6AC74D75D77A5850B17A6103FE37D4C8FF9A3478F7E7EC71D775C3A6AD4A8BF0E1E3CF8FDE56D0E04DD3DB13CF1E8BC74F73527A69BA71D9C47BC8E69E5E5C4DA45A39D58D4BF6A45A3D5BF1EB0B6C997B55D9F95707CA95638BE00003090697F542BB43F7A57AD56DBA8B9B9F9CA2E12326B1257C6F6CAFBA001DC70C30DDF3AF6D8631FD879E79DD3D9679F9D162C58902769BA2B968FF576DC71C77F8C1C39F2CCAC22BDB9BC8F7559774E2C8F2F9A9B6EFAEBFEE9FAF346BD28625ACC2B2F2FD63C1AEDC4A2FE552B1AADFEADA59E4ABAF4D47628717CA95638BE00003090697F542BB43F7AC79021435ED5D4D4744C7373733E7A557DB4B4B4A4534F3D75A51D25627E2C575E37B617DB8DED97F7C90094D58B979D7FFEF993236173D24927A5C71F7FFCC51999D514EBC776B20AF4D436DB6CF3BDF2FED655DD39B1CCBE7972A7934A11736E9ED26979B1E6D1682716F5AF5AD168F56F2DF474B2A5A7B7C77A8E2F550BC71700000632ED8F6A85F647CF6B6E6E7E57AD56BBBE3EE13278F0E0347EFCF83467CE9CF2A5F4958AE563BD58BF94C0B92EF653DE370348F6F9BFE194534EB963975D764977DF7D77B96EAC95D8DECE3BEFBC64C71D773CA8BCDF7551774E2CB7761CDAE9845244CC2B2F2FD63C1AEDC4A2FE552B1AADFEADA1DE4AB2F4D6761B96E34BB5C2F1050080814CFBA35AA1FDD1B36AB5DA87B3985B9F6439F4D043D3ECD9B3CB97CE574BAC1FDB29256F66C7FECA656000C83EF3378C1D3B76D17EFBED97162D5A54AE0F3D22B6BBD75E7B3DB5DD76DB9D5CDEFFBAA63B27969BA61ED8E9845244CC2B2F2FD63C1AEDC4A2FE552B1AADFEAD81DE4EAEF4F6F61B8AE34BB5C2F1050080814CFBA35AA1FDD17396F5B4599EB4895E3293274F2E5F2E5F2BB1BD52EF9BD97ADE0C30D9E7FCB2534E39E5CE48DAC43F696F8AEDEFB9E79E8F6EBDF5D6FB96CBB12E7162A95634DA8945FDAB56345AFD5B4DF549959764B1FDB29F6BA3ABED48DEF410C7976A85E30B00000399F647B542FBA367C43367EA8747DB61871DD2B5D75E5BBE4CDE2362BBB1FDBAE4CD759E793380C4336D76DD75D75EEB695316FBD969A79D166715698B7259D615DD39B1DC3CEDE04E279422625E7979B1E6D1682716F5AF5AD168F56F359493362764117FABF8B9A6C99B956D47F2A60738BE542B1C5F000018C8B43FAA15DA1F3DA3A9A9E998FA9E36BD95B429C4F6EB7BDEC4FECB65621D947DB09BEFBCF3CE3DFE4C9B5589FD6DB3CD368B060D1AF4967299D605DD39B1DC79D9D19D4E2845C4BCF2F262CDA3D14E2CEA5FB5A2D1EA5F37959328DBAFF742B2A58872D2A53BEA9336456CF7A2253AEF97D5E4F852AD707C01006020D3FEA856687FACBD5AADB6517373F373451265CA9429E5CBE2BD22F653D7EBE6B92847B96CAC638E3DF6D8074E3AE9A4F267DD27C68D1BF7405691C694CBB42EE8CE8965E1DC1BD24D171DD0E9A412D3625E7979B1E6D1682716F5AF5AD168F5AF1BBA4A9E749574599DE44D57EB1FBF6C7A5957FBA79B1C5FAA158E2F00000C64DA1FD50AED8FB5D7DCDC7C65914039F4D043CB97C37B55ECAF2E797365B96CAC43AEBAEAAA61D1DB66F1E2C5E5CFB94FC47EB7DD76DBC7060F1EFCFE72D9AAAE3B2796887B669EDCE9C412D3CACB89B58B463BB1A87FD58A46AB7FABB0B2A44957C997EE246FBA5A6F45499BC2CACAC14A38BE542B1C5F000018C8B43FAA15DA1F6B67ABADB6DAAC489CC4D065B367CF2E5F0EEF55B1BFFA21D3A23CE532B28E38EAA8A3E64E9A34A9FC19F7A9934F3EF9AEAC228D2F97ADEABA756279FAE974E7E5E33A9D58625ACCEBB4BC58E368B4138BFA57AD68B4FAB712DD49967495845959F2A6ABE55795B42974A73C9438BE542B1C5F000018C8B43FAA15DA1F6BA7B9B979529134193F7E7CF932789F88FDD6F5BA99542E23EB80C58B17BF69D8B06169FEFCF9E5CFB74F65FB7F76F0E0C10F1D78E0812F2D97B1CA567562797CD1DC74C765AD9D4E2A45C4BC58A6BC9E58B368B4138BFA57AD68B4FAB702AB9324E92A19D355F2A6ABE5BA9BB429AC4EB958CFF1A56AE1F80200C040A6FD51ADD0FE587383070F7E637373F3D22269D2D7BD6D0AB1DFBAC4CDD22857B9AC54DCB9E79E7BD05E7BED55FE6CFBC54E3BED746F56913E5F2E637FC8CAD191C526E5E9652B3CB13CFD749A77677BBAF1C27D3A9D4CCA11CBC4B2EE0E58FB18282716F56FDD8C46AB7F5D5893E448574999FAE44D57F357376953E856F9B6DD76DBD796A70D24DDFD7C1D5FAA1503E5F802004063D1FE583743FBA36BDDA9CFD9FC2D97254B524B4B4BF9F2779F8AFD1765897295CB4AC5B5B6B6DE78D65967953FD77E71DC71C75D9755A2DF94CBD81FEA2AF54AFF21BB3AB1ACEA2E801585BB03D63E06CA8945FD5B37A3D1EA5F49B792222BD0557226DE470FCCF2F4354DDA14565ACE48DA64BFF33DB55AADCBF90341773F5FC7976AC54039BE0000D058B43FD6CDD0FEE85A77EA7336BDB5586EC28409E5CBDF7D2AF65F57E6D67259A9B8830E3AE8E159B366953FD77E3163C68C1B9A9A9A2697CBD81FEA2AF54AFF21BB3AB174E72E801545AC5BDE9EE87E0C94138BFAB76E46A3D5BF3A2B4D86745357C99BDB4BEFD7366953586979236993FDBEF3076AF2A6BB9FAFE34BB562A01C5F0000682CDA1FEB66687F74AD3BF5B956ABB517F367CE9C59BEFCDDA762FF4559A25CF5E5641D307AF4E82577DF7D77F973ED17B7DF7EFBBD5945BAA65CC6FED0C53F6297FF905D9D58CA278BD58DF2F644F763A09C58BAA877EADF3A108D56FF9659691264357595BCE9E9A44D61A5E51EC8C99B2E3ED72E3F5FC7976AC54039BE0000D058BA6877687FAC03A1FDD1B52EEA71A7FA9CFDBCBF98DEDFD7DC63FF7565BCBFF4EB5075C3860D7BFE91471E297FAEFD62E1C2858F6795686EB98CFDA18B7FC072E4FF905D9D5844FFC54039B17451DFCAA1FE55301AADFEADB78AE4C71A8AE1D1CA3D6DE27D4CEF692B2DFF404DDE74F1799623FF7C1D5FAA1503E5F802004063E9A2BD510EED8F0A86F647D7BAA8BFE588FAFC64F1BEBFAFB9C7FE8BB2D46AB5C5E5DF878ADB76DB6DD333CF3C53FE5CFB45568EC55D54F84A477F9C58EEBDF7DE74DA69A7A5C71E7BACD3BC95C5DFFFFEF7F4FBDFFF3E3DFCF0C39DE695E3AEBBEECA975DB06041A779114B962CC9B7573FED9C73CE4993274FEEB46C5F46F9F319E8D193F5EFFEFBEF7FD167BE70E1C2F4D0430FA5F9F3E7A7B973E7A6C71F7FBCD33A37DE78633AEAA8A3D29C39733ACD2BE26F7FFB5B7ABA171F0C78D96597A53163C6749A5EC4ADB7DE9AFEFCE73FE7AFA32C51D628CF55575D95FF7EE5E5D726CA9FCF408E418306A557BDEA55F1456ECFF279652DACACC74D4CEFC91E37853DCBBF9B78217AF2F8B2A288A15ABB3A7EC4F965E2C489ABFC1F757C1142082184106260445FB43FBA1BF15DFE2F7FF94B7ED13BDE2F5EBC38FFEE7FC71D77C46841F93592DB6EBB2D757474745A3722AEDB9D72CA29F97AF1FEEAABAF4EE79D775EA7E58A885E1137DC7043A7E9FD19E5CF47AC59F4F735F7D87F5D799E2D5F10A1E2860E1DFA4C7F67FF0A0B162CF87B73F57BDC7434AFA22B676FC7942953F20B99F1B9FDF0873F4C2F7FF9CBD32B5FF9CA3C5EF18A57A4FFFAAFFFCA97BBE79E7BD2F4E9D3D315575C91475C7C8AF5E2E4534C8BF9B15C791F175D7451BE6C9C90CAF3225A5A5AD2EB5EF7BA346EDCB814C9BF1FFDE847E93DEF794F7ADFFBDE97BF1E326448BAE0820B3AADD7DB3150EE08E8A2DEF55AFD8B0BA4679F7D763AECB0C3F2CFFCD8638F4D7FFAD39FD2D65B6FFDA20BE7BBEEBA6BBE7CFD45D2B3CE3A2B9F17172C8B69F5F3E3CB4E5CDC3FF0C003F3F71B6FBC71FADCE73E97C7273FF9C9E5D3F7DC73CFF4E10F7F386DB8E186791DFAC8473E92FEEDDFFE2DBDFEF5AF5F1EAF7DED6BD3E5975F9ED7DB28CB881123F288F5A20CC3860D5B3E2DE6C7B2B1EDA8A36F78C31BF2D751477FF5AB5FE5AFE37F2512A0E5BFC7DA44A3D5BFF556D16365357595B429F7BCE9E9E44DB7CA3FD07ADE74F1B976F9F9F6C4F12512BFF1BF5BFC1FC7FF75FDFCB7BDED6DE9D7BFFEF58BA645D2F88B5FFC627AC94B5E928E38E28874FCF1C72F0FC717000058B774D1EEE8B5F6C7EAC4A2458B967FBFDF69A79D52535353DA64934DD27FFCC77FA497BEF4A5793B60E79D77CE978DEFFFF1BE88DD76DB2DEDBDF7DE79FBA2BCDD8865DFDD97DF181B6D92CF7FFEF39D968B883653B46136D86083FCC6D8D8FFC73EF6B1E511D3E3A6D9F27ABD1DDA1F5DEBA21E77AACFD1B3A598DEDFD7DCF5B859C7EDB1C71E8BFB7BBCBDC22DB7DC32B3B9BACFB879D109A5D0D72796193366A49FFEF4A7F909201231DFFBDEF7D2073EF081B4DD76DBE51117AB3EF399CFE4CBFEE10F7FC893389FF8C427D23BDEF18EFC67441CF8DFF9CE77E6AF637E5C0C8BE53FF8C10FE627888F7EF4A3E9DDEF7E77BE8FE2FD873EF4A1FCA257518E38B10C1E3C383FB97DFFFBDF4F1B6FBC717AEB5BDF9ADEF296B7E4AFBFF4A52FA56BAFBDB653F97B3B06CA89A52FEB5FDCF5119FF7BFFFFBBFA7AF7CE52BE98D6F7C637E61337A54C4E778FEF9E7E775E1C4134F4C4F3DF5547AD9CB5E965FF47CD39BDE94FEF55FFF359F17172EE37D4C8F2F38456FB0F83213F3A2DEC697A2830F3E381D70C00169ABADB6CAD7DB65975DF2E5DADBDBD38E3BEE98AF3F7EFCF8BC6EC6EF1D65887A59241DE32E95482AC505DD583EE2BBDFFD6E5EEFE24B56312DCA3061C28474F1C517A71D76D8212FE719679C91D7E7C30F3F3CDFE76B5EF39A3469D2A474C92597F4D89D2D8D56FF96D978BD6E243F56A1ABA44D3CD32686472B4FEFA9E4CD6A957B20256FBAFBF9F6C4F1257A78669BCA93FDD120FA977FF997346DDAB4FCB81311899BA14387E60993279E7822FFFFFEF8C73F9EAF130995B839E11BDFF846FE3F1FE7ADB8CBADD8B6E30B0000545F5FB63F5637B6D9669BFC5A56DC901CC9936833B4B6B6E6374C7FF39BDFCC6F728DE5A2477DB40B220113ED93E1C3872FBF8EF2DFFFFDDF79C435B348BC443B61AFBDF6CADB187FFCE31FF39B63639D687BC48D5FC71C734C7EB35A6C377AEC44F2E7D39FFE749E1C2A7AFCC73245FCF6B7BF4DF3E6CDEB54F6DE0EED8FAE75A73E377BC60D3D65BFFDF69B1D439554C1B469D3DA9A9A9A2697CBD81F56F60F58AFAF4F2C71812A2E8065BB4E63C78ECD133771B1282E7C457CF6B39FCD0FF8F5EB44AF9A57BFFAD5F905AB789F7DE6E9CD6F7E73BAF4D24B5FB45C9CA08E3CF2C8FC755C588B7D44F7CE781F7711C73AF1FACC33CFCC4F56518EE871B1FDF6DBE77FABB8DBF85DEF7A57FEFA073FF841BE5CB9FCBD1D03E5C4D2D7F5EFB8E38ECB133631CC4FDCC11EBDB27EF2939FE45F2EE2E26724F88A3BDD2371135F64E2F5E9A79F9ED793993367E6EFE30B49BC8FA1F44E3EF9E4FC02687CD989BA151754E3C26CEC2BDE478FADA2ABF0A38F3E9A7F81892F427117FDFFFCCFFFE4F52DDE47DD8DE4646CF79A6BAE494F3EF9641A3D7A749E64FAEA57BF9A272A63DE17BEF085FCFDA69B6E9A7EF6B39FE543BBC5EF11177EE3226A7CF989FF95D876DC5513D3E24B5AF4582B7E9FB58D46AB7F752299D1ED2448C98A92364572A6ABF96B9BBC59A3F22E4BDEDCFD9DEF7CE735E579EB92EE7EBE3D717C2912375FFFFAD7F3E349246EE29812499368D8C4BC48A444AF9BB81B2D968973549CB722191C3723C47120FEB7EB87EE747C01008075435FB63F5637E226AF6CD7F90D5C37DF7C73FE3A122F318C7C5CFB889BBB62B9227113C99D6823C48837710D25AE9515376A456FFD787FEEB9E7E6D753625B91C889B648B425E2A6E87DF6D9279F7EDF7DF7E5EB446F8848EEFCF297BFCCDB10D1D37FFFFDF7CF470F2862DF7DF7CD6FA42D97BDB743FBA36BDDA9CFB55AADBD582EAE97F5A7D87F51962857B9AC545C7610981217DFABE090430E999455A4DF94CBD81F56F60F58AF3F4E2CF53D20E224108993189A2C225EC745A562D9784640DC911C1793622CCE9876DD75D7E57703C405AB48FEC445F6981E17BBE2E4133FE38411FB88E1638AE945E226BA83C605B5981FFB8A0B599B6DB6D98B224E4A718741B9ECBD1D03E5C4D297F52F86482BEA435C405D6FD945CAE8221C117793C785CC62F9FAC44D8CE91A3DBB1E78E081FC7D7DE2262E6446DD8BF7F10525BE10ADBFFEFAF9DDEA71774A0C8514F3E2226EF6BF9FBF8E888BA8F145A8F88212AFE38B50CC8B0BABB19F4852BEF7BDEFCDEB58F4348B79F1C528DEC7F4F8B25394F7FFFEEFFFF2FA7AE79D77E61756DFFFFEF7E727ACA28E1777E5F744345AFD2BD978BDD54F86749594A94FDA14BA5A6E4D93376B52CEE5D6F5A44DE8EEE7DB13C797227193FDDD96276E627AF4DE8BE342CC8BF3584C8BC4711C43E2FFBB48EAC4FF73249323BEFCE52FE7FFDB310CA7E30B0000AC1BFAB2FDB12611D7B0A27DD1D6D6962763E2F9BFD1F6A8FF2E5F246EA29D116D88B84E163734C7F591B84617ED9B680B1437431709A1E8ED10D75CA2474FDC781DDB89E9C54DD211716D2FB673D04107E56D9BE88113ED96686744FB296E92FEF18F7FDCA9DCBD1DDA1F5DEB4E7DCEE6B746BB3022466BE84FB1FFA22C51AE7259A9B8BDF6DAEBEBA3478F7EBEFCC1F68367060F1E7C4356893E5F2E6395F5F589E5CA2BAFCCFFD9D65B76112A122B7162A98F3881C401FF9C73CEC997D97CF3CDF35E389160896D7CFBDBDFCEEF12885E3131BF18873FD68B2166E28EE53DF6D8239F77E8A187E6EF63B8982271131119DB981F7709C445B248EC1417D7E2759C60CA65EF8B68B4134B4FD4BFF87CE3E26424FD8A8861F0E2226B447C8189CF35BE70C4F2F5899B72D4276EE27DDC451F09A118362FEE508F2F2A71177C5CCC8DBBE7637E74418EA4625C448DFA1B4326452229B6538E9817DB8D0BA731FC5F3C4FE95BDFFA563E2FFE2FE27D5CBC2D2EACC67E8B67F5C445D5F2504631D45FF977589B68B4FAD7858DD7EB7E52A4AB644C57499B4257CBAF6EF26675CAD7F07AE2F852246EE2FF347AC714899B3856446F94383E14899B18623192C79FFAD4A7F21E9D7137DA165B6C91DF6C10C79CE8DD12C31114C3A539BE0000C0C0D113ED8FD589E8E9123DFCE37A5924638A9EF8459B24461E89F9D11BA748DCC4736AE2C6E848EAC44DF0D1D33F6E788DE44B0CED1CED9C78567431545AB47F6208E8781DC32EC7CD62F13A9E351C65889E3DF13E229E355D5FBEB81E17ED9F72B9FB2AB43FD65CD67EDCB2489644DBB63F8D1831E2F9BAC4CD96E5B25271071E78E04B77DA69A7A5F1CC92FE3467CE9CCBB20A342FCA532E6395F5F5892532FA71A12ADB759EC48931FE2349131797E2E412C393C549251E161F17CFE3A27CFC8CE44CAC1317B6E2678CC71FDB8BE44E310456246EE2827DF4A018356A54BEDCEF7EF7BBFC7D0C6BB3A2C44D3CB7204E50C57376E2CE84FA65FB321AEDC4D253F52F3EB3E2A1DE11D1C3A6182A2DEACFDBDFFEF6E51724BB9BB889E73BC4DDEFD16327BE6C8C1C39321FDA28E6D747F18525BE34C517A118AA28EA6FD4EFF83214CFBB88D731DE6B310E6C5C388D3A173F8B04640C4B543F3D968BBB52625E5C448DA101CB1756A38CF50F3B5FDB68B4FAB7021BAFB7EAE44857499895256D0A5DADD7DDE44D77CA459D9E38BE14899B187A2C7ADD44C325EE3E8BF3589CBFA2074B91B889889EA331AC5A9CD3E2595BB1EED7BEF6B5E5899FB8532D96737C01008081A527DA1FAB13912889DEF6F11CE9B8D179BDBA76445C1B8BE9313FDA2FD16688F6445C778B5E37313C723CEF326EE48A6562D499B8512CDA1DD1A629B613CF948EE75EC6EB48F05C7FFDF5F9EB18962DCA10A3E4C4CDD6314DE266E0C8EACF1B9B9B9B97160993D9B367972F83F789D86F5DD2666994AB5C56D601A3468DFA6B5C60E84FBFF8C52F4ECB2AD1F872D9AAAEAF4F2CF14F3779F2E4FCA01E7727C79D0171B28893465CC0FACFFFFCCFFC2E8118C7BFBC6E0C7F15EBC545FAF2BC88E8BD1317BEE22EE8B8381FCBC685B1781F3FE324542C5B246E62BCCF3800C485FD480A4514CF0F286FBF2FA2D14E2C3D55FFE2B38D8BAA715748D4A1E87955246E627E7C9188A45CBCEE6EE226C6858DBB51E2426B0C4B14752686382A968987FCC5DDF1F1FC895837EE5029BA014719A23EBEE215AFC8978DD7D1EBE7D4534FCD978D0BA71B6CB041BEDDB86B2596895E62F13EEA7F71613586723BE2882396F700EBEAC26A0CA31463C8967F97358946AB7F2BB1F17A2B4E9274957CE94ED2A6D0D5FAAB4ADEACAC3CAC404F1C5FE2219AD9A6F2EEFED19B2F5EC710671FFAD087F2F354397113FFC771AC297AB2440F97A22760AC17C79458CEF105000006969E687FAC49C44D5CF19DBE7824403CBBF9831FFCE0F2C70D14CB4412257ACFC4CD5D71B3598C3653B429E2BA59FCFCF39FFF9C8F1850DC3C1DCFB089B649BC8EEB6DF1B881787DCA29A7E4BD78E246AFB8CE17D3246E0696E6E6E6781C487ECD349E39DE1F62BF75899B49E532B28E183C78F0FB77DC71C77F2C5EBCB8FC19F789458B165D9D55A0F9518E72D9AAAE3F4E2CC5336E22431F07FE8F7DEC63F945AE180B337AC7C485AB1836A6583EC6CE6C6A6ACAD7893B04E26724586EB9E596176D377AD5C443D4E2F5B203F4F27137E32E80D847B16C9CB48AED452228CA510C951617C7246EFA464FD5BF48DCC4B897F13AEE2C8FFA12899BB893242E60C6979018B628E6773771131177BBC7978F18B228BA00C732311C512C1317748BF5E2E266241EE34BCFCE3BEF9C5F708D2F37519678C05FBC8EDE64C5706D713135BE54FDEFFFFE6FDE4328B617F530DEC7F4FA218A8A6750C4EBB8B01A89CED85F716135EED48F4455F977599368B4FAB70A1BAFD775B264FB2CF2CF6C59AC4ED2A6D055F266BB172DF14F2B2A07ABD013C79718EB39922C911C8961CFA2974A0C37509C5BCA899B88E8A5539CB38ADEA1D1A079EB5BDF9A1F13E2BDE30B00000C2C3DD1FE589D8867F5462FFCB8DE11C3299F74D249F977FF48A8C4D0C9312A4DDC8415C330C7F271A3570C8D166D88D34F3F3D1F1920DA22D1FB3E46188875E3752C5BFF8C9BB85617D7E0A207CFB871E3F284CF965B6E99277F62D978D6672CDB55E2266E3C2B97BBAF42FB63ED64EDC0CD8AA449F4E0EAEB5E37B1BF5AADB67C98B4284FB98CAC43468E1C79661CA4FA43B6EF33B24A34A65CA675415F9F583A3A3AF20B43D9AEF331386328992F7DE94BF9FBC8C4C7506A71A128B2AAB16C3C642D2EB4C7839EE38EE31826262EBAC7C926D689A44F0CAD56DE4F91B8B9E79E7B3ACD8B88134ECC8F934F8CFB1FDD42E3225A9C84E279387181ADBC4E5F44A39D587AAAFE45E226BE3CC4C5CD48BCC585C6B8AB3C2E54C645C878CE4DDC1D1F174F234917EFEBD78FEEBF51D7E20B4CDC8112D362B8B5F5965D548FFA10BD77E2CB49D10539EA493CB3E298638EC9E3E73FFF79FE10C0483EC645DB38B1C430467151B438D1FCE217BFC8B71D5D8DE38B50F13AB657D4D5F89B4462315EC7CFB8233F1289D12B2D86678AF26727AFFC778D32C717A178FE45F96FB226D168F5AF1B365EAF73D2A43EE9B226499B4277B6D3D5FEE9A69E38BE3CF8E083F9900011BFFAD5AFF2FFC1E8A912DB8E6344BC8FFFFF58361A3991D88963489CA3E27C72C00107E443AA45E2242B527E7C88651D5F00006060E989F6C7EA443C2220AE97C54DAB71F3583C1F332B469E4889B643B427E27D3C9E206EA08E9BB37EFBDBDFE6D7C36204811805279E5913F36378B418A9261E4311C3AAC5F5945837AEC545DB267AE1C4F5B8D86FF11CCDD87FBC8F7DC5FB0B2FBC307F1F6D914828C5B5BED84FB9DC7D15DA1F6B2F6B675E59B4372311D797627FC5BEA31CE5B2B18E193468D05BB203CD53910DEE4B3367CE8C21D2E6C7FECB655A17F4F58925C6CB8C0377F48E89E1AB2EBBECB2F4C4134FE417CE2381F2FDEF7F3FCFDA9F70C20969D6AC59F9DDC2D15BA63CCE7E9C94E20EE5B82BA0B808551F31E44CF4A6A9EF1A5A1F71812DEE348EED46B2280E04313D868D89E1DB624899F23A7D118D7662E9A9FA1777801C76D86179B22F7A560D1F3E3CFFF212899BFAE562D8A18D36DA68F9904245C49790B84B3D2EBA1689C018BB35EE382FEEAC9F3E7D7A7E01361ECC56445CEC8C2EC2F5DB8A3BECE38B50FD72C5B2C505DEFA88EDC6C5D7720FB288F83F88219AE2F7D96FBFFDD26F7EF39BE5CFBC88DF37FE87E2FF26EE4428AFBB26D168F5AF9BBA4A9E4492257AC874956C591D2BDB4E57FB6535F4C4F125CE4DD16B2F8E03D150893B8D6EBAE9A6FCFF366E3EF8F6B7BF9DEEBCF3CE7CD978886724687EF9CB5FE68DA562FD38AF453239BE7816DB757C01008081A527DA1FAB13717D239E7F59BC8FC44D8C0850F4C48FF8EB5FFF9A2768628492F86E1FD7C0E2A6D6B8213A460188B64D8C28101137BDC63AD1C33FAEDB45DB2786A38FEB6BF5FB8D1E3D71A359D17688EB6E3144742487E2FD0D37DC9036DE78E3FC199F710376B9DC7D15DA1F6BAF56AB6DD4DCDCFC5C9140893AD617623F75499BE7A21CE5B2B10EDA669B6DBE3774E8D0258B162D2A7FE6BD62FEFCF9176715E8BE2CB62897655DD1D72716B1F268B4138BFA57AD68B4FAB71AFA3A89D2D7FB1B907AEAF812371794A789D50FC717000006B29E6A7F889E09ED8F9ED1D4D4744C91448964DEB5D75E5BBE3CDEA362FBF543A4C5FECB65621DB6E38E3B1EB4D75E7B3D15FFA4BDE9E9A79FBE25ABB0D7649569EF7219D6254E2CD58A463BB1A87FD58A46AB7FABA9AF92297DB59F01CFF1A55AE1F80200C040A6FD51ADD0FEE81943860C79557373F3754522251E7FD15BC99BD86EB6BFE53D7C62BFB1FF729958C76DB7DD7627EFB9E79E8FF656CF9BF9F3E74F8FA44D5681E2B904EB3427966A45A39D58D4BF6A45A3D5BF35D0DB4995DEDE7E43717CA95638BE00003090697F542BB43F7A4E7373F3BBB2985DDFF366F2E4C9E5CBE56B25B657DFD366D9FEDE552E0B03C4D65B6FBDEF8E3BEEB8B8A79F79B3EC9936F7AFEB3D6D0A4E2CD58A463BB1A87FD58A46AB7F6BA8B7922BBDB5DD86E5F852AD707C01006020D3FEA856687FF4AC5AADF6E1FAE44D443CC7359E89BA3662FDD84EFD76633FB1BF72191860B20F7A8B6DB6D966D1B871E31E78FCF1C7CB7563B53CFAE8A3578D1C39F28C6C9BF363BBE57DADAB9C58AA158D766251FFAA158D56FFD6424F27597A7A7BACE7F852B5707C01006020D3FEA856687FF4BCE801D35C376C5A44F4BE193F7E7C9A33674EF952FA4AC5F2B15EA9974D3E3C5AECA7BC6F06A8AC02BC39FBC0C76CBBEDB68FFDF18F7FBC6BC18205CF942BCB4A3C3377EEDCCB0E3AE8A0E86513099B31B1BDF23ED6654E2CD58A463BB1A87FD58A46AB7F6BA9A7922D3DB51D4A1C5FAA158E2F00000C64DA1FD50AED8FDE11CF9C696A6A3AA6B9B9B99C70492D2D2DE9D4534F4DB366CD4A77DD75575AB870617E713D7EC6FB981EF3478C18D169DDD85E6CD7336D1AD4E0C183DF9F5582F1B55A6DFE8F7FFCE3FB8E3BEEB86B67CC9871C3EDB7DF7EFFC30F3FFC44568F1E9F3F7FFEDD37DF7CF3CCEC9F7BEA21871C32295BE7866C9D0763BD58BFBCCD81C089A55AD1682716F5AF5AD168F5AF07AC6DD2656DD767251C5FAA158E2F00000C64DA1FD50AED8FDE55ABD5366A6E6EBEB28B04CC9AC495B1BDF23E684C2FD96AABADBE9055885F3735354DCE2AC7D5CDFF1CA32F7E5E1DD3637E2C17CB9737309038B1542B1AEDC4A2FE552B1AADFEF590354DBEACE97A7493E34BB5C2F1050080814CFBA35AA1FDD1376AB5DAD79A9B9B2765B1B48B84CCCA22969F14EB97B7092CD3D6D6F6FC92254B3A1DE044DF47F6393C909D589E2E7F460399FA579D68C4FAD783563709B3BACBB3061C5FAA138E2F00000C74DA1FD509ED8FBE3764C890373437376FD9D4D43436FBD996C53D593CB52C49133FE37DDBB2F95BC6F2E56D00253366CC78E0A1871EEA7490137D1FF7DD77DFE9D989E5EAF2673490A97FD58946AC7F3DACBBC998EE2EC75A727CA94E38BE000030D0697F5427B43F8001A1BDBDFDBBD3A74F7F6CDEBC790FBB33A07F22FBBBCFBBF7DE7B4FCB4E2AF767B179F9331AC8D4BFFE8F46AE7FBD6055499955CDA70739BEF47F38BE0000D028B43FFA3FB43F8001270E669189CE626916F93890A24F23FEEEF1F76FC8934AFCDECB7EFF17D5BF0993A6A53F9F3B35FDF5A2A969F2F953D379174ECB63CA052F4CEBE2EFB83C4EFBCBB434E9DC7FBE3FE7FC69E9E4B3A7E5AF274E999ACE9E326D79FCE5BC17A69F35F985658A38E39C69E99449FF8C28CF940BA6A573CE39279D7FFEF9E991471E494F3EF964BAECB2CBF2F139870E1D9A468E1C994E38E18474D34D37A5EC0B5BBEDD3F4ECCD63BFF85DF21B6512EEB9FFEF24239EAA7C5FEA2CCC5FBF87D4F5A56FE22629D932676DEDE45CBA2BBD3A73678FDEB052B4ACEAC683ABD28EAF5B2FAEDFCD63FE1F8020040C388EFBDCBBEFF6A7FF44F687F00406FD979FC94D78C1C3BED4B2D63DB4F1839A67DE7DDC74CFB4A4B6BFBF8ECFD8323C776B4B6B4B6DDB2476BC787B39FDFCCA65FD932B663722C5BBF8D9163DB0F1A39A6E31BC5FBDDC7B67F7CC498F6DFC5EB6CD9EB5AC6B4EF5E44B6ECB47CFA911D9F18D9DAFE936CFED496316D47ED3EB6E373D9B6AF1ED1DAFEC313A75C73F47E63CE7A7CE81E07A5830F3E38757474A4B0F8C9A5E9D9E79ECF5F472267F6ECD969DEBC79F9FBCC33A74F3CE7CE91BF3BF7B1ED771AFEA9034FEC78D588B1ED57ECDA7AD1FA45B9D64BE925D9FE6766FB3C369BF7CBDD8FB9F85D7959C6B41F1AFBAF5F6EC4D8B6FDB2E58ECEE2AF599C962D7F41F6F392E27556CEAFC7A2D9DFECBBD9B4B665CB2D8F11633BDAEBFF262D47CEF87F071E78E04B97EF839E544ED294DF03000040BFDA6EBBEDDED4DCDCBCA056AB2D8EF7D9EB8EB831B5BC1C00C07A7B1CD1F1E61712281D93478E6D3F6CE4D8B6FF8D644ECBD8F64B637EF673C26E6367BC65C4D11DDF6E19DBD632FCD84BDE984D3B3B7B5D1B39A6EDFB2DAD1DDF8B6446CB98F683771F7BF17F67DB1A9C27395ADB6E69696D1F9DBDBE35122545C4BC7CBB47B77D327B7FCEB2F9978E1CD3BED5E863A73F70CA5F6F9E7766FBADE9E0DF4F4D975D7F4FBAF3CE3BD361871D967ED0B46D1AF2B3E3D27BDFFFC1F4ED1F1D98763EE4ACFCFDF77ED894CFBFFD8E3BD251675C9D4EFCD3E4B4D34E3B2DDD6DB7DD2ED8E590D3BF1B099441679EF9B27C9F59792249D372E4C51F1971D4B4FF8ADF67446BDB9FF2B246B2257B1DC996D1875EFABA587EB7B1D336CC133063DB0F8A44CE0BD1FEF36CBD13B36507FDF3AFB86A79C227DB67793A3DA648D6ECB9ECA7A40D0000009551ABD52644A2A6A9A9E9E9C183077F65D983E42336292F0B0034B89F8EE9F8CF11633B86E63D695ADB7F35A2B563C7781DD39625296E889E22F5899B9163DA278E6C6D1B36724CC7F611D93A935AC6B6FFB6E5E8691BC53647B65EFCB11163DB8E88D7796226DB6E11CB7BDCB4B66DDAF2428F96E3461EDD71C411275E70DBFEBF9F91CEEAB83D9DD97E5BDAF7E8F3D2A65B6C9BDEF9CE77A661C387A79F8F9F96A65E7C559A38EDFA747ADBAD796F9B63CEB8241D3DE1C26CFE2E69D02E87A61FEC7C603AEEF727A6F90F3F9A4E3F7352BAFDEE3927EDDEDA3E36FB7DCEDF6DECF9FF16E5CBF637FD855E371DE7C7FEA337D1C8B16DBF197154FB67B3DFA5397A1D65F3F7C9E69D90F7DA396ADADB5A5A3B3689E923C6748CCBE28B235B3B3E9DFF6E474FFB5AB6DCF5794FA4177A235D9DC7F2F7EDD745622BFF7DC774EC1B7FD3E2EF4EAFD878D9DD4A923600000054465353D3B7EB123511D7D5BDEE282F0F0034B81147B5FFC788B1EDDBB5B4B6FFB1A5B5E38065899B23471EDDFED191ADED23A367C9CEE367BEFC85C44DFBED9178C97E9E9E2DB74D31BC58F4441939B663B3629B91B8C996E988E1C862E8B3E899B33CC6B67D67D4311D6F8FC44D247CF63A6EC66F7F7EF4A4C52D071E9DFE3079569A30F1FCF4BD1FED9DFEF71BDF4E17CFB8241F03ED9ADB1E4C279E7F63FEFAD1C79F4E4F2EF9477AF6D9E7D2C917DE9CFE7AF53D69CA6577A56933EF4DAD7F9A9E76DAFF8434F49713D3AF4EB8281DF797EBD2B83F5FF7E05EC74EFBE5EE75C3BB15C9A3180AEEA7632EFEE088311DBF1E71D4B4CF44AF9FEC77F971CC6B19D3B14B2473468C693F265BFEFFB29FA746CFA03C4195FD1D62997CE8B3945E123D92A2574FFC8DE26F11F322E113F38AE1D1F29E49D9DF785911E825BA99030000502583060D7A7DD6569D5B4ADC946393F27A0040836B8967B4C4F3675ADB7EB6AC57CA8D7932238B18462C122DA5A1D24EDF6D6CC73BB39FB35E7896CC3F133791A01839B6FDE696FC392F6D3F8E2450BE9DB1EDF7C4CF1786636BDF381237235BDB1F3D62CCB8C746FFF6CC7476C7AD69E491E7A76D461D9BF63DAE2DFD7EF2F5E98A9B1EC89335BF997055BA77DE63C5B36CD2FD0F2D4E3F3B6E463AF4D4ABD233CF3E979E7FFE85E7DE845BEF5D98C64E989A36D86083B4E7DE07A5532FBA391D77DC710BB7DFE147A78D3CBA63FBAC1C7FC9627EDEC3684CC7452D63DA768B04D288B11D7BC57379A2674DFC1E918889DF2D2BEB98E86993AD33A1A5B5FDE2287FF6FAA6D2DFEFC21826AE48DC4422277ADE44E2A658E6A763DA3E9F4DBBBC7E3D7A9EC40D0000005592B5534FE82251530EBD6E0080171B31B6ED6F91B86919D37654F48A299E4313B2F7A7EC39EEAF6F2D276EF279AD6D3F8B1E35F5899B3D8E6E7B4FF4C429864A8BE44E243062C8B57C68B5D6B61D62FA9EC7766C76FC94EBE79E3E65463AEFD2DBD24F7F77616AFAF15EE9AA1BEF4DA74FBB353DF0F01379CF9AA7FFF16CDA6BDCC5CB133385C79F5A9AF6FDBF4BD2ECF98B5F343D8651BBEDBE85E991471E49DFD9729B34648FDFA6871F7E38EDBDF7DE8F6CBDEDF66346FEEEF257C7736B7E724CC7BF6665FAFD0B4398B55F10C3A565653D2E7ADAE4E58E1E32D9BC48DCE4BF4F6BFB16F17C9CF8FDEAFF3E31D45CB65EFE05ABBEC74D24ACB218522C173D94A2D74EF19EDE21710300004055D46AB5AF65EDD4E7BB48D474159B94D707001AD4AEAD17ADDF32B6FDC196D6F66BA3174C4C6B8921D1C6B41F1F91BDBEB3E5C819FF2F921231C458F44A291237C530605D0D9516899B11474DFBAF6CBB77ED3C7ECA6B2281936DEFBB2D633BB68C65AEBCE581B3274EBF3DDDF0F7F9699B5D7E9E86EFFDBBD4F1B7FBD299EDB7A723CF9C99CEBDFCAE74DF838FE5099CE8591362D913CFFBE79069079C70595AB2F499E5499BDBEF7F24FDEE8C99A9E87F73C3DF1F4A3FD96F6CDA7CF3CDD3E38F3F9E76DE79E745D917A12DE2F7D8B5F5E2F78D1833F5DD91542A864ACB0BBFAC97CC88D6F6F3763F7ADA87B2F28F8ED723C7B44D89844DBC2E1235F97373C6B65F1FBD69F275EA1237D1EB267A1EED3676DA86F13E4F128D6D6BC9F741AF91B8010000A00AB6D8628BD7656DD47BBB48D0AC28F4BA01005E30626CC7D065C39B1D36A2B5ED4F7982267ADDB4B67F7DF731EDDF1AD9DA3E38864F8B9E35D97287B7B4B67F219E5D13EBEE7ECCC5EF8A656218B118FE2CA6454F9691633ABEF1428F931896AC63481633A2C74DB6FE2623C74EFBD269E75EB6DB39175D9E8E3EFB6F69F75FFD31EDF0B363D2D9D36F4FB7DEB7305D75CB03E98F17DC9427612271B3F41FCFA603FE70599E8879EEB9E7D31FCEBB311DFEA7ABD361A75D9DFE76C743F9F4182A6DFAB5F7E743AA3DB278499ABFE8A974CDADF3D249D976627B9B6DB6591A356A545AB06041BAEA86BF7F2F2BD7C3594C1FF9BBB6774499F3DFFDA8F6CF2EFF9BBCD0BBE8CF2FFC2EED5B65CB5E15BFF7B2E1E1AE89E1D446FEEEC27F1F7154DB97B3E586EF357EEAEBE3D93DD143A7654CFBDEC576E2771DD1DAD1B4C7111D6FCED69B3BFAD04B5F57CCA37748DC000000500559FBF4D82E9233AB8A4DCADB01001A503C8766B7B1E7BF325EB71C79F14746B6B6FFA4A5B5E38048CEB4B4B6FFAA654CFBC1919C895E3391A0A85F379E7D33726CC71EB14E3C0F26A6FD744CFB576378B51812AD182A6CCFC3FFFADA96B1ED3FC8F6B56B24370EF9EDF845274C383B9D74E605E93F3EF2D174D7FD0FE6CFB3B9ECC6B9E9F26511AF6FB86B419E9839ECB4ABD2E557CD4C13274E4C871D76581AFE935DD3B0E1C3F3D7679D7556BAEAEA59E9DCCBFF9E9E5EFA6CBEFCE22797A619D7CFCEB713CFC08961D3E29937E79E7B6E7AE699672F8FB2D43F7F26CA1F439E2D7F7F74FB47471CD5FE1F91CC1939B67D9FE87154CCCB9339AD6DC3B2DF6DEB625AFC6DF2E5C6B4EFDD7264C77B8BE985BC97D298F6DDCBD3E9791237000000F4B79D77DEF9E54D4D4DC3B336EA6FB2382D8B4BB378BA8B444D39F4BA0100FA5E7B7BFB4F870F1F9E9E7CF2C9B4E1861BA6F3CF3FFF8571CD5660CE9C3969CFDF9C9CF639F8B769D2A449E9EEBBEF4E679C71469A306142BAFEFAEBF3D7FBEFBF7FDA679F7DF2655724F613FB7BF6D967D35FFEF2979F0D1A34688372D97AC3EE63A67D65E498F689E5E9F40E891B000000AA68F0E0C19FC8DAACD767F1DE2C36696A6ADA4E1B1600A884238F3C726E24608E3FFEF8B4E9A69B96F32BCBC5F067D14366D8B061E98AABAEC97BCE14A2974D44BD4B2EB9240D1D3A345F27D6ED4AEC2FF67BF2C927DF957D391A5F2E5B6F88E7E01C78E099AF284FA777F8D20B0000401565EDD52DB298529AA60D0B00F4AF94D21B1F7CF0C1679F78E289BCF7CBA5975E5ACEAD2C170998BDF7DE3B7F2E4DD9CD37DF9C47592C1BEBC4BA5D89FDC57E1F7DF4D167B22F478F0E1932241FDE8D81C3975E000000AAA8A9A969D7ACCD7A74FD346D5800A0DFA594B68904CA1D77DC91DEF18E77ACB0674C0C79163D6D162E5C589EB54A91BC899E375D0D9B16FB8BFDC6FE7FF2939FDC9A7D69FA66B98CACDB7CE9050000A08AB2F6EAE1B55A6D74699A362C00D0BF524A274502E5F0C30F8FC44929ADF28278064D3CAFE6E28B2F2ECF5AAEABA1D2EAC5B069B18DD85659EC37F69F2D7351F685E9BFCA6564DDE64B2F0000005594B557CF686A6A6A2E4DD3860500FAD7CF7FFEF3876FBFFDF6B4C5165BA478CE4D5766CD9A95F6DF7FFFF2E4175955E226C436625B65B1DFD87FA6A35C3ED67DBEF40200005045597BF58A5AADB651699A362C00D0BF860F1FFE8FF9F3E7A74F7FFAD369E6CC99E59C4A2E1232679E796679F28B74277173C61967A48913279627E7FB8DFD676E2B978F759F2FBD0000005451D65E7D60D0A041EF284DD3860500FAD7F6DB6FFFFC92254BD2FAEBAF9FE6CE9D5BCEA9E40E3BECB074C30D3794272F77D34D37E5C39D0D1F3E3CDD78E38DE5D9CB5D7FFDF5F9B6CA62BFB1FFE79E7B6E715353D3EFCB6564DDE64B2F000000553368D0A05764EDD5A70F3CF0C097D64FD7860500FA5DAD564BCF3FFF7C7AE52B5F99962E5D5ACEA9E4860D1B96264C9890F7A8B9F9E69BCBB3D3A851A3527CB18988E44DB9F74DAC13EF631BB1ADB2D86FEC3F2BC7E26C1BCF96CBC8BACD975E000000AA66F0E0C1EFCFDAAB7797A76BC30200FDEE89279EB82392272BEB71B3AAC4CDBEFBEEBB3C71133D6F56377153F4B889B264DB78AC5C46D66DBEF402000050355B6DB5D557B2F6EAF4F2746D5800A0DFA5943A2279B2B267DCC4F06631CCD98ADC76DB6D79F2267ADEC4B0692BB2A2A1D28A67DCCC9933E78AEC0BD2BDE532B26EF3A517000080AAA9D56ADB67EDD593CBD3B56101807E97523A2992275B6CB1459A34695229A5F282E82D73C619679427AFB6D8C6C48913CB93F3FDC6FE3B3A3AA6655F902E2A9791759B2FBD000000544DD656DD3F8B5F74315D1B1600E85F871C72C8A4489C1C7EF8E1F930675D99356B56DA7FFFFDCB93575B6C23B65516FB8DFD5F71C515A39B9A9ABE5B2E23EB365F7A010000A89AACAD7A7C163FEE62BA362C00D0BF468E1CB9D52F7EF18BE7EFB8E38EF48E77BC233DFFFCF3E5BC4A7AF6D967D33EFBEC932EB9E492F2AC6E8B75631BB1AD7AB1BFD86FB6FF98F1C672F958F7F9D20B000040D5C4881F83070FFE7A17D3B5610180FEF59DEF7CE7353BECB0C33F162D5A9436DC70C374E9A597BE28B1529833674E1A3A74685AB0604179D62AC53AB16E6CA32CF617FBCDB495CBC6C0E04B2F0000005553ABD56E6B6A6AFA4879BA362C005009A3478FBEE09A6BAE49C71F7F7CDA74D34DCBB995E5CE3DF7DCB4F7DE7B7799BCB9F9E69BF3288B65639D58B72BB1BFD8EFE1871FFE7FD997A61F96CBC6BACF975E000000AA266BAB3EB5EDB6DBBEB68BE9DAB0004035A4942E8B61CCA2F7CBF9E79F5FCEAFE46258B348C044EF99F2B069679D75561EF562995836D6E96A08B6D84FEC6FF1E2C557665F8CE67575A70BEB3E5F7A010000A892418306BD256BAB3E5C9E1EB4610180CA48297D2192299164D960830DD2238F3C524AB3FC530C7916CFABD97FFFFDD319679C91AEBFFEFA3461C2843CE2754C8B79B14C57C3A385D87EEC27F6377AF4E83F665F8C4E2D978981C1975E000000AA64F0E0C19FCADAAA7F2B4F0FDAB00040A58C1B37EEB27BEFBD378D1A352A6DB6D966297AE0AC48CC9B356B569A3871623AECB0C3D2B061C3F288D7D1F326E6AD68FD981EDB8FFD3CF5D453ADD997A29B060D1AF4F6727918187CE9050000A04A9A9A9A7E90C59FCBD383362C005029DB6EBB6DF32EBBECF2E4E38F3F9E36DF7CF3B4E38E3BAE30F9B2A6627BB1DDD87EF67A6A36E96583060D7A59B92C0C1CBEF40200005025B55AAD256BAB8E294F0FDAB00040E50C1932E4E87DF7DDF7C9850B17A66F7DEB5B79CF98950D9BB63A623BB1BDD8EE82050B6EBBFDF6DBDF5CDE3F038F2FBD0000005449D64EFD5DAD56DBA33C3D68C3020055F492EDB7DFFED87BEFBDF792E79E7B2E1FCE2C9E4573C1051794F330AB25D68FEDC4F6162D5AD4BEF5D65B5F9E7D49FA4979E70C3CBEF402000050254D4D4D13B3B6EA96E5E9411B1600A8AC94D2CBB2382A922EE79E7B6EDA70C30DD3A69B6E9A2EB9E4921767645621968FF562FDD8CEDFFEF6FFDBBB1338398ABAFFE3E130222882888A5C0AA8A03CE25F0E11C4844B94085164D3F4844000B9140C72832211110C970F06042480466E902BCAB5245917927025404CB802099063590C6712B279F4B1FEF5AD6CEF33A999D9ED99E9999DEEF9BC5FAFDF6B67AA7B7A3A335D95AEFA75F5CCB8210CC3E76D5C6CDF6635FF7D913D9CF402000000001A89EDA73E91CBE576F2CB853E2C00006878C71F7FFCDDD75E7BEDFC65CB969971E3C6B904CC269B6C628E39E6183361C204F3C4134F98F9F3E7BB248DFEEAB9CAB55CEB697DBDEE5FFFFAD754BBCAAEF604A8CD46E0BF0FB28B935E000000004023B1FDD4CE9696964FF9E5421F16000034BC830F3E78237BD2F2E7430E39E4EDF1E3C7BFFCEF7FFFFB5F73E6CC31175C7081D96FBFFDCC8E3BEEE812347655F757CF55AEE576BD7FBFF1C61B0FB7B5B51DEF6F17CD83935E0000000040A3183972E45AB69FBA7C4089BB80D087050000A91104C13661189E6B8C59DFC688F7DE7BEFCF53A74E7D66D1A245F356AC58B1C496295EB43179E1C285379F7FFEF9B71F7CF0C19A5DF356A91FFC4373E0A41700000000D0288220F8BCEDA7CEF1CB23F4610100406AE572B9CFD99399076CCCB3F17EFE894D4B4BCB5661185E60CB86E84A96FCD7A1F970D20B000000006814C3860DDBCBF65327FAE511FAB00000203338B141291C1B00000000804661FBA887876178AD5F1EA10F0B00003283131B94C2B1010000000068146118FED2F65347FBE511FAB00000203338B141291C1B00000000804661FBA8D769D68D5F1EA10F0B00003283131B94C2B101000000006814B68F3AD1C69E7E79843E2C0000C80C4E6C500AC70600000000A051D83EEA4BB95CEE737E79843E2C0000C80C4E6C500AC70600000000A041AC66FBA8CB478E1CB996BF20421F160000640627362885630300000000D0085A5A5A3E65FBA89D7E793EFAB00000203338B141291C1B00000000804660FBA75FB3F1B85F9E8F3E2C0000C80C4E6C500AC70600000000A0110441D062E376BF3C1F7D58000090199CD8A0148E0D00000000402308C3F024DB47BDC42FCF471F160000640627362885630300000000D0088220F89D8D517E793EFAB00000203338B141291C1B00000000CAA13E0441F467F8C7240000402A7162835238360000000094833E046AC51E5B3372B9DCF67E390000402671628D5238360000000094833E046AC51E5B8BC330FCB85F0E000090499C58A3148E0D00000000E5A00F815A183162C43AF6D85AE697030000641627D6288563030000004039E843A0168220D8260CC3E7FD72000080CCE2C41AA5706C0000000028077D08D4422E97DBC71E5B0FF8E500000099C589354AE1D800000000500EFA10A8057B5C1D1504C1D57E390000406671628D5238360000000094833E046A210CC373EDB175965F0E000090599C58A3148E0D00000000E5A00F815AB0C7D5F820080EF1CB010000328B136B94C2B101000000A01CF421500B6118FEDD1E5B83FD72000080CCE2C41AA5706C002B196306CE9D3BF7D669D3A6FDCFC489134D6B6B2B51E7B09FFB7FDADBDB174D9A3469A8FFFD000080C6411F02B5608FAB79B95C6E0BBF1C000020B338B146291C1BC04A73E7CEBDADBDBDDD7476769AE5CB979B152B5610750E7DEEFAFCDBDADADE6D6D6D1DE27F470000A031D08740D2468F1EBDBA3DAEBA5A5A5A06FACB000000328B136B94C2B101ACA499364A1AF8C904A2FED1D1D1B1B8B5B5F571FF3B0200008D813E0492367CF8F04DEC71B5D02F070000C8344EAC510AC706B0926E8FC64C9BC6087D0FADADAD5DFE770400001A037D0824CD1E53BBD898E697030000641A27D6288563035849BFB1E2271088FE0B7D1FFE770400001A037D08242D08027B581D748B5F0E000090699C58A3148E0D60A5B8899BA5EF7498B94F5C67663F748E0B3D5699BF1E515D90B80100A071D18740D2EC31755A188617F8E500000099C689354AE1D800568A93B859F2F64233EB81B3CC337F3B6595509996F9EB139507891B00001A177D08242D0882CB6D1CE797030000641A27D62885630358294EE266FEEC7B0A9236512C983DA1607DA2F22071030040E3A20F81A4D9636A828DFDFD720000804CE3C41AA5706C002BC549DC3C37794C41C2260A2DF3D7272A0F12370000342EFA10485A1004336D6CE797030000641A27D62885630358294EE26656EBE882844D145AE6AF4F541E246E0000685CF42190347B4CBD93CBE5D6F7CB01000032C39EF04CD689741F31D97F1D9A139D2E602512378D15246E0000685CF42190A4E1C387AF6B8FA9257E39000040A6D8139EC14512357E0CF65F87E644A70B58294EE266F643E714246CA2D0327F7DA2F22071030040E3A20F81240541B0AD3DA666F9E5000000997350EFB36E986D831E74BA8095E2246EE64CB9AC2061138596F9EB139507891B00001A177D0824C91E4F436CDCEB97030000648E66D41449D830DB0605E874012BC549DCBCB970A699F5E0D905491B956999BF3E517990B80100A071D1874092822038D6C6957E390000402669664D91A40DB36DB00A3A5D99B7B65F80E2E2246E14F39E1C5F90B85199BF1E515D90B8694AB45740F651CF33823E04921486E1F936CEF0CB0100003249336B8A246E06FBEBA1B9D1E9CAB441363ABBFFA20FB112375D5D66CED42B0A12372AD3B282F5898A83C44DD3A1BD02B28F7A9E21F42190247B3CDD1804C170BF1C000020B334C386D936E80D9DAECC8A06474EEEFECB20491FFA4ADC2C797BA17971CAD882A44D145AA675FCD7119505899BA6427B05641FF53C63E8432049F6787AC4C66E7E390000406669860DB36DD01B3A5D99E45FD1EA3F47112513375D5DA663CE24F38FFBCF2C48D6F8A175B42EB36FAA0F12374DC36F9FFCE700D2CFAFD7FE73A4107D0824C91E4FAFB5B4B46CE697030000645A34EBC62F07846323734A0D86942A47B762899BBE66D9940A66DF541F246E9A42A976A95439BA196306CE9D3BF7D669D3A6FDCFC489135D7D21EA1BF673FF4F7B7BFBA24993260DF5BF1FACA2547D2E558E94A00F81A40C1E3C784D7B3CADD05F7F19000040A645B36EFC7240383632A5AF4190BE9637350DC4F9C98338B36C4A855EEB6F8F881FFA3EFCEF0899D2577BD4D7F2A63677EEDCDBDADBDB4D6767A759BE7C7941FD216A1FFADCF5F9B7B5B5BD6BDBAB21FE7704A7AF7ADCD7723430FA10484A2E97DB5C336EFC720000805E714563FF075734D6169DAECC883BF81177BDA6A3F6C61F98F39331E586BF3D227EE8FBF0BF236446DC7628EE7A4D47E7A54A1AF8F586A87F7474742CB6EDD5E3FE7784D8F537EE7A6830F42190147B2CED66E361BF1C0000A0575CD1D8FFC1158DB545A72B13CA1DF42877FDA6502C7143F45F90B8C9AC72DB9F72D76F0ABA9888F3D2C6087D0FB6BDEAF2BFA326576EBD2D777D3400FA10484A188607DBE3E906BF1C0000A0575CD1D838C1158DB541A72BF52A1DECA8F4759945E2A6B182C44D2655DAEE54FABACCA2BD6AACA0BD5A45A5F5B5D2D7A19FD0874052ECB174661886E7FBE5000000BDE28AC6C6892C5ED13872E4C8F5EC89EA814110FCCEFE9D68639E8DF7D511EAFEABE713BB971FA8F5FD6D548B4E57AA553BC851EDEB338581D0C60A064233A7DAF6A6DAD7674ADCF66AE93B1D66EE13D799D90F9DE3428F55E6AF475417B4573DAAADA7D5BE1E75441F0249B17DDD2B6D1CEB97030000F42A6EC798A84F64A5631C86E1DEB6B373878D15DD499AB8A1F5EFD0EBFD6D568A4E576AC519DCD0771B452971B6D31468EF1B2BB2D2DEC389D3CED05E95214E7BB5E4ED8566D6036715FCF696CAB4CC5F9FA83C68AF9CA4EA6752DB418DD1874052ECB1745F2E97DBD72F070000E8559C8E71141D6F2D3527DEF4B40B3DF69713D547DA3BC661187EDD9E983E5A242153493CAAEDF9EF512E6DCB2F43C38B3BA811672054E26E2FD3CA69EF89DA47DADB7BF488DBBED05E95214E7B357FF63D05499B2816CC9E50B03E5179D05E255E2F93DE1E6A803E049262FBB4B38320D8D62F070000E8556F1DE3AEAE15E6CDF7DEEF79DEFEDCEB3D891B3D8ECADF7867997967C9FFAD47541E69ED188F1C39722D7B327AB9EDE0FCC74FC09C70C209E6861B6E30D3A74F372FBFFCB279F3CD378DE8AF9EAB5CCBB59EFF5A6D4FDBD5F6FDF78C8B4E57EA94339811772054CAD96E26F5D6DE13F58FB4B6F7584539ED0AED5519E2B457CF4D1E5390B08942CBFCF589CAA3C9DBAB5AD5C75A6D1709A10F81A4D86369C9F0E1C3D7F5CB0100007A55AA63ACA4CDF553E699336E9B691EFCC722D3F66C8739EB8E593D891B3D56F9DF9E5A604EB7EB5C72FF0BE6DDA5246FAA8D34768CED89E8A661183E939F70C9E572E6AAABAE320B162C70499AB8B4BE5EA7D77B099CA7F53EFE7BC741A72B55CA1DC428672054CADD7EA6946AEF89FE8934B6F75845B9ED09ED5519E2B457B35A4717246CA2D0327F7DA2F268E2F6AAD6F5B0D6DB4715E84320092D2D2D1F0B82E06DBF1C0000A04FA53AC68BDF5D664EBB75664FA2A6AF38F9E667CCFCC5EF156C87282FD2D6310EC3706B1B0BF3932C63C68C31F3E7CFF7733265D1EBB51D2F79335FEFE7EF435FE874A546258317E50E844A25EF9309A5DA7BA27F226DED3D5651493B427B558638ED15899BFA4593B657F9F56F351B8776FFAD46B1ED346D3D6F74F42190845C2EF7157B2C3DE397030000F4A9B78EF1BD4F2F2C48D0948A5B1F7BB5E0F544F991A68EB166C0E4276D344BE69E7BEEF1733055D1F6BCD937F3F5BEFEBEF4864E572A543A68110D8296FB1D57FA7EA9D65B7B4FD43FD2D4DE631595B61FB4576588D35ECD7EE89C82844D145AE6AF4F541E4DD85EE5D73B2559AE19B0B2EEEA6FA5C99BDEB6D394F5BCD1D1874012EC71B4BF8D097E390000409F7AEB18EBF6685162E6945B9E31374E7DC5BCFCFA3B2EF45865D1F2FB9E5958F07AA2FC484BC758BF39937F7BB4C30E3BCC3CF5D4537EDE2511DAAEB69F97BC79BA9CDFBCA1D3D5F0AA19AC8806412BF98EAB79DF54EAADBD27EA1F6969EFB18A6ADA0DDAAB32C469AFE64CB9AC2061138596F9EB13954793B5577E7D3B74C0AAF5D74FBAC4919FB489E29055D6287C5FF433FA1048421004C7D963E932BF1C0000A04FC53AC61D6F2D35EDCFBDBECA6FDA2851E3AFA7B268B9D6D56BF45A7F3D227EA4A5636C4F402F8F12299A1153ABA44D44DBCF9F79A3F7F7F7A9143A5D0DADDA418AFC01904A54FBFEA952ACBD27FA2FD2D2DEA347B5ED05ED5519E2B4576F2E9C69663D787641D246655AE6AF4F541E4DD45E15AB67C5922EE5246F8ABD7E5C77B9AFD8FBA39FD0874012EC7174611886A7FAE50000007D2AD631F66F83A6D02C1B7F3D95F9EB29FCF588F891868EB13DF1FCBA3D01FDDF28893261C2043FCF52137A9FBC5937FFABFDF0F7AD183A5D0D2B89C189FC41904A25B11FA950ACBD27FA2FD2D0DEA34712ED04ED5519E2B657F39E1C5F90B85199BF1E515D34497BD55BFD2A967C8993BC29F6BA52499B486FFB813AA20F8124D8E3E89620080EF2CB010000FA54AC63EC276248DCD42FD2D031B6279F8F4609943163C6F8F9959AD2FBE5256F1EF5F7AD183A5D0D29A94189FC81906A24B53F0DAD587B4FF45FA4A1BD879354FB407B558658ED5557979933F58A82C48DCAB4AC607DA2E26882F62A4EBD2A9684E92D79536CFDBE92369138FB831AA30F8124D8E3685ADC0B0E0100005651AC63CCADD2FA2F1ABD633C6CD8B0BDA2C4896E5D367FFE7C3FB752537ABFFC5BA6697FFC7DF4D1E96A38490E46E40F86542BC9FD6A48C5DA7BA2FFA2D1DB7B3849B60BB45765E8ABBD5AF2F642F3E294B105499B28B44CEBF8AF232A8B8CB757E5D4A762C99862C99B62EBC54DDA44CAD92FD4007D0824C11E478B5A5A5A36F6CB010000FAD45BC7B8EDD9D77B1233A7DCF28C4BD468968D428F55162DD7BAFEEB89F2A3D13BC6F6C4F38E286972D55557F97995BAD0FBE6CDBAB9C3DF471F9DAEE4D9CF74B28DC17E790C490F42E40F882421E9FDAB8BB8DF476FED3D51FF68F4F63E2BE2D68F22926E0F68AF06C4FF3E4AB6575D5DA663CE24F38FFBCF2C48D6F8A175B42EB36FAA8F466FAFE21E574554528F8A2565F29337C596979BB48954B27F48087D0854ABA5A565A03D8EBA468F1EBDBABF0C0000A04F253BC636EE9FB9B0E03668A5E2AF4F2D28783D517E3472C73897CBAD6F4F3C5774274CEA3EDB26A2F78DF641FBA3FDF2F7351F9DAEE4E57DFEE50C94D462F0217F502429B5D8CF9A8AFB7DF4D6DE13F58F466EEFB3246EFDF0D4A21DA0BD1A10FFFB28D65EF535CBA65430FBA6FA68F4F62AEE71E5A9A6FE144BCEE8B90667FDF24A9336916AF61355D031E59701E5B0FDD42DEC7134D72F07000088A558C758B1F8DD65E68CDB661624684AC5A9B73E63DE786759C17688F2A2BF3AC6713ABA76F98151C7F884134EF0F32975A5F7CFEBA41FE8EF6B3E3A5DC9CBFBECE30E94D46AD0217F602449B5DADF9A88FB7D946AEF89FE89FE6AEF9B4DDCFA91A756F59FF66A40FCEFA3587B1567964DA9D06BFDED11F1A3D1DBABB8C7559E24EA4DB1E4CD0BDEF36A93369124F61765D2B1E49701E518366CD8EEF6386AF3CB0100006229D631562C7BBFCB5C31698EBB1DDA9D4FBE66263FBBEA6FDEE871DBB31DE6C17F2C72099E6BDB5F36CBB91545D5D15F1DE3381D5D5B3E365AEFFAEBAFF7732975A5F7CFDBE7B1FEBEE6A3D395BCBCCFDE8F62C74F2D071BF207479256CBFD4E5491EFA1E8F751AABD27FA27FAABBD6F3645EA45D1FAD1AD96F59EF66A40FCEFA3587BE52763CA0D7F7B44FC68F4F6AAC8F154F4B8EA96647D2996BC8922A9A44D24C9FD460C3A86FC32A01C61181E6A8FA3F17E390000402CC53AC6512879F3FADB4B7B9EB73FF77FBF79A3C751F95BEFBD4FD226A1E8AF8E719C8EAE3DF19C142D7FF2C927FD5C4A5DE9FDA37DD17EE5EFA78F4E57F28A1C2F7E44C74F9C41067FA0A33FA2944103FADEFF7E57E4F3F7C37D1FBDB5F744FDA3BFDAFB6653A43EF8E1EAC78078F5DD6F3BFA234A1934A0EFFDEF77453E7F3FDCF7417BD558D1E8ED5591E3C80F775C0DA84D3DD1EDD1FC99367A5E8BDFB4A8C5FEA3041D3B7E19500E7B0C9D65E3577E390000402CE5748C3BDE5ADA93B8D1637F39517DF457C7B84807D7EFE86A9DD7A2F2B973E7FAB994BAD2FBE7EDE36BDE3F671545FE4D441DA2A5A5C5ACB5D65A3A9E4FF6BF134FFE40477F456F4EF6FF6D698D72DAFB7AC4F4E9D3CD820585BF8FF6D24B2F99DB6FBFDD747676162C2B162FBCF082B9E5965BCCBC79F30A96293A3A3ACC05175CE07E1F2B2A1B376E9C99316346C1BAF50CFFFB21FA2F68AF1A2FEAD15E2D5DBAD43CF4D0433DCF972C5962A64C9962962D2BBCF5AFDA8BAE1A5EA4A4F7BDF4D24B0BCAA378EEB9E7CC9D77DEE91E6B5FD4766A7F1E7BECB1D86D6535E17F3F698C32EA79397A9B71A3F22467DC446A52CFFD3701891B54CF1E43E36C1CE997030000C4528F8E31113F1A307113C5641BCBA2E76FBDF5969F4BA92BBD7FB42F6118BEE7FF7B505B458E8FFCE36470DEAA8306F47D65A83FD0D11F51CAA0017DEF7FBF2BF23D14FD3EEADDDEBFF1C61B669D75D6311FFDE8475DACBBEEBAAB2CFFE4273F69CE3FFFFC55CADE7CF34DF38D6F7CC3ACB6DA6AE6A28B2E720996288A0D9ABEF8E28BE6D39FFEB4FB1EBFF4A52FB9248DBFCE8F7EF423B77C9F7DF631FBEFBFBF39E69863DCF3EDB6DBCE1C78E081E680030E30975D7659C1EB6A1DFDD5DE379B22F5A268FD1810AFBEFB6D477F44298306F4BDFFFDAEC8F750F4FBA8477BA584AF7D2B73C51557B8E7975C72897B7EDF7DF7ADB29E12231AF01F3D7AB47B3E68D020B3F3CE3BBBF8EA57BFDA537EF2C9279BADB7DEDA7CF18B5F349FFDEC67CD36DB6CE3DABDA80D54A84D9C3A75AA99366D9A39EEB8E3CCA851A35CE8757A6FB54F5199966B5D6D5BFBB8DE7AEBB9C79B6FBEB939EFBCF3DCE38103079A1B6FBCB1E0DF9674347A7B55E4782A7A5C0D48B69E144BDAF8336F924EDE24B9FF3DF459F965E07341F5EC31F4602E97DBC72F0700008825C98EF1134F3C51D51592BAC2F1C1071F34AFBEFA6AC132C5A38F3E6A7EF7BBDF99C58B17172CEB2DFEF6B7BFB9191AF965AFBCF28AEBE8BEFBEEBB05EBE7873AEBBAAA5183810A5DD1ADF757688051F1CF7FFED35DA5E9BFB69228D2E16CC8F8D7BFFEE5E752EA4AEF9FB73FFFF68F6BD4967F3C1C54383092AF26830CDDF207479256CBFD4E54DCEFA39AF6B992503B69DFD69C70C2096E0072CD35D77457B7AB4D56287173F4D147BB014C5DF97ED34D37B9648A5EA301CE1FFCE007E6DBDFFEB64BE26CB2C926EE8AF368DBCB972F377FFDEB5FCD165B6CE1064F67CE9C6976DB6D37F399CF7C6695B65D099F0D36D8C0FCF4A73F35ABAFBEBAD96FBFFDDCC0E9BEFBEEEB628D35D630679C718699306142C1FED73A1A7D20342BE2D68F6EB5ACF7B45703E27F1FB56EAFD4665C78E18566B3CD36333BECB0834BDA6CB8E186AE0D51B992C2D1BAC71F7FBC4B9AB4B7B79BB7DF7EDB9C73CE39E6ECB3CF36C3860D73DFE78F7FFC63B7DEA44993CC11471CE19235575D7595F9CA57BEE2FE8D9AE9F1B9CF7DCECDA8D1FA8F3FFEB86BEFD4B6697DC5D0A143DDFB0741D053A6364BBFE9F7F7BFFFDD1C76D861E6C31FFEB04B367DE10B5F70FBA8F75C7BEDB5CD1D77DC611E7EF861F76FF2FF9D4945A3B757718FAB6E49D49762491BFDA68D6E8FE6972795BC4962BF8BD267E69781CF05D50BC3F079DBAE6FE397030000C49244C7580368BAB25A57076A004D837551275557102A74E5A13A9E7A3F2D53675783724F3FFD74CF76DE7BEF3DD7C1B9EEBAEB5629D3009C1223DFFBDEF75C073B7AAEBF5AAEF5340363F7DD7777837C8A6F7DEB5BEE563B5A1675A0F3F75983747A2FBD4EFBF1810F7CC07CF0831F74A1AB17BFFCE52FBBF5A22BB3F3638F3DF62828FBC31FFE50F0B95412FDD5312ED2E12DE8F86A664B54CE8C9BE656ECF8E843AD061BF2EB61926AB5BF3511F7FB48A2BD2F27A2C48D66BAA85D56E246039CFA3F4057A46B99063635EB460970ADF3F39FFFDCB4B5B5B9648BAE64D740E69E7BEEE99647DBD595E74AE4E8F54AF01C79E491AEAD3EEAA8A3CCFAEBAFDF537ECA292B7F8C3CFA7FE2F2CB2F7783B21B6FBCB1FBFFE9E69B6F76839DFA3FCCDFF77A447FB5F7CD266EFDC853ABFA4F7B3520FEF751EBF6EAB6DB6E73DF85CE1595048EE28F7FFCA32B7FE08107DC7AE3C78F770996EF7CE73BEE7C52091B259AAFBCF24AF7FC231FF9884B446BDD77DE79C7B54F6AB774E1CF4E3BED643EFEF18FBBE71FFAD087CC965B6EE9B6AD0B9D74B1D2A9A79EEACE5DD5C6EDB8E38E6ED9AEBBEEEA9EEB5CF3F4D34F77E7BB77DD75973B57559246C91F256EB46D9D77ABECE0830F76E7B163C78E2DF87726158DDE5EC53DAEF254536F4A256DA2E44CB1E5D5266FAAD9DF3EE9B3F3CBC0E782EAD963E8FD112346ACE397030000C49244C7F899679E71573D6BC04C1D53256974C5F3DE7BEF6DB6DF7E7B73CD35D7B84E8BEEC3FDA73FFDC9753275F5A2CA3490A62BB0274E9CE8429D630DDCA953AB6D9F75D659EE8A68DD0A47B1D1461BF53CD620A0966B3D2571D401D673C5CF7EF633D7A956C75B9D6A2DD363CD98D115933FF9C94FDCFBAB03AC84903AD3871C72880B0D16AA03ADED2AB1A441C58F7DEC63AEF3AD4EB1061E9540D2D58F0A75DCF3934DD5447F758CF33ABC253BBE07A5F4376E90BC62C7470CB51874C81F14494A2DF6B3A6E27E1F49B4F7E54494B8D12C972871A3F2F7DF7FDFDDD64CCBFEFBBFFFDB956966E3EF7FFF7B3703274AEA28C9A2DB1329BEF9CD6FBAE48C6E61F4E73FFFD925E775C5F9B6DB6EEB66E944A1E7BFF9CD6F5CBBAEFF0BA2993951C25DDBB9F5D65B7B66F67CFDEB5F77CFA3E44E3DA3BFDAFB6613B77E786AD10ED05E0D88FF7DD4BABD8A1237CF3EFBAC9BE91D8566C3A83C4ADCE83C51B36D54A6764BB36A740EAAD930C71E7BACBBB5A396E9DCF0DC73CFEDF98E755EA97349DD464DE7A47AAC19315A169DE3AABD533B77DA69A7B9F34F2DD3AD1DF55CE56AF3A2FDD505424A68CF9933C7256E74DEAD73209D5347EFEFFF1B938C466FAFE21E579E4AEA4FB1A44C7ED226526CBD4A933795EC6759742CF965E07341755A5A5A36B4C7D062BF1C000020B6243AC6EAE4EA76341A9C5367520993134F3CD1CD5C39E9A493CCA1871EEA06EC5E7FFD7577E5E2A73EF52977A5A17D7B7755A16E6FA3C13485CA344347B7D5D1B6D50956E7543F2AED87CAB55CEB2951A4E44C7EE84A6E0DEE699BEA306B7FD4F155E246B7EE51B96EBDA6013EEDB73AD08AAF7DED6BEEB619DAEEDD77DFEDF6574929FDD56BF46F53E24657792B3296B829D9F10DC37052B4DE934F3EE9E752EA4AEF1FED8BF6CBDF5734ACA4071FF207449290F4FE359424DAFB72224ADCE89664BA5A3D4ADC2841A3ABC395E88F12374ABEABCD56B25FEDF399679EE97E8F46C97325CC75B5B9DA5DDD2E4D09785DD5AE0B014A85FE1FD2AD8E7EF9CB5FBA7D183264884BBE7FE2139F7057BFEBAFB6A7D99FBA3840B727F2F7BFD6D15FED3D624BBA3DA0BD2A43ADDBAB1B6EB821FFFB2808257CA37575018FDAABA79E7AAA6706B866D9A88DD36C402DD74C6EB5394AD2E89C51B780FC7FFFEFFF156C57A165DAAE12339A0178F8E187BB7652CB745EA3E74A0E45891BBDEFF0E1C3DD729DAFFAB74AFBE10F7F58F0EF4B3A32DC5EA9FEC4AD47C59231C592369162EB979BBC2967FF2A4682A2383E17542397CB6D6F8FA1197E390000406C49748CD579D46D6934B3C56ED2253294545192E4CE3BEF745740473FDCAAC48D06C9A2CEAC6E55A3CE68F483D2BA82519DE968DBF9572F168B2871A3593A7A1F9569304E57532B11A45B55A84C5748AA23AD013DAD7FEFBDF7BA72255C3470A8E4D2C891235DE8B16E4FA1F5D4118F7E68563371F41ADD2643899D4D37DDD4759E35EB66F2E4C9059F4B25D15F1DE3DE123611BB7C6C942CD13DD7FB93DE3FDA17ED97BFAF6868830624370891DF1E542BC9FD6A4849B4F7E54494B8D1AD8094D857E2466DB1064035EB52579447891B85DA5FDD564D0398FA516FBD563337A3C4CF881123DC7ADDED649FA12BEA35E3461717E87648FAFF406DBB2E16D0763430AB1937FAFF40B7FBF4F7BFD6D15FED3DCA9264BB907F7C562BC9FD6A48B56EAF34CB4FE76EBA8DAF667FDBB774E7B3BAB847EFAD04B1D6D3EFC7E8DC54BF2FA3F34BFD5E9666876BFDFC78E9A597DCFABAD59A92C3BA4069C68C19EEF719351B46E7A57A3C75EA54F7FB885A578919DDF6517F0F38E000B71DDDF62CBF5CEBE922212D5392E691471E2948DC681FBBBABA0AFE8D4946C6DBAB38F5A95812A6B7A44DA4D8EBE2266FE2EC5722485014C7E7826A044170808D3BFD72000080D892EA186B868B9228BA35849E2BB9A1444E74FF6F5D5D3D6BD62C97B851E757BF3D60DFDEDC73CF3DAE83AB5B43E875C51237EABC4E9932A520D4818E12370A5D89AD6D2AD9A21F6F55D9F4E9D35D996E85A11FA4D62D71D471EE3E1177A1722575F243FBAD2BB5A3DFC2D1409FCAF4581D70CDBED1BF55C9223DD776FDCFA49268E48EB1FDCC0E8C9225BA22BE3F8D1A35EA3F79899B03FD7D45C34B6A30A2A71EFB0BCA94D4FE34B4A4DAFBB8A184BC7D5B77FB4C25C4F558B71CFAFCE73FEF92287EE246333475BBA0E8CA725D71AED729F4BA5D76D9C5ADA701D1458B16B91F098F6E57A95B1C69668E2E0A78E59557DC7B6B168FD6D700ACDA79ADAB014E6D5B839FFA9D1B6D77E1C28505FB5E8F68E4F61EAB48AA7DA0BD2A43ADDBABEF7EF7BB3DB741FBC52F7EE166FBE9FC4F6DD35E7BEDD593345162476D8F12C7BA0849337E75CB46CD1CB4BB69FEF297BFB8D937FA7D1BADAF0B8294A4DE7CF3CDDD39A2DA1ECDF8D6BA7AAC5B3F46E7B97A8FADB6DACA6DF788238E70EBA81DD4739D6346FBF0FCF3CF9B8B2EBAC8DD2A4DCF8B256E743E1CDD3EB816D104ED556FF5AA58F2254ED22652ECF57D256F7ADB9FC491A0288ECF05D508C3F0047B0C5DEA97030000C49644C7583FD2AAAB0F757B332568D409D5EF19E8B637BA7251B731B36FE59227FEADD274B5A37E8F401D590D9E154BDCA853ADDFA4F1431DECFCC48D6661A803ABAB19B56DDD075C1D686D5BEFA76DAB737DF2C927BB2BBEB58E9238BAF25B491A5DD5AD7D5612E6A69B6E72574A2A71A38EF6AF7EF52B73EDB5D7BAD7E8763BBAA7B9FE1DEA98EB763EBA6D8FFFB954128DDC31CEE572EBDB93CF1551C244B7ABEB0F7ADFBCA4CD0AED97BFAF4885240625F207412A95C47EA44212ED7D39A1DFB2D1A0A7DA50B593BA6A5C33179558D1723F71A3D02C1DDDB6CCEE6E4F025E5792EBD666BA123D7F5D25643EF8C10F9A33CE38C33DD76D8AF47B6483060D726D7EFEBAE79C738E6BF75F7BED3537006BDB0DF71EB5FC31EFBEA291DB7B1448A29DA0BD2A432DDB2B257E756EA899E16A5BD40EA83DD1F99F66FE2961A2D9E1BAE048B3F6349BE6C1071F74B744BBFAEAABDD3674BB33BB9B3D33C6153A27D5C5494AD41C75D451EE9C53891DB55D9ABDADC77A0FFD4E9FD657B246C918DDD677E79D7776DBD36C713D5779FE2DD0A2DFB8D1E368B6B7DE2F4ADC6826906EFDE8FF5B938A2669AF4AD5AF4307AC5A7FCB49DA448A256F0E59658DFF536A3F6A860445717C2EA8863D7E2E09C3F024BF1C000020B6243AC62FBFFCB2EB80E89EDC9A3D73F1C517BB0EA57EC4559DC9E8AAC452891B256C748F6F25518A256E34D83678F0E0825067353F71A3F7D76FE62861A35BB7693F74C2AD5BEFE896187ABFB6B63637F0AF993E7AAE2BB275DB33EDEFA851A35C875B5748EA4A475D75A9C48DDE47B7B8D0D5987A8DB6ADCEB1061DD579D6D5E01A9CF43F974AA2D13BC6F6F3BC234A9A5C75D5557E4EA52EF4BE79899B3BFC7D44AA543B38913F0052896ADF3F559268EFCB09FDAE59D45E9F77DE79AE2DD795E3DA0FCDD2D473DDA248EB6A068C123BD16D37950CD7CC4D25D6A3DF3F53F25CEBEAFF0F25DA750B4B956B56A666E72889A3E70AB5E75A57EFA781580D9C2A79A401598592497A7F0DAE6AB9924CFEFED73A1ABDBD47816ADB0BDAAB32D4B2BDD2AC6FB5013A37DC68A38DCC4E3BED644E3BED34D736D8B776E7A14AE868F68BDA2A952954A60B930E3CF040B3C71E7BB8B2A14387BADFE0525BA6D0EC1D2588D55E2909AD73159D432AE9129DBBE86220EDC7C30F3FEC6E1F193DD6F6A25BB4E9DFAF0B91F4587F9570D685436ADBD476E982A9300CDD79AB6608E94222FDBE8EFF6F4D2A9AA8BD2A56CFF2932E95246D2271B653ECFD6B8E0445717C2EA886FD3FE0F683B833040000A846121DE3071E78A0A7539B7FAB34DDBE26BAF5983AC8B367CF76891BAD17DD1F3CFA6D18FDD8ABFE164BDCE8B63AFE7B2A541E256E1E7BEC31D791D5ED29A27DD16D703490A7AB143528A8B2A8431CFDC68DF649FBF25FFFF55FEEF63C4A36A9B3AD6493F649891BFD9B340347F72DD76BF45E471F7DB44BDC68E0501D7DCD2CF2F7AF9268F48EF1B061C3F68A061E74C57ABD67DDE8FDC230ECB94D9AF6C7DF47A44E3583143DF5DD5F104335EF9B4A49B4F7E5C4B871E3DC0C4CCDB051B2456D86AE6057027DC71D7774B72A52A25DEBBEF0C20B2E41F3EB5FFFDA0DA646AFFFFEF7BFEF12E563C68C5965DB1A3855B25E83AD975C72899B71F9D0430FB95937BA2A5EAF513246170C685D256E34F0E987F649BF2DA199A3FEFED73A1ABDBD4751D5B41BB45765A8657BA55932FADD2B3D56FBA1192E83060D720910256B34CB46E775EFBDF79E79E69967DC4548D14C41B55F4A28EB96B1512899F2E73FFF7995F7D08C41CD0ECF5F2F5A374A58E787B6ABE48EDA2C7FD935D75CE36E3979ECB1C7BADF74D44CF5E837752EB8E0023364C810D71EEA1CC97F6D52D164ED55B1FAA6248B66C8144BB694A3B7ED147BDFBA2041511C9F0BAA618F9F27EC79E64E7E390000406C49748C95C450A7379A1DA31F93563243B76D5007581D57DD0E42575CEB1613BA95CD5D77DD6536DD74537785A1B6A18EACD6B3BBE46E25116D5BB7B75199B6EB87122E51E246B79DD0D5D4BA8A51B7B3502861A4A48B7E8C5A0382BA5251B7DC51B248336CB45D0D1EEA47B0F51B367AAEDFCDD1ADD4B4EF9AD971F7DD77BBE48F061FB52DAD73E69967BA7FDF165B6CD193B851C7D9FF5C2A8934748CED49E8A351E24483A9F5A4F78BDE5BFBE1EF1B52ABD2C10A5727BBA31C95BE5FAA25D1DE971BFD9110494BA4A1BD475195B61FB45765E88FF68A281D4DD85ED5BBDED5FBFD564182A2383E1754C31E3F9D2D2D2D9FF2CB010000624BA263AC1932D16F112811A3DF1BD089EE7EFBEDE76E67A3ABAABFF7BDEFB92BA2755BB5FBEFBFBF601BBA5250F7F7D6D5CFFFFCE73F7BCA7FFBDBDF9A418306B9FB84FBA1648BFFFB085168B050B7309B3871A2BB3251B7B1D07DC5B54C3367345BC79E48B9AB14A74C99E2D6D7D5DDDA0F5DE1ADDBABE90A47BDCFEEBBEFEEFE2A89A37F8B1241D1ED76144A5CE5DFB2AD9A4843C7380CC3AFDBEFF77FA3048A6625D583DE272F69F3BFDA0F7FDF906A950C5A5432105AC9FB644212ED3D915CA4A1BD474995B423B45765A0BD6AAC68D2F6AA5EF5AF5EEF5312098AE2F85C50A9912347AE658F9FE5038ACFAE03000088878E7163455A3AC641105C1E2551946C7BEAA9A7FC3C4BA2B4FDFC5BA4E9FDFD7D4226943B7851EE4068B9DBCF14DAFBC68AB4B4F728A9DCF684F6AA0CB4578D154DDC5ED5BA1ED67AFBB190A0288ECF0595B27DD5CFDBE3678E5F0E000050163AC68D1569E918775F45F4749448D1ADE76A95BCD176EDFBF5CCF0D1FBEAFDFD7D426694338851CE406839DBCD24DAFBC68AB4B4F7E85539ED0AED551968AF1A2B9ABCBDAA557DACD576CB4682A2383E1754AAFB776127FAE500000065A163DC5891A68EB13D19DDD4C6FC28A1A29937F7DC738F9F77A98AB6973FD3A6FBFD36F5F7059913773023EE4068DCED651AED7D63459ADA7BF42A6EFB427B5506DAABC60ADAABC4EB65D2DBAB0A098AE2F85C50297BEC1C6EFBB0D7FAE500000065A163DC5891B68EB13D21DD3A3F79A31833668C993F7FBE9F83298B5EAFEDE46F57EFA3F7F3F7019915675023CE40689CED3405DAFBC68AB4B5F7E8559C7686F6AA0CB4578D15B4574E52F533A9ED24860445717C2EA894EDB3FED21E3FA3FD72000080B2D0316EAC4863C75833600ECABB6D9A42B36FAEBAEA2AB360C1023F27D32BADAFD779B36CDCEDD1F43EFE7B23F3AA1DDCA8F6F599427BDF5891C6F61EBDAAB6BDA9F6F599427BD558417BD5A3DA7A5AEDEB6B820445717C2EA8943D76AEB371B85F0E000050163AC68D1569ED18EB37678220B8DC9EA0FA091773C20927981B6EB8C14C9F3EDDBCFCF2CBE6CD37DF74491AFDD573956BF9A851A30A5EABED69BBFCA64D53AB7490A3D2D76516ED7D63455ADB7BF4AAD276A7D2D76516ED556305EDD52A2AADAF95BEAEE6485014C7E7824AD96367A28D3DFD72000080B2D0316EAC487BC7380CC3AFDB93D4478B24602A8947B53DFF3DD094CA1DEC2877FDA6407BDF5891F6F61E2595DBFE94BB7E53983871E27F962F5F5E506F88FA87FD1E16D9F6AACBFF8E9A5CB9F5B6DCF5EB4AE7DD7E19F85C50397BECBC94CBE53EE797030000948581BCC68AAC0CE48561B8B73D61BDC3C68A220999DE42EBDFA1D7FBDB44D38B3BE81177BDA6437BDF589195F61E45C56D87E2AED774DADBDB1775767616D41BA2FEF1EAABAFDE6CDBABC7FDEF08B1EB6FDCF5FA8DCEC1FD32F0B9A062ABD9636739778C00000055E38AC6C6892C5ED1684F58D7B327AE070641F0BB83564E199F67E3FDEE248DFEEAF9C4EEE5076A7D7F1B409EBE063FFA5ADED448DC345690B8C9BCBEDAA3BE9637B54993260D6D6B6B7BB7A3A36331E7A9FD13F673EF78E595576EB46DD56B3686F8DF119CBEEA715FCB1B02098AE2F85C50899696964FD96347F51E0000A03A5CD1D838C1158D402CA506414A95A31B899BC60A12374DA154BB54AA1C79942CD079918D15AA2F44DD439FBB3E7F9236BD2B559F4B95371C1214C5F1B9A012F6B8F99A0DFAF40000A07A5CD1D8FFC1158D40D9FCC110FF398AD0409CDFFE10FD17FA3EFCEF0899E4B74FFE7300E9E7D76BFF79432341511C9F0B2A1104418B8DDBFD720000808A2859D07D451D5734F64F70452350BE6850E4E4EEBFA9181CE94F6A6FFCE441A3C6D2A54BCDAC59B3DCDF6ACA1B39F47DF8DF11328BF60AC8BED4D6731214C5F1B9A01261189E648F9D4BFC7200000000682683BA3BD5A9191CE94F694ADC28096377D9FDADA6BC9183C44D73F9C217BE306AADB5D6A2BD02B22D95E72524288AE3734125F4DBAD3646F9E500000000D054E854C747E2A6B182C44D73B16DD5E4969616BE7320E3D2785E92C67DAE073E1754C21E3777D9F8BE5F0E000000004D854E757C246E1A2B48DC340FDB4E0D565BD51D83FDE500B2238DE72569DCE77AE0734125EC71332397CB6DEF97030000004053A1531D1F899BC60A1237CD43B36DF2123793FDE500B223FFBC64C48811EBE42F6B549C4B15C7E7824AD8E3667118861FF7CB01000000A0A9D0A98E8FC44D6305899BE6A0193679491B66DD0019179D9774D7FD79FBEDB7DFDAFE3A8D8673A9E2F85C502E256BED71B3CC2F0700000080A643A73A3E12378D15246E9AC341ABCEB661D60D90715172D6C61B61180EF2973722CEA58AE37341B98220D8C6D6FBE7FD7200000000683A74AAE32371D35841E226FBBA076FFDA40DB36E800CEBAEDFA949DA08E752C5F1B9A05CB95C6E1F7BDC3CE0970300000040D3A1531D1F899BC60A1237D97750F1D936CCBA01324A0959D5EF34256D8473A9E2F85C502E7BCC1C1504C1D57E3900000000341D3AD5F191B869AC2071936DD1006E1F31D87F1D8074EAAEF36FA4F1BC248DFB5C0F7C2E28571886E7DAE3E62CBF1C000000009A0E9DEAF848DC345690B8C9B6837A9F6D13C564FF7500D2E7A0BCDFB449E379491AF7B91EF85C502E7BCC8C0F82E010BF1C000000009A0E9DEAF848DC345690B8693EB45740F6E4276DBA9FA7AE9EA7719FEB81CF05E5B2EDC0DFD526F8E500000000D074E854C747E2A6B182C44DF3A1BD02B265C48811EBD87A3D2FFF376DD258CFD3B8CFF5C0E78272A93DC8E5725BF8E500000000D074E854C73771E2C4FF2C5FBEBC2081D088512A11536E79A386FD1E16B5B6B676795F11328EF60AC89EFDF6DB6FEDFCE769ACE769DCE77AE0734139468F1EBDBA3D66BA5A5A5A06FACB00000000A0E9D0A98EAFBDBD7D516767674112A11163E9D2A52E09A3BFD594376ABCFAEAAB37B7B6B63EEE7F47C836DA2B20FBD258CFD3B8CFF5C0E782720C1F3E7C137BCC2CF4CB01000000A029D1A98E6FD2A44943DBDADADEEDE8E8589C969937590BFBB977BCF2CA2B37B6B6B6BE666388FF1D21DB68AF80EC4B633D4FE33ED7039F0BCA618F975D6C4CF3CB01000000A029D1A92E8F92059AE96163857E6385A87BE873D7E74FD2A609D15E01D997C67A9EC67DAE073E17942308027BC81C748B5F0E000000004D894E3580B4A0BD02B22F8DF53C8DFB5C0F7C2E28873D5E4E0BC3F002BF1C000000009A129D6A0069417B05645F1AEB791AF7B91EF85C508E20082EB7719C5F0E000000004D894E3580B4A0BD02B22F8DF53C8DFB5C0F7C2E28873D5E26D8D8DF2F0700000080A644A71A405AD05E01D997C67A9EC67DAE073E17942308829936B6F3CB01000000A029D1A9069016B45740F6A5B19EA7719FEB81CF05E5B0C7CB3BB95C6E7DBF1C000000009A129D6A0069417B05645F1AEB791AF7B91EF85C10D7F0E1C3D7B5C7CB12BF1C000000009A169D6A0069417B05645F1AEB791AF7B91EF85C10571004DBDAE365965F0E000000004D8B4E3580B4A0BD02B22F8DF53C8DFB5C0F7C2E88CB1E2B436CDCEB970300000040D3A2530D202D68AF80EC4B633D4FE33ED7039F0BE20A82E0581B57FAE500000000D0B4E85403480BDA2B20FBD258CFD3B8CFF5C0E782B8C2303CDFC6197E3900000000342D3AD500D282F60AC8BE34D6F334EE733DF0B9202E7BACDC1804C170BF1C000000009A169D6A0069417B05645F1AEB791AF7B91EF85C10973D561EB1B19B5F0E000000004D8B4E3580B4A0BD02B22F8DF53C8DFB5C0F7C2E88CB1E2BAFB5B4B46CE6970300000040D3A2530D202D68AF80EC4B633D4FE33ED7039F0BE2183C78F09AF65859A1BFFE3200000000685A74AA01A405ED15907D69ACE749EFB33166E0DCB9736F9D366DDAFF4C9C38D1B4B6B6A632F4B9F8656909FBB9FFA7BDBD7DD1A4499386FADF0F9295CBE536D78C1BBF1C000000009A5AD2830D00502BB45740F6A5B19E27BDCF73E7CEBDADBDBDDD7476769AE5CB979B152B5610750E7DEEFAFCDBDADADE6D6D6D1DE27F47488EAD3FBBD978D82F0700000080A696F4600300D40AED15907D69ACE749EFB366DA2869E0271388FA474747C7E2D6D6D6C7FDEF08C909C3F0605B876EF0CB01000000A0A9253DD80000B5427B05645F1AEB79D2FBACDBA331D3A63142DF436B6B6B97FF1D2139B6FE9C1986E1F97E390000000034B5A4071B00A05668AF80EC4B633D4F7A9FF51B2B7E0281E8BFD0F7E17F47484E100457DA38D62F0700000080A696F4600300D40AED15907D69ACE749EF73DCC4CDD2773ACCDC27AE33B31F3AC7851EABCC5F8FA82E48DCD496AD3FF7E572B97DFD7200000000686A490F360040ADD05E01D997C67A9EF43EC749DC2C797BA199F5C059E699BF9DB24AA84CCBFCF589CA83C44D6D8561383B08826DFD7200000000686A490F360040ADD05E01D997C67A9EF43EC749DCCC9F7D4F41D2268A05B32714AC4F541E246E6ACBD69F25C3870F5FD72F0700000080A696F4600300D40AED15907D69ACE749EF739CC4CD7393C714246CA2D0327F7DA2F22071533B2D2D2D1F0B82E06DBF1C000000009A5ED2830D00502BB45740F6A5B19E27BDCF711237B35A4717246CA2D0327F7DA2F22071533BB95CEE2BB6FE3CE3970300000040D34B7AB001006A85F60AC8BE34D6F3A4F799C44D6305899BDAB175677F1B13FC7200000000687A490F360040ADD05E01D997C67A9EF43EC749DCCC7EE89C82844D145AE6AF4F541E246E6A270882E36CFDB9CC2F0700000080A697F4600300D40AED15907D69ACE749EF739CC4CD9C299715246CA2D0327F7DA2F22071533BB6EE5C1886E1A97E390000000034BDA49EDC6FA7000015B449444154071B00A05668AF80EC4B633D4F7A9FE3246EDE5C38D3CC7AF0EC82A48DCAB4CC5F9FA83C48DCD48EAD3BB7044170905F0E000000004D2FE9C10600A815DA2B20FBD258CF93DEE738891BC5BC27C717246E54E6AF475417246E6AC7D69D6961187EDD2F0700000080A697F4600300D40AED15907D69ACE749EF73ACC44D57979933F58A82C48DCAB4AC607DA2E22071533BB6EE2C6A6969D9D82F0700000080A697F4600300D40AED15907D69ACE749EF735F899B256F2F342F4E195B90B48942CBB48EFF3AA2B22071531B2D2D2D036DDDE91A3D7AF4EAFE3200000000687A490F360040ADD05E01D997C67A1E779FED7A936D0CF6CB7D2513375D5DA663CE24F38FFBCF2C48D6F8A175B42EB36FAA0F1237B591CBE5B6B0F561AE5F0E0000000018107FB00100FA1BED15907D69ACE771F759EB7547AF099C62899BBE66D9940A66DF541F246E6A63D8B061BBDB7AD0E697030000000006C41F6C0080FE467B05645F1AEB79DC7DCE4BDCF49AC02996B88933CBA654E8B5FEF688F841E2A636C2303CD41EFFE3FD7200000000C080F8830D00D0DF68AF80EC4B633D8FBBCF451237451338C512377E32A6DCF0B747C40F1237B5618FF9B36CFCCA2F07000000000C883FD80000FD8DF60AC8BE34D6F3B8FB5C2461E3874BE0144BDC10FD17246E6AC31EEBE36C1CE997030000000006C41F6C0080FE467B05645F1AEB7991044C55D15F899BA54B979A871E7AA8E7F992254BCC942953CCB265CB0AD655FCFDEF7F370B17AEFCFD9C050B169869D3A615AC931FDAD6A5975E5A501EC573CF3D67EEBCF34EF778C68C196E9B5D5D5DE6B1C71E339D9D9D05EBD72B48DCD4863DD61FCCE572FBF8E5000000008001E91C2001D09C68AF80ECCB723DF713347931F9A03E6E95568FB8E5965BF4D99B2BAEB8C23DBFE4924BDCF3FBEEBB6F95F5264C9860EEBEFB6EB3E69A6B9A134F3CD1DC71C71DE6D7BFFEB5F9D8C73E66060D1A64C68F1FEFD65322E7B8E38E33A3468D72B1F5D65BBBED1D73CC313D655A3E75EA54B7BEDE77BDF5D6738F37DF7C7373DE79E7B9C703070E3437DE7863C1FED62B48DCD4461886CF0741B08D5F0E000000001890ED011200D9427B05645F96EB795F099B487F246E66CE9C692EBCF042B3D9669B991D76D8C1256D36DC7043F399CF7CC695BFF8E28B3DEB866168BEFDED6F9B0F7CE00366BBEDB6337BEFBDB739EDB4D3CC061B6C60EEB9E71EF3E94F7FDABCFEFAEBE6A69B6E32ABADB69A39E288235C0C1D3AD46D3308829EB2D5575FDD5C7FFDF56EF6CE61871D663EFCE10FBB04D217BEF005F7BE7ABFB5D75EDB25871E7EF861B79FFEBED73A48DCD4863DF6DF1F3162C43A7E39000000006040B6074800640BED15907D59AEE77D256C22FD91B8B9EDB6DBDC6C98DB6FBFDDFCF5AF7FED893FFEF18FAEFC81071E70EB9D70C209E6831FFCA0F9D0873EE4CA351B468F35FB46CFF558659A4DA35BAC9D7AEAA966F7DD77377BEEB9A7D971C71DDD3ABBEEBAAB7BBEC71E7B98D34F3FDDDD92EDAEBBEE323FF8C10F5C9246B75353E266A79D7672DB51D9C1071FEC124563C78E2DD8F75A07899BE4B5B4B46C68EBC062BF1C00000000D02DCB032400B285F60AC8BE2CD7F3BE123691FE4CDC3CFBECB3E6D5575FED89C71F7F7C95C48D6E7FF6A73FFDC9DC7AEBAD6E76CC49279DE466D6FCF297BF74EBDD7CF3CD66CC983166FAF4E96EFDA38F3EDACDDAD18C9C430E39C4ADF3A31FFDC83D57B96E9B16EDC31FFEF007376B67CE9C392E71B3C5165BB8449712377ADD8F7FFCE382FDAE4790B8495E2E97DBDE7EB733FC720000000040B72C0F9000C816DA2B20FBA8E7FD93B8B9E1861B5C72A45468F68DD6D36FDBF8CB14DFFDEE77DDDF8B2FBED8CD8C59B870A15B5F89998D37DED81C7EF8E166DF7DF775EBE83BD673DD522D4ADC3CF5D45366F8F0E16EB99236FEADD27EF8C31F16EC73BD82C44DF2822038C0C69D7E3900000000A01B032400D282F60AC83EEA79FF246E162C5860264F9EEC7E6BE6F2CB2F770914254EDADBDB5DE262DEBC796EBD458B169971E3C6B95BA2ADB3CE3AE64B5FFA92BBE599D6D52DD4D65B6F3DF71B38D1769598D964934DDCDF030E38C06D57B73DCB2FD77A471E79A45BA624CD238F3C5290B8D16FDC74757515EC773D82C44DF2EC317282ADEB97FAE500000000806E0C9000480BDA2B20FBA8E7FD93B8D18C19FDB68C122FBFF8C52FCCF6DB6F6FD65F7F7DD3D9D969F6DA6BAF9E048BF64DE57637DDEFDD7CE4231F71B74CD32DD4BEF18D6FB8D9363366CCE8D9AE5EB7D5565B99D1A3479B238E38C2BD4EB757D3F32DB7DCB267BBCF3FFFBCB9E8A28BDCADD2F4BC58E2E6DC73CF35679D7556C1BED73A48DC24CFD6F34BC2303CC92F070000000074638004405AD05E01D9473DAF7FE246B368D65A6B2DF71B339FF8C427CCD8B163DD0C1BFD8ECDC891235D72658D35D630B366CD728993418306B999364AAC28C9B3E69A6B9AB3CF3EDBACBBEEBA66C30D377433767EF2939FB86D2B59A364CCB7BEF52DB3F3CE3BBBC4CD37BFF94DF75CE5F9B7408B7EE3468F95B839ECB0C35CB2264ADCFCF4A73F35C3860D2BD8FF5A07899BE4054170BBADEB07FAE500000000806E0C9000480BDA2B20FBA8E7F54FDC9C72CA29EEB667BA5DDA461B6D6476DA692773DA69A7B9848DDD1DF7FB374AE868A6CC92254BCCF8F1E3DDEFD60C1C38D0ECB0C30E66C488112EB91204819B8DA3C7471F7DB4DBF6C30F3F6C264D9AD4F358DB8B6EBBA67FE7D4A953DD63FDD5763EFEF18F9B51A346B95BB1ADB6DA6AEEB66B9AD1A3593F9B6FBEB9F9D9CF7E56B0FFB50E1237C9B3F5FC895C2EB7935F0E00000000E8C6000980B4A0BD02B28F7A5EFFC44D474787B9FDF6DBDDE34B2EB9C4CD86193468904B962859B37CF972F75B37EFBDF79E5B47659A2973CB2DB79877DE79C71C75D4516EC68D96FDE52F7F315FFEF297CDE38F3F5EF03E6D6D6D6E46CDB3CF3E5BB0EC9A6BAE319FFDEC67CDB1C71E6B7EFEF39F9BDFFCE637E6A5975E72CB2EB8E0023364C81073F8E1879BF9F3E717BCB6D641E22679B69E77B6B4B47CCA2F070000000074638004405AD05E01D9473DAF7FE286E83D48DC246BE4C8916BD97ABEDC3E5CCD5F0600000000E8C6000980B4A0BD02B28F7A4EE2A6D182C44DB28220F8BCADE773FC7200000000401E0648E233C60C9C3B77EEADD3A64DFB9F891327BA8E3C51DFB09FFB7FDADBDB174D9A3469A8FFFD20FB68AF80ECA39E93B869B4D0F7E17F47A8DCB061C3F6B2F57CA25F0E00000000C8C300497C73E7CEBD4DF778EFECEC74F77BF73BF644ED439FBB3EFFB6B6B6775B5B5B87F8DF11B28DF60AC83EEA39899B460B1237C9B275FCF0300CAFF5CB0100000000791820894F336D9434F03BF444FDA3A3A363716B6BEBE3FE77846CA3BD02B28F7A4EE2A6D182C44DB2C230FCA5ADE7A3FD7200000000401E0648E2D3EDD19869D318A1EFA1B5B5B5CBFF8E906DB45740F651CF49DC345A90B84996ADE3D769D68D5F0E00000000C8C300497C0CA434563090D27C68AF80ECA39E73BED168C1F946B26C1D9F68634FBF1C0000000090870192F8E20EA42C7DA7C3CC7DE23A33FBA1735CE8B1CAFCF588EA828194E6437B05641FF53CFEF906519FE07C2359B68EBF94CBE53EE7970300000000F23040125F9C8194256F2F34B31E38CB3CF3B7535609956999BF3E51793090D27C68AF80ECA39EBB5BB3FE875BB33646D8EF6111B7664DD46AB68E2F1F3972E45AFE0200000000401E0648E28B93B8993FFB9E82A44D140B664F28589FA83C48DC341FDA2B20FBA8E70306B4B7B72FEAECEC2CF87F8FA87FBCFAEAAB37DBF38DC7FDEF0895696969F994ADE39D7E3900000000C0C300497C711237CF4D1E5390B08942CBFCF589CA83C44DF3A1BD02B28F7A3E60C0A4499386B6B5B5BDDBD1D1B1989937FD13F673EF78E595576EB4E71AAFD918E27F47A88CADDF5FB341220C00000000FAC200497C711237B35A4717246CA2D0327F7DA2F22071D37C68AF80ECA39EAFA46481667AD858A1FFEF88BA873E777DFE246D121404418B8DDBFD720000000080870192F8D491F793077E90B8A95FE8FBF0BF23641BED15907DD47320BBC2303CC9D6F14BFC720000000080870192F8E2246E663F744E41C2260A2DF3D7272A0F1237CD87F60AC83EEA39905D4110FCCEC628BF1C00000000E0618024BE38899B39532E2B48D844A165FEFA44E541E2A6F9D05E01D9473D07B2CBD6EFBB6C7CDF2F0700000000781820892F4EE2E6CD8533CDAC07CF2E48DAA84CCBFCF589CA83C44DF3A1BD02B28F7A0E6497ADDF3372B9DCF67E3900000000C0C300497C7112378A794F8E2F48DCA8CC5F8FA82E48DC341FDA2B20FBA8E74076D9FABD380CC38FFBE500000000000F0324F1C54ADC7475993953AF2848DCA84CCB0AD6272A0E1237CD87F60AC83EEA39904D23468C58C7D6EF657E3900000000A0080648E2EB2B71B3E4ED85E6C529630B9236516899D6F15F475416246E9A0FED15907DD473209B8220D8260CC3E7FD720000000040110C90B8CF60B28DC17EB9AF64E2A6ABCB74CC9964FE71FF9905C91A3FB48ED665F64DF541E2A6F9D05E01D9473D07B22997CBED63EBF7037E3900000000A0080648567E06DDD16B02A758E2A6AF5936A582D937D507899BE6437B05641FF51CC8265BB78F0A82E06ABF1C0000000050040324AB246E7A4DE0144BDCC49965532AF45A7F7B44FC2071D37C68AF80ECA39E03D91486E1B9B67E9FE59703000000008A6080A468E2A66802A758E2C64FC6941BFEF688F841E2A6F9D05E01D9473D07B2C9D6EDF141101CE29703000000008A6080A4D7C4CD2A099C62891BA2FF82C44DF3A1BD02B28F7A0E645318867FD7F9B45F0E0000000028A24892822811FD91B8993D7BB659BE7CF92A65575F7DB599397366C1BA51BCF4D24BE6F6DB6F379D9D9D05CB8AC5942953CCA5975E5A505E2C5E7BED3573CD35D79837DF7CB36059BDC3FF7E88E608BF0D03902DD473209B6CDD9E97CBE5B6F0CB010000000028CA1F18CE8BC907F571ABB45AC6E2C58BCD861B6E6876DB6D37337FFEFC9EF2B5D75EDB5C79E59505EB2B9450F9C637BE61565B6D3573D145179971E3C6F5445757975B67DAB469E6B8E38E33A3468D72B1F5D65B6B90CC1C73CC313D655A3E75EA54337DFA7473D96597B96491E2E4934F76EB5E7CF1C53D65975F7EB999316346C1BED43A98710300D943E206C89ED1A347AF6EEB76574B4BCB407F19000000000045F595B089D43B71A378F6D967CDBEFBEE6B0E3BEC309790193C78B0597DF5D55DB2458F77D96517978859BA74A9B9E9A69BCC76DB6DE7122B1FFDE847CD0F7EF003F3ED6F7FDB257136D96413F3DC73CFB96D6A3D951D71C4112E860E1DEA12444110F494E93DAEBFFE7A73CF3DF79821438698FDF7DFDF7CF2939F74DB8E62CB2DB774E55A7EE79D7716EC7BAD83C40D00640F891B207B860F1FBE89ADDB0BFD7200000000004AEA2B6113A977E246B36AB6DD765B772BB3F7DF7FDFBCF7DE7B66D9B265E6C31FFEB0B9E28A2BDC639569D93FFFF94F97A4F9F9CF7F6EDADADACC061B6C60BEFAD5AFBA84CC9E7BEEE99647DBD5EB4E3DF554B3FBEEBBBB653BEEB8A34BC4ECBAEBAEEEF91E7BEC614E3FFD74B364C912B7FE238F3CE292334A0669FB5AF7C20B2F341FFAD087CCB061C3DCFBF9FB5E8F20710300D943E206C81E5BAF77B131CD2F0700000000A0A4BE1236917A276E5E7CF145B3FDF6DB9BF5D75FDF257174BBB36BAFBDD6ACB5D65AE6F0C30F778FFFF0873F98FBEEBBCF2C58B0C0FCFEF7BF37471F7DB4F9E217BFE8922B9FF9CC67DCBA8A6F7EF39BEE56685A57DBD67A5A7EDA69A799430E39C4ADFFA31FFDC83D57B9D6D57AA79C724ACF0C1B6D57499D8D37DED8CD02D27AD1B268FD7A06891B00C81E123740F6044160ABF641B7F8E5000000000054ADDE891BC55B6FBD65EEBAEB2EB3C5165B9835D658C3DDE2CCEE8AF9C0073EE042B734D320D7BBEFBE6BBEF295AFB844CF09279C60CE3CF34C771BB3A79F7EDA8C1D3BD6DD366DB3CD36EBB95D9A122D4AC02801A4248CB6A9EDE8F9A73FFDE99E44CCCC9933CD6F7FFB5BB3F3CE3B9B1D76D8C1FDC64D14BA2D9B66E95C70C105E6C9279F2CD8F75A07891B00C81E123740F6D87A7D5A188617F8E5000000000054AD3F12372FBDF492F9C52F7E61DE79E71DF73CFA9D9BD9B3679B3FFEF18FAE2CBAA5D9C89123CD3EFBECE31231DB6CB38D4BC6ECBDF7DEEEF977BEF31D3362C4889EED2A31A3DFBDD1DF030E38C0AD7BF0C107AF529EBF1F83060D72337F3EFFF9CFF7C47AEBADE7B6EFEF73BD82C40D00640F891B207B8220B8DCC6717E39000000000055EB8FC48D7E5346BF2DA3DFB2993E7DBA4BB0DC70C30DE6EAABAF366BAEB9A6993A756ACFBA279D7492BBEDD9F0E1C3DD7A9A3973E8A187BA509265975D76E959578999ADB6DACA8C1E3DDA1C71C4116E7DBD5ECFB7DC72CBA2891B2569AEB9E69A9E500289C40D002049246E80ECB1F57A828DFDFD720000000000AA56EFC48D6E7FA6DB991D79E491EEB97E97E6939FFCA459B468914BE268996E8FB67CF9F29ED72C5EBCD80441E01231B7DC728B2BEBEAEA329FF8C427DC8C9A683D256B36D86003F3AD6F7DCBDD064DEBEB7770F45CE53FFCE10F57D997681D3F94BCF1F7BB5E41E20600B287C40D903DF6DC74A68DEDFC720000000000AA56EFC48D7E3B46BF69F3D4534F992F7FF9CB66E0C081AB244D36DD7453B7FC8A2BAE308F3CF2884BF06876CE473EF2115776F6D9679BE38F3FDE2564B4FEB5D75EDBB3ED871F7ED84C9A34A9E7B196CF9B37CF3DD7BF339AC973FFFDF79BF3CE3BCF9C78E289E6273FF9C92AA16D8F1A35CA2DBFF7DE7B0BF6BFD641E20600B287C40D903DB65EBF93CBE5D6F7CB0100000000A85ABD1337F3E7CF37679E79A67B7CE185179AB163C79A3BEFBCD33CF1C4136E668DCACF38E30CD3D6D6665E78E10597A0F9F5AF7F6D162C58E0968D1B37CE7CFFFBDF37C3860D3363C68C29D87E147ABD66D93CFBECB305CB2EBAE822F3B5AF7DCDFDB64EA9D0F2DFFEF6B705AFAD7590B80180EC21710364CBF0E1C3D7B5F57A895F0E000000004022EA9DB8217A0F123700903D246E806C0982605B5BAF67F9E500000000002482C44D6305891B00C81E123740B6D83A3DC4C6BD7E390000000000892071D35841E20600B287C40D902D41101C6BE34ABF1C00000000804490B869AC20710300D943E206C896300CCFB771865F0E00000000402248DC345690B80180EC217103648BADD337064130DC2F07000000002011246E1A2B48DC0040F690B801B2C5D6E9476CECE6970300000000900812378D15246E00207B48DC00D962EBF46B2D2D2D9BF9E500000000002482C44D6305891B00C81E256E0882C8560C1E3C784DBFAE03000000009088891327FE67F9F2E5050904A2FE61BF8745ADADAD5DFE7704000080C6D1D2D2B2865F06000000004062DADBDB1775767616241188FAC7ABAFBE7A736B6BEBE3FE770400000000000000009AC4A4499386B6B5B5BDDBD1D1B1989937FD13F673EF78E595576E6C6D6D7DCDC610FF3B0200000000000000004D44C902CDF4B0B142BFB142D43DF4B9EBF3276903000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000080C6F0FF01B7BB33941ACF507E0000000049454E44AE426082,1),('4326e19b-f221-11f1-af28-1ee69f65e88f',2,'source',NULL,0x3C3F786D6C2076657273696F6E3D22312E302220656E636F64696E673D225554462D38223F3E0A3C646566696E6974696F6E7320786D6C6E733D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4D4F44454C220A2020786D6C6E733A7873693D22687474703A2F2F7777772E77332E6F72672F323030312F584D4C536368656D612D696E7374616E6365220A2020786D6C6E733A666C6F7761626C653D22687474703A2F2F666C6F7761626C652E6F72672F62706D6E220A2020786D6C6E733A62706D6E64693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4449220A2020786D6C6E733A6F6D6764633D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4443220A2020786D6C6E733A6F6D6764693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4449220A20207461726765744E616D6573706163653D22687474703A2F2F747572696E67666163746F72792E636F6D2F6C65617665223E0A20203C70726F636573732069643D226C656176655F617070726F76616C22206E616D653D22E59198E5B7A5E8AFB7E58187E5AEA1E689B9E6B581E7A88B2220697345786563757461626C653D2274727565223E0A202020203C73746172744576656E742069643D2273746172744576656E743122206E616D653D22E59198E5B7A5E58F91E8B5B7222F3E0A202020203C757365725461736B2069643D226D616E61676572417070726F766522206E616D653D22E983A8E997A8E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746547726F7570733D22247B666C6F7741737369676E65652E63616E64696461746547726F7570734F66526F6C652827706D27297D2C247B666C6F7741737369676E65652E63616E64696461746547726F7570734F66526F6C652827737570657261646D696E27297D222F3E0A202020203C757365725461736B2069643D2268725265636F726422206E616D653D22E4BABAE4BA8BE5A487E6A1882220666C6F7761626C653A61737369676E65653D22247B666C6F7741737369676E65652E6669727374557365724F66526F6C652827737570657261646D696E27297D222F3E0A202020203C656E644576656E742069643D22656E644576656E743122206E616D653D22E7BB93E69D9F222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77312220736F757263655265663D2273746172744576656E743122207461726765745265663D226D616E61676572417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77322220736F757263655265663D226D616E61676572417070726F766522207461726765745265663D2268725265636F7264222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77332220736F757263655265663D2268725265636F726422207461726765745265663D22656E644576656E7431222F3E0A20203C2F70726F636573733E0A20203C62706D6E64693A42504D4E4469616772616D2069643D2242504D4E4469616772616D5F31223E0A202020203C62706D6E64693A42504D4E506C616E652069643D2242504D4E506C616E655F31222062706D6E456C656D656E743D226C656176655F617070726F76616C223E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2273746172744576656E74315F6469222062706D6E456C656D656E743D2273746172744576656E7431223E0A20202020202020203C6F6D6764633A426F756E647320783D223137322220793D22313032222077696474683D22333622206865696768743D223336222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226D616E61676572417070726F76655F6469222062706D6E456C656D656E743D226D616E61676572417070726F7665223E0A20202020202020203C6F6D6764633A426F756E647320783D223238302220793D223830222077696474683D2231323022206865696768743D223830222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2268725265636F72645F6469222062706D6E456C656D656E743D2268725265636F7264223E0A20202020202020203C6F6D6764633A426F756E647320783D223437302220793D223830222077696474683D2231323022206865696768743D223830222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E644576656E74315F6469222062706D6E456C656D656E743D22656E644576656E7431223E0A20202020202020203C6F6D6764633A426F756E647320783D223636302220793D22313032222077696474683D22333622206865696768743D223336222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77315F6469222062706D6E456C656D656E743D22666C6F7731223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223230382220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223238302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77325F6469222062706D6E456C656D656E743D22666C6F7732223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223430302220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223437302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77335F6469222062706D6E456C656D656E743D22666C6F7733223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223539302220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223636302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A202020203C2F62706D6E64693A42504D4E506C616E653E0A20203C2F62706D6E64693A42504D4E4469616772616D3E0A3C2F646566696E6974696F6E733E0A,NULL),('64a8cdaf-f222-11f1-af28-1ee69f65e88f',1,'leave_approval.bpmn20.xml','64a8cdae-f222-11f1-af28-1ee69f65e88f',0x3C3F786D6C2076657273696F6E3D22312E302220656E636F64696E673D225554462D38223F3E0A3C646566696E6974696F6E7320786D6C6E733D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4D4F44454C220A2020786D6C6E733A7873693D22687474703A2F2F7777772E77332E6F72672F323030312F584D4C536368656D612D696E7374616E6365220A2020786D6C6E733A666C6F7761626C653D22687474703A2F2F666C6F7761626C652E6F72672F62706D6E220A2020786D6C6E733A62706D6E64693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F42504D4E2F32303130303532342F4449220A2020786D6C6E733A6F6D6764633D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4443220A2020786D6C6E733A6F6D6764693D22687474703A2F2F7777772E6F6D672E6F72672F737065632F44442F32303130303532342F4449220A20207461726765744E616D6573706163653D22687474703A2F2F747572696E67666163746F72792E636F6D2F6C65617665223E0A20203C70726F636573732069643D226C656176655F617070726F76616C22206E616D653D22E59198E5B7A5E8AFB7E58187E5AEA1E689B9E6B581E7A88B2220697345786563757461626C653D2274727565223E0A202020203C73746172744576656E742069643D2273746172744576656E743122206E616D653D22E59198E5B7A5E58F91E8B5B7222F3E0A202020203C757365725461736B2069643D226D616E61676572417070726F766522206E616D653D22E983A8E997A8E7BB8FE79086E5AEA1E689B92220666C6F7761626C653A63616E64696461746547726F7570733D22247B666C6F7741737369676E65652E63616E64696461746547726F7570734F66526F6C652827706D27297D2C247B666C6F7741737369676E65652E63616E64696461746547726F7570734F66526F6C652827737570657261646D696E27297D222F3E0A202020203C757365725461736B2069643D2268725265636F726422206E616D653D22E4BABAE4BA8BE5A487E6A1882220666C6F7761626C653A61737369676E65653D22247B666C6F7741737369676E65652E6669727374557365724F66526F6C652827737570657261646D696E27297D222F3E0A202020203C656E644576656E742069643D22656E644576656E743122206E616D653D22E7BB93E69D9F222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77312220736F757263655265663D2273746172744576656E743122207461726765745265663D226D616E61676572417070726F7665222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77322220736F757263655265663D226D616E61676572417070726F766522207461726765745265663D2268725265636F7264222F3E0A202020203C73657175656E6365466C6F772069643D22666C6F77332220736F757263655265663D2268725265636F726422207461726765745265663D22656E644576656E7431222F3E0A20203C2F70726F636573733E0A20203C62706D6E64693A42504D4E4469616772616D2069643D2242504D4E4469616772616D5F31223E0A202020203C62706D6E64693A42504D4E506C616E652069643D2242504D4E506C616E655F31222062706D6E456C656D656E743D226C656176655F617070726F76616C223E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2273746172744576656E74315F6469222062706D6E456C656D656E743D2273746172744576656E7431223E0A20202020202020203C6F6D6764633A426F756E647320783D223137322220793D22313032222077696474683D22333622206865696768743D223336222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D226D616E61676572417070726F76655F6469222062706D6E456C656D656E743D226D616E61676572417070726F7665223E0A20202020202020203C6F6D6764633A426F756E647320783D223238302220793D223830222077696474683D2231323022206865696768743D223830222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D2268725265636F72645F6469222062706D6E456C656D656E743D2268725265636F7264223E0A20202020202020203C6F6D6764633A426F756E647320783D223437302220793D223830222077696474683D2231323022206865696768743D223830222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E53686170652069643D22656E644576656E74315F6469222062706D6E456C656D656E743D22656E644576656E7431223E0A20202020202020203C6F6D6764633A426F756E647320783D223636302220793D22313032222077696474683D22333622206865696768743D223336222F3E0A2020202020203C2F62706D6E64693A42504D4E53686170653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77315F6469222062706D6E456C656D656E743D22666C6F7731223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223230382220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223238302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77325F6469222062706D6E456C656D656E743D22666C6F7732223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223430302220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223437302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A2020202020203C62706D6E64693A42504D4E456467652069643D22666C6F77335F6469222062706D6E456C656D656E743D22666C6F7733223E0A20202020202020203C6F6D6764693A776179706F696E7420783D223539302220793D22313230222F3E3C6F6D6764693A776179706F696E7420783D223636302220793D22313230222F3E0A2020202020203C2F62706D6E64693A42504D4E456467653E0A202020203C2F62706D6E64693A42504D4E506C616E653E0A20203C2F62706D6E64693A42504D4E4469616772616D3E0A3C2F646566696E6974696F6E733E0A,0),('6513eb90-f222-11f1-af28-1ee69f65e88f',1,'leave_approval.leave_approval.png','64a8cdae-f222-11f1-af28-1ee69f65e88f',0x89504E470D0A1A0A0000000D49484452000002C2000000AA0806000000A72A29C7000019AC49444154785EEDDD097454D51DC7719756ED2A6E6D4F5BDC6A5BBB9CEE9BDA8A6BDD5A97164C0201630302D596D2B2A8A026C051518F8745055B5B158A0B1C691BD45A3588B1C85E14458BC8BE440218084A48A9DCDEDF352F7DDC7984C79299C9CDF773CEFF9099F766E685FCDFBCDFDCB9F3E68003000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000F63363CC214B972E9D3863C68CFF5456569A679E79866AE565FF8E3BAAAAAAD64E9D3AF512FFEF8DF7D1F7E1157D0F00D863360C4CB2070FB36EDD3A535F5F6F1A1A1AA8565EFA3BEAEF396DDAB4CD36205CE4FFCD41DF8758F43D00608F69444C070FFFA042B5FEAAAEAEDE6003C16CFF6F0EFA3EE4A2EF0100A9E96D6146C4C22CFD5D6D20D8E6FFCD41DF875CF43D002035CDADF30F245438A5BFAFFF37077D1F7AD1F7008054D206827736559BA573EE370B9F1DE24A3FEB3A7F3D2ABF8A40908CBE0FBBE87B00402A6902C196DA35E6D57FDC605E7EA2FF4EA5EBB4CC5F9FCA9F221024A3EFC32EFA1E00904A9A40B06A61454618886AF5C22919EB53F953048264F47DD845DF0300524913085E7F6E784610884ACBFCF5A9FC29024132FA3EECA2EF0100A9A40904AF3E53961104A2D2327F7D2A7F8A40908CBE0FBBE87B00402A0482B08B40908CBE0FBBE87B00402A6902813E2DEF0781A8B4CC5F9FCA9F221024A3EFC32EFA1E00904A9A40B078FA5D1941202A2DF3D7A7F2A70804C9E8FBB08BBE0700A49226106C5CB3C0BCFAF44D196140D76999BF3E953F45204846DF875DF43D002095348140B56CEEB88C40A0EBFCF5A8FC2A024132FA3EECA2EF0100A9A40A04DBB699C52F8EC90804BA4ECB32D6A7F2A60804C9E8FBB08BBE0700A4B2BB40A06FD07A63FAE88C30109596F12D5BF95B048264F47DD845DF030052D96520D8B6CD542F9E6A5E79EAFA8C10E097D6D1BA8C92E55F110892D1F761177D0F0048252910EC6E346C57C52859FE158120197D1F76D1F70080549202419AD1B05D956EEBDF1F95BB221024A3EFC32EFA1E00904A5220F00FF27B5AFEFD51B92B024132FA3EECA2EF0100A92405022A9C221024A3EFC32EFA7EFF28292969575858D8B1A0A06094FDB7D2D6325B5B6D99C67F75B9B2717947ADEFDF0780DDD8BC79F39115151543EEBAEBAE97CBCBCB370C1C38B0BE77EFDE3BB4A3F5EAD56B7BBF7EFDEA060D1AB472C8902153FAF7EF7FBEBDC981FE7D60EF1108C22E024132FA3EECA2EFF74D5151D1B9F6183CD9564363E84D5B5A7FB26EEFDF2700CFAC59B37A8D1831624DCF9E3D8D0DBF66D2A44966DEBC7966C9922566E3C68D46F4AF2EEB7A2D1F3060C08ED2D2D2061B88FFD1B973E713FDFBC49E2310845D048264F47DD845DFEF1D1B604FB141766642C0DD9B9AA9FBF31F0368F3162C5870E13DF7DCB3F6AAABAE328F3DF69859BF7EBD0BBD69697DDDCE06E2FFF4EDDB77A2DDD18EF61F03E91108C22E024132FA3EECA2EFF74C4949C96105050577DBF0EADE8D8DD76F7EF31B3361C2846607AAB45CEBF9B7D5FDE97E75FFFE63026D8EDD6F0E7EF2C9272B14801F7CF041B365CB969D13EE1ED2ED753F7607DB5A5C5C7CA9FF784887401076110892D1F761177D9F9E0DABED8B8A8A5E8E07D8CE9D3B9B7BEFBDD7AC5EBDDA3FF4364BEBEB76BABD17885FD2E3F88F0DB41976FF68377EFCF837AEBEFA6AB374E9527FDFD927BA3F1BAEEB4B4B4BCBFDC7C5EE1108C22E024132FA3EECA2EFD3B101F8645B6BE2A175F8F0E166D5AA55FEA1768FE8F6BA1F2F0CAFD2E3F9DB0004CFEE13ED468D1A553B78F060535B5BEBEF2FFB85EE77E0C0815BBB75EB36CE7F7C348F401076110892D1F761177DBF7B8D23C14D2158A3B8151515FEE1759FE8FEBCD1E1558C0CA34DB1FBC1C1E3C78F5FAC10AC27A796A4FBEFD7AFDFA62E5DBA0CF2B703BB462008BB0804C9E8FBB08BBE6F9EE6ECC6A7435C79E59566FEFCF9FE6175BFD0FDEAFE6361F825E60CA3CDD09CE06BAEB9A6C546827D7A9CEEDDBBD7D91DED627F5B908C401076110892D1F761177DDFBCC60FC6358D04B754088EE8FEE323C37A7C7F9B80E0D8C6BF481F8CDBDF738277478F575C5C5CDBA953A763FC6D42260241D845204846DF875DF4FDAE359E22EDBD28944E9932C53F8CB6083D4E6C54F83D4EAD86E0E914693AAB432E8C193366ADDDD146FADB844C0482B08B40908CBE0FBBE8FB5D2B8C9D27581F68CB26EF037433FD6D0382A12FCBD068705D5D9DBF1F64851EB76BD7AE9BF9D28DDD2310845D048264F47DD845DF27BBFCF2CBCF8982A8A62AECEBD921F6941E2F3E4542DBE36F2310047D63DCE4C993FD7D20ABC68D1BB7C4EE68F7FADB869D1108C22E024132FA3EECA2EF9315BEFFB5C92E84EA7CBFB9A0C78D8D0A4FF6B71168F5EAEAEA8EEAD5AB97A9A9A9F1FB3FABECE3FFD7BEF25C5756567690BF8DF83F0241D845204846DF875DF47D267B3C3CC206CF862884667B3438A2C78D05E1066D97BFAD40ABF6F8E38F970F1C38D0EFFD9CE8DEBDFB72BBA39DEA6F635B607FEFE76C9DE15FEF2310845D6D2D10D0F7948ABECF6497778C02A8BE0E3997BCAF63EEE86F2BD0AA8D1E3DFA95499326F97D9F1363C78ED5D73ADEEA6F635B107B9269F60992401076B5C14040DF53F47D027BFDE868BD3FFFF9CFFEE132ABF4F8B16D1EED6F2BD0AA9597976F98376F9EDFF739515555B5A0A0A0A0C2DFC6B620F624D3EC13248120EC6AC38180BE6FC345DF67F67D5151D1D468F9DCB973FDC36556E9F1A36DD176C5B71368F5060C18509FED7307EFCAA2458B3435628EBF8D6D41C21363E213248120EC2210D0F76DB1E8FBCCBEB7FFAE8CAECFF5315A8F1FDBC695DEAF03B46EBD7AF5DAF1F6DB6FFB7D9F131B376EDC6277B235FE36B605094F887EB927480241D84520C828FABE0D147D9F51EAFB77A3CBB93E46EBF1A36D292A2AAAF37F1FA055EBDAB5ABD9BE7DBBDFF73961B7435FB7EC3F2150B1CA452058B972A5F9C31FFE60D6AF5FEF2EDB172C66DDBA75EE4C236BD6AC315BB66CC9B8CD2BAFBC62468C186156AF5E9DB12CAA7FFDEB5F66DBB66D19D7EFAF9A3E7DBA19397264C6F551BDFEFAEBE62F7FF98BFB59DBA26DD5F6CC9A35CBFD7EFEFAD928FFEF4DBD5FB9E8FBBD29F5CDF3CF3F6F366CD890B1CCAF37DE78C3ED230A19FEB2782D59B2C494959599575F7D35635952FDFBDFFF3643860C31D5D5D519CBF2B5FCBF37B573E5FA18ADC78F6DCF7FFD1C01B46A3D7BF6DC9EEB579B111BB4DE2C6444D8AFE70A73F416F19B6FBE691E7BEC3173DB6DB769B4C6DC73CF3DE6E1871F365DBA747197A3BAE69A6BDCFAF150AB0F606A990266745D7CB902C361871DE60EF0BADCA14307F3831FFCC0D5B7BEF5ADA6EBFBF5EB674E3EF964F3E52F7FD99C70C209E64B5FFA92F9F8C73F6E0E3FFCF0A6FAC8473E625E7CF1453363C60CB72D7DFAF471A5DB691B747AC0E83A2DD7BABAEF3163C69876EDDAB99F8F3BEE3873F3CD37BB9F0F39E410F3D0430F65FC7F64A31819CB7DDFEF4B3DFEF8E3AEE7F462CA5F76F7DD779B8B2EBAC85C76D965AE4E39E514B7EE85175ED874DDC5175F6CFEF4A73F35DD4621F82B5FF98A5BEFDC73CF75EBFCF4A73FDDE905DE6BAFBD664E3BED3473C61967B8FAFAD7BFEED6FFFEF7BFDF74DD0F7FF8433367CE9C8C6DCA97A2EF33FB5E23AFD1F5B93E4633228CA0FDEE77BFABCBF5FCA3887D429F5BC81CE18C27C4B86C0682279E78C21C7BECB1E6C8238F34679E79A639E288235C10EDD4A993F9D18F7E649E7CF24977C0BDFFFEFBCDD6AD5BCDC1071FEC42EA51471D653EFAD18FBA650A9ABAACEB0F3AE820B379F36677DFBFFAD5AFDCB2AAAA2A535B5BEB46B06EBAE9267D7391BBDDD5575FEDD69B3A75AA292D2D75B7D789DDBFF18D6FB8FF1F6DC3E73FFF791708B4FEECD9B35D483FF0C003DDFAAA4B2EB9C41C73CC31A6A0A0A0E93A6D833E01AD51BB2BAFBCD26DE7A38F3E6ABEF8C52F9ADB6FBFDD3DE6873FFC61A32F9879E18517CC82050B32FE5F5AB20804B9EFFB7D29BD736237D73CFBECB319CBF43BA8E71450F5824FFB92D6D50B3F5DD6F5EAD1CACA4AF72ECCA04183DCBEF3A94F7DCA7CFAD39F762FE4F482EDE8A38F3613264C68BADF9933679A0F7DE843C63E97BB7D482FE44E3DF554535E5EEEEAFAEBAF37871E7A68E236E54BD1F7997D5FC81C61203B060F1EBC2A5FCE1A619FA82B396B44E613625CB603C1D8B1635D00D6B4018DE0FEF5AF7F35BFFCE52FCDF9E79FEFC2EAD7BEF6B5A6915E05E1D1A347BB9F1F79E4117790D7A78D7559A3C9BA5C5F5FAF6F117481F5820B2E70015707EF77DE79C73D962E7FEC631F73215CB7DBB469931BB955A0D528F2F7BEF73D1704745907FFCF7DEE73EE7E35DAF5EEBBEF9A010306B8D07EF6D9679BEF7EF7BB6E9946CB74F9ACB3CE32D75E7BAD9BCAA1DFE3E73FFFB90BBD0AD30AC2BA6F850D5D575C5C6C3EF8C10F36FD3ED9AA361C08F2AAEFF7B6FAF7EFEF7AEE8F7FFC63C632D5B061C3DCBB18FA9D3552AB7535CAABCBEAFBE1C387BBF5B49FE88599467BD5FFEA45ADABD2FEA2A01CDDE79429538C4697A311E6134F3CD19C7EFAE92E44EBB2FA5FCBFEF6B7BF656C4FBE147D9F89B346005952565636255FCE236C0F12FA3AC9B67A1EE15D3E21C6653310684AC437BFF94D173835127B40E341357ABB55A3A90A9ED1FAF120AC798A7A8B77EDDAB5EE723C082B786A345897F5B6AF467D35E2A5D1DADEBD7BBBB771B54C415BC1413FAB147A156E356D42A365FA5923B65A16BDEDDBB3674F73FCF1C71B7D494CB76EDDDC3205775DD6F59A26116DEFEF7FFF7B1716162F5EEC82B002849EE81584A3C7F7FF4F5ABADA6020C8BBBEDF97D2D406BBB9A663C78E19CB540AB59ADAA0772B346AAB75CF3BEF3C7759D7EB45A2D6D3BB2C1A21D6BEA7178D9A52A1E7694DA3D06D749DF687F80B358DFC2A30EB45A2A6517CE0031F70FDDC92F3F0F757D1F7990A398F30901D36209C67C3CC0EBFF173607BE7CE9D1714B6D16F964B2B9B814023B40A93575C714553D9BF911B0D5629D06A94586F9B69FD7810F62B1E8475F9965B6E7107F9F9F3E7BB11DA4B2FBDD48D02EB4346FA509E966BA44B1F2852E8D5A8B4E6002B98EB7EFCD232DDAF82EE673EF319F38B5FFCA22934E8C95B9715B6A320ACC78DE63A2B04FB5323BA77EF9EF13B64A3DA5A20482B9B7DBFB7A539F59A82A0690E9A9EA00F92FAEB689EFB0109FD1B9582B4D6FBFBDFFFEEA64CE8BA6F7FFBDBEEDD8BA874FFBA5EEF60686A91F63F4D15D2BB1E9A46A1651D3A74709715863FF9C94FBA916A7F5BF2A9E8FB4C8579F4CD727DFAF4D9110BC27CB31CC252565676903DE837E80C00B9B47AF5EAE97607ABD6F6F8DB88FFCB7620D05BACD187D8541A018EA64628D4EAC01B05C8B44158F36F35FAAB1165CD41EEDBB7AF1BE1D2F2782958E8B60F3CF0801BE5D2D4077DF84E7322355AAB0F05E9677DF84D67B2D0BA0ABA9FFDEC67DDBF3FFBD9CFDCFD689A43FC7AADD7A3470FB74CA1F79FFFFC674610D636E662248D40902CDB7DBF37A53E53F0D4BB14FA00A7E6C1C797DF77DF7D6E1DCD13566924D8FE6AEE05995EA8698457EF5A68D458EB6BAEB096EB5D8EE8DD0DADA7CBFA399AF3AB694BBADFDFFEF6B7EEC569F42E8ADECE566FABE73525282998E74BD1F7993A77EE7C843D2636440174D5AA55FE61332BF4B8B110DCA0EDF2B71568F5FAF7EFFF0F1DF87369E8D0A10FD99DEC5E7FDBB0B36C07028DC4EA2D5B4D2DF8EA57BFEA3ECC1605612DD75BB63A48EBE7B441581F54D3DBC23A759FA639E880AD11B0681D9DA942A3C39A1FACDBEA6D62050C7D5048DBA090A11137ADAB9F352A1D7D784807FD934E3AC9DDAF3E78A475F421225D56D08882B0A66EDC71C71D6E6A842E270561058A1B6EB821E37769C9221024CB76DFEF69E9547D7A7117ED0BEA1BED0F1515154DEB682A8EC284D651FDF8C73F76FDA90F73EAB2FAB37DFBF64D4178DAB4696EB93E981ACD77D77EA317A7FA59538AB45E7CFA5073A5A94EFE76E74BD1F7C96CBF68BAA0EB1B7D583817F4B8B1203CD9DF462008F615DE893634FCA7AEAECEDF07B2A2B6B676B6DDC16AB41DFEB66167D90E040AC29A1FA69F35EAA483B682B0E6F12A706A4EA2E6266A79DA20ACD268EFD34F3FEDA640E893F65A47D31BB44EFCFCA73AC86BE458C1F7AAABAE7201594159DBA2D3A3E9E7891327364DCF50F855B855C888DE425670D0655D1F9FF210CD11D6CF0AC21AA5D3E345415823D50AFEFEEFD29245204896EDBEDF93D20B39BD63A12908D179B3F5224EF3EAD54BF130AC0F7A1E901052A3D25CE168DD28085F77DD75EE439CFA592FEA3455483F4741F8ADB7DE32CB962D731F50FDC4273EE15E186AB9A61EE95D138D2C6BFFC8D5B9B1D3147D9FCC3EFF9C1385504D4BCBF6A8B01EAFA8A8A8695A84B6C7DF462018F6A03FF1C1071FF4F783ACB08FFDA8DDC946FADB844CD90E040AC29AF7A830AA515905438DAA2A582A34EAAD581D60358D40D31BFC2FB0D0DBC1E79C738E0BADFAB4BCAED3F48A031A0FFC3A706B74591F2ED2591D749DC280E642EABCABAA1B6FBCD17D4A5E1FBE5310D713B20EF00AB1D113F4D0A143DD7DEB94675140D0CFBA3F85045DD6FF5D740E61FDAB11690513858CE84349F649DFFDAEDA668D402B74F8FF272D59048264D9EEFBB4A517717A91A6201C9D2125AAE5CB97BB178B1A29BEF3CE3BDD753A2FB042E9A851A3DCF41EFBABB92F9F59B162859B02A41767D1EDD5C75AAED3AC7DE10B5F703FEB5F9D535B3F47FF273A43C577BEF31D779DF6A3E81CDE9A36A4EBF502552F06F582D1DFFE7C29FA7ED7ECF3DBCCE8794E6715C9263D5E6C3478A6BF6D40503A75EA744C4949C9D66C9FAFD01E3C3425A2468FEF6F1332653B10E8AC0E7A4BF5B9E79E7373197556078D082B08C7D7D308984ED1143FBFA9EAA5975E72A3B49A93ABF3FCEABA975F7ED98DB82A28E8B246BE349F521F08894AE174FCF8F13BDD97CEF7FBEB5FFF7AA7F5A2751598FD6DD7FD2A2CEB1454FE3285077D7049BFCFE0C183CDADB7DEDA342759BFAFA67C683EA64644FCDBB66411089265BBEFD3D6C2850BCD4F7EF21377E6117F994A2F12F5E251DF6218BF5E675FD1FC7ADDD6BF4D541AC9D574097DB98BBE01312A8DFCEAFA688EB0CE34A17D33FA128FA79E7ACADDB73E74AA17A87AD7441FC2D3F423FF31F2A5E8FB5DB32FCE4FB1C7C8F7A240AA0F1167831E271682DFD376F8DB0604A7B8B8F8D29E3D7BD6EB0B0EB2A1A6A6E679BB83ADB075B1BF2D4896AF8180DA3F45204846DF875DF47DF30A0A0AEE8E42A9A648E8AC372D49F71F9F12A1C7F7B7090856696969F9C08103B7EAC9A9256DDBB6ED35BB43CFB13BDB75FE3660D7080461178120197D1F76D1F7CD2B292939CC06D297A260AACF33B45418D6FDDAC76B1A81D6E3EAF1FD6D0282D6AD5BB771FDFAF5DBD45223C3353535D31482ED0E769FFFD8681E8120EC221024A3EFC32EFA7EF7ECF1B2BDAD55F191617D10737FD2FDC547821B1FAFBDBF2D409BD0A54B9741A5A5A575FB7BCE70E39CE0958C04EF1D0241D845204846DF875DF47D3AF6B879723C0CABF481B67D3D9B846EEF7D30CE85603D9EBF0D409B6277848B8B8B8B6BC78C19B356DFFEB52F366DDA34ABF1EC1035BA5FFFB1900E8120EC221024A3EFC32EFA3E3D8DD016C6A649A8343AACF3FDEAF47D7B42EBEB76DE28B09B0EA1C7F11F1B6893EC0E72B4DD214676EDDA75F3030F3CB064FDFAF5DBFD9DA919DBD7AC5933BDBCBCDC9D1942F7A3FBF31F03E91108C22E024132FA3EECA2EFF78CE6EC367E80CE0FB0EE4C3A3A7BCFBC79F3DCE9FAF4AD9BA27F7559D76BB9F7B5C951EDD0FD32271848A02FBBB03BC9BD36C8D6F4E8D163C5D8B163E75755552D58B468D1CA0D1B36BC63F7B32D3535354B172E5C38D73EA93D336CD8B0C9F6360BEC6DDED2EDF8B28CFD83401076110892D1F761177DBF771A4FADD6749EE17DAC999C220D48E7C0CB2FBFFC34BBC3DC625F3956D89D47DF0A17CD59D2BFB375BD966B3DADEFDF01F61E8120EC221024A3EFC32EFA7EDFD8E3EDB985EF7F1D734342C06DAEB4FE64DDDEBF4F00C84B0482B08B40908CBE0FBBE8FBFDA3A4A4A49D0DB61D0B0A0A46D97F2B6D2DB3B5B531F4EA5F5DAE6C5CDE51EBFBF70100798D401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F004885401076110892D1F761177D0F0048A5B2B272477D7D7DC681846AFD65FFAE6B6D20D8E6FFCD41DF875CF43D0020B5AAAAAAB5EBD6ADCB389850ADBF56AC58F1880D04B3FDBF39E8FB908BBE0700A43675EAD44BA64D9BB6B9BABA7A0323646194FD3B562F5FBEFC211B0656DABAC8FF9B83BE0FB1E87B00C05ED141432328B61A34B78E6AF5A5BFA3FE9E848166E8FFA7F1FF89BE0FA3E87B000000000000000000000000000000000000000000000000000000000000000000000000002DEF7FD0E307A33A0A8C3C0000000049454E44AE426082,1);
/*!40000 ALTER TABLE `act_ge_bytearray` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ge_property`
--

DROP TABLE IF EXISTS `act_ge_property`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ge_property` (
  `NAME_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `VALUE_` varchar(300) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REV_` int DEFAULT NULL,
  PRIMARY KEY (`NAME_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ge_property`
--

LOCK TABLES `act_ge_property` WRITE;
/*!40000 ALTER TABLE `act_ge_property` DISABLE KEYS */;
INSERT INTO `act_ge_property` VALUES ('cfg.execution-related-entities-count','true',1),('cfg.task-related-entities-count','true',1),('common.schema.version','7.2.0.2',1),('eventregistry.schema.version','7.2.0.2',1),('next.dbid','1',1),('schema.history','create(7.2.0.2)',1),('schema.version','7.2.0.2',1);
/*!40000 ALTER TABLE `act_ge_property` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_actinst`
--

DROP TABLE IF EXISTS `act_hi_actinst`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_actinst` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT '1',
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CALL_PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `ASSIGNEE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `COMPLETED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_TIME_` datetime(3) NOT NULL,
  `END_TIME_` datetime(3) DEFAULT NULL,
  `TRANSACTION_ORDER_` int DEFAULT NULL,
  `DURATION_` bigint DEFAULT NULL,
  `DELETE_REASON_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_ACT_INST_START` (`START_TIME_`),
  KEY `ACT_IDX_HI_ACT_INST_END` (`END_TIME_`),
  KEY `ACT_IDX_HI_ACT_INST_PROCINST` (`PROC_INST_ID_`,`ACT_ID_`),
  KEY `ACT_IDX_HI_ACT_INST_EXEC` (`EXECUTION_ID_`,`ACT_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_actinst`
--

LOCK TABLES `act_hi_actinst` WRITE;
/*!40000 ALTER TABLE `act_hi_actinst` DISABLE KEYS */;
INSERT INTO `act_hi_actinst` VALUES ('353998f6-f43f-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4d578dd-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:12:53.828','2026-12-10 10:13:06.473',1,12645,NULL,'000000'),('353998f7-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','353998f5-f43f-11f1-9756-826fb3d69a51','fTimeout',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:12:53.828','2026-12-10 10:12:53.828',2,0,NULL,'000000'),('353998f8-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','353998f5-f43f-11f1-9756-826fb3d69a51','timeoutRemind',NULL,NULL,'超时自动提醒','serviceTask',NULL,NULL,'2026-12-10 10:12:53.828','2026-12-10 10:12:53.839',3,11,NULL,'000000'),('353b46aa-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','353998f5-f43f-11f1-9756-826fb3d69a51','fTimeoutEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:12:53.839','2026-12-10 10:12:53.839',4,0,NULL,'000000'),('353b46ab-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','353998f5-f43f-11f1-9756-826fb3d69a51','remindEnd',NULL,NULL,'提醒结束','endEvent',NULL,NULL,'2026-12-10 10:12:53.839','2026-12-10 10:12:53.839',5,0,NULL,'000000'),('3cc31250-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:13:06.473','2026-12-10 10:13:06.473',1,0,NULL,'000000'),('3cc33961-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:13:06.474','2026-12-10 10:13:06.475',2,1,NULL,'000000'),('3cc36072-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','flowSmall',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:13:06.475','2026-12-10 10:13:06.475',3,0,NULL,'000000'),('3cc38783-f43f-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','financeRecord','3cc38784-f43f-11f1-9756-826fb3d69a51',NULL,'财务备案','userTask','6','6','2026-12-10 10:13:06.476','2026-12-10 10:13:06.572',4,96,NULL,'000000'),('3cd22d8e-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','fSmallEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:13:06.572','2026-12-10 10:13:06.572',1,0,NULL,'000000'),('3cd22d8f-f43f-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','endSmall',NULL,NULL,'结束(备案完成)','endEvent',NULL,NULL,'2026-12-10 10:13:06.572','2026-12-10 10:13:06.572',2,0,NULL,'000000'),('3f331ccb-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.071',1,5,NULL,'000000'),('3f34ca7c-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:01.077','2026-12-10 10:06:01.077',2,0,NULL,'000000'),('3f34ca7d-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','submitApply','3f36511e-f43e-11f1-a19c-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:06:01.077','2026-12-10 10:06:01.246',3,169,NULL,'000000'),('3f4e9413-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:01.246','2026-12-10 10:06:01.246',1,0,NULL,'000000'),('3f4e9414-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','deptApprove','3f4f0947-f43e-11f1-a19c-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:06:01.246','2026-12-10 10:06:01.614',2,368,NULL,'000000'),('3f4f0946-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f4f0945-f43e-11f1-a19c-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:06:01.249','2026-12-10 10:06:01.613',3,364,NULL,'000000'),('3f86e231-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:01.615','2026-12-10 10:06:01.615',1,0,NULL,'000000'),('3f86e232-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:06:01.615','2026-12-10 10:06:01.629',2,14,NULL,'000000'),('3f890513-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','flowSmall',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:01.629','2026-12-10 10:06:01.629',3,0,NULL,'000000'),('3f892c24-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','financeRecord','3f892c25-f43e-11f1-a19c-826fb3d69a51',NULL,'财务备案','userTask','6','6','2026-12-10 10:06:01.630','2026-12-10 10:06:01.895',4,265,NULL,'000000'),('3fb19bbf-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','fSmallEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:01.895','2026-12-10 10:06:01.895',1,0,NULL,'000000'),('3fb19bc0-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51','endSmall',NULL,NULL,'结束(备案完成)','endEvent',NULL,NULL,'2026-12-10 10:06:01.895','2026-12-10 10:06:01.897',2,2,NULL,'000000'),('4f6f264b-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303',1,0,NULL,'000000'),('4f6f264c-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303',2,0,NULL,'000000'),('4f6f264d-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','submitApply','4f6f4d5e-f43e-11f1-a19c-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:06:28.303','2026-12-10 10:06:28.353',3,50,NULL,'000000'),('4f76c773-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.353','2026-12-10 10:06:28.353',1,0,NULL,'000000'),('4f76ee84-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','deptApprove','4f76ee87-f43e-11f1-a19c-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:06:28.354','2026-12-10 10:06:28.456',2,102,NULL,'000000'),('4f76ee86-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f76ee85-f43e-11f1-a19c-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:06:28.354','2026-12-10 10:06:28.455',3,101,NULL,'000000'),('4f867ef1-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.456','2026-12-10 10:06:28.456',1,0,NULL,'000000'),('4f867ef2-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:06:28.457','2026-12-10 10:06:28.458',2,1,NULL,'000000'),('4f86cd13-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','flowMid',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.458','2026-12-10 10:06:28.458',3,0,NULL,'000000'),('4f86cd14-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51','financeManager','4f86f425-f43e-11f1-a19c-826fb3d69a51',NULL,'财务经理审批','userTask','5','5','2026-12-10 10:06:28.458','2026-12-10 10:06:28.593',4,135,'Change activity to deptApprove','000000'),('4f9c50ec-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','deptApprove','4f9c50ef-f43e-11f1-a19c-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:06:28.599','2026-12-10 10:06:28.727',1,128,NULL,'000000'),('4f9c50ee-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c50ed-f43e-11f1-a19c-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:06:28.599','2026-12-10 10:06:28.726',2,127,NULL,'000000'),('4fafd8f8-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.727','2026-12-10 10:06:28.727',1,0,NULL,'000000'),('4fb00009-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:06:28.728','2026-12-10 10:06:28.730',2,2,NULL,'000000'),('4fb04e2a-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','flowMid',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.730','2026-12-10 10:06:28.730',3,0,NULL,'000000'),('4fb04e2b-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','financeManager','4fb04e2c-f43e-11f1-a19c-826fb3d69a51',NULL,'财务经理审批','userTask','5','5','2026-12-10 10:06:28.730','2026-12-10 10:06:28.799',4,69,NULL,'000000'),('4fbad582-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','fMidExec',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.799','2026-12-10 10:06:28.799',1,0,NULL,'000000'),('4fbafc93-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','purchaseExec','4fbafc94-f43e-11f1-a19c-826fb3d69a51',NULL,'采购执行','userTask','9','9','2026-12-10 10:06:28.800','2026-12-10 10:06:28.871',2,71,NULL,'000000'),('4fc5d20b-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','fExecEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:06:28.871','2026-12-10 10:06:28.871',1,0,NULL,'000000'),('4fc5d20c-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51','endMain',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-10 10:06:28.871','2026-12-10 10:06:28.871',2,0,NULL,'000000'),('789b01b7-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:07:37.377','2026-12-10 10:07:37.377',1,0,NULL,'000000'),('789b01b8-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.377','2026-12-10 10:07:37.377',2,0,NULL,'000000'),('789b01b9-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','submitApply','789b01ba-f43e-11f1-a19c-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:07:37.377','2026-12-10 10:07:37.411',3,34,NULL,'000000'),('78a031df-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.411','2026-12-10 10:07:37.411',1,0,NULL,'000000'),('78a058f0-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','deptApprove','78a058f3-f43e-11f1-a19c-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:07:37.412','2026-12-10 10:07:37.499',2,87,NULL,'000000'),('78a058f2-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78a058f1-f43e-11f1-a19c-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:07:37.412','2026-12-10 10:07:37.498',3,86,NULL,'000000'),('78ad9f6d-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.499','2026-12-10 10:07:37.499',1,0,NULL,'000000'),('78ad9f6e-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:07:37.499','2026-12-10 10:07:37.501',2,2,NULL,'000000'),('78aded8f-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','flowLarge',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.501','2026-12-10 10:07:37.501',3,0,NULL,'000000'),('78ae14a0-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','fork',NULL,NULL,'并行审批','parallelGateway',NULL,NULL,'2026-12-10 10:07:37.502','2026-12-10 10:07:37.502',4,0,NULL,'000000'),('78ae3bb2-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51','forkCountersign',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.503','2026-12-10 10:07:37.503',5,0,NULL,'000000'),('78ae3bb3-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','forkLegal',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:37.503','2026-12-10 10:07:37.503',6,0,NULL,'000000'),('78b1700c-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','legalReview','78b1971d-f43e-11f1-a19c-826fb3d69a51',NULL,'法务审查','userTask','8','8','2026-12-10 10:07:37.524','2026-12-10 10:07:52.989',7,15465,NULL,'000000'),('78b2cfa1-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe968-f43e-11f1-a19c-826fb3d69a51','financeCountersign','78b2f6b2-f43e-11f1-a19c-826fb3d69a51',NULL,'财务会签','userTask','6','6','2026-12-10 10:07:37.533','2026-12-10 10:07:52.917',8,15384,NULL,'000000'),('78b2f6b6-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe969-f43e-11f1-a19c-826fb3d69a51','financeCountersign','78b2f6b7-f43e-11f1-a19c-826fb3d69a51',NULL,'财务会签','userTask','7','7','2026-12-10 10:07:37.534','2026-12-10 10:07:52.850',9,15316,'Delete MI execution','000000'),('81df238f-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','81df238e-f43e-11f1-a19c-826fb3d69a51','countersignJoin',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:52.923','2026-12-10 10:07:52.923',1,0,NULL,'000000'),('81df2390-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','81df238e-f43e-11f1-a19c-826fb3d69a51','join',NULL,NULL,'会签汇总','parallelGateway',NULL,NULL,'2026-12-10 10:07:52.923','2026-12-10 10:07:52.924',2,1,NULL,'000000'),('81e935b5-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','legalJoin',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:52.989','2026-12-10 10:07:52.989',1,0,NULL,'000000'),('81e935b6-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','join',NULL,NULL,'会签汇总','parallelGateway',NULL,NULL,'2026-12-10 10:07:52.989','2026-12-10 10:07:52.990',2,1,NULL,'000000'),('81e95cc7-f43e-11f1-a19c-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','joinGm',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:07:52.990','2026-12-10 10:07:52.990',3,0,NULL,'000000'),('81e95cc8-f43e-11f1-a19c-826fb3d69a51',4,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','gmApprove','81e95cc9-f43e-11f1-a19c-826fb3d69a51',NULL,'总经理审批','userTask','8','8','2026-12-10 10:07:52.990','2026-12-10 10:09:10.458',4,77468,NULL,'000000'),('8fef7296-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284',1,0,NULL,'000000'),('8fef7297-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284',2,0,NULL,'000000'),('8fef7298-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','managerApprove','8fefe7c9-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask',NULL,NULL,'2026-12-07 17:42:48.284',NULL,3,NULL,NULL,'000000'),('904f1ed3-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911',1,0,NULL,'000000'),('904f1ed4-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911',2,0,NULL,'000000'),('904f1ed5-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','managerApprove','904f45e6-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask',NULL,NULL,'2026-12-07 17:42:48.911',NULL,3,NULL,NULL,'000000'),('90c2a130-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:49.668','2026-12-07 17:42:49.669',1,1,NULL,'000000'),('90c2c841-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:49.669','2026-12-07 17:42:49.669',2,0,NULL,'000000'),('90c2c842-f222-11f1-af28-1ee69f65e88f',3,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','managerApprove','90c2c843-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask','1','1','2026-12-07 17:42:49.669','2026-12-07 17:42:53.589',3,3920,NULL,'000000'),('9164868d-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:50.729','2026-12-07 17:42:50.731',1,2,NULL,'000000'),('9164fbbe-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:50.732','2026-12-07 17:42:50.732',2,0,NULL,'000000'),('9164fbbf-f222-11f1-af28-1ee69f65e88f',3,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','managerApprove','9164fbc0-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask','1','1','2026-12-07 17:42:50.732','2026-12-07 17:42:57.316',3,6584,NULL,'000000'),('9318ec58-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','flow2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:53.589','2026-12-07 17:42:53.589',1,0,NULL,'000000'),('9319fdc9-f222-11f1-af28-1ee69f65e88f',2,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','hrRecord','931a24da-f222-11f1-af28-1ee69f65e88f',NULL,'人事备案','userTask','1','1','2026-12-07 17:42:53.596','2026-12-07 17:42:55.200',2,1604,NULL,'000000'),('940ebe0d-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','flow3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:55.201','2026-12-07 17:42:55.201',1,0,NULL,'000000'),('9412678e-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f','endEvent1',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-07 17:42:55.224','2026-12-07 17:42:55.243',2,19,NULL,'000000'),('95519e54-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','flow2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:57.316','2026-12-07 17:42:57.316',1,0,NULL,'000000'),('95521385-f222-11f1-af28-1ee69f65e88f',2,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','hrRecord','95523a96-f222-11f1-af28-1ee69f65e88f',NULL,'人事备案','userTask','1','1','2026-12-07 17:42:57.319','2026-12-07 17:42:59.002',2,1683,NULL,'000000'),('9652e1b9-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','flow3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:59.002','2026-12-07 17:42:59.002',1,0,NULL,'000000'),('96532fda-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f','endEvent1',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-07 17:42:59.004','2026-12-07 17:42:59.004',2,0,NULL,'000000'),('b016a6aa-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','gmBig',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:10.462','2026-12-10 10:09:10.462',1,0,NULL,'000000'),('b016cdbb-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','bigAmountGateway',NULL,NULL,'大额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:09:10.463','2026-12-10 10:09:10.487',2,24,NULL,'000000'),('b01a773c-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','flowNormal',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:10.487','2026-12-10 10:09:10.487',3,0,NULL,'000000'),('b01a9e4d-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','purchaseExec','b01ac55e-f43e-11f1-9756-826fb3d69a51',NULL,'采购执行','userTask','9','9','2026-12-10 10:09:10.488','2026-12-10 10:09:10.654',4,166,NULL,'000000'),('b033f2b5-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','fExecEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:10.654','2026-12-10 10:09:10.654',1,0,NULL,'000000'),('b03419c6-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51','endMain',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-10 10:09:10.655','2026-12-10 10:09:10.656',2,1,NULL,'000000'),('b20c0e21-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.749',1,1,NULL,'000000'),('b20c3532-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.749','2026-12-10 10:09:13.749',2,0,NULL,'000000'),('b20c3533-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','submitApply','b20c3534-f43e-11f1-9756-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:09:13.749','2026-12-10 10:09:13.795',3,46,NULL,'000000'),('b2133a19-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.795','2026-12-10 10:09:13.795',1,0,NULL,'000000'),('b213612a-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','deptApprove','b213883d-f43e-11f1-9756-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:09:13.796','2026-12-10 10:09:13.928',2,132,NULL,'000000'),('b213883c-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b213883b-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:09:13.797','2026-12-10 10:09:13.927',3,130,NULL,'000000'),('b2278577-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.928','2026-12-10 10:09:13.928',1,0,NULL,'000000'),('b2278578-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:09:13.928','2026-12-10 10:09:13.930',2,2,NULL,'000000'),('b227d399-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','flowLarge',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.930','2026-12-10 10:09:13.930',3,0,NULL,'000000'),('b227faaa-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','fork',NULL,NULL,'并行审批','parallelGateway',NULL,NULL,'2026-12-10 10:09:13.931','2026-12-10 10:09:13.931',4,0,NULL,'000000'),('b22821bc-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51','forkCountersign',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.932','2026-12-10 10:09:13.932',5,0,NULL,'000000'),('b22821bd-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','forkLegal',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:13.932','2026-12-10 10:09:13.932',6,0,NULL,'000000'),('b22c3f76-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','legalReview','b22c3f77-f43e-11f1-9756-826fb3d69a51',NULL,'法务审查','userTask','8','8','2026-12-10 10:09:13.959','2026-12-10 10:09:24.827',7,10868,NULL,'000000'),('b22e896b-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c92-f43e-11f1-9756-826fb3d69a51','financeCountersign','b22e896c-f43e-11f1-9756-826fb3d69a51',NULL,'财务会签','userTask','6','6','2026-12-10 10:09:13.974','2026-12-10 10:09:24.401',8,10427,NULL,'000000'),('b22e8970-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c93-f43e-11f1-9756-826fb3d69a51','financeCountersign','b22e8971-f43e-11f1-9756-826fb3d69a51',NULL,'财务会签','userTask','7','7','2026-12-10 10:09:13.974','2026-12-10 10:09:24.615',9,10641,NULL,'000000'),('b888aa8c-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b888aa8b-f43e-11f1-9756-826fb3d69a51','countersignJoin',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:24.631','2026-12-10 10:09:24.631',1,0,NULL,'000000'),('b888aa8d-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b888aa8b-f43e-11f1-9756-826fb3d69a51','join',NULL,NULL,'会签汇总','parallelGateway',NULL,NULL,'2026-12-10 10:09:24.632','2026-12-10 10:09:24.635',2,3,NULL,'000000'),('b8a692d2-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','legalJoin',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:24.827','2026-12-10 10:09:24.827',1,0,NULL,'000000'),('b8a6b9e3-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','join',NULL,NULL,'会签汇总','parallelGateway',NULL,NULL,'2026-12-10 10:09:24.828','2026-12-10 10:09:24.828',2,0,NULL,'000000'),('b8a6e0f4-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','joinGm',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:24.829','2026-12-10 10:09:24.829',3,0,NULL,'000000'),('b8a6e0f5-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','gmApprove','b8a70806-f43e-11f1-9756-826fb3d69a51',NULL,'总经理审批','userTask','2','2','2026-12-10 10:09:24.829','2026-12-10 10:09:24.947',4,118,NULL,'000000'),('b8b8e25d-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','gmBig',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:24.947','2026-12-10 10:09:24.947',1,0,NULL,'000000'),('b8b9096e-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','bigAmountGateway',NULL,NULL,'大额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:09:24.948','2026-12-10 10:09:24.950',2,2,NULL,'000000'),('b8b9578f-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','flowCeo',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:24.950','2026-12-10 10:09:24.950',3,0,NULL,'000000'),('b8b95790-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','ceoApprove','b8b95791-f43e-11f1-9756-826fb3d69a51',NULL,'总裁审批','userTask','1','1','2026-12-10 10:09:24.950','2026-12-10 10:09:25.074',4,124,NULL,'000000'),('b8cc4356-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','ceoExec',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:25.075','2026-12-10 10:09:25.075',1,0,NULL,'000000'),('b8cc6a67-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','purchaseExec','b8cc6a68-f43e-11f1-9756-826fb3d69a51',NULL,'采购执行','userTask','9','9','2026-12-10 10:09:25.075','2026-12-10 10:09:25.151',2,76,NULL,'000000'),('b8d8032f-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','fExecEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:25.151','2026-12-10 10:09:25.151',1,0,NULL,'000000'),('b8d80330-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51','endMain',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-10 10:09:25.151','2026-12-10 10:09:25.151',2,0,NULL,'000000'),('baed9ccb-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:28.648',1,0,NULL,'000000'),('baed9ccc-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:28.648',2,0,NULL,'000000'),('baed9ccd-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51','submitApply','baedc3de-f43e-11f1-9756-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:09:28.648','2026-12-10 10:09:28.700',3,52,NULL,'000000'),('baf58c13-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:28.700','2026-12-10 10:09:28.700',1,0,NULL,'000000'),('baf58c14-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51','deptApprove','baf5b327-f43e-11f1-9756-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:09:28.700','2026-12-10 10:09:28.849',2,149,'Change activity to submitApply','000000'),('baf5b326-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','baf5b325-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:09:28.701','2026-12-10 10:09:28.847',3,146,'Change parent activity to submitApply','000000'),('bb0d0bc1-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb0d0bc0-f43e-11f1-9756-826fb3d69a51','submitApply','bb0d0bc2-f43e-11f1-9756-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:09:28.854','2026-12-10 10:09:28.960',1,106,NULL,'000000'),('bb1d3866-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb0d0bc0-f43e-11f1-9756-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:28.960','2026-12-10 10:09:28.960',1,0,NULL,'000000'),('bb1dad97-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb0d0bc0-f43e-11f1-9756-826fb3d69a51','deptApprove','bb1dad9a-f43e-11f1-9756-826fb3d69a51',NULL,'部门经理审批','userTask',NULL,NULL,'2026-12-10 10:09:28.963','2026-12-10 10:09:29.050',2,87,'Change activity to submitApply','000000'),('bb1dad99-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb1dad98-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:09:28.963','2026-12-10 10:09:29.049',3,86,'Change parent activity to submitApply','000000'),('bb2c0581-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','submitApply','bb2c0582-f43e-11f1-9756-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:09:29.057','2026-12-10 10:09:29.178',1,121,NULL,'000000'),('bb3e7c16-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:29.178','2026-12-10 10:09:29.178',1,0,NULL,'000000'),('bb3ea327-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','deptApprove','bb3eca3a-f43e-11f1-9756-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:09:29.179','2026-12-10 10:09:29.282',2,103,NULL,'000000'),('bb3eca39-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb3eca38-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:09:29.180','2026-12-10 10:09:29.279',3,99,NULL,'000000'),('bb4e5aa3-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','f3',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:29.282','2026-12-10 10:09:29.282',1,0,NULL,'000000'),('bb4e5aa4-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','amountGateway',NULL,NULL,'金额分流','exclusiveGateway',NULL,NULL,'2026-12-10 10:09:29.282','2026-12-10 10:09:29.283',2,1,NULL,'000000'),('bb4ea8c5-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','flowMid',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:29.284','2026-12-10 10:09:29.284',3,0,NULL,'000000'),('bb4ea8c6-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','financeManager','bb4ea8c7-f43e-11f1-9756-826fb3d69a51',NULL,'财务经理审批','userTask','5','5','2026-12-10 10:09:29.284','2026-12-10 10:09:29.414',4,130,NULL,'000000'),('bb627eee-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','fMidExec',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:29.414','2026-12-10 10:09:29.414',1,0,NULL,'000000'),('bb62a5ff-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','purchaseExec','bb62a600-f43e-11f1-9756-826fb3d69a51',NULL,'采购执行','userTask','9','9','2026-12-10 10:09:29.415','2026-12-10 10:09:29.494',2,79,NULL,'000000'),('bb6eb3f7-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','fExecEnd',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:29.494','2026-12-10 10:09:29.494',1,0,NULL,'000000'),('bb6eb3f8-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51','endMain',NULL,NULL,'结束','endEvent',NULL,NULL,'2026-12-10 10:09:29.494','2026-12-10 10:09:29.494',2,0,NULL,'000000'),('c4c5c163-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','start',NULL,NULL,'开始','startEvent',NULL,NULL,'2026-12-10 10:09:45.164','2026-12-10 10:09:45.164',1,0,NULL,'000000'),('c4c5c164-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','f1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:45.164','2026-12-10 10:09:45.164',2,0,NULL,'000000'),('c4c5c165-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','submitApply','c4c5e876-f43e-11f1-9756-826fb3d69a51',NULL,'提交申请','userTask','3','3','2026-12-10 10:09:45.164','2026-12-10 10:09:45.263',3,99,NULL,'000000'),('c4d4dc9b-f43e-11f1-9756-826fb3d69a51',1,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','f2',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-10 10:09:45.263','2026-12-10 10:09:45.263',1,0,NULL,'000000'),('c4d52abc-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51','deptApprove','c4d578df-f43e-11f1-9756-826fb3d69a51',NULL,'部门经理审批','userTask','4','4','2026-12-10 10:09:45.265','2026-12-10 10:13:06.473',2,201208,NULL,'000000'),('c4d578de-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4d578dd-f43e-11f1-9756-826fb3d69a51','deptTimeout',NULL,NULL,'超时提醒(3分钟演示)','boundaryEvent',NULL,NULL,'2026-12-10 10:09:45.267','2026-12-10 10:12:53.826',3,188559,NULL,'000000');
/*!40000 ALTER TABLE `act_hi_actinst` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_attachment`
--

DROP TABLE IF EXISTS `act_hi_attachment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_attachment` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `URL_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CONTENT_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TIME_` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_attachment`
--

LOCK TABLES `act_hi_attachment` WRITE;
/*!40000 ALTER TABLE `act_hi_attachment` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_hi_attachment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_comment`
--

DROP TABLE IF EXISTS `act_hi_comment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_comment` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TIME_` datetime(3) NOT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACTION_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `MESSAGE_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `FULL_MSG_` longblob,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_comment`
--

LOCK TABLES `act_hi_comment` WRITE;
/*!40000 ALTER TABLE `act_hi_comment` DISABLE KEYS */;
INSERT INTO `act_hi_comment` VALUES ('353b46a9-f43f-11f1-9756-826fb3d69a51','remind','2026-12-10 10:12:53.839','system',NULL,'c4c54c29-f43e-11f1-9756-826fb3d69a51','AddComment','流程节点处理超时,请尽快办理',0xE6B581E7A88BE88A82E782B9E5A484E79086E8B685E697B62CE8AFB7E5B0BDE5BFABE58A9EE79086),('3cbfb6ec-f43f-11f1-9756-826fb3d69a51','agree','2026-12-10 10:13:06.451','4','c4d578df-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','AddComment','部门同意',0xE983A8E997A8E5908CE6848F),('3cc0c85e-f43f-11f1-9756-826fb3d69a51','event','2026-12-10 10:13:06.458','4','c4d578df-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('3cccd659-f43f-11f1-9756-826fb3d69a51','budget','2026-12-10 10:13:06.537','6','3cc38784-f43f-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','AddComment','预算校验:预算内,同意',0xE9A284E7AE97E6A0A1E9AA8C3AE9A284E7AE97E586852CE5908CE6848F),('3ccfbc8a-f43f-11f1-9756-826fb3d69a51','agree','2026-12-10 10:13:06.556','6','3cc38784-f43f-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','AddComment','财务备案完成',0xE8B4A2E58AA1E5A487E6A188E5AE8CE68890),('3cd0a6ec-f43f-11f1-9756-826fb3d69a51','event','2026-12-10 10:13:06.562','6','3cc38784-f43f-11f1-9756-826fb3d69a51',NULL,'AddUserLink','6_|_assignee',NULL),('3f4c2311-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:01.230','3','3f36511e-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('3f824e4d-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:01.585','4','3f4f0947-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','AddComment','部门经理同意采购',0xE983A8E997A8E7BB8FE79086E5908CE6848FE98787E8B4AD),('3f83addf-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:01.594','4','3f4f0947-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('3faabdea-f43e-11f1-a19c-826fb3d69a51','budget','2026-12-10 10:06:01.850','6','3f892c25-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','AddComment','预算校验:预算充足,同意采购',0xE9A284E7AE97E6A0A1E9AA8C3AE9A284E7AE97E58585E8B6B32CE5908CE6848FE98787E8B4AD),('3fae676b-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:01.874','6','3f892c25-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51','AddComment','财务备案完成',0xE8B4A2E58AA1E5A487E6A188E5AE8CE68890),('3faf78dd-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:01.881','6','3f892c25-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','6_|_assignee',NULL),('4f75dd11-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:28.347','3','4f6f4d5e-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('4f82fc7d-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:28.433','4','4f76ee87-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','部门同意',0xE983A8E997A8E5908CE6848F),('4f840def-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:28.440','4','4f76ee87-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('4f985949-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:28.573','5','4f86f425-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','5_|_assignee',NULL),('4f9943aa-f43e-11f1-a19c-826fb3d69a51','reject','2026-12-10 10:06:28.579','5','4f86f425-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','预算用途说明不充分,退回重审',0xE9A284E7AE97E794A8E98094E8AFB4E6988EE4B88DE58585E588862CE98080E59B9EE9878DE5AEA1),('4faca4a4-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:28.706','4','4f9c50ef-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','用途说明已补充,部门同意',0xE794A8E98094E8AFB4E6988EE5B7B2E8A1A5E585852CE983A8E997A8E5908CE6848F),('4faddd26-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:28.714','4','4f9c50ef-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('4fb8647e-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:28.783','5','4fb04e2c-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','财务经理同意',0xE8B4A2E58AA1E7BB8FE79086E5908CE6848F),('4fb94ee0-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:28.789','5','4fb04e2c-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','5_|_assignee',NULL),('4fc2c4c7-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:06:28.851','9','4fbafc94-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51','AddComment','已完成采购下单',0xE5B7B2E5AE8CE68890E98787E8B4ADE4B88BE58D95),('4fc3d639-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:06:28.858','9','4fbafc94-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','9_|_assignee',NULL),('789ef95d-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:07:37.403','3','789b01ba-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('78aab939-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:07:37.480','4','78a058f3-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','部门同意',0xE983A8E997A8E5908CE6848F),('78aba39b-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:07:37.486','4','78a058f3-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('81cfba3a-f43e-11f1-a19c-826fb3d69a51','budget','2026-12-10 10:07:52.822','6','78b2f6b2-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','预算校验:预算内支出,同意按合同付款',0xE9A284E7AE97E6A0A1E9AA8C3AE9A284E7AE97E58685E694AFE587BA2CE5908CE6848FE68C89E59088E5908CE4BB98E6ACBE),('81d2ee8b-f43e-11f1-a19c-826fb3d69a51','removeSign','2026-12-10 10:07:52.843','6','78b2f6b2-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','减签:移除会签人 7',0xE5878FE7ADBE3AE7A7BBE999A4E4BC9AE7ADBEE4BABA2037),('81db52fc-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:07:52.897','6','78b2f6b2-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','会签通过',0xE4BC9AE7ADBEE9809AE8BF87),('81e67691-f43e-11f1-a19c-826fb3d69a51','agree','2026-12-10 10:07:52.971','8','78b1971d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','合同条款审查通过',0xE59088E5908CE69DA1E6ACBEE5AEA1E69FA5E9809AE8BF87),('81e739e3-f43e-11f1-a19c-826fb3d69a51','event','2026-12-10 10:07:52.976','8','78b1971d-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','8_|_assignee',NULL),('900915cc-f43e-11f1-a19c-826fb3d69a51','urge','2026-12-10 10:08:16.686','3',NULL,'789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','请尽快处理当前审批任务',0xE8AFB7E5B0BDE5BFABE5A484E79086E5BD93E5898DE5AEA1E689B9E4BBBBE58AA1),('9018a62d-f43e-11f1-a19c-826fb3d69a51','cc','2026-12-10 10:08:16.788','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','抄送给 8(大额采购合同请持续关注)',0xE68A84E98081E7BB99203828E5A4A7E9A29DE98787E8B4ADE59088E5908CE8AFB7E68C81E7BBADE585B3E6B3A829),('92dcf4c5-f222-11f1-af28-1ee69f65e88f','event','2026-12-07 17:42:53.196','1','90c2c843-f222-11f1-af28-1ee69f65e88f',NULL,'AddUserLink','1_|_assignee',NULL),('9520f161-f222-11f1-af28-1ee69f65e88f','event','2026-12-07 17:42:56.997','1','9164fbc0-f222-11f1-af28-1ee69f65e88f',NULL,'AddUserLink','1_|_assignee',NULL),('afd027bd-f43e-11f1-9756-826fb3d69a51','urge','2026-12-10 10:09:10.000','3',NULL,'789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','请尽快处理当前审批任务',0xE8AFB7E5B0BDE5BFABE5A484E79086E5BD93E5898DE5AEA1E689B9E4BBBBE58AA1),('afe9550e-f43e-11f1-9756-826fb3d69a51','cc','2026-12-10 10:09:10.165','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','抄送给 8(大额采购合同请持续关注)',0xE68A84E98081E7BB99203828E5A4A7E9A29DE98787E8B4ADE59088E5908CE8AFB7E68C81E7BBADE585B3E6B3A829),('aff49faf-f43e-11f1-9756-826fb3d69a51','attach','2026-12-10 10:09:10.239','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','上传附件:采购合同-演示.txt',0xE4B88AE4BCA0E99984E4BBB63AE98787E8B4ADE59088E5908C2DE6BC94E7A4BA2E747874),('b0025b50-f43e-11f1-9756-826fb3d69a51','attach','2026-12-10 10:09:10.329','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','上传附件:服务器采购合同-演示留存.txt',0xE4B88AE4BCA0E99984E4BBB63AE69C8DE58AA1E599A8E98787E8B4ADE59088E5908C2DE6BC94E7A4BAE79599E5AD982E747874),('b00800a2-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:10.366','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','2_|_assignee',NULL),('b00ae6d4-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:10.385','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','8_|_owner',NULL),('b00c4666-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:10.394','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51',NULL,'AddUserLink','8_|_assignee',NULL),('b00d7ee7-f43e-11f1-9756-826fb3d69a51','addsign','2026-12-10 10:09:10.402','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','本人同意,后加签给 8 终审(法务终审合同条款)',0xE69CACE4BABAE5908CE6848F2CE5908EE58AA0E7ADBEE7BB99203820E7BB88E5AEA128E6B395E58AA1E7BB88E5AEA1E59088E5908CE69DA1E6ACBE29),('b0137258-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:10.441','8','81e95cc9-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','终审通过',0xE7BB88E5AEA1E9809AE8BF87),('b02c5191-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:10.604','9','b01ac55e-f43e-11f1-9756-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51','AddComment','设备已下单',0xE8AEBEE5A487E5B7B2E4B88BE58D95),('b02d8a13-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:10.612','9','b01ac55e-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','9_|_assignee',NULL),('b2124fb7-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:13.789','3','b20c3534-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('b2245123-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:13.907','4','b213883d-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','部门同意',0xE983A8E997A8E5908CE6848F),('b224ed65-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:13.911','4','b213883d-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('b84f9924-f43e-11f1-9756-826fb3d69a51','budget','2026-12-10 10:09:24.257','6','b22e896c-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','预算校验:年度 IT 预算内,同意采购',0xE9A284E7AE97E6A0A1E9AA8C3AE5B9B4E5BAA620495420E9A284E7AE97E586852CE5908CE6848FE98787E8B4AD),('b85df105-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:24.351','6','b22e896c-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','会签通过',0xE4BC9AE7ADBEE9809AE8BF87),('b87ee689-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:24.567','7','b22e8971-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','会签通过',0xE4BC9AE7ADBEE9809AE8BF87),('b8a3376e-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:24.805','8','b22c3f77-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','合同审查通过',0xE59088E5908CE5AEA1E69FA5E9809AE8BF87),('b8a3fac0-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:24.810','8','b22c3f77-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','8_|_assignee',NULL),('b8b67159-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:24.931','2','b8a70806-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','总经理同意',0xE680BBE7BB8FE79086E5908CE6848F),('b8b734ab-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:24.936','2','b8a70806-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','2_|_assignee',NULL),('b8cb58f4-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:25.068','1','b8b95791-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','总裁批准',0xE680BBE8A381E689B9E58786),('b8d5b93b-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:25.136','9','b8cc6a68-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51','AddComment','已签订采购框架协议',0xE5B7B2E7ADBEE8AEA2E98787E8B4ADE6A186E69EB6E58D8FE8AEAE),('b8d67c8d-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:25.141','9','b8cc6a68-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','9_|_assignee',NULL),('baf47aa1-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:28.693','3','baedc3de-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('bb0802ae-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:28.821','4','baf5b327-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('bb08ed0f-f43e-11f1-9756-826fb3d69a51','reject','2026-12-10 10:09:28.827','4','baf5b327-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','请补充三家比价说明',0xE8AFB7E8A1A5E58585E4B889E5AEB6E6AF94E4BBB7E8AFB4E6988E),('bb1bb1c4-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:28.950','3','bb0d0bc2-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','已补充三家比价说明',0xE5B7B2E8A1A5E58585E4B889E5AEB6E6AF94E4BBB7E8AFB4E6988E),('bb296d6f-f43e-11f1-9756-826fb3d69a51','withdraw','2026-12-10 10:09:29.040','3',NULL,'baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','发起人撤回',0xE58F91E8B5B7E4BABAE692A4E59B9E),('bb3d6aa4-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:29.171','3','bb2c0582-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','重新提交采购申请',0xE9878DE696B0E68F90E4BAA4E98787E8B4ADE794B3E8AFB7),('bb49518f-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:29.249','4','bb3eca3a-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','比价材料齐全,同意',0xE6AF94E4BBB7E69D90E69699E9BD90E585A82CE5908CE6848F),('bb4b7471-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:29.263','4','bb3eca3a-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','4_|_assignee',NULL),('bb5f4a9a-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:29.393','5','bb4ea8c7-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','财务同意',0xE8B4A2E58AA1E5908CE6848F),('bb605c0c-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:29.400','5','bb4ea8c7-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','5_|_assignee',NULL),('bb6c6a03-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:29.479','9','bb62a600-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51','AddComment','家具已采购安装',0xE5AEB6E585B7E5B7B2E98787E8B4ADE5AE89E8A385),('bb6d2d55-f43e-11f1-9756-826fb3d69a51','event','2026-12-10 10:09:29.484','9','bb62a600-f43e-11f1-9756-826fb3d69a51',NULL,'AddUserLink','9_|_assignee',NULL),('c4d24489-f43e-11f1-9756-826fb3d69a51','agree','2026-12-10 10:09:45.246','3','c4c5e876-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51','AddComment','提交采购申请',0xE68F90E4BAA4E98787E8B4ADE794B3E8AFB7);
/*!40000 ALTER TABLE `act_hi_comment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_detail`
--

DROP TABLE IF EXISTS `act_hi_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_detail` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `VAR_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REV_` int DEFAULT NULL,
  `TIME_` datetime(3) NOT NULL,
  `BYTEARRAY_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DOUBLE_` double DEFAULT NULL,
  `LONG_` bigint DEFAULT NULL,
  `TEXT_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TEXT2_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_DETAIL_PROC_INST` (`PROC_INST_ID_`),
  KEY `ACT_IDX_HI_DETAIL_ACT_INST` (`ACT_INST_ID_`),
  KEY `ACT_IDX_HI_DETAIL_TIME` (`TIME_`),
  KEY `ACT_IDX_HI_DETAIL_NAME` (`NAME_`),
  KEY `ACT_IDX_HI_DETAIL_TASK_ID` (`TASK_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_detail`
--

LOCK TABLES `act_hi_detail` WRITE;
/*!40000 ALTER TABLE `act_hi_detail` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_hi_detail` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_entitylink`
--

DROP TABLE IF EXISTS `act_hi_entitylink`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_entitylink` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `LINK_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` datetime(3) DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ROOT_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ROOT_SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HIERARCHY_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_ENT_LNK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_HI_ENT_LNK_REF_SCOPE` (`REF_SCOPE_ID_`,`REF_SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_HI_ENT_LNK_ROOT_SCOPE` (`ROOT_SCOPE_ID_`,`ROOT_SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_HI_ENT_LNK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`,`LINK_TYPE_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_entitylink`
--

LOCK TABLES `act_hi_entitylink` WRITE;
/*!40000 ALTER TABLE `act_hi_entitylink` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_hi_entitylink` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_identitylink`
--

DROP TABLE IF EXISTS `act_hi_identitylink`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_identitylink` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `GROUP_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` datetime(3) DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_IDENT_LNK_USER` (`USER_ID_`),
  KEY `ACT_IDX_HI_IDENT_LNK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_IDENT_LNK_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_IDENT_LNK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_IDENT_LNK_TASK` (`TASK_ID_`),
  KEY `ACT_IDX_HI_IDENT_LNK_PROCINST` (`PROC_INST_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_identitylink`
--

LOCK TABLES `act_hi_identitylink` WRITE;
/*!40000 ALTER TABLE `act_hi_identitylink` DISABLE KEYS */;
INSERT INTO `act_hi_identitylink` VALUES ('3cc07a3d-f43f-11f1-9756-826fb3d69a51',NULL,'assignee','4','c4d578df-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:13:06.456',NULL,NULL,NULL,NULL,NULL),('3cc227ef-f43f-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:13:06.467','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('3cc53535-f43f-11f1-9756-826fb3d69a51',NULL,'candidate','6','3cc38784-f43f-11f1-9756-826fb3d69a51','2026-12-10 10:13:06.487',NULL,NULL,NULL,NULL,NULL),('3cc53536-f43f-11f1-9756-826fb3d69a51',NULL,'candidate','7','3cc38784-f43f-11f1-9756-826fb3d69a51','2026-12-10 10:13:06.487',NULL,NULL,NULL,NULL,NULL),('3cc53537-f43f-11f1-9756-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:13:06.487','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('3cc53538-f43f-11f1-9756-826fb3d69a51',NULL,'participant','7',NULL,'2026-12-10 10:13:06.487','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('3cd07fdb-f43f-11f1-9756-826fb3d69a51',NULL,'assignee','6','3cc38784-f43f-11f1-9756-826fb3d69a51','2026-12-10 10:13:06.561',NULL,NULL,NULL,NULL,NULL),('3cd1b85d-f43f-11f1-9756-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:13:06.569','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('3f31e443-f43e-11f1-a19c-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:06:01.058','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f36c64f-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','3','3f36511e-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.090',NULL,NULL,NULL,NULL,NULL),('3f36c650-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:06:01.090','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f4da9b2-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:06:01.240','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f5af028-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','3','3f4f0947-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.327',NULL,NULL,NULL,NULL,NULL),('3f5af029-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','4','3f4f0947-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.328',NULL,NULL,NULL,NULL,NULL),('3f5b173a-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:06:01.328','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f8386ce-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','4','3f4f0947-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.593',NULL,NULL,NULL,NULL,NULL),('3f850d70-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:06:01.603','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f8ad9d6-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','6','3f892c25-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.641',NULL,NULL,NULL,NULL,NULL),('3f8ad9d7-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','7','3f892c25-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.641',NULL,NULL,NULL,NULL,NULL),('3f8ad9d8-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:06:01.641','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3f8ad9d9-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','7',NULL,'2026-12-10 10:06:01.641','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('3faf51cc-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','6','3f892c25-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.880',NULL,NULL,NULL,NULL,NULL),('3fb0ff7e-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:06:01.891','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f6f2643-f43e-11f1-a19c-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:06:28.303','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f6f4d5f-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','3','4f6f4d5e-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.304',NULL,NULL,NULL,NULL,NULL),('4f6f4d60-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:06:28.304','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f765242-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:06:28.350','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f78c348-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','3','4f76ee87-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.366',NULL,NULL,NULL,NULL,NULL),('4f78c349-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','4','4f76ee87-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.366',NULL,NULL,NULL,NULL,NULL),('4f78c34a-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:06:28.366','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f83bfce-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','4','4f76ee87-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.438',NULL,NULL,NULL,NULL,NULL),('4f859490-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:06:28.450','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f882ca6-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','5','4f86f425-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.467',NULL,NULL,NULL,NULL,NULL),('4f882ca7-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','5',NULL,'2026-12-10 10:06:28.467','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4f983238-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','5','4f86f425-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.572',NULL,NULL,NULL,NULL,NULL),('4f9dd790-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','3','4f9c50ef-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.609',NULL,NULL,NULL,NULL,NULL),('4f9dd791-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','4','4f9c50ef-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.609',NULL,NULL,NULL,NULL,NULL),('4fadb615-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','4','4f9c50ef-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.713',NULL,NULL,NULL,NULL,NULL),('4faeee97-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:06:28.721','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4fb1adbd-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','5','4fb04e2c-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.739',NULL,NULL,NULL,NULL,NULL),('4fb927cf-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','5','4fb04e2c-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.788',NULL,NULL,NULL,NULL,NULL),('4fba3941-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','5',NULL,'2026-12-10 10:06:28.795','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4fbc8335-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','9','4fbafc94-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.810',NULL,NULL,NULL,NULL,NULL),('4fbc8336-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:06:28.810','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('4fc3af28-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','9','4fbafc94-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.857',NULL,NULL,NULL,NULL,NULL),('4fc535ca-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:06:28.867','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('789ada9f-f43e-11f1-a19c-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:07:37.376','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('789b01bb-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','3','789b01ba-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.377',NULL,NULL,NULL,NULL,NULL),('789b01bc-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:07:37.377','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('789f959e-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:07:37.407','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('78a22db4-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','3','78a058f3-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.424',NULL,NULL,NULL,NULL,NULL),('78a22db5-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','4','78a058f3-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.424',NULL,NULL,NULL,NULL,NULL),('78a22db6-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:07:37.424','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('78ab7c8a-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','4','78a058f3-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.485',NULL,NULL,NULL,NULL,NULL),('78acb50c-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:07:37.493','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('78b2cf9e-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','8','78b1971d-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.533',NULL,NULL,NULL,NULL,NULL),('78b2cf9f-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','8',NULL,'2026-12-10 10:07:37.533','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('78b2f6b3-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','6','78b2f6b2-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.534',NULL,NULL,NULL,NULL,NULL),('78b2f6b4-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:07:37.534','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('78b2f6b8-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','7','78b2f6b7-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.534',NULL,NULL,NULL,NULL,NULL),('78b2f6b9-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','7',NULL,'2026-12-10 10:07:37.534','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('81dbc82d-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:07:52.901','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('81e712d2-f43e-11f1-a19c-826fb3d69a51',NULL,'assignee','8','78b1971d-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:52.975',NULL,NULL,NULL,NULL,NULL),('81e84b54-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','8',NULL,'2026-12-10 10:07:52.983','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('81eabc5a-f43e-11f1-a19c-826fb3d69a51',NULL,'candidate','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:52.999',NULL,NULL,NULL,NULL,NULL),('81eabc5b-f43e-11f1-a19c-826fb3d69a51',NULL,'participant','2',NULL,'2026-12-10 10:07:52.999','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('8fef4b80-f222-11f1-af28-1ee69f65e88f',NULL,'starter','1',NULL,'2026-12-07 17:42:48.283','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('8ff035ea-f222-11f1-af28-1ee69f65e88f','000000:pm','candidate',NULL,'8fefe7c9-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.289',NULL,NULL,NULL,NULL,NULL),('8ff035eb-f222-11f1-af28-1ee69f65e88f','000000:superadmin','candidate',NULL,'8fefe7c9-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.289',NULL,NULL,NULL,NULL,NULL),('904ef7bd-f222-11f1-af28-1ee69f65e88f',NULL,'starter','1',NULL,'2026-12-07 17:42:48.910','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('904f45e7-f222-11f1-af28-1ee69f65e88f','000000:pm','candidate',NULL,'904f45e6-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.912',NULL,NULL,NULL,NULL,NULL),('904f6cf8-f222-11f1-af28-1ee69f65e88f','000000:superadmin','candidate',NULL,'904f45e6-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.913',NULL,NULL,NULL,NULL,NULL),('90c2530a-f222-11f1-af28-1ee69f65e88f',NULL,'starter','1',NULL,'2026-12-07 17:42:49.667','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('90c2ef54-f222-11f1-af28-1ee69f65e88f','000000:pm','candidate',NULL,'90c2c843-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:49.670',NULL,NULL,NULL,NULL,NULL),('90c36485-f222-11f1-af28-1ee69f65e88f','000000:superadmin','candidate',NULL,'90c2c843-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:49.673',NULL,NULL,NULL,NULL,NULL),('91643867-f222-11f1-af28-1ee69f65e88f',NULL,'starter','1',NULL,'2026-12-07 17:42:50.727','91643866-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('91663341-f222-11f1-af28-1ee69f65e88f','000000:pm','candidate',NULL,'9164fbc0-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:50.740',NULL,NULL,NULL,NULL,NULL),('91665a52-f222-11f1-af28-1ee69f65e88f','000000:superadmin','candidate',NULL,'9164fbc0-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:50.741',NULL,NULL,NULL,NULL,NULL),('92d50583-f222-11f1-af28-1ee69f65e88f',NULL,'assignee','1','90c2c843-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:53.143',NULL,NULL,NULL,NULL,NULL),('92dcf4c4-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:53.196','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('93098307-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:53.489','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('9342464b-f222-11f1-af28-1ee69f65e88f',NULL,'assignee','1','931a24da-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:53.860',NULL,NULL,NULL,NULL,NULL),('94056f3c-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:55.139','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('951a88bf-f222-11f1-af28-1ee69f65e88f',NULL,'assignee','1','9164fbc0-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:56.955',NULL,NULL,NULL,NULL,NULL),('9520f160-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:56.997','91643866-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('954f2d53-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:57.300','91643866-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('955bb077-f222-11f1-af28-1ee69f65e88f',NULL,'assignee','1','95523a96-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:57.382',NULL,NULL,NULL,NULL,NULL),('964bdcd8-f222-11f1-af28-1ee69f65e88f',NULL,'participant','1',NULL,'2026-12-07 17:42:58.956','91643866-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL),('b0078b71-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','2','81e95cc9-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:10.363',NULL,NULL,NULL,NULL,NULL),('b00a98b3-f43e-11f1-9756-826fb3d69a51',NULL,'owner','8','81e95cc9-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:10.383',NULL,NULL,NULL,NULL,NULL),('b00c1f55-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','8','81e95cc9-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:10.393',NULL,NULL,NULL,NULL,NULL),('b0145cb9-f43e-11f1-9756-826fb3d69a51',NULL,'participant','8',NULL,'2026-12-10 10:09:10.447','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('b0206aaf-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','9','b01ac55e-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:10.526',NULL,NULL,NULL,NULL,NULL),('b02091c0-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:10.527','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('b02d3bf2-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','9','b01ac55e-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:10.610',NULL,NULL,NULL,NULL,NULL),('b032ba34-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:10.647','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL),('b20b4ac9-f43e-11f1-9756-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:09:13.743','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b20c3535-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','3','b20c3534-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.749',NULL,NULL,NULL,NULL,NULL),('b20c3536-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:13.749','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b212c4e8-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:13.792','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b21758ce-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','3','b213883d-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.822',NULL,NULL,NULL,NULL,NULL),('b21758cf-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','4','b213883d-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.822',NULL,NULL,NULL,NULL,NULL),('b21758d0-f43e-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:09:13.822','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b224c654-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','4','b213883d-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.910',NULL,NULL,NULL,NULL,NULL),('b2269b16-f43e-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:09:13.922','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b22e8968-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','8','b22c3f77-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.974',NULL,NULL,NULL,NULL,NULL),('b22e8969-f43e-11f1-9756-826fb3d69a51',NULL,'participant','8',NULL,'2026-12-10 10:09:13.974','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b22e896d-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','6','b22e896c-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.974',NULL,NULL,NULL,NULL,NULL),('b22e896e-f43e-11f1-9756-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:09:13.974','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b22e8972-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','7','b22e8971-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:13.974',NULL,NULL,NULL,NULL,NULL),('b22e8973-f43e-11f1-9756-826fb3d69a51',NULL,'participant','7',NULL,'2026-12-10 10:09:13.974','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b85f5096-f43e-11f1-9756-826fb3d69a51',NULL,'participant','6',NULL,'2026-12-10 10:09:24.360','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b87fd0ea-f43e-11f1-9756-826fb3d69a51',NULL,'participant','7',NULL,'2026-12-10 10:09:24.573','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8a3d3af-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','8','b22c3f77-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:24.809',NULL,NULL,NULL,NULL,NULL),('b8a55a51-f43e-11f1-9756-826fb3d69a51',NULL,'participant','8',NULL,'2026-12-10 10:09:24.819','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8a903d7-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','2','b8a70806-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:24.843',NULL,NULL,NULL,NULL,NULL),('b8a903d8-f43e-11f1-9756-826fb3d69a51',NULL,'participant','2',NULL,'2026-12-10 10:09:24.843','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8b70d9a-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','2','b8a70806-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:24.935',NULL,NULL,NULL,NULL,NULL),('b8b81f0c-f43e-11f1-9756-826fb3d69a51',NULL,'participant','2',NULL,'2026-12-10 10:09:24.942','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8bab722-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','1','b8b95791-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:24.959',NULL,NULL,NULL,NULL,NULL),('b8bab723-f43e-11f1-9756-826fb3d69a51',NULL,'participant','1',NULL,'2026-12-10 10:09:24.959','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8cbce25-f43e-11f1-9756-826fb3d69a51',NULL,'participant','1',NULL,'2026-12-10 10:09:25.071','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8cdf109-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','9','b8cc6a68-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:25.085',NULL,NULL,NULL,NULL,NULL),('b8cdf10a-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:25.085','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('b8d6557c-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','9','b8cc6a68-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:25.140',NULL,NULL,NULL,NULL,NULL),('b8d766ee-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:25.147','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('baed75b3-f43e-11f1-9756-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:09:28.647','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('baedc3df-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','3','baedc3de-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.649',NULL,NULL,NULL,NULL,NULL),('baedc3e0-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:28.649','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('baf516e2-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:28.697','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('baf760d8-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','3','baf5b327-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.712',NULL,NULL,NULL,NULL,NULL),('baf760d9-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','4','baf5b327-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.712',NULL,NULL,NULL,NULL,NULL),('baf760da-f43e-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:09:28.712','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb07db9d-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','4','baf5b327-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.820',NULL,NULL,NULL,NULL,NULL),('bb0d32d3-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','3','bb0d0bc2-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.855',NULL,NULL,NULL,NULL,NULL),('bb1c7515-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:28.955','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb1f5b4b-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','3','bb1dad9a-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.974',NULL,NULL,NULL,NULL,NULL),('bb1f5b4c-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','4','bb1dad9a-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:28.975',NULL,NULL,NULL,NULL,NULL),('bb2c2c93-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','3','bb2c0582-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.058',NULL,NULL,NULL,NULL,NULL),('bb3ddfd5-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:29.174','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb4050db-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','3','bb3eca3a-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.190',NULL,NULL,NULL,NULL,NULL),('bb4050dc-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','4','bb3eca3a-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.190',NULL,NULL,NULL,NULL,NULL),('bb4b4d60-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','4','bb3eca3a-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.262',NULL,NULL,NULL,NULL,NULL),('bb4d2222-f43e-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:09:29.274','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb518ef8-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','5','bb4ea8c7-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.304',NULL,NULL,NULL,NULL,NULL),('bb51b609-f43e-11f1-9756-826fb3d69a51',NULL,'participant','5',NULL,'2026-12-10 10:09:29.304','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb6034fb-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','5','bb4ea8c7-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.399',NULL,NULL,NULL,NULL,NULL),('bb61e2ad-f43e-11f1-9756-826fb3d69a51',NULL,'participant','5',NULL,'2026-12-10 10:09:29.410','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb6453b1-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','9','bb62a600-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.426',NULL,NULL,NULL,NULL,NULL),('bb6453b2-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:29.426','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('bb6d0644-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','9','bb62a600-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:29.483',NULL,NULL,NULL,NULL,NULL),('bb6e3ec6-f43e-11f1-9756-826fb3d69a51',NULL,'participant','9',NULL,'2026-12-10 10:09:29.491','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('c4c5733b-f43e-11f1-9756-826fb3d69a51',NULL,'starter','3',NULL,'2026-12-10 10:09:45.162','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('c4c5e877-f43e-11f1-9756-826fb3d69a51',NULL,'assignee','3','c4c5e876-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:45.165',NULL,NULL,NULL,NULL,NULL),('c4c5e878-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:45.165','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('c4d37d0a-f43e-11f1-9756-826fb3d69a51',NULL,'participant','3',NULL,'2026-12-10 10:09:45.254','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL),('c4d97080-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','3','c4d578df-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:45.293',NULL,NULL,NULL,NULL,NULL),('c4d97081-f43e-11f1-9756-826fb3d69a51',NULL,'candidate','4','c4d578df-f43e-11f1-9756-826fb3d69a51','2026-12-10 10:09:45.293',NULL,NULL,NULL,NULL,NULL),('c4d97082-f43e-11f1-9756-826fb3d69a51',NULL,'participant','4',NULL,'2026-12-10 10:09:45.293','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `act_hi_identitylink` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_procinst`
--

DROP TABLE IF EXISTS `act_hi_procinst`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_procinst` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT '1',
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `BUSINESS_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `START_TIME_` datetime(3) NOT NULL,
  `END_TIME_` datetime(3) DEFAULT NULL,
  `DURATION_` bigint DEFAULT NULL,
  `START_USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `END_ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUPER_PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DELETE_REASON_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CALLBACK_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CALLBACK_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REFERENCE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REFERENCE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROPAGATED_STAGE_INST_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BUSINESS_STATUS_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `PROC_INST_ID_` (`PROC_INST_ID_`),
  KEY `ACT_IDX_HI_PRO_INST_END` (`END_TIME_`),
  KEY `ACT_IDX_HI_PRO_I_BUSKEY` (`BUSINESS_KEY_`),
  KEY `ACT_IDX_HI_PRO_SUPER_PROCINST` (`SUPER_PROCESS_INSTANCE_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_procinst`
--

LOCK TABLES `act_hi_procinst` WRITE;
/*!40000 ALTER TABLE `act_hi_procinst` DISABLE KEYS */;
INSERT INTO `act_hi_procinst` VALUES ('3f3120f1-f43e-11f1-a19c-826fb3d69a51',2,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','PR20261210-0001','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:01.053','2026-12-10 10:06:01.933',880,'3','start','endSmall',NULL,NULL,'000000','研发部办公设备采购',NULL,NULL,NULL,NULL,NULL,NULL),('4f6eff31-f43e-11f1-a19c-826fb3d69a51',2,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','PR20261210-0002','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:06:28.302','2026-12-10 10:06:28.884',582,'3','start','endMain',NULL,NULL,'000000','市场部展会物料采购',NULL,NULL,NULL,NULL,NULL,NULL),('789ada9d-f43e-11f1-a19c-826fb3d69a51',2,'789ada9d-f43e-11f1-a19c-826fb3d69a51','PR20261210-0003','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:07:37.376','2026-12-10 10:09:10.679',93303,'3','start','endMain',NULL,NULL,'000000','生产线自动化设备采购',NULL,NULL,NULL,NULL,NULL,NULL),('8fef4b7f-f222-11f1-af28-1ee69f65e88f',1,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','LEAVE-202612-001','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.283',NULL,NULL,'1','startEvent1',NULL,NULL,NULL,'000000','图灵 2026 年 12 月年假申请',NULL,NULL,NULL,NULL,NULL,NULL),('904ef7bc-f222-11f1-af28-1ee69f65e88f',1,'904ef7bc-f222-11f1-af28-1ee69f65e88f','LEAVE-202612-002','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:48.910',NULL,NULL,'1','startEvent1',NULL,NULL,NULL,'000000','图灵 2026 年 12 月调休申请',NULL,NULL,NULL,NULL,NULL,NULL),('90c25309-f222-11f1-af28-1ee69f65e88f',2,'90c25309-f222-11f1-af28-1ee69f65e88f','LEAVE-202611-001','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:49.666','2026-12-07 17:42:55.463',5797,'1','startEvent1','endEvent1',NULL,NULL,'000000','图灵 2026 年 11 月事假申请',NULL,NULL,NULL,NULL,NULL,NULL),('91643866-f222-11f1-af28-1ee69f65e88f',2,'91643866-f222-11f1-af28-1ee69f65e88f','LEAVE-202610-001','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','2026-12-07 17:42:50.727','2026-12-07 17:42:59.191',8464,'1','startEvent1','endEvent1',NULL,NULL,'000000','图灵 2026 年 10 月病假申请',NULL,NULL,NULL,NULL,NULL,NULL),('b20afca7-f43e-11f1-9756-826fb3d69a51',2,'b20afca7-f43e-11f1-9756-826fb3d69a51','PR20261210-0004','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:13.741','2026-12-10 10:09:25.162',11421,'3','start','endMain',NULL,NULL,'000000','集团数据中心服务器采购',NULL,NULL,NULL,NULL,NULL,NULL),('baed4ea1-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','PR20261210-0005','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:28.646','2026-12-10 10:09:29.506',860,'3','start','endMain',NULL,NULL,'000000','行政部办公家具采购',NULL,NULL,NULL,NULL,NULL,NULL),('c4c54c29-f43e-11f1-9756-826fb3d69a51',2,'c4c54c29-f43e-11f1-9756-826fb3d69a51','PR20261210-0006','purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51','2026-12-10 10:09:45.161','2026-12-10 10:13:06.581',201420,'3','start','endSmall',NULL,NULL,'000000','研发部测试设备采购',NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `act_hi_procinst` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_taskinst`
--

DROP TABLE IF EXISTS `act_hi_taskinst`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_taskinst` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT '1',
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_DEF_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROPAGATED_STAGE_INST_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `STATE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ASSIGNEE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_TIME_` datetime(3) NOT NULL,
  `IN_PROGRESS_TIME_` datetime(3) DEFAULT NULL,
  `IN_PROGRESS_STARTED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CLAIM_TIME_` datetime(3) DEFAULT NULL,
  `CLAIMED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUSPENDED_TIME_` datetime(3) DEFAULT NULL,
  `SUSPENDED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `END_TIME_` datetime(3) DEFAULT NULL,
  `COMPLETED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DURATION_` bigint DEFAULT NULL,
  `DELETE_REASON_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PRIORITY_` int DEFAULT NULL,
  `IN_PROGRESS_DUE_DATE_` datetime(3) DEFAULT NULL,
  `DUE_DATE_` datetime(3) DEFAULT NULL,
  `FORM_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `LAST_UPDATED_TIME_` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_TASK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_TASK_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_TASK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_TASK_INST_PROCINST` (`PROC_INST_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_taskinst`
--

LOCK TABLES `act_hi_taskinst` WRITE;
/*!40000 ALTER TABLE `act_hi_taskinst` DISABLE KEYS */;
INSERT INTO `act_hi_taskinst` VALUES ('3cc38784-f43f-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeRecord','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务备案',NULL,NULL,NULL,'6','2026-12-10 10:13:06.476',NULL,NULL,'2026-12-10 10:13:06.559','6',NULL,NULL,'2026-12-10 10:13:06.570',NULL,94,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:13:06.570'),('3f36511e-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:06:01.077',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:06:01.242',NULL,165,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:01.242'),('3f4f0947-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:06:01.249',NULL,NULL,'2026-12-10 10:06:01.590','4',NULL,NULL,'2026-12-10 10:06:01.608',NULL,359,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:01.608'),('3f892c25-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeRecord','3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f331cca-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务备案',NULL,NULL,NULL,'6','2026-12-10 10:06:01.630',NULL,NULL,'2026-12-10 10:06:01.877','6',NULL,NULL,'2026-12-10 10:06:01.892',NULL,262,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:01.892'),('4f6f4d5e-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:06:28.303',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:06:28.351',NULL,48,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.351'),('4f76ee87-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:06:28.354',NULL,NULL,'2026-12-10 10:06:28.436','4',NULL,NULL,'2026-12-10 10:06:28.452',NULL,98,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.452'),('4f86f425-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeManager','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6f264a-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务经理审批',NULL,NULL,NULL,'5','2026-12-10 10:06:28.458',NULL,NULL,'2026-12-10 10:06:28.570','5',NULL,NULL,'2026-12-10 10:06:28.595',NULL,137,'Change activity to deptApprove',50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.595'),('4f9c50ef-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:06:28.599',NULL,NULL,'2026-12-10 10:06:28.708','4',NULL,NULL,'2026-12-10 10:06:28.723',NULL,124,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.723'),('4fb04e2c-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeManager','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务经理审批',NULL,NULL,NULL,'5','2026-12-10 10:06:28.730',NULL,NULL,'2026-12-10 10:06:28.786','5',NULL,NULL,'2026-12-10 10:06:28.797',NULL,67,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.797'),('4fbafc94-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'purchaseExec','4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f9c29db-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','采购执行',NULL,NULL,NULL,'9','2026-12-10 10:06:28.800',NULL,NULL,'2026-12-10 10:06:28.855','9',NULL,NULL,'2026-12-10 10:06:28.869',NULL,69,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:06:28.869'),('789b01ba-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:07:37.377',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:07:37.408',NULL,31,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:07:37.408'),('78a058f3-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','789ada9d-f43e-11f1-a19c-826fb3d69a51','789b01b6-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:07:37.412',NULL,NULL,'2026-12-10 10:07:37.483','4',NULL,NULL,'2026-12-10 10:07:37.494',NULL,82,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:07:37.494'),('78b1971d-f43e-11f1-a19c-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'legalReview','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','法务审查',NULL,NULL,NULL,'8','2026-12-10 10:07:37.524',NULL,NULL,'2026-12-10 10:07:52.974','8',NULL,NULL,'2026-12-10 10:07:52.986',NULL,15462,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:07:52.986'),('78b2f6b2-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeCountersign','789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe968-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务会签',NULL,NULL,NULL,'6','2026-12-10 10:07:37.533',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:07:52.903',NULL,15370,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:07:52.903'),('78b2f6b7-f43e-11f1-a19c-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeCountersign','789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe969-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务会签',NULL,NULL,NULL,'7','2026-12-10 10:07:37.534',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:07:52.853',NULL,15319,'Delete MI execution',50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:07:52.853'),('81e95cc9-f43e-11f1-a19c-826fb3d69a51',5,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'gmApprove','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','总经理审批',NULL,NULL,'8','8','2026-12-10 10:07:52.990',NULL,NULL,'2026-12-10 10:09:10.357','2',NULL,NULL,'2026-12-10 10:09:10.452',NULL,77462,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:10.452'),('8fefe7c9-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'managerApprove','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'created','部门经理审批',NULL,NULL,NULL,NULL,'2026-12-07 17:42:48.287',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:48.287'),('904f45e6-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'managerApprove','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'created','部门经理审批',NULL,NULL,NULL,NULL,'2026-12-07 17:42:48.912',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:48.912'),('90c2c843-f222-11f1-af28-1ee69f65e88f',3,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'managerApprove','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'1','2026-12-07 17:42:49.669',NULL,NULL,'2026-12-07 17:42:53.081','1',NULL,NULL,'2026-12-07 17:42:53.505',NULL,3836,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:53.505'),('9164fbc0-f222-11f1-af28-1ee69f65e88f',3,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'managerApprove','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'1','2026-12-07 17:42:50.732',NULL,NULL,'2026-12-07 17:42:56.876','1',NULL,NULL,'2026-12-07 17:42:57.307',NULL,6575,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:57.307'),('931a24da-f222-11f1-af28-1ee69f65e88f',2,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'hrRecord','90c25309-f222-11f1-af28-1ee69f65e88f','90c2a12f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'completed','人事备案',NULL,NULL,NULL,'1','2026-12-07 17:42:53.596',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-07 17:42:55.142',NULL,1546,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:55.142'),('95523a96-f222-11f1-af28-1ee69f65e88f',2,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'hrRecord','91643866-f222-11f1-af28-1ee69f65e88f','91645f7c-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,'completed','人事备案',NULL,NULL,NULL,'1','2026-12-07 17:42:57.319',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-07 17:42:58.959',NULL,1640,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-07 17:42:58.959'),('b01ac55e-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'purchaseExec','789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb1-f43e-11f1-a19c-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','采购执行',NULL,NULL,NULL,'9','2026-12-10 10:09:10.488',NULL,NULL,'2026-12-10 10:09:10.607','9',NULL,NULL,'2026-12-10 10:09:10.649',NULL,161,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:10.649'),('b20c3534-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:09:13.749',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:13.793',NULL,44,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:13.793'),('b213883d-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','b20afca7-f43e-11f1-9756-826fb3d69a51','b20c0e20-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:09:13.797',NULL,NULL,'2026-12-10 10:09:13.908','4',NULL,NULL,'2026-12-10 10:09:13.923',NULL,126,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:13.923'),('b22c3f77-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'legalReview','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','法务审查',NULL,NULL,NULL,'8','2026-12-10 10:09:13.959',NULL,NULL,'2026-12-10 10:09:24.807','8',NULL,NULL,'2026-12-10 10:09:24.823',NULL,10864,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:24.823'),('b22e896c-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeCountersign','b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c92-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务会签',NULL,NULL,NULL,'6','2026-12-10 10:09:13.974',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:24.365',NULL,10391,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:24.365'),('b22e8971-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeCountersign','b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c93-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务会签',NULL,NULL,NULL,'7','2026-12-10 10:09:13.974',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:24.576',NULL,10602,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:24.576'),('b8a70806-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'gmApprove','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','总经理审批',NULL,NULL,NULL,'2','2026-12-10 10:09:24.830',NULL,NULL,'2026-12-10 10:09:24.934','2',NULL,NULL,'2026-12-10 10:09:24.944',NULL,114,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:24.944'),('b8b95791-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'ceoApprove','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','总裁审批',NULL,NULL,NULL,'1','2026-12-10 10:09:24.950',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:25.072',NULL,122,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:25.072'),('b8cc6a68-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'purchaseExec','b20afca7-f43e-11f1-9756-826fb3d69a51','b22821bb-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','采购执行',NULL,NULL,NULL,'9','2026-12-10 10:09:25.075',NULL,NULL,'2026-12-10 10:09:25.138','9',NULL,NULL,'2026-12-10 10:09:25.149',NULL,74,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:25.149'),('baedc3de-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:09:28.648',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:28.698',NULL,50,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:28.698'),('baf5b327-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','baed4ea1-f43e-11f1-9756-826fb3d69a51','baed9cca-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:09:28.701',NULL,NULL,'2026-12-10 10:09:28.812','4',NULL,NULL,'2026-12-10 10:09:28.851',NULL,150,'Change activity to submitApply',50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:28.851'),('bb0d0bc2-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb0d0bc0-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:09:28.854',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:28.957',NULL,103,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:28.957'),('bb1dad9a-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb0d0bc0-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,NULL,'2026-12-10 10:09:28.963',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:29.054',NULL,91,'Change activity to submitApply',50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:29.054'),('bb2c0582-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:09:29.057',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:29.175',NULL,118,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:29.175'),('bb3eca3a-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:09:29.180',NULL,NULL,'2026-12-10 10:09:29.252','4',NULL,NULL,'2026-12-10 10:09:29.275',NULL,95,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:29.275'),('bb4ea8c7-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'financeManager','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','财务经理审批',NULL,NULL,NULL,'5','2026-12-10 10:09:29.284',NULL,NULL,'2026-12-10 10:09:29.397','5',NULL,NULL,'2026-12-10 10:09:29.411',NULL,127,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:29.411'),('bb62a600-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'purchaseExec','baed4ea1-f43e-11f1-9756-826fb3d69a51','bb2c0580-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','采购执行',NULL,NULL,NULL,'9','2026-12-10 10:09:29.415',NULL,NULL,'2026-12-10 10:09:29.482','9',NULL,NULL,'2026-12-10 10:09:29.492',NULL,77,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:29.492'),('c4c5e876-f43e-11f1-9756-826fb3d69a51',2,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'submitApply','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','提交申请',NULL,NULL,NULL,'3','2026-12-10 10:09:45.164',NULL,NULL,NULL,NULL,NULL,NULL,'2026-12-10 10:09:45.256',NULL,92,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:09:45.256'),('c4d578df-f43e-11f1-9756-826fb3d69a51',3,'purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',NULL,'deptApprove','c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c5c162-f43e-11f1-9756-826fb3d69a51',NULL,NULL,NULL,NULL,NULL,'completed','部门经理审批',NULL,NULL,NULL,'4','2026-12-10 10:09:45.267',NULL,NULL,'2026-12-10 10:13:06.454','4',NULL,NULL,'2026-12-10 10:13:06.469',NULL,201202,NULL,50,NULL,NULL,NULL,NULL,'000000','2026-12-10 10:13:06.469');
/*!40000 ALTER TABLE `act_hi_taskinst` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_tsk_log`
--

DROP TABLE IF EXISTS `act_hi_tsk_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_tsk_log` (
  `ID_` bigint NOT NULL AUTO_INCREMENT,
  `TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `TIME_STAMP_` timestamp(3) NOT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DATA_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_ACT_HI_TSK_LOG_TASK` (`TASK_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_tsk_log`
--

LOCK TABLES `act_hi_tsk_log` WRITE;
/*!40000 ALTER TABLE `act_hi_tsk_log` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_hi_tsk_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_hi_varinst`
--

DROP TABLE IF EXISTS `act_hi_varinst`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_hi_varinst` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT '1',
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `VAR_TYPE_` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BYTEARRAY_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DOUBLE_` double DEFAULT NULL,
  `LONG_` bigint DEFAULT NULL,
  `TEXT_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TEXT2_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `META_INFO_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` datetime(3) DEFAULT NULL,
  `LAST_UPDATED_TIME_` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_HI_PROCVAR_NAME_TYPE` (`NAME_`,`VAR_TYPE_`),
  KEY `ACT_IDX_HI_VAR_SCOPE_ID_TYPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_VAR_SUB_ID_TYPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_HI_PROCVAR_PROC_INST` (`PROC_INST_ID_`),
  KEY `ACT_IDX_HI_PROCVAR_TASK_ID` (`TASK_ID_`),
  KEY `ACT_IDX_HI_PROCVAR_EXE` (`EXECUTION_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_hi_varinst`
--

LOCK TABLES `act_hi_varinst` WRITE;
/*!40000 ALTER TABLE `act_hi_varinst` DISABLE KEYS */;
INSERT INTO `act_hi_varinst` VALUES ('3f3120f2-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:06:01.056','2026-12-10 10:06:01.066'),('3f31e444-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:06:01.058','2026-12-10 10:06:01.058'),('3f32f5b5-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,3000,NULL,NULL,NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.066'),('3f331cc6-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0001',NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.066'),('3f331cc7-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部办公设备采购',NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.066'),('3f331cc8-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'办公设备',NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.066'),('3f331cc9-f43e-11f1-a19c-826fb3d69a51',0,'3f3120f1-f43e-11f1-a19c-826fb3d69a51','3f3120f1-f43e-11f1-a19c-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:06:01.066','2026-12-10 10:06:01.066'),('4f6eff32-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2644-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2645-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,30000,NULL,NULL,NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2646-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0002',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2647-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'市场部展会物料采购',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2648-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'市场物料',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('4f6f2649-f43e-11f1-a19c-826fb3d69a51',0,'4f6eff31-f43e-11f1-a19c-826fb3d69a51','4f6eff31-f43e-11f1-a19c-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:06:28.303','2026-12-10 10:06:28.303'),('789ada9e-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:07:37.376','2026-12-10 10:07:37.376'),('789adaa0-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:07:37.376','2026-12-10 10:07:37.376'),('789adaa1-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,80000,NULL,NULL,NULL,NULL,'2026-12-10 10:07:37.376','2026-12-10 10:07:37.376'),('789adaa2-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0003',NULL,NULL,'2026-12-10 10:07:37.376','2026-12-10 10:07:37.376'),('789adaa3-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'生产线自动化设备采购',NULL,NULL,'2026-12-10 10:07:37.376','2026-12-10 10:07:37.376'),('789b01b4-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'生产设备',NULL,NULL,'2026-12-10 10:07:37.377','2026-12-10 10:07:37.377'),('789b01b5-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','789ada9d-f43e-11f1-a19c-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:07:37.377','2026-12-10 10:07:37.377'),('78af9b45-f43e-11f1-a19c-826fb3d69a51',1,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb4-f43e-11f1-a19c-826fb3d69a51',NULL,'nrOfInstances','integer',NULL,NULL,NULL,NULL,NULL,1,'1',NULL,NULL,'2026-12-10 10:07:37.512','2026-12-10 10:07:52.854'),('78afe966-f43e-11f1-a19c-826fb3d69a51',1,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb4-f43e-11f1-a19c-826fb3d69a51',NULL,'nrOfCompletedInstances','integer',NULL,NULL,NULL,NULL,NULL,1,'1',NULL,NULL,'2026-12-10 10:07:37.514','2026-12-10 10:07:52.918'),('78afe967-f43e-11f1-a19c-826fb3d69a51',1,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78ae3bb4-f43e-11f1-a19c-826fb3d69a51',NULL,'nrOfActiveInstances','integer',NULL,NULL,NULL,NULL,NULL,0,'0',NULL,NULL,'2026-12-10 10:07:37.514','2026-12-10 10:07:52.918'),('78b085aa-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe968-f43e-11f1-a19c-826fb3d69a51',NULL,'financeApprover','string',NULL,NULL,NULL,NULL,NULL,NULL,'6',NULL,NULL,'2026-12-10 10:07:37.518','2026-12-10 10:07:37.518'),('78b1700b-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe969-f43e-11f1-a19c-826fb3d69a51',NULL,'financeApprover','string',NULL,NULL,NULL,NULL,NULL,NULL,'7',NULL,NULL,'2026-12-10 10:07:37.524','2026-12-10 10:07:37.524'),('78b2cfa0-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe968-f43e-11f1-a19c-826fb3d69a51',NULL,'loopCounter','integer',NULL,NULL,NULL,NULL,NULL,0,'0',NULL,NULL,'2026-12-10 10:07:37.533','2026-12-10 10:07:37.533'),('78b2f6b5-f43e-11f1-a19c-826fb3d69a51',0,'789ada9d-f43e-11f1-a19c-826fb3d69a51','78afe969-f43e-11f1-a19c-826fb3d69a51',NULL,'loopCounter','integer',NULL,NULL,NULL,NULL,NULL,1,'1',NULL,NULL,'2026-12-10 10:07:37.534','2026-12-10 10:07:37.534'),('8fef4b81-f222-11f1-af28-1ee69f65e88f',0,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,'reason','string',NULL,NULL,NULL,NULL,NULL,NULL,'陪同家人赴青岛度假, 产品线工作已交接给黄仁勋',NULL,NULL,'2026-12-07 17:42:48.283','2026-12-07 17:42:48.283'),('8fef7292-f222-11f1-af28-1ee69f65e88f',0,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,'days','integer',NULL,NULL,NULL,NULL,NULL,5,'5',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284'),('8fef7293-f222-11f1-af28-1ee69f65e88f',0,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,'leaveType','string',NULL,NULL,NULL,NULL,NULL,NULL,'年假',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284'),('8fef7294-f222-11f1-af28-1ee69f65e88f',0,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 12 月年假申请',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284'),('904f1ece-f222-11f1-af28-1ee69f65e88f',0,'904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,'reason','string',NULL,NULL,NULL,NULL,NULL,NULL,'11 月版本冲刺连续加班, 申请调休两天',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911'),('904f1ecf-f222-11f1-af28-1ee69f65e88f',0,'904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,'days','integer',NULL,NULL,NULL,NULL,NULL,2,'2',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911'),('904f1ed0-f222-11f1-af28-1ee69f65e88f',0,'904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,'leaveType','string',NULL,NULL,NULL,NULL,NULL,NULL,'调休',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911'),('904f1ed1-f222-11f1-af28-1ee69f65e88f',0,'904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 12 月调休申请',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911'),('90c27a1b-f222-11f1-af28-1ee69f65e88f',0,'90c25309-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,'reason','string',NULL,NULL,NULL,NULL,NULL,NULL,'办理房屋过户手续, 需请假一天',NULL,NULL,'2026-12-07 17:42:49.667','2026-12-07 17:42:49.667'),('90c27a1c-f222-11f1-af28-1ee69f65e88f',0,'90c25309-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,'days','integer',NULL,NULL,NULL,NULL,NULL,1,'1',NULL,NULL,'2026-12-07 17:42:49.667','2026-12-07 17:42:49.667'),('90c2a12d-f222-11f1-af28-1ee69f65e88f',0,'90c25309-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,'leaveType','string',NULL,NULL,NULL,NULL,NULL,NULL,'事假',NULL,NULL,'2026-12-07 17:42:49.668','2026-12-07 17:42:49.668'),('90c2a12e-f222-11f1-af28-1ee69f65e88f',0,'90c25309-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 11 月事假申请',NULL,NULL,'2026-12-07 17:42:49.668','2026-12-07 17:42:49.668'),('91643868-f222-11f1-af28-1ee69f65e88f',0,'91643866-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f',NULL,'reason','string',NULL,NULL,NULL,NULL,NULL,NULL,'感冒发热, 遵医嘱居家休息两天',NULL,NULL,'2026-12-07 17:42:50.727','2026-12-07 17:42:50.727'),('91645f79-f222-11f1-af28-1ee69f65e88f',0,'91643866-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f',NULL,'days','integer',NULL,NULL,NULL,NULL,NULL,2,'2',NULL,NULL,'2026-12-07 17:42:50.728','2026-12-07 17:42:50.728'),('91645f7a-f222-11f1-af28-1ee69f65e88f',0,'91643866-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f',NULL,'leaveType','string',NULL,NULL,NULL,NULL,NULL,NULL,'病假',NULL,NULL,'2026-12-07 17:42:50.728','2026-12-07 17:42:50.728'),('91645f7b-f222-11f1-af28-1ee69f65e88f',0,'91643866-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 10 月病假申请',NULL,NULL,'2026-12-07 17:42:50.728','2026-12-07 17:42:50.728'),('93095bf6-f222-11f1-af28-1ee69f65e88f',1,'90c25309-f222-11f1-af28-1ee69f65e88f','90c25309-f222-11f1-af28-1ee69f65e88f',NULL,'comment','string',NULL,NULL,NULL,NULL,NULL,NULL,'已备案, 年假额度已核减, 工资按事假规则核算',NULL,NULL,'2026-12-07 17:42:53.487','2026-12-07 17:42:55.123'),('954f2d52-f222-11f1-af28-1ee69f65e88f',1,'91643866-f222-11f1-af28-1ee69f65e88f','91643866-f222-11f1-af28-1ee69f65e88f',NULL,'comment','string',NULL,NULL,NULL,NULL,NULL,NULL,'已备案, 按病假工资规则核算',NULL,NULL,'2026-12-07 17:42:57.300','2026-12-07 17:42:58.949'),('b20afca8-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:09:13.743','2026-12-10 10:09:13.748'),('b20b4aca-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:09:13.743','2026-12-10 10:09:13.743'),('b20c0e1b-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,300000,NULL,NULL,NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.748'),('b20c0e1c-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0004',NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.748'),('b20c0e1d-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'集团数据中心服务器采购',NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.748'),('b20c0e1e-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'IT 设备',NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.748'),('b20c0e1f-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b20afca7-f43e-11f1-9756-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:09:13.748','2026-12-10 10:09:13.748'),('b229f67f-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22821be-f43e-11f1-9756-826fb3d69a51',NULL,'nrOfInstances','integer',NULL,NULL,NULL,NULL,NULL,2,'2',NULL,NULL,'2026-12-10 10:09:13.944','2026-12-10 10:09:13.944'),('b22a1c90-f43e-11f1-9756-826fb3d69a51',1,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22821be-f43e-11f1-9756-826fb3d69a51',NULL,'nrOfCompletedInstances','integer',NULL,NULL,NULL,NULL,NULL,2,'2',NULL,NULL,'2026-12-10 10:09:13.945','2026-12-10 10:09:24.616'),('b22a1c91-f43e-11f1-9756-826fb3d69a51',1,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22821be-f43e-11f1-9756-826fb3d69a51',NULL,'nrOfActiveInstances','integer',NULL,NULL,NULL,NULL,NULL,0,'0',NULL,NULL,'2026-12-10 10:09:13.945','2026-12-10 10:09:24.617'),('b22b2e04-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c92-f43e-11f1-9756-826fb3d69a51',NULL,'financeApprover','string',NULL,NULL,NULL,NULL,NULL,NULL,'6',NULL,NULL,'2026-12-10 10:09:13.952','2026-12-10 10:09:13.952'),('b22c3f75-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c93-f43e-11f1-9756-826fb3d69a51',NULL,'financeApprover','string',NULL,NULL,NULL,NULL,NULL,NULL,'7',NULL,NULL,'2026-12-10 10:09:13.959','2026-12-10 10:09:13.959'),('b22e896a-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c92-f43e-11f1-9756-826fb3d69a51',NULL,'loopCounter','integer',NULL,NULL,NULL,NULL,NULL,0,'0',NULL,NULL,'2026-12-10 10:09:13.974','2026-12-10 10:09:13.974'),('b22e896f-f43e-11f1-9756-826fb3d69a51',0,'b20afca7-f43e-11f1-9756-826fb3d69a51','b22a1c93-f43e-11f1-9756-826fb3d69a51',NULL,'loopCounter','integer',NULL,NULL,NULL,NULL,NULL,1,'1',NULL,NULL,'2026-12-10 10:09:13.974','2026-12-10 10:09:13.974'),('baed4ea2-f43e-11f1-9756-826fb3d69a51',0,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:09:28.646','2026-12-10 10:09:28.648'),('baed75b4-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:09:28.647','2026-12-10 10:09:29.149'),('baed75b5-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,15000,NULL,NULL,NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:29.152'),('baed9cc6-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0005',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:29.153'),('baed9cc7-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'行政部办公家具采购(补充比价)',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:29.155'),('baed9cc8-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'办公家具',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:29.155'),('baed9cc9-f43e-11f1-9756-826fb3d69a51',2,'baed4ea1-f43e-11f1-9756-826fb3d69a51','baed4ea1-f43e-11f1-9756-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:09:28.648','2026-12-10 10:09:29.156'),('c4c54c2a-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'initiator','string',NULL,NULL,NULL,NULL,NULL,NULL,'3',NULL,NULL,'2026-12-10 10:09:45.162','2026-12-10 10:09:45.163'),('c4c59a4c-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'deptName','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部门',NULL,NULL,'2026-12-10 10:09:45.163','2026-12-10 10:09:45.163'),('c4c59a4d-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'amount','double',NULL,NULL,NULL,NULL,3000,NULL,NULL,NULL,NULL,'2026-12-10 10:09:45.163','2026-12-10 10:09:45.163'),('c4c59a4e-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'requestNo','string',NULL,NULL,NULL,NULL,NULL,NULL,'PR20261210-0006',NULL,NULL,'2026-12-10 10:09:45.163','2026-12-10 10:09:45.163'),('c4c59a4f-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'title','string',NULL,NULL,NULL,NULL,NULL,NULL,'研发部测试设备采购',NULL,NULL,'2026-12-10 10:09:45.163','2026-12-10 10:09:45.163'),('c4c59a50-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'category','string',NULL,NULL,NULL,NULL,NULL,NULL,'办公设备',NULL,NULL,'2026-12-10 10:09:45.164','2026-12-10 10:09:45.164'),('c4c5c161-f43e-11f1-9756-826fb3d69a51',0,'c4c54c29-f43e-11f1-9756-826fb3d69a51','c4c54c29-f43e-11f1-9756-826fb3d69a51',NULL,'applicant','string',NULL,NULL,NULL,NULL,NULL,NULL,'黄仁勋',NULL,NULL,'2026-12-10 10:09:45.164','2026-12-10 10:09:45.164');
/*!40000 ALTER TABLE `act_hi_varinst` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_bytearray`
--

DROP TABLE IF EXISTS `act_id_bytearray`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_bytearray` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BYTES_` longblob,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_bytearray`
--

LOCK TABLES `act_id_bytearray` WRITE;
/*!40000 ALTER TABLE `act_id_bytearray` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_bytearray` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_group`
--

DROP TABLE IF EXISTS `act_id_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_group` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_group`
--

LOCK TABLES `act_id_group` WRITE;
/*!40000 ALTER TABLE `act_id_group` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_group` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_info`
--

DROP TABLE IF EXISTS `act_id_info`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_info` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `USER_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `VALUE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PASSWORD_` longblob,
  `PARENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_info`
--

LOCK TABLES `act_id_info` WRITE;
/*!40000 ALTER TABLE `act_id_info` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_info` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_membership`
--

DROP TABLE IF EXISTS `act_id_membership`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_membership` (
  `USER_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `GROUP_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  PRIMARY KEY (`USER_ID_`,`GROUP_ID_`),
  KEY `ACT_FK_MEMB_GROUP` (`GROUP_ID_`),
  CONSTRAINT `ACT_FK_MEMB_GROUP` FOREIGN KEY (`GROUP_ID_`) REFERENCES `act_id_group` (`ID_`),
  CONSTRAINT `ACT_FK_MEMB_USER` FOREIGN KEY (`USER_ID_`) REFERENCES `act_id_user` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_membership`
--

LOCK TABLES `act_id_membership` WRITE;
/*!40000 ALTER TABLE `act_id_membership` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_membership` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_priv`
--

DROP TABLE IF EXISTS `act_id_priv`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_priv` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_UNIQ_PRIV_NAME` (`NAME_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_priv`
--

LOCK TABLES `act_id_priv` WRITE;
/*!40000 ALTER TABLE `act_id_priv` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_priv` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_priv_mapping`
--

DROP TABLE IF EXISTS `act_id_priv_mapping`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_priv_mapping` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `PRIV_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `GROUP_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_FK_PRIV_MAPPING` (`PRIV_ID_`),
  KEY `ACT_IDX_PRIV_USER` (`USER_ID_`),
  KEY `ACT_IDX_PRIV_GROUP` (`GROUP_ID_`),
  CONSTRAINT `ACT_FK_PRIV_MAPPING` FOREIGN KEY (`PRIV_ID_`) REFERENCES `act_id_priv` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_priv_mapping`
--

LOCK TABLES `act_id_priv_mapping` WRITE;
/*!40000 ALTER TABLE `act_id_priv_mapping` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_priv_mapping` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_property`
--

DROP TABLE IF EXISTS `act_id_property`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_property` (
  `NAME_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `VALUE_` varchar(300) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REV_` int DEFAULT NULL,
  PRIMARY KEY (`NAME_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_property`
--

LOCK TABLES `act_id_property` WRITE;
/*!40000 ALTER TABLE `act_id_property` DISABLE KEYS */;
INSERT INTO `act_id_property` VALUES ('schema.version','7.2.0.2',1);
/*!40000 ALTER TABLE `act_id_property` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_token`
--

DROP TABLE IF EXISTS `act_id_token`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_token` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `TOKEN_VALUE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TOKEN_DATE_` timestamp(3) NULL DEFAULT NULL,
  `IP_ADDRESS_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `USER_AGENT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TOKEN_DATA_` varchar(2000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_token`
--

LOCK TABLES `act_id_token` WRITE;
/*!40000 ALTER TABLE `act_id_token` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_token` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_id_user`
--

DROP TABLE IF EXISTS `act_id_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_id_user` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `FIRST_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `LAST_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DISPLAY_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EMAIL_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PWD_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PICTURE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_id_user`
--

LOCK TABLES `act_id_user` WRITE;
/*!40000 ALTER TABLE `act_id_user` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_id_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_procdef_info`
--

DROP TABLE IF EXISTS `act_procdef_info`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_procdef_info` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `INFO_JSON_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_UNIQ_INFO_PROCDEF` (`PROC_DEF_ID_`),
  KEY `ACT_IDX_INFO_PROCDEF` (`PROC_DEF_ID_`),
  KEY `ACT_FK_INFO_JSON_BA` (`INFO_JSON_ID_`),
  CONSTRAINT `ACT_FK_INFO_JSON_BA` FOREIGN KEY (`INFO_JSON_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_INFO_PROCDEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_procdef_info`
--

LOCK TABLES `act_procdef_info` WRITE;
/*!40000 ALTER TABLE `act_procdef_info` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_procdef_info` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_re_deployment`
--

DROP TABLE IF EXISTS `act_re_deployment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_re_deployment` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `DEPLOY_TIME_` timestamp(3) NULL DEFAULT NULL,
  `DERIVED_FROM_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DERIVED_FROM_ROOT_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_DEPLOYMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ENGINE_VERSION_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_re_deployment`
--

LOCK TABLES `act_re_deployment` WRITE;
/*!40000 ALTER TABLE `act_re_deployment` DISABLE KEYS */;
INSERT INTO `act_re_deployment` VALUES ('210fa87d-f43e-11f1-a19c-826fb3d69a51','采购申请审批',NULL,'purchase_approval','000000','2026-12-10 02:05:10.502',NULL,NULL,'210fa87d-f43e-11f1-a19c-826fb3d69a51',NULL),('64a8cdae-f222-11f1-af28-1ee69f65e88f','员工请假审批流程',NULL,'leave_approval','000000','2026-12-07 09:41:35.679',NULL,NULL,'64a8cdae-f222-11f1-af28-1ee69f65e88f',NULL);
/*!40000 ALTER TABLE `act_re_deployment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_re_model`
--

DROP TABLE IF EXISTS `act_re_model`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_re_model` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LAST_UPDATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `VERSION_` int DEFAULT NULL,
  `META_INFO_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DEPLOYMENT_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EDITOR_SOURCE_VALUE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EDITOR_SOURCE_EXTRA_VALUE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_FK_MODEL_SOURCE` (`EDITOR_SOURCE_VALUE_ID_`),
  KEY `ACT_FK_MODEL_SOURCE_EXTRA` (`EDITOR_SOURCE_EXTRA_VALUE_ID_`),
  KEY `ACT_FK_MODEL_DEPLOYMENT` (`DEPLOYMENT_ID_`),
  CONSTRAINT `ACT_FK_MODEL_DEPLOYMENT` FOREIGN KEY (`DEPLOYMENT_ID_`) REFERENCES `act_re_deployment` (`ID_`),
  CONSTRAINT `ACT_FK_MODEL_SOURCE` FOREIGN KEY (`EDITOR_SOURCE_VALUE_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_MODEL_SOURCE_EXTRA` FOREIGN KEY (`EDITOR_SOURCE_EXTRA_VALUE_ID_`) REFERENCES `act_ge_bytearray` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_re_model`
--

LOCK TABLES `act_re_model` WRITE;
/*!40000 ALTER TABLE `act_re_model` DISABLE KEYS */;
INSERT INTO `act_re_model` VALUES ('189eb55b-f43e-11f1-a19c-826fb3d69a51',3,'采购申请审批','purchase_approval','business','2026-12-10 02:04:56.340','2026-12-10 02:05:10.428',1,NULL,NULL,'18a03bfc-f43e-11f1-a19c-826fb3d69a51',NULL,'000000'),('430a31da-f221-11f1-af28-1ee69f65e88f',5,'员工请假审批流程','leave_approval','人事管理','2026-12-07 09:33:29.770','2026-12-07 09:42:46.310',1,NULL,NULL,'4326e19b-f221-11f1-af28-1ee69f65e88f',NULL,'000000');
/*!40000 ALTER TABLE `act_re_model` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_re_procdef`
--

DROP TABLE IF EXISTS `act_re_procdef`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_re_procdef` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `VERSION_` int NOT NULL,
  `DEPLOYMENT_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RESOURCE_NAME_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DGRM_RESOURCE_NAME_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HAS_START_FORM_KEY_` tinyint DEFAULT NULL,
  `HAS_GRAPHICAL_NOTATION_` tinyint DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `ENGINE_VERSION_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DERIVED_FROM_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DERIVED_FROM_ROOT_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DERIVED_VERSION_` int NOT NULL DEFAULT '0',
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_UNIQ_PROCDEF` (`KEY_`,`VERSION_`,`DERIVED_VERSION_`,`TENANT_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_re_procdef`
--

LOCK TABLES `act_re_procdef` WRITE;
/*!40000 ALTER TABLE `act_re_procdef` DISABLE KEYS */;
INSERT INTO `act_re_procdef` VALUES ('leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',1,'http://turingfactory.com/leave','员工请假审批流程','leave_approval',1,'64a8cdae-f222-11f1-af28-1ee69f65e88f','leave_approval.bpmn20.xml','leave_approval.leave_approval.png',NULL,0,1,1,'000000',NULL,NULL,NULL,0),('purchase_approval:1:2145aca0-f43e-11f1-a19c-826fb3d69a51',1,'http://www.turing.com/purchase','采购申请审批','purchase_approval',1,'210fa87d-f43e-11f1-a19c-826fb3d69a51','purchase_approval.bpmn20.xml','purchase_approval.purchase_approval.png',NULL,0,1,1,'000000',NULL,NULL,NULL,0);
/*!40000 ALTER TABLE `act_re_procdef` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_actinst`
--

DROP TABLE IF EXISTS `act_ru_actinst`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_actinst` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT '1',
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CALL_PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `ASSIGNEE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `COMPLETED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_TIME_` datetime(3) NOT NULL,
  `END_TIME_` datetime(3) DEFAULT NULL,
  `DURATION_` bigint DEFAULT NULL,
  `TRANSACTION_ORDER_` int DEFAULT NULL,
  `DELETE_REASON_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_RU_ACTI_START` (`START_TIME_`),
  KEY `ACT_IDX_RU_ACTI_END` (`END_TIME_`),
  KEY `ACT_IDX_RU_ACTI_PROC` (`PROC_INST_ID_`),
  KEY `ACT_IDX_RU_ACTI_PROC_ACT` (`PROC_INST_ID_`,`ACT_ID_`),
  KEY `ACT_IDX_RU_ACTI_EXEC` (`EXECUTION_ID_`),
  KEY `ACT_IDX_RU_ACTI_EXEC_ACT` (`EXECUTION_ID_`,`ACT_ID_`),
  KEY `ACT_IDX_RU_ACTI_TASK` (`TASK_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_actinst`
--

LOCK TABLES `act_ru_actinst` WRITE;
/*!40000 ALTER TABLE `act_ru_actinst` DISABLE KEYS */;
INSERT INTO `act_ru_actinst` VALUES ('8fef7296-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284',0,1,NULL,'000000'),('8fef7297-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:48.284','2026-12-07 17:42:48.284',0,2,NULL,'000000'),('8fef7298-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef7295-f222-11f1-af28-1ee69f65e88f','managerApprove','8fefe7c9-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask',NULL,NULL,'2026-12-07 17:42:48.284',NULL,NULL,3,NULL,'000000'),('904f1ed3-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','startEvent1',NULL,NULL,'员工发起','startEvent',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911',0,1,NULL,'000000'),('904f1ed4-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','flow1',NULL,NULL,NULL,'sequenceFlow',NULL,NULL,'2026-12-07 17:42:48.911','2026-12-07 17:42:48.911',0,2,NULL,'000000'),('904f1ed5-f222-11f1-af28-1ee69f65e88f',1,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','904f1ed2-f222-11f1-af28-1ee69f65e88f','managerApprove','904f45e6-f222-11f1-af28-1ee69f65e88f',NULL,'部门经理审批','userTask',NULL,NULL,'2026-12-07 17:42:48.911',NULL,NULL,3,NULL,'000000');
/*!40000 ALTER TABLE `act_ru_actinst` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_deadletter_job`
--

DROP TABLE IF EXISTS `act_ru_deadletter_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_deadletter_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EXCLUSIVE_` tinyint(1) DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CORRELATION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DUEDATE_` timestamp(3) NULL DEFAULT NULL,
  `REPEAT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_DEADLETTER_JOB_EXCEPTION_STACK_ID` (`EXCEPTION_STACK_ID_`),
  KEY `ACT_IDX_DEADLETTER_JOB_CUSTOM_VALUES_ID` (`CUSTOM_VALUES_ID_`),
  KEY `ACT_IDX_DEADLETTER_JOB_CORRELATION_ID` (`CORRELATION_ID_`),
  KEY `ACT_IDX_DJOB_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_DJOB_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_DJOB_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_DEADLETTER_JOB_EXECUTION` (`EXECUTION_ID_`),
  KEY `ACT_FK_DEADLETTER_JOB_PROCESS_INSTANCE` (`PROCESS_INSTANCE_ID_`),
  KEY `ACT_FK_DEADLETTER_JOB_PROC_DEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_DEADLETTER_JOB_CUSTOM_VALUES` FOREIGN KEY (`CUSTOM_VALUES_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_DEADLETTER_JOB_EXCEPTION` FOREIGN KEY (`EXCEPTION_STACK_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_DEADLETTER_JOB_EXECUTION` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_DEADLETTER_JOB_PROC_DEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_DEADLETTER_JOB_PROCESS_INSTANCE` FOREIGN KEY (`PROCESS_INSTANCE_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_deadletter_job`
--

LOCK TABLES `act_ru_deadletter_job` WRITE;
/*!40000 ALTER TABLE `act_ru_deadletter_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_deadletter_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_entitylink`
--

DROP TABLE IF EXISTS `act_ru_entitylink`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_entitylink` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CREATE_TIME_` datetime(3) DEFAULT NULL,
  `LINK_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REF_SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ROOT_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ROOT_SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HIERARCHY_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_ENT_LNK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_ENT_LNK_REF_SCOPE` (`REF_SCOPE_ID_`,`REF_SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_ENT_LNK_ROOT_SCOPE` (`ROOT_SCOPE_ID_`,`ROOT_SCOPE_TYPE_`,`LINK_TYPE_`),
  KEY `ACT_IDX_ENT_LNK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`,`LINK_TYPE_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_entitylink`
--

LOCK TABLES `act_ru_entitylink` WRITE;
/*!40000 ALTER TABLE `act_ru_entitylink` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_entitylink` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_event_subscr`
--

DROP TABLE IF EXISTS `act_ru_event_subscr`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_event_subscr` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `EVENT_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EVENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACTIVITY_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CONFIGURATION_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATED_` timestamp(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `LOCK_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_EVENT_SUBSCR_CONFIG_` (`CONFIGURATION_`),
  KEY `ACT_IDX_EVENT_SUBSCR_EXEC_ID` (`EXECUTION_ID_`),
  KEY `ACT_IDX_EVENT_SUBSCR_PROC_ID` (`PROC_INST_ID_`),
  KEY `ACT_IDX_EVENT_SUBSCR_SCOPEREF_` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  CONSTRAINT `ACT_FK_EVENT_EXEC` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_event_subscr`
--

LOCK TABLES `act_ru_event_subscr` WRITE;
/*!40000 ALTER TABLE `act_ru_event_subscr` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_event_subscr` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_execution`
--

DROP TABLE IF EXISTS `act_ru_execution`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_execution` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BUSINESS_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUPER_EXEC_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ROOT_PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `IS_ACTIVE_` tinyint DEFAULT NULL,
  `IS_CONCURRENT_` tinyint DEFAULT NULL,
  `IS_SCOPE_` tinyint DEFAULT NULL,
  `IS_EVENT_SCOPE_` tinyint DEFAULT NULL,
  `IS_MI_ROOT_` tinyint DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `CACHED_ENT_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_ACT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `START_TIME_` datetime(3) DEFAULT NULL,
  `START_USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `LOCK_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `IS_COUNT_ENABLED_` tinyint DEFAULT NULL,
  `EVT_SUBSCR_COUNT_` int DEFAULT NULL,
  `TASK_COUNT_` int DEFAULT NULL,
  `JOB_COUNT_` int DEFAULT NULL,
  `TIMER_JOB_COUNT_` int DEFAULT NULL,
  `SUSP_JOB_COUNT_` int DEFAULT NULL,
  `DEADLETTER_JOB_COUNT_` int DEFAULT NULL,
  `EXTERNAL_WORKER_JOB_COUNT_` int DEFAULT NULL,
  `VAR_COUNT_` int DEFAULT NULL,
  `ID_LINK_COUNT_` int DEFAULT NULL,
  `CALLBACK_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CALLBACK_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REFERENCE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `REFERENCE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROPAGATED_STAGE_INST_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BUSINESS_STATUS_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_EXEC_BUSKEY` (`BUSINESS_KEY_`),
  KEY `ACT_IDC_EXEC_ROOT` (`ROOT_PROC_INST_ID_`),
  KEY `ACT_IDX_EXEC_REF_ID_` (`REFERENCE_ID_`),
  KEY `ACT_FK_EXE_PROCINST` (`PROC_INST_ID_`),
  KEY `ACT_FK_EXE_PARENT` (`PARENT_ID_`),
  KEY `ACT_FK_EXE_SUPER` (`SUPER_EXEC_`),
  KEY `ACT_FK_EXE_PROCDEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_EXE_PARENT` FOREIGN KEY (`PARENT_ID_`) REFERENCES `act_ru_execution` (`ID_`) ON DELETE CASCADE,
  CONSTRAINT `ACT_FK_EXE_PROCDEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_EXE_PROCINST` FOREIGN KEY (`PROC_INST_ID_`) REFERENCES `act_ru_execution` (`ID_`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `ACT_FK_EXE_SUPER` FOREIGN KEY (`SUPER_EXEC_`) REFERENCES `act_ru_execution` (`ID_`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_execution`
--

LOCK TABLES `act_ru_execution` WRITE;
/*!40000 ALTER TABLE `act_ru_execution` DISABLE KEYS */;
INSERT INTO `act_ru_execution` VALUES ('8fef4b7f-f222-11f1-af28-1ee69f65e88f',1,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','LEAVE-202612-001',NULL,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,1,0,1,0,0,1,NULL,'000000','图灵 2026 年 12 月年假申请','startEvent1','2026-12-07 17:42:48.283','1',NULL,NULL,1,0,0,0,0,0,0,0,0,0,NULL,NULL,NULL,NULL,NULL,NULL),('8fef7295-f222-11f1-af28-1ee69f65e88f',1,'8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'8fef4b7f-f222-11f1-af28-1ee69f65e88f','managerApprove',1,0,0,0,0,1,NULL,'000000',NULL,NULL,'2026-12-07 17:42:48.284',NULL,NULL,NULL,1,0,1,0,0,0,0,0,0,0,NULL,NULL,NULL,NULL,NULL,NULL),('904ef7bc-f222-11f1-af28-1ee69f65e88f',1,'904ef7bc-f222-11f1-af28-1ee69f65e88f','LEAVE-202612-002',NULL,'leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,1,0,1,0,0,1,NULL,'000000','图灵 2026 年 12 月调休申请','startEvent1','2026-12-07 17:42:48.910','1',NULL,NULL,1,0,0,0,0,0,0,0,0,0,NULL,NULL,NULL,NULL,NULL,NULL),('904f1ed2-f222-11f1-af28-1ee69f65e88f',1,'904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,'904ef7bc-f222-11f1-af28-1ee69f65e88f','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,'904ef7bc-f222-11f1-af28-1ee69f65e88f','managerApprove',1,0,0,0,0,1,NULL,'000000',NULL,NULL,'2026-12-07 17:42:48.911',NULL,NULL,NULL,1,0,1,0,0,0,0,0,0,0,NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `act_ru_execution` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_external_job`
--

DROP TABLE IF EXISTS `act_ru_external_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_external_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `LOCK_EXP_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCLUSIVE_` tinyint(1) DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CORRELATION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RETRIES_` int DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DUEDATE_` timestamp(3) NULL DEFAULT NULL,
  `REPEAT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_EXTERNAL_JOB_EXCEPTION_STACK_ID` (`EXCEPTION_STACK_ID_`),
  KEY `ACT_IDX_EXTERNAL_JOB_CUSTOM_VALUES_ID` (`CUSTOM_VALUES_ID_`),
  KEY `ACT_IDX_EXTERNAL_JOB_CORRELATION_ID` (`CORRELATION_ID_`),
  KEY `ACT_IDX_EJOB_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_EJOB_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_EJOB_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  CONSTRAINT `ACT_FK_EXTERNAL_JOB_CUSTOM_VALUES` FOREIGN KEY (`CUSTOM_VALUES_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_EXTERNAL_JOB_EXCEPTION` FOREIGN KEY (`EXCEPTION_STACK_ID_`) REFERENCES `act_ge_bytearray` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_external_job`
--

LOCK TABLES `act_ru_external_job` WRITE;
/*!40000 ALTER TABLE `act_ru_external_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_external_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_history_job`
--

DROP TABLE IF EXISTS `act_ru_history_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_history_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `LOCK_EXP_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RETRIES_` int DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ADV_HANDLER_CFG_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_history_job`
--

LOCK TABLES `act_ru_history_job` WRITE;
/*!40000 ALTER TABLE `act_ru_history_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_history_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_identitylink`
--

DROP TABLE IF EXISTS `act_ru_identitylink`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_identitylink` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `GROUP_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `USER_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_IDENT_LNK_USER` (`USER_ID_`),
  KEY `ACT_IDX_IDENT_LNK_GROUP` (`GROUP_ID_`),
  KEY `ACT_IDX_IDENT_LNK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_IDENT_LNK_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_IDENT_LNK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_ATHRZ_PROCEDEF` (`PROC_DEF_ID_`),
  KEY `ACT_FK_TSKASS_TASK` (`TASK_ID_`),
  KEY `ACT_FK_IDL_PROCINST` (`PROC_INST_ID_`),
  CONSTRAINT `ACT_FK_ATHRZ_PROCEDEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_IDL_PROCINST` FOREIGN KEY (`PROC_INST_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_TSKASS_TASK` FOREIGN KEY (`TASK_ID_`) REFERENCES `act_ru_task` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_identitylink`
--

LOCK TABLES `act_ru_identitylink` WRITE;
/*!40000 ALTER TABLE `act_ru_identitylink` DISABLE KEYS */;
INSERT INTO `act_ru_identitylink` VALUES ('8fef4b80-f222-11f1-af28-1ee69f65e88f',1,NULL,'starter','1',NULL,'8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL),('8ff035ea-f222-11f1-af28-1ee69f65e88f',1,'000000:pm','candidate',NULL,'8fefe7c9-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL),('8ff035eb-f222-11f1-af28-1ee69f65e88f',1,'000000:superadmin','candidate',NULL,'8fefe7c9-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL),('904ef7bd-f222-11f1-af28-1ee69f65e88f',1,NULL,'starter','1',NULL,'904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL),('904f45e7-f222-11f1-af28-1ee69f65e88f',1,'000000:pm','candidate',NULL,'904f45e6-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL),('904f6cf8-f222-11f1-af28-1ee69f65e88f',1,'000000:superadmin','candidate',NULL,'904f45e6-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL);
/*!40000 ALTER TABLE `act_ru_identitylink` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_job`
--

DROP TABLE IF EXISTS `act_ru_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `LOCK_EXP_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCLUSIVE_` tinyint(1) DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CORRELATION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RETRIES_` int DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DUEDATE_` timestamp(3) NULL DEFAULT NULL,
  `REPEAT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_JOB_EXCEPTION_STACK_ID` (`EXCEPTION_STACK_ID_`),
  KEY `ACT_IDX_JOB_CUSTOM_VALUES_ID` (`CUSTOM_VALUES_ID_`),
  KEY `ACT_IDX_JOB_CORRELATION_ID` (`CORRELATION_ID_`),
  KEY `ACT_IDX_JOB_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_JOB_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_JOB_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_JOB_EXECUTION` (`EXECUTION_ID_`),
  KEY `ACT_FK_JOB_PROCESS_INSTANCE` (`PROCESS_INSTANCE_ID_`),
  KEY `ACT_FK_JOB_PROC_DEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_JOB_CUSTOM_VALUES` FOREIGN KEY (`CUSTOM_VALUES_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_JOB_EXCEPTION` FOREIGN KEY (`EXCEPTION_STACK_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_JOB_EXECUTION` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_JOB_PROC_DEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_JOB_PROCESS_INSTANCE` FOREIGN KEY (`PROCESS_INSTANCE_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_job`
--

LOCK TABLES `act_ru_job` WRITE;
/*!40000 ALTER TABLE `act_ru_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_suspended_job`
--

DROP TABLE IF EXISTS `act_ru_suspended_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_suspended_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EXCLUSIVE_` tinyint(1) DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CORRELATION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RETRIES_` int DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DUEDATE_` timestamp(3) NULL DEFAULT NULL,
  `REPEAT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_SUSPENDED_JOB_EXCEPTION_STACK_ID` (`EXCEPTION_STACK_ID_`),
  KEY `ACT_IDX_SUSPENDED_JOB_CUSTOM_VALUES_ID` (`CUSTOM_VALUES_ID_`),
  KEY `ACT_IDX_SUSPENDED_JOB_CORRELATION_ID` (`CORRELATION_ID_`),
  KEY `ACT_IDX_SJOB_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_SJOB_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_SJOB_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_SUSPENDED_JOB_EXECUTION` (`EXECUTION_ID_`),
  KEY `ACT_FK_SUSPENDED_JOB_PROCESS_INSTANCE` (`PROCESS_INSTANCE_ID_`),
  KEY `ACT_FK_SUSPENDED_JOB_PROC_DEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_SUSPENDED_JOB_CUSTOM_VALUES` FOREIGN KEY (`CUSTOM_VALUES_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_SUSPENDED_JOB_EXCEPTION` FOREIGN KEY (`EXCEPTION_STACK_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_SUSPENDED_JOB_EXECUTION` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_SUSPENDED_JOB_PROC_DEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_SUSPENDED_JOB_PROCESS_INSTANCE` FOREIGN KEY (`PROCESS_INSTANCE_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_suspended_job`
--

LOCK TABLES `act_ru_suspended_job` WRITE;
/*!40000 ALTER TABLE `act_ru_suspended_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_suspended_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_task`
--

DROP TABLE IF EXISTS `act_ru_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_task` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROPAGATED_STAGE_INST_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `STATE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PARENT_TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DESCRIPTION_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_DEF_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ASSIGNEE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DELEGATION_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PRIORITY_` int DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `IN_PROGRESS_TIME_` datetime(3) DEFAULT NULL,
  `IN_PROGRESS_STARTED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CLAIM_TIME_` datetime(3) DEFAULT NULL,
  `CLAIMED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUSPENDED_TIME_` datetime(3) DEFAULT NULL,
  `SUSPENDED_BY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `IN_PROGRESS_DUE_DATE_` datetime(3) DEFAULT NULL,
  `DUE_DATE_` datetime(3) DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUSPENSION_STATE_` int DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  `FORM_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `IS_COUNT_ENABLED_` tinyint DEFAULT NULL,
  `VAR_COUNT_` int DEFAULT NULL,
  `ID_LINK_COUNT_` int DEFAULT NULL,
  `SUB_TASK_COUNT_` int DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_TASK_CREATE` (`CREATE_TIME_`),
  KEY `ACT_IDX_TASK_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_TASK_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_TASK_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_TASK_EXE` (`EXECUTION_ID_`),
  KEY `ACT_FK_TASK_PROCINST` (`PROC_INST_ID_`),
  KEY `ACT_FK_TASK_PROCDEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_TASK_EXE` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_TASK_PROCDEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_TASK_PROCINST` FOREIGN KEY (`PROC_INST_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_task`
--

LOCK TABLES `act_ru_task` WRITE;
/*!40000 ALTER TABLE `act_ru_task` DISABLE KEYS */;
INSERT INTO `act_ru_task` VALUES ('8fefe7c9-f222-11f1-af28-1ee69f65e88f',1,'8fef7295-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,'created','部门经理审批',NULL,NULL,'managerApprove',NULL,NULL,NULL,50,'2026-12-07 09:42:48.287',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,1,'000000',NULL,1,0,2,0),('904f45e6-f222-11f1-af28-1ee69f65e88f',1,'904f1ed2-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f','leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,'created','部门经理审批',NULL,NULL,'managerApprove',NULL,NULL,NULL,50,'2026-12-07 09:42:48.912',NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,NULL,1,'000000',NULL,1,0,2,0);
/*!40000 ALTER TABLE `act_ru_task` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_timer_job`
--

DROP TABLE IF EXISTS `act_ru_timer_job`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_timer_job` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `LOCK_EXP_TIME_` timestamp(3) NULL DEFAULT NULL,
  `LOCK_OWNER_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCLUSIVE_` tinyint(1) DEFAULT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROCESS_INSTANCE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_DEF_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `ELEMENT_NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_DEFINITION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CORRELATION_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RETRIES_` int DEFAULT NULL,
  `EXCEPTION_STACK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `EXCEPTION_MSG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DUEDATE_` timestamp(3) NULL DEFAULT NULL,
  `REPEAT_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `HANDLER_CFG_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CUSTOM_VALUES_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` timestamp(3) NULL DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_TIMER_JOB_EXCEPTION_STACK_ID` (`EXCEPTION_STACK_ID_`),
  KEY `ACT_IDX_TIMER_JOB_CUSTOM_VALUES_ID` (`CUSTOM_VALUES_ID_`),
  KEY `ACT_IDX_TIMER_JOB_CORRELATION_ID` (`CORRELATION_ID_`),
  KEY `ACT_IDX_TIMER_JOB_DUEDATE` (`DUEDATE_`),
  KEY `ACT_IDX_TJOB_SCOPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_TJOB_SUB_SCOPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_TJOB_SCOPE_DEF` (`SCOPE_DEFINITION_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_TIMER_JOB_EXECUTION` (`EXECUTION_ID_`),
  KEY `ACT_FK_TIMER_JOB_PROCESS_INSTANCE` (`PROCESS_INSTANCE_ID_`),
  KEY `ACT_FK_TIMER_JOB_PROC_DEF` (`PROC_DEF_ID_`),
  CONSTRAINT `ACT_FK_TIMER_JOB_CUSTOM_VALUES` FOREIGN KEY (`CUSTOM_VALUES_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_TIMER_JOB_EXCEPTION` FOREIGN KEY (`EXCEPTION_STACK_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_TIMER_JOB_EXECUTION` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_TIMER_JOB_PROC_DEF` FOREIGN KEY (`PROC_DEF_ID_`) REFERENCES `act_re_procdef` (`ID_`),
  CONSTRAINT `ACT_FK_TIMER_JOB_PROCESS_INSTANCE` FOREIGN KEY (`PROCESS_INSTANCE_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_timer_job`
--

LOCK TABLES `act_ru_timer_job` WRITE;
/*!40000 ALTER TABLE `act_ru_timer_job` DISABLE KEYS */;
/*!40000 ALTER TABLE `act_ru_timer_job` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `act_ru_variable`
--

DROP TABLE IF EXISTS `act_ru_variable`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `act_ru_variable` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `EXECUTION_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `PROC_INST_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TASK_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BYTEARRAY_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `DOUBLE_` double DEFAULT NULL,
  `LONG_` bigint DEFAULT NULL,
  `TEXT_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TEXT2_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `META_INFO_` varchar(4000) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  KEY `ACT_IDX_RU_VAR_SCOPE_ID_TYPE` (`SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_IDX_RU_VAR_SUB_ID_TYPE` (`SUB_SCOPE_ID_`,`SCOPE_TYPE_`),
  KEY `ACT_FK_VAR_BYTEARRAY` (`BYTEARRAY_ID_`),
  KEY `ACT_IDX_VARIABLE_TASK_ID` (`TASK_ID_`),
  KEY `ACT_FK_VAR_EXE` (`EXECUTION_ID_`),
  KEY `ACT_FK_VAR_PROCINST` (`PROC_INST_ID_`),
  CONSTRAINT `ACT_FK_VAR_BYTEARRAY` FOREIGN KEY (`BYTEARRAY_ID_`) REFERENCES `act_ge_bytearray` (`ID_`),
  CONSTRAINT `ACT_FK_VAR_EXE` FOREIGN KEY (`EXECUTION_ID_`) REFERENCES `act_ru_execution` (`ID_`),
  CONSTRAINT `ACT_FK_VAR_PROCINST` FOREIGN KEY (`PROC_INST_ID_`) REFERENCES `act_ru_execution` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `act_ru_variable`
--

LOCK TABLES `act_ru_variable` WRITE;
/*!40000 ALTER TABLE `act_ru_variable` DISABLE KEYS */;
INSERT INTO `act_ru_variable` VALUES ('8fef4b81-f222-11f1-af28-1ee69f65e88f',1,'string','reason','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'陪同家人赴青岛度假, 产品线工作已交接给黄仁勋',NULL,NULL),('8fef7292-f222-11f1-af28-1ee69f65e88f',1,'integer','days','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,5,'5',NULL,NULL),('8fef7293-f222-11f1-af28-1ee69f65e88f',1,'string','leaveType','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'年假',NULL,NULL),('8fef7294-f222-11f1-af28-1ee69f65e88f',1,'string','title','8fef4b7f-f222-11f1-af28-1ee69f65e88f','8fef4b7f-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 12 月年假申请',NULL,NULL),('904f1ece-f222-11f1-af28-1ee69f65e88f',1,'string','reason','904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'11 月版本冲刺连续加班, 申请调休两天',NULL,NULL),('904f1ecf-f222-11f1-af28-1ee69f65e88f',1,'integer','days','904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,2,'2',NULL,NULL),('904f1ed0-f222-11f1-af28-1ee69f65e88f',1,'string','leaveType','904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'调休',NULL,NULL),('904f1ed1-f222-11f1-af28-1ee69f65e88f',1,'string','title','904ef7bc-f222-11f1-af28-1ee69f65e88f','904ef7bc-f222-11f1-af28-1ee69f65e88f',NULL,NULL,NULL,NULL,NULL,NULL,NULL,'图灵 2026 年 12 月调休申请',NULL,NULL);
/*!40000 ALTER TABLE `act_ru_variable` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_channel_definition`
--

DROP TABLE IF EXISTS `flw_channel_definition`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_channel_definition` (
  `ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `VERSION_` int DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `TYPE_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `IMPLEMENTATION_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DEPLOYMENT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `CREATE_TIME_` datetime(3) DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `RESOURCE_NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DESCRIPTION_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_IDX_CHANNEL_DEF_UNIQ` (`KEY_`,`VERSION_`,`TENANT_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_channel_definition`
--

LOCK TABLES `flw_channel_definition` WRITE;
/*!40000 ALTER TABLE `flw_channel_definition` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_channel_definition` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_event_definition`
--

DROP TABLE IF EXISTS `flw_event_definition`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_event_definition` (
  `ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `VERSION_` int DEFAULT NULL,
  `KEY_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DEPLOYMENT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `RESOURCE_NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DESCRIPTION_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`ID_`),
  UNIQUE KEY `ACT_IDX_EVENT_DEF_UNIQ` (`KEY_`,`VERSION_`,`TENANT_ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_event_definition`
--

LOCK TABLES `flw_event_definition` WRITE;
/*!40000 ALTER TABLE `flw_event_definition` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_event_definition` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_event_deployment`
--

DROP TABLE IF EXISTS `flw_event_deployment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_event_deployment` (
  `ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `CATEGORY_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DEPLOY_TIME_` datetime(3) DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `PARENT_DEPLOYMENT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_event_deployment`
--

LOCK TABLES `flw_event_deployment` WRITE;
/*!40000 ALTER TABLE `flw_event_deployment` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_event_deployment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_event_resource`
--

DROP TABLE IF EXISTS `flw_event_resource`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_event_resource` (
  `ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `NAME_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `DEPLOYMENT_ID_` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci DEFAULT NULL,
  `RESOURCE_BYTES_` longblob,
  PRIMARY KEY (`ID_`),
  KEY `FLW_IDX_EVENT_RSRC_DPL` (`DEPLOYMENT_ID_`),
  CONSTRAINT `FLW_FK_EVENT_RSRC_DPL` FOREIGN KEY (`DEPLOYMENT_ID_`) REFERENCES `flw_event_deployment` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_event_resource`
--

LOCK TABLES `flw_event_resource` WRITE;
/*!40000 ALTER TABLE `flw_event_resource` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_event_resource` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_ru_batch`
--

DROP TABLE IF EXISTS `flw_ru_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_ru_batch` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `SEARCH_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SEARCH_KEY2_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` datetime(3) NOT NULL,
  `COMPLETE_TIME_` datetime(3) DEFAULT NULL,
  `STATUS_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `BATCH_DOC_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_ru_batch`
--

LOCK TABLES `flw_ru_batch` WRITE;
/*!40000 ALTER TABLE `flw_ru_batch` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_ru_batch` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `flw_ru_batch_part`
--

DROP TABLE IF EXISTS `flw_ru_batch_part`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `flw_ru_batch_part` (
  `ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `REV_` int DEFAULT NULL,
  `BATCH_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin NOT NULL,
  `SCOPE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SUB_SCOPE_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SCOPE_TYPE_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SEARCH_KEY_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `SEARCH_KEY2_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `CREATE_TIME_` datetime(3) NOT NULL,
  `COMPLETE_TIME_` datetime(3) DEFAULT NULL,
  `STATUS_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `RESULT_DOC_ID_` varchar(64) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT NULL,
  `TENANT_ID_` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_bin DEFAULT '',
  PRIMARY KEY (`ID_`),
  KEY `FLW_IDX_BATCH_PART` (`BATCH_ID_`),
  CONSTRAINT `FLW_FK_BATCH_PART_PARENT` FOREIGN KEY (`BATCH_ID_`) REFERENCES `flw_ru_batch` (`ID_`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_bin;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `flw_ru_batch_part`
--

LOCK TABLES `flw_ru_batch_part` WRITE;
/*!40000 ALTER TABLE `flw_ru_batch_part` DISABLE KEYS */;
/*!40000 ALTER TABLE `flw_ru_batch_part` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- ============================================================
-- 运行期日志数据(本地全量库导出: sys_oper_log / sys_logininfor)


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Dumping data for table `sys_oper_log`
--

LOCK TABLES `sys_oper_log` WRITE;
/*!40000 ALTER TABLE `sys_oper_log` DISABLE KEYS */;
INSERT INTO `sys_oper_log` VALUES (2129762860163125249,'000000','租户套餐',1,'org.dromara.system.controller.system.SysTenantPackageController.add()','POST',1,'admin','研发部门','/system/tenant/package','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"packageId\":\"2129762859684974594\",\"packageName\":\"全量套餐\",\"menuIds\":[7,1,2,3,4,5,2001,2022],\"remark\":\"\",\"menuCheckStrictly\":true,\"status\":\"0\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 10:20:10',102),(2129762913812467714,'000000','租户管理',2,'org.dromara.system.controller.system.SysTenantController.edit()','PUT',1,'admin','研发部门','/system/tenant','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":1,\"tenantId\":\"000000\",\"contactUserName\":\"图灵\",\"contactPhone\":\"0531-88992255\",\"companyName\":\"图灵软件工厂\",\"username\":null,\"licenseNumber\":\"\",\"address\":\"山东省济南市高新区新泺大街 2117 号\",\"domain\":\"\",\"intro\":\"图灵软件工厂多租户 SaaS 平台\",\"remark\":\"\",\"packageId\":\"2129762859684974594\",\"expireTime\":null,\"accountCount\":-1,\"status\":\"0\"}','',1,'不允许操作管理租户','2026-12-07 10:20:22',1),(2129762946146357250,'000000','租户管理',2,'org.dromara.system.controller.system.SysTenantController.edit()','PUT',1,'admin','研发部门','/system/tenant','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":2,\"tenantId\":\"100001\",\"contactUserName\":\"库克\",\"contactPhone\":\"18605317799\",\"companyName\":\"山东图灵软件技术有限责任公司\",\"username\":null,\"licenseNumber\":\"\",\"address\":\"山东省济南市历下区经十路 9777 号\",\"domain\":\"\",\"intro\":\"基于图灵软件工厂的数字化研发管理租户\",\"remark\":\"\",\"packageId\":\"2129762859684974594\",\"expireTime\":\"2027-12-31 23:59:59\",\"accountCount\":-1,\"status\":\"0\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 10:20:30',42),(2129762977146458113,'000000','租户管理',2,'org.dromara.system.controller.system.SysTenantController.syncTenantPackage()','GET',1,'admin','研发部门','/system/tenant/syncTenantPackage','0:0:0:0:0:0:0:1','内网IP','{\"packageId\":\"2129762859684974594\",\"tenantId\":\"100001\"}','',1,'Illegal Capacity: -1','2026-12-07 10:20:37',15),(2129815842107936770,'000000','测试单表',5,'org.dromara.demo.controller.TestDemoController.export()','POST',1,'admin','研发部门','/demo/demo/export','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"id\":null,\"deptId\":null,\"userId\":null,\"orderNum\":null,\"testKey\":null,\"value\":null,\"version\":null}','',0,'','2026-12-07 13:50:41',2109),(2129871918698307586,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"员工请假审批流程\",\"key\":\"leave_approval\",\"category\":\"人事管理\"}','{\"code\":200,\"msg\":\"430a31da-f221-11f1-af28-1ee69f65e88f\",\"data\":null}',0,'','2026-12-07 17:33:31',1293),(2129871919176458242,'000000','流程模型',2,'org.dromara.flowable.controller.FlowModelController.save()','PUT',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"id\":\"430a31da-f221-11f1-af28-1ee69f65e88f\",\"xml\":\"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?>\\n<definitions xmlns=\\\"http://www.omg.org/spec/BPMN/20100524/MODEL\\\"\\n  xmlns:xsi=\\\"http://www.w3.org/2001/XMLSchema-instance\\\"\\n  xmlns:flowable=\\\"http://flowable.org/bpmn\\\"\\n  xmlns:bpmndi=\\\"http://www.omg.org/spec/BPMN/20100524/DI\\\"\\n  xmlns:omgdc=\\\"http://www.omg.org/spec/DD/20100524/DC\\\"\\n  xmlns:omgdi=\\\"http://www.omg.org/spec/DD/20100524/DI\\\"\\n  targetNamespace=\\\"http://turingfactory.com/leave\\\">\\n  <process id=\\\"leave_approval\\\" name=\\\"员工请假审批流程\\\" isExecutable=\\\"true\\\">\\n    <startEvent id=\\\"startEvent1\\\" name=\\\"员工发起\\\"/>\\n    <userTask id=\\\"managerApprove\\\" name=\\\"部门经理审批\\\" flowable:candidateGroups=\\\"${flowAssignee.candidateGroupsOfRole(\'pm\')},${flowAssignee.candidateGroupsOfRole(\'superadmin\')}\\\"/>\\n    <userTask id=\\\"hrRecord\\\" name=\\\"人事备案\\\" flowable:assignee=\\\"${flowAssignee.firstUserOfRole(\'superadmin\')}\\\"/>\\n    <endEvent id=\\\"endEvent1\\\" name=\\\"结束\\\"/>\\n    <sequenceFlow id=\\\"flow1\\\" sourceRef=\\\"startEvent1\\\" targetRef=\\\"managerApprove\\\"/>\\n    <sequenceFlow id=\\\"flow2\\\" sourceRef=\\\"managerApprove\\\" targetRef=\\\"hrRecord\\\"/>\\n    <sequenceFlow id=\\\"flow3\\\" sourceRef=\\\"hrRecord\\\" targetRef=\\\"endEvent1\\\"/>\\n  </process>\\n  <bpmndi:BPMNDiagram id=\\\"BPMNDiagram_1\\\">\\n    <bpmndi:BPMNPlane id=\\\"BPMNPlane_1\\\" bpmnElement=\\\"leave_approval\\\">\\n      <bpmndi:BPMNShape id=\\\"startEvent1_di\\\" bpmnElement=\\\"startEvent1\\\">\\n        <omgdc:Bounds x=\\\"172\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"managerApprove_di\\\" bpmnElement=\\\"managerApprove\\\">\\n        <omgdc:Bounds x=\\\"280\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"hrRecord_di\\\" bpmnElement=\\\"hrRecord\\\">\\n        <omgdc:Bounds x=\\\"470\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"endEvent1_di\\\" bpmnElement=\\\"endEvent1\\\">\\n        <omgdc:Bounds x=\\\"660\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNEdge id=\\\"flow1_di\\\" bpmnElement=\\\"flow1\\\">\\n        <omgdi:waypoint x=\\\"208\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"280\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow2_di\\\" bpmnElement=\\\"flow2\\\">\\n        <omgdi:waypoint x=\\\"400\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"470\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow3_di\\\" bpmnElement=\\\"flow3\\\">\\n        <omgdi:waypoint x=\\\"590\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"660\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n    </bpmndi:BPMNPlane>\\n  </bpmndi:BPMNDiagram>\\n</definitions>\\n\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:33:31',152),(2129871937698504705,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/430a31da-f221-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"430a31da-f221-11f1-af28-1ee69f65e88f\"','',1,'src-resolve: 无法将名称 \'extension\' 解析为 \'element declaration\' 组件。','2026-12-07 17:33:36',3486),(2129873950603714561,'000000','流程模型',2,'org.dromara.flowable.controller.FlowModelController.save()','PUT',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"id\":\"430a31da-f221-11f1-af28-1ee69f65e88f\",\"xml\":\"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?>\\n<definitions xmlns=\\\"http://www.omg.org/spec/BPMN/20100524/MODEL\\\"\\n  xmlns:xsi=\\\"http://www.w3.org/2001/XMLSchema-instance\\\"\\n  xmlns:flowable=\\\"http://flowable.org/bpmn\\\"\\n  xmlns:bpmndi=\\\"http://www.omg.org/spec/BPMN/20100524/DI\\\"\\n  xmlns:omgdc=\\\"http://www.omg.org/spec/DD/20100524/DC\\\"\\n  xmlns:omgdi=\\\"http://www.omg.org/spec/DD/20100524/DI\\\"\\n  targetNamespace=\\\"http://turingfactory.com/leave\\\">\\n  <process id=\\\"leave_approval\\\" name=\\\"员工请假审批流程\\\" isExecutable=\\\"true\\\">\\n    <startEvent id=\\\"startEvent1\\\" name=\\\"员工发起\\\"/>\\n    <userTask id=\\\"managerApprove\\\" name=\\\"部门经理审批\\\" flowable:candidateGroups=\\\"${flowAssignee.candidateGroupsOfRole(\'pm\')},${flowAssignee.candidateGroupsOfRole(\'superadmin\')}\\\"/>\\n    <userTask id=\\\"hrRecord\\\" name=\\\"人事备案\\\" flowable:assignee=\\\"${flowAssignee.firstUserOfRole(\'superadmin\')}\\\"/>\\n    <endEvent id=\\\"endEvent1\\\" name=\\\"结束\\\"/>\\n    <sequenceFlow id=\\\"flow1\\\" sourceRef=\\\"startEvent1\\\" targetRef=\\\"managerApprove\\\"/>\\n    <sequenceFlow id=\\\"flow2\\\" sourceRef=\\\"managerApprove\\\" targetRef=\\\"hrRecord\\\"/>\\n    <sequenceFlow id=\\\"flow3\\\" sourceRef=\\\"hrRecord\\\" targetRef=\\\"endEvent1\\\"/>\\n  </process>\\n  <bpmndi:BPMNDiagram id=\\\"BPMNDiagram_1\\\">\\n    <bpmndi:BPMNPlane id=\\\"BPMNPlane_1\\\" bpmnElement=\\\"leave_approval\\\">\\n      <bpmndi:BPMNShape id=\\\"startEvent1_di\\\" bpmnElement=\\\"startEvent1\\\">\\n        <omgdc:Bounds x=\\\"172\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"managerApprove_di\\\" bpmnElement=\\\"managerApprove\\\">\\n        <omgdc:Bounds x=\\\"280\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"hrRecord_di\\\" bpmnElement=\\\"hrRecord\\\">\\n        <omgdc:Bounds x=\\\"470\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"endEvent1_di\\\" bpmnElement=\\\"endEvent1\\\">\\n        <omgdc:Bounds x=\\\"660\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNEdge id=\\\"flow1_di\\\" bpmnElement=\\\"flow1\\\">\\n        <omgdi:waypoint x=\\\"208\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"280\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow2_di\\\" bpmnElement=\\\"flow2\\\">\\n        <omgdi:waypoint x=\\\"400\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"470\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow3_di\\\" bpmnElement=\\\"flow3\\\">\\n        <omgdi:waypoint x=\\\"590\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"660\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n    </bpmndi:BPMNPlane>\\n  </bpmndi:BPMNDiagram>\\n</definitions>\\n\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:41:36',19),(2129873955485884417,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/430a31da-f221-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"430a31da-f221-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"部署成功\",\"data\":\"64a8cdae-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:41:37',1121),(2129873960447746050,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f\" {\"variables\":{\"title\":\"图灵 2026 年 12 月年假申请\",\"leaveType\":\"年假\",\"days\":5,\"reason\":\"陪同家人赴青岛度假, 产品线工作已交接给黄仁勋\"},\"businessKey\":\"LEAVE-202612-001\",\"name\":\"图灵 2026 年 12 月年假申请\"}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"65929172-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:41:38',901),(2129874247212310529,'000000','流程模型',2,'org.dromara.flowable.controller.FlowModelController.save()','PUT',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"id\":\"430a31da-f221-11f1-af28-1ee69f65e88f\",\"xml\":\"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?>\\n<definitions xmlns=\\\"http://www.omg.org/spec/BPMN/20100524/MODEL\\\"\\n  xmlns:xsi=\\\"http://www.w3.org/2001/XMLSchema-instance\\\"\\n  xmlns:flowable=\\\"http://flowable.org/bpmn\\\"\\n  xmlns:bpmndi=\\\"http://www.omg.org/spec/BPMN/20100524/DI\\\"\\n  xmlns:omgdc=\\\"http://www.omg.org/spec/DD/20100524/DC\\\"\\n  xmlns:omgdi=\\\"http://www.omg.org/spec/DD/20100524/DI\\\"\\n  targetNamespace=\\\"http://turingfactory.com/leave\\\">\\n  <process id=\\\"leave_approval\\\" name=\\\"员工请假审批流程\\\" isExecutable=\\\"true\\\">\\n    <startEvent id=\\\"startEvent1\\\" name=\\\"员工发起\\\"/>\\n    <userTask id=\\\"managerApprove\\\" name=\\\"部门经理审批\\\" flowable:candidateGroups=\\\"${flowAssignee.candidateGroupsOfRole(\'pm\')},${flowAssignee.candidateGroupsOfRole(\'superadmin\')}\\\"/>\\n    <userTask id=\\\"hrRecord\\\" name=\\\"人事备案\\\" flowable:assignee=\\\"${flowAssignee.firstUserOfRole(\'superadmin\')}\\\"/>\\n    <endEvent id=\\\"endEvent1\\\" name=\\\"结束\\\"/>\\n    <sequenceFlow id=\\\"flow1\\\" sourceRef=\\\"startEvent1\\\" targetRef=\\\"managerApprove\\\"/>\\n    <sequenceFlow id=\\\"flow2\\\" sourceRef=\\\"managerApprove\\\" targetRef=\\\"hrRecord\\\"/>\\n    <sequenceFlow id=\\\"flow3\\\" sourceRef=\\\"hrRecord\\\" targetRef=\\\"endEvent1\\\"/>\\n  </process>\\n  <bpmndi:BPMNDiagram id=\\\"BPMNDiagram_1\\\">\\n    <bpmndi:BPMNPlane id=\\\"BPMNPlane_1\\\" bpmnElement=\\\"leave_approval\\\">\\n      <bpmndi:BPMNShape id=\\\"startEvent1_di\\\" bpmnElement=\\\"startEvent1\\\">\\n        <omgdc:Bounds x=\\\"172\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"managerApprove_di\\\" bpmnElement=\\\"managerApprove\\\">\\n        <omgdc:Bounds x=\\\"280\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"hrRecord_di\\\" bpmnElement=\\\"hrRecord\\\">\\n        <omgdc:Bounds x=\\\"470\\\" y=\\\"80\\\" width=\\\"120\\\" height=\\\"80\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNShape id=\\\"endEvent1_di\\\" bpmnElement=\\\"endEvent1\\\">\\n        <omgdc:Bounds x=\\\"660\\\" y=\\\"102\\\" width=\\\"36\\\" height=\\\"36\\\"/>\\n      </bpmndi:BPMNShape>\\n      <bpmndi:BPMNEdge id=\\\"flow1_di\\\" bpmnElement=\\\"flow1\\\">\\n        <omgdi:waypoint x=\\\"208\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"280\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow2_di\\\" bpmnElement=\\\"flow2\\\">\\n        <omgdi:waypoint x=\\\"400\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"470\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n      <bpmndi:BPMNEdge id=\\\"flow3_di\\\" bpmnElement=\\\"flow3\\\">\\n        <omgdi:waypoint x=\\\"590\\\" y=\\\"120\\\"/><omgdi:waypoint x=\\\"660\\\" y=\\\"120\\\"/>\\n      </bpmndi:BPMNEdge>\\n    </bpmndi:BPMNPlane>\\n  </bpmndi:BPMNDiagram>\\n</definitions>\\n\"}','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:42:46',39),(2129874254690754561,'000000','流程实例',3,'org.dromara.flowable.controller.FlowInstanceController.remove()','DELETE',1,'admin','研发部门','/flow/instance/65929172-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"65929172-f222-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:42:48',1352),(2129874255940657153,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f\" {\"variables\":{\"title\":\"图灵 2026 年 12 月年假申请\",\"leaveType\":\"年假\",\"days\":5,\"reason\":\"陪同家人赴青岛度假, 产品线工作已交接给黄仁勋\"},\"businessKey\":\"LEAVE-202612-001\",\"name\":\"图灵 2026 年 12 月年假申请\"}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"8fef4b7f-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:42:48',186),(2129874258683731969,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f\" {\"variables\":{\"title\":\"图灵 2026 年 12 月调休申请\",\"leaveType\":\"调休\",\"days\":2,\"reason\":\"11 月版本冲刺连续加班, 申请调休两天\"},\"businessKey\":\"LEAVE-202612-002\",\"name\":\"图灵 2026 年 12 月调休申请\"}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"904ef7bc-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:42:49',196),(2129874262987087874,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f\" {\"variables\":{\"title\":\"图灵 2026 年 11 月事假申请\",\"leaveType\":\"事假\",\"days\":1,\"reason\":\"办理房屋过户手续, 需请假一天\"},\"businessKey\":\"LEAVE-202611-001\",\"name\":\"图灵 2026 年 11 月事假申请\"}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"90c25309-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:42:50',453),(2129874267873452033,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"leave_approval:1:6518f4a1-f222-11f1-af28-1ee69f65e88f\" {\"variables\":{\"title\":\"图灵 2026 年 10 月病假申请\",\"leaveType\":\"病假\",\"days\":2,\"reason\":\"感冒发热, 遵医嘱居家休息两天\"},\"businessKey\":\"LEAVE-202610-001\",\"name\":\"图灵 2026 年 10 月病假申请\"}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"91643866-f222-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:42:51',593),(2129874280129208322,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/90c2c843-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"90c2c843-f222-11f1-af28-1ee69f65e88f\" {\"comment\":\"情况属实, 同意休假, 请安排好客户现场交接\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:42:54',1247),(2129874286974312450,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/931a24da-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"931a24da-f222-11f1-af28-1ee69f65e88f\" {\"comment\":\"已备案, 年假额度已核减, 工资按事假规则核算\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:42:56',735),(2129874294876381185,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/9164fbc0-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"9164fbc0-f222-11f1-af28-1ee69f65e88f\" {\"comment\":\"同意, 注意休息, 康复后补交病历\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:42:58',873),(2129874302493237250,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/95523a96-f222-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"95523a96-f222-11f1-af28-1ee69f65e88f\" {\"comment\":\"已备案, 按病假工资规则核算\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:43:00',721),(2129876967566581762,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"临时部署验证\",\"key\":\"tmp_deploy_check\",\"category\":\"验证\"}','{\"code\":200,\"msg\":\"1159faab-f224-11f1-af28-1ee69f65e88f\",\"data\":null}',0,'','2026-12-07 17:53:35',20),(2129876968124424194,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/null','0:0:0:0:0:0:0:1','内网IP','\"null\"','{\"code\":500,\"msg\":\"模型不存在\",\"data\":null}',0,'','2026-12-07 17:53:35',11),(2129877009908080641,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"临时部署验证\",\"key\":\"tmp_deploy_check\",\"category\":\"验证\"}','{\"code\":200,\"msg\":\"175e338d-f224-11f1-af28-1ee69f65e88f\",\"data\":null}',0,'','2026-12-07 17:53:45',25),(2129877070700322817,'000000','流程模型',3,'org.dromara.flowable.controller.FlowModelController.remove()','DELETE',1,'admin','研发部门','/flow/model/175e338d-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"175e338d-f224-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:54:00',25),(2129877071304302593,'000000','流程模型',3,'org.dromara.flowable.controller.FlowModelController.remove()','DELETE',1,'admin','研发部门','/flow/model/1159faab-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"1159faab-f224-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:54:00',15),(2129877071912476673,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"临时部署验证\",\"key\":\"tmp_deploy_check\",\"category\":\"验证\"}','{\"code\":200,\"msg\":\"202eabcf-f224-11f1-af28-1ee69f65e88f\",\"data\":null}',0,'','2026-12-07 17:54:00',17),(2129877074672328706,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/202eabcf-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"202eabcf-f224-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"部署成功\",\"data\":\"20419791-f224-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:54:00',556),(2129877076421353473,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/tmp_deploy_check:1:207ca4c4-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"tmp_deploy_check:1:207ca4c4-f224-11f1-af28-1ee69f65e88f\" {\"name\":\"临时验证实例(将清理)\",\"variables\":{}}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"20c7b785-f224-11f1-af28-1ee69f65e88f\"}',0,'','2026-12-07 17:54:01',130),(2129877078283624449,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/20c853cb-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"20c853cb-f224-11f1-af28-1ee69f65e88f\" {\"comment\":\"验证办理\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:54:01',60),(2129877079290257409,'000000','流程实例',3,'org.dromara.flowable.controller.FlowInstanceController.remove()','DELETE',1,'admin','研发部门','/flow/instance/20c7b785-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"20c7b785-f224-11f1-af28-1ee69f65e88f\"','',1,'No process instance found for id \'20c7b785-f224-11f1-af28-1ee69f65e88f\'','2026-12-07 17:54:02',14),(2129877080808595458,'000000','流程定义',3,'org.dromara.flowable.controller.FlowDefinitionController.remove()','DELETE',1,'admin','研发部门','/flow/definition/deployment/20419791-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"20419791-f224-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:54:02',54),(2129877081609707522,'000000','流程模型',3,'org.dromara.flowable.controller.FlowModelController.remove()','DELETE',1,'admin','研发部门','/flow/model/202eabcf-f224-11f1-af28-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"202eabcf-f224-11f1-af28-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:54:02',54),(2129877909489385473,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"临时部署验证\",\"key\":\"tmp_deploy_check\",\"category\":\"验证\"}','{\"code\":200,\"msg\":\"9734a4b6-f224-11f1-909c-1ee69f65e88f\",\"data\":null}',0,'','2026-12-07 17:57:19',22),(2129877910990946305,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/9734a4b6-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"9734a4b6-f224-11f1-909c-1ee69f65e88f\"','{\"code\":200,\"msg\":\"部署成功\",\"data\":\"974609d8-f224-11f1-909c-1ee69f65e88f\"}',0,'','2026-12-07 17:57:20',277),(2129877912186322946,'000000','流程实例',1,'org.dromara.flowable.controller.FlowInstanceController.start()','POST',1,'admin','研发部门','/flow/instance/start/tmp_deploy_check:1:976b1e0b-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"tmp_deploy_check:1:976b1e0b-f224-11f1-909c-1ee69f65e88f\" {\"name\":\"临时验证实例(将清理)\",\"variables\":{}}','{\"code\":200,\"msg\":\"流程已发起\",\"data\":\"97881bec-f224-11f1-909c-1ee69f65e88f\"}',0,'','2026-12-07 17:57:20',130),(2129877913331367937,'000000','流程任务',2,'org.dromara.flowable.controller.FlowTaskController.complete()','POST',1,'admin','研发部门','/flow/task/complete/978e8492-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"978e8492-f224-11f1-909c-1ee69f65e88f\" {\"comment\":\"验证办理\"}','{\"code\":200,\"msg\":\"办理完成\",\"data\":null}',0,'','2026-12-07 17:57:20',83),(2129877913998262273,'000000','流程实例',3,'org.dromara.flowable.controller.FlowInstanceController.remove()','DELETE',1,'admin','研发部门','/flow/instance/97881bec-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"97881bec-f224-11f1-909c-1ee69f65e88f\"','',1,'No process instance found for id \'97881bec-f224-11f1-909c-1ee69f65e88f\'','2026-12-07 17:57:21',9),(2129877914799374337,'000000','流程定义',3,'org.dromara.flowable.controller.FlowDefinitionController.remove()','DELETE',1,'admin','研发部门','/flow/definition/deployment/974609d8-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"974609d8-f224-11f1-909c-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:57:21',38),(2129877915139112961,'000000','流程模型',3,'org.dromara.flowable.controller.FlowModelController.remove()','DELETE',1,'admin','研发部门','/flow/model/9734a4b6-f224-11f1-909c-1ee69f65e88f','0:0:0:0:0:0:0:1','内网IP','\"9734a4b6-f224-11f1-909c-1ee69f65e88f\"','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-07 17:57:21',8),(2130846193400725506,'000000','流程模型',1,'org.dromara.flowable.controller.FlowModelController.create()','POST',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"name\":\"采购申请审批\",\"key\":\"purchase_approval\",\"category\":\"business\"}','{\"code\":200,\"msg\":\"189eb55b-f43e-11f1-a19c-826fb3d69a51\",\"data\":null}',0,'','2026-12-10 10:04:56',34),(2130846252427165697,'000000','流程模型',2,'org.dromara.flowable.controller.FlowModelController.save()','PUT',1,'admin','研发部门','/flow/model','0:0:0:0:0:0:0:1','内网IP','{\"id\":\"189eb55b-f43e-11f1-a19c-826fb3d69a51\",\"xml\":\"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\"?>\\n<definitions xmlns=\\\"http://www.omg.org/spec/BPMN/20100524/MODEL\\\"\\n  xmlns:xsi=\\\"http://www.w3.org/2001/XMLSchema-instance\\\"\\n  xmlns:flowable=\\\"http://flowable.org/bpmn\\\"\\n  xmlns:bpmndi=\\\"http://www.omg.org/spec/BPMN/20100524/DI\\\"\\n  xmlns:omgdc=\\\"http://www.omg.org/spec/DD/20100524/DC\\\"\\n  xmlns:omgdi=\\\"http://www.omg.org/spec/DD/20100524/DI\\\"\\n  targetNamespace=\\\"http://www.turing.com/purchase\\\">\\n  <process id=\\\"purchase_approval\\\" name=\\\"采购申请审批\\\" isExecutable=\\\"true\\\">\\n    <startEvent id=\\\"start\\\" name=\\\"开始\\\" flowable:initiator=\\\"initiator\\\"/>\\n    <userTask id=\\\"submitApply\\\" name=\\\"提交申请\\\" flowable:assignee=\\\"${initiator}\\\"/>\\n    <userTask id=\\\"deptApprove\\\" name=\\\"部门经理审批\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'dept_manager\')}\\\"/>\\n    <boundaryEvent id=\\\"deptTimeout\\\" name=\\\"超时提醒(3分钟演示)\\\" attachedToRef=\\\"deptApprove\\\" cancelActivity=\\\"false\\\">\\n      <timerEventDefinition>\\n        <timeDuration xsi:type=\\\"tFormalExpression\\\">PT3M</timeDuration>\\n      </timerEventDefinition>\\n    </boundaryEvent>\\n    <serviceTask id=\\\"timeoutRemind\\\" name=\\\"超时自动提醒\\\" flowable:delegateExpression=\\\"${timeoutReminderDelegate}\\\"/>\\n    <endEvent id=\\\"remindEnd\\\" name=\\\"提醒结束\\\"/>\\n    <exclusiveGateway id=\\\"amountGateway\\\" name=\\\"金额分流\\\" default=\\\"flowMid\\\"/>\\n    <userTask id=\\\"financeRecord\\\" name=\\\"财务备案\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'finance_clerk\')}\\\" flowable:taskButtons=\\\"approve,reject\\\" flowable:nodeTabs=\'[{\\\"key\\\":\\\"budget\\\",\\\"roles\\\":[\\\"finance_clerk\\\",\\\"finance_manager\\\"],\\\"editable\\\":true}]\'/>\\n    <endEvent id=\\\"endSmall\\\" name=\\\"结束(备案完成)\\\"/>\\n    <userTask id=\\\"financeManager\\\" name=\\\"财务经理审批\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'finance_manager\')}\\\" flowable:rejectStrategy=\\\"previous\\\" flowable:taskButtons=\\\"approve,reject,transfer,delegate\\\" flowable:nodeTabs=\'[{\\\"key\\\":\\\"budget\\\",\\\"roles\\\":[\\\"finance_clerk\\\",\\\"finance_manager\\\"]}]\'/>\\n    <parallelGateway id=\\\"fork\\\" name=\\\"并行审批\\\"/>\\n    <userTask id=\\\"financeCountersign\\\" name=\\\"财务会签\\\" flowable:assignee=\\\"${financeApprover}\\\" flowable:taskButtons=\\\"approve,reject,transfer,delegate,addSign,removeSign\\\" flowable:nodeTabs=\'[{\\\"key\\\":\\\"budget\\\",\\\"roles\\\":[\\\"finance_clerk\\\",\\\"finance_manager\\\"],\\\"editable\\\":true}]\'>\\n      <multiInstanceLoopCharacteristics isSequential=\\\"false\\\" flowable:collection=\\\"${flowAssignee.usersOfRoleList(\'finance_clerk\')}\\\" flowable:elementVariable=\\\"financeApprover\\\">\\n        <completionCondition>${nrOfCompletedInstances == nrOfInstances}</completionCondition>\\n      </multiInstanceLoopCharacteristics>\\n    </userTask>\\n    <userTask id=\\\"legalReview\\\" name=\\\"法务审查\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'legal\')}\\\" flowable:taskButtons=\\\"approve,reject\\\"/>\\n    <parallelGateway id=\\\"join\\\" name=\\\"会签汇总\\\"/>\\n    <userTask id=\\\"gmApprove\\\" name=\\\"总经理审批\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'gm\')}\\\" flowable:taskButtons=\\\"approve,reject,addSign\\\"/>\\n    <exclusiveGateway id=\\\"bigAmountGateway\\\" name=\\\"大额分流\\\" default=\\\"flowNormal\\\"/>\\n    <userTask id=\\\"ceoApprove\\\" name=\\\"总裁审批\\\" flowable:assignee=\\\"${flowAssignee.firstUserOfRole(\'ceo\')}\\\"/>\\n    <userTask id=\\\"purchaseExec\\\" name=\\\"采购执行\\\" flowable:candidateUsers=\\\"${flowAssignee.candidateUsersOfRole(\'buyer\')}\\\" flowable:taskButtons=\\\"approve,reject\\\"/>\\n    <endEvent id=\\\"endMain\\\" name=\\\"结束\\\"/>\\n\\n    <sequenceFlow id=\\\"f1\\\" sourceRef=\\\"start\\\" targetRef=\\\"submitApply\\\"/>\\n    <sequenceFlow id=\\\"f2\\\" sourceRef=\\\"submitApply\\\" targetRef=\\\"deptApprove\\\"/>\\n    <sequenceFlow id=\\\"f3\\\" sourceRef=\\\"deptApprove\\\" targetRef=\\\"amountGateway\\\"/>\\n    <sequenceFlow id=\\\"fTimeout\\\" source','{\"code\":200,\"msg\":\"操作成功\",\"data\":null}',0,'','2026-12-10 10:05:10',18),(2130846254285242369,'000000','流程模型',0,'org.dromara.flowable.controller.FlowModelController.deploy()','POST',1,'admin','研发部门','/flow/model/deploy/189eb55b-f43e-11f1-a19c-826fb3d69a51','0:0:0:0:0:0:0:1','内网IP','\"189eb55b-f43e-11f1-a19c-826fb3d69a51\"','{\"code\":200,\"msg\":\"部署成功\",\"data\":\"210fa87d-f43e-11f1-a19c-826fb3d69a51\"}',0,'','2026-12-10 10:05:11',395),(2130846463866224642,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":1,\"requestNo\":\"PR20261210-0001\",\"title\":\"研发部办公设备采购\",\"category\":\"办公设备\",\"amount\":\"3000\",\"supplier\":\"图灵办公用品有限公司\",\"reason\":\"研发部新增工位,采购显示器与键鼠套装\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":1,\"requestNo\":\"PR20261210-0001\",\"title\":\"研发部办公设备采购\",\"category\":\"办公设备\",\"amount\":\"3000\",\"supplier\":\"图灵办公用品有限公司\",\"reason\":\"研发部新增工位,采购显示器与键鼠套装\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:06:01',52),(2130846466055651329,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/1','0:0:0:0:0:0:0:1','内网IP','1','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"3f3120f1-f43e-11f1-a19c-826fb3d69a51\"}}',0,'','2026-12-10 10:06:01',400),(2130846466827403265,'000000','采购申请-预算校验',2,'org.dromara.business.controller.PurchaseRequestController.saveBudget()','PUT',1,'musk','研发部门','/business/purchase/budget/1','0:0:0:0:0:0:0:1','内网IP','1 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"requestNo\":null,\"title\":null,\"category\":null,\"amount\":null,\"supplier\":null,\"reason\":null,\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":\"越权写预算\",\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','',1,'当前节点未开放该页签的编辑权限','2026-12-10 10:06:02',17),(2130846468047945729,'000000','采购申请-预算校验',2,'org.dromara.business.controller.PurchaseRequestController.saveBudget()','PUT',1,'munger','财务部','/business/purchase/budget/1','0:0:0:0:0:0:0:1','内网IP','1 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"requestNo\":null,\"title\":null,\"category\":null,\"amount\":null,\"supplier\":null,\"reason\":null,\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":\"预算充足,同意采购\",\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"预算核减意见已保存\",\"data\":null}',0,'','2026-12-10 10:06:02',23),(2130846578915983362,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":2,\"requestNo\":\"PR20261210-0002\",\"title\":\"市场部展会物料采购\",\"category\":\"市场物料\",\"amount\":\"30000\",\"supplier\":\"山东会展服务有限公司\",\"reason\":\"年度行业展会物料制作\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":2,\"requestNo\":\"PR20261210-0002\",\"title\":\"市场部展会物料采购\",\"category\":\"市场物料\",\"amount\":\"30000\",\"supplier\":\"山东会展服务有限公司\",\"reason\":\"年度行业展会物料制作\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:06:28',8),(2130846579343802369,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/2','0:0:0:0:0:0:0:1','内网IP','2','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"4f6eff31-f43e-11f1-a19c-826fb3d69a51\"}}',0,'','2026-12-10 10:06:28',91),(2130846868645920769,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":3,\"requestNo\":\"PR20261210-0003\",\"title\":\"生产线自动化设备采购\",\"category\":\"生产设备\",\"amount\":\"80000\",\"supplier\":\"济南智能装备股份有限公司\",\"reason\":\"产线升级,采购自动化装配设备一套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":3,\"requestNo\":\"PR20261210-0003\",\"title\":\"生产线自动化设备采购\",\"category\":\"生产设备\",\"amount\":\"80000\",\"supplier\":\"济南智能装备股份有限公司\",\"reason\":\"产线升级,采购自动化装配设备一套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:07:37',5),(2130846869002436609,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/3','0:0:0:0:0:0:0:1','内网IP','3','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"789ada9d-f43e-11f1-a19c-826fb3d69a51\"}}',0,'','2026-12-10 10:07:37',77),(2130846933502443522,'000000','采购申请-预算校验',2,'org.dromara.business.controller.PurchaseRequestController.saveBudget()','PUT',1,'munger','财务部','/business/purchase/budget/3','0:0:0:0:0:0:0:1','内网IP','3 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"requestNo\":null,\"title\":null,\"category\":null,\"amount\":null,\"supplier\":null,\"reason\":null,\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":\"预算内支出,同意按合同付款\",\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"预算核减意见已保存\",\"data\":null}',0,'','2026-12-10 10:07:53',18),(2130847034287374337,'000000','流程附件',1,'org.dromara.flowable.controller.FlowAttachmentController.upload()','POST',1,'cook','图灵软件工厂','/flow/attachment/upload/81e95cc9-f43e-11f1-a19c-826fb3d69a51','0:0:0:0:0:0:0:1','内网IP','\"81e95cc9-f43e-11f1-a19c-826fb3d69a51\"','',1,'java.nio.file.NoSuchFileException: /var/folders/lj/2_rl6n_j6cjf944r61rwq3w00000gn/T/undertow.8085.11695642948637668657/undertow1971891367017266337upload','2026-12-10 10:08:17',13),(2130847258288390146,'000000','流程附件',1,'org.dromara.flowable.controller.FlowAttachmentController.upload()','POST',1,'cook','图灵软件工厂','/flow/attachment/upload/81e95cc9-f43e-11f1-a19c-826fb3d69a51','0:0:0:0:0:0:0:1','内网IP','\"81e95cc9-f43e-11f1-a19c-826fb3d69a51\"','{\"code\":200,\"msg\":\"上传成功\",\"data\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":1,\"instanceId\":\"789ada9d-f43e-11f1-a19c-826fb3d69a51\",\"taskId\":\"81e95cc9-f43e-11f1-a19c-826fb3d69a51\",\"processName\":\"采购申请审批\",\"businessKey\":\"PR20261210-0003\",\"nodeName\":\"总经理审批\",\"fileName\":\"采购合同-演示.txt\",\"filePath\":\"2026/12/10/532a95e5895445dabca796f81973fc79.txt\",\"fileSize\":41,\"contentType\":\"text/plain\",\"uploader\":\"2\"}}',0,'','2026-12-10 10:09:10',35),(2130847258435190786,'000000','流程附件',3,'org.dromara.flowable.controller.FlowAttachmentController.remove()','DELETE',1,'cook','图灵软件工厂','/flow/attachment/1','0:0:0:0:0:0:0:1','内网IP','[1]','{\"code\":200,\"msg\":\"附件已删除\",\"data\":null}',0,'','2026-12-10 10:09:10',8),(2130847258594574337,'000000','流程附件',1,'org.dromara.flowable.controller.FlowAttachmentController.upload()','POST',1,'cook','图灵软件工厂','/flow/attachment/upload/81e95cc9-f43e-11f1-a19c-826fb3d69a51','0:0:0:0:0:0:0:1','内网IP','\"81e95cc9-f43e-11f1-a19c-826fb3d69a51\"','{\"code\":200,\"msg\":\"上传成功\",\"data\":{\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":2,\"instanceId\":\"789ada9d-f43e-11f1-a19c-826fb3d69a51\",\"taskId\":\"81e95cc9-f43e-11f1-a19c-826fb3d69a51\",\"processName\":\"采购申请审批\",\"businessKey\":\"PR20261210-0003\",\"nodeName\":\"总经理审批\",\"fileName\":\"服务器采购合同-演示留存.txt\",\"filePath\":\"2026/12/10/5ff5e9e1d18b4c26a14bc0e7606aab5f.txt\",\"fileSize\":35,\"contentType\":\"text/plain\",\"uploader\":\"2\"}}',0,'','2026-12-10 10:09:10',22),(2130847272813264898,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":4,\"requestNo\":\"PR20261210-0004\",\"title\":\"集团数据中心服务器采购\",\"category\":\"IT 设备\",\"amount\":\"300000\",\"supplier\":\"浪潮电子信息产业股份有限公司\",\"reason\":\"数据中心扩容,采购机架式服务器一批\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":4,\"requestNo\":\"PR20261210-0004\",\"title\":\"集团数据中心服务器采购\",\"category\":\"IT 设备\",\"amount\":\"300000\",\"supplier\":\"浪潮电子信息产业股份有限公司\",\"reason\":\"数据中心扩容,采购机架式服务器一批\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:09:14',10),(2130847273362718722,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/4','0:0:0:0:0:0:0:1','内网IP','4','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"b20afca7-f43e-11f1-9756-826fb3d69a51\"}}',0,'','2026-12-10 10:09:14',122),(2130847317117698050,'000000','采购申请-预算校验',2,'org.dromara.business.controller.PurchaseRequestController.saveBudget()','PUT',1,'munger','财务部','/business/purchase/budget/4','0:0:0:0:0:0:0:1','内网IP','4 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"requestNo\":null,\"title\":null,\"category\":null,\"amount\":null,\"supplier\":null,\"reason\":null,\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":\"年度 IT 预算内,同意采购\",\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"预算核减意见已保存\",\"data\":null}',0,'','2026-12-10 10:09:24',92),(2130847335207731202,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":5,\"requestNo\":\"PR20261210-0005\",\"title\":\"行政部办公家具采购\",\"category\":\"办公家具\",\"amount\":\"15000\",\"supplier\":\"济南曲美家居有限公司\",\"reason\":\"新办公区家具配套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":5,\"requestNo\":\"PR20261210-0005\",\"title\":\"行政部办公家具采购\",\"category\":\"办公家具\",\"amount\":\"15000\",\"supplier\":\"济南曲美家居有限公司\",\"reason\":\"新办公区家具配套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:09:29',174),(2130847335778156546,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/5','0:0:0:0:0:0:0:1','内网IP','5','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"baed4ea1-f43e-11f1-9756-826fb3d69a51\"}}',0,'','2026-12-10 10:09:29',98),(2130847336910618625,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.resubmit()','POST',1,'jensen','研发部门','/business/purchase/resubmit/5','0:0:0:0:0:0:0:1','内网IP','5 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":3,\"updateTime\":null,\"tenantId\":null,\"id\":5,\"requestNo\":null,\"title\":\"行政部办公家具采购(补充比价)\",\"category\":\"办公家具\",\"amount\":\"15000\",\"supplier\":\"济南曲美家居有限公司\",\"reason\":\"新办公区家具配套,已附三家比价单\",\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":\"已补充三家比价说明\",\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"已重新提交\",\"data\":null}',0,'','2026-12-10 10:09:29',106),(2130847337757868034,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.resubmit()','POST',1,'jensen','研发部门','/business/purchase/resubmit/5','0:0:0:0:0:0:0:1','内网IP','5 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":3,\"updateTime\":null,\"tenantId\":null,\"id\":5,\"requestNo\":null,\"title\":\"行政部办公家具采购(补充比价)\",\"category\":\"办公家具\",\"amount\":\"15000\",\"supplier\":\"济南曲美家居有限公司\",\"reason\":\"新办公区家具配套,已附三家比价单\",\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"已重新提交\",\"data\":null}',0,'','2026-12-10 10:09:29',74),(2130847404338249730,'000000','采购申请',1,'org.dromara.business.controller.PurchaseRequestController.add()','POST',1,'jensen','研发部门','/business/purchase','0:0:0:0:0:0:0:1','内网IP','{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":6,\"requestNo\":\"PR20261210-0006\",\"title\":\"研发部测试设备采购\",\"category\":\"办公设备\",\"amount\":\"3000\",\"supplier\":\"图灵办公用品有限公司\",\"reason\":\"研发测试用外设一套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"采购申请已创建\",\"data\":{\"createDept\":null,\"createBy\":3,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":6,\"requestNo\":\"PR20261210-0006\",\"title\":\"研发部测试设备采购\",\"category\":\"办公设备\",\"amount\":\"3000\",\"supplier\":\"图灵办公用品有限公司\",\"reason\":\"研发测试用外设一套\",\"applicantId\":3,\"applicantName\":\"黄仁勋\",\"deptName\":\"研发部门\",\"processInstanceId\":null,\"status\":\"0\",\"budgetOpinion\":null,\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}}',0,'','2026-12-10 10:09:45',49),(2130847405802061826,'000000','采购申请',2,'org.dromara.business.controller.PurchaseRequestController.submit()','POST',1,'jensen','研发部门','/business/purchase/submit/6','0:0:0:0:0:0:0:1','内网IP','6','{\"code\":200,\"msg\":\"已提交,进入审批流程\",\"data\":{\"id\":\"c4c54c29-f43e-11f1-9756-826fb3d69a51\"}}',0,'','2026-12-10 10:09:45',296),(2130848249318539266,'000000','采购申请-预算校验',2,'org.dromara.business.controller.PurchaseRequestController.saveBudget()','PUT',1,'munger','财务部','/business/purchase/budget/6','0:0:0:0:0:0:0:1','内网IP','6 {\"createDept\":null,\"createBy\":null,\"createTime\":null,\"updateBy\":null,\"updateTime\":null,\"tenantId\":null,\"id\":null,\"requestNo\":null,\"title\":null,\"category\":null,\"amount\":null,\"supplier\":null,\"reason\":null,\"applicantId\":null,\"applicantName\":null,\"deptName\":null,\"processInstanceId\":null,\"status\":null,\"budgetOpinion\":\"预算内,同意\",\"budgetCheckBy\":null,\"budgetCheckTime\":null,\"remark\":null,\"editable\":null,\"handleTaskId\":null,\"currentNodeName\":null}','{\"code\":200,\"msg\":\"预算核减意见已保存\",\"data\":null}',0,'','2026-12-10 10:13:07',14);
/*!40000 ALTER TABLE `sys_oper_log` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `sys_logininfor`
--

LOCK TABLES `sys_logininfor` WRITE;
/*!40000 ALTER TABLE `sys_logininfor` DISABLE KEYS */;
INSERT INTO `sys_logininfor` VALUES (2129743657049743361,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 09:03:51'),(2129755501764268034,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 09:50:55'),(2129756150639874049,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 09:53:30'),(2129757283697545218,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 09:58:00'),(2129764029035958273,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','1','验证码错误','2026-12-07 10:24:48'),(2129765141336018946,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 10:29:13'),(2129813469172060162,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 13:41:16'),(2129832247016529922,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 14:55:53'),(2129833986516033538,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 15:02:47'),(2129835419130896385,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 15:08:29'),(2129838874486611970,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 15:22:13'),(2129852074804355074,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 16:14:40'),(2129859230651883522,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 16:43:06'),(2129860088017952769,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 16:46:31'),(2129860574473330689,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 16:48:27'),(2129862790273802241,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 16:57:15'),(2129864943650447362,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 17:05:48'),(2129865931815886850,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 17:09:44'),(2129869293168861185,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-07 17:23:05'),(2129871818248921090,'000000','admin','','','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:33:07'),(2129871907239469057,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:33:28'),(2129873949953597442,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:41:35'),(2129873963664777217,'000000','musk','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:41:39'),(2129874245182267393,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:42:46'),(2129876964378910722,'000000','admin','','','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:53:34'),(2129877006405836802,'000000','admin','','','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:53:44'),(2129877065235144705,'000000','admin','','','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:53:58'),(2129877905529962498,'000000','admin','','','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-07 17:57:19'),(2130122845824991234,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-08 10:10:37'),(2130122941320904705,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-08 10:11:00'),(2130166651345682434,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','1','验证码已失效','2026-12-08 13:04:41'),(2130166667460198401,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-08 13:04:45'),(2130219491044868098,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-08 16:34:39'),(2130245282302509058,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Chrome','OSX','0','登录成功','2026-12-08 18:17:08'),(2130846164724269057,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:04:50'),(2130846174681546753,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:04:52'),(2130846184357806082,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:04:54'),(2130846462272389121,'000000','jensen','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:00'),(2130846462918311937,'000000','musk','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:01'),(2130846463501320194,'000000','munger','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:01'),(2130846483592036353,'000000','jensen','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:06'),(2130846577049518081,'000000','jensen','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:28'),(2130846577712218113,'000000','musk','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:28'),(2130846578278449153,'000000','buffett','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:28'),(2130846578819514369,'000000','bezos','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:28'),(2130846680430723073,'000000','jensen','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:52'),(2130846680984371201,'000000','musk','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:06:53'),(2130846681101811714,'000000','munger','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','1','验证码已失效','2026-12-10 10:06:53'),(2130846722793193473,'000000','jensen','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:03'),(2130846723367813121,'000000','musk','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:03'),(2130846723896295425,'000000','munger','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:03'),(2130846866964004865,'000000','graham','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:37'),(2130846867484098561,'000000','luoxiang','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:37'),(2130846868012580866,'000000','cook','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:37'),(2130846868503314433,'000000','bezos','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:37'),(2130846933192065025,'000000','buffett','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:07:53'),(2130847272561606658,'000000','admin','pc','pc','0:0:0:0:0:0:0:1','内网IP','Unknown','Unknown','0','登录成功','2026-12-10 10:09:14');
/*!40000 ALTER TABLE `sys_logininfor` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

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

-- ============================================================
-- 采购演示单据数据（本地全量库导出: 业务单据 + 抄送/通知/附件）
-- ============================================================


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Dumping data for table `biz_purchase_request`
--

LOCK TABLES `biz_purchase_request` WRITE;
/*!40000 ALTER TABLE `biz_purchase_request` DISABLE KEYS */;
INSERT INTO `biz_purchase_request` VALUES (1,'000000','PR20261210-0001','研发部办公设备采购','办公设备',3000.00,'图灵办公用品有限公司','研发部新增工位,采购显示器与键鼠套装',3,'黄仁勋','研发部门','3f3120f1-f43e-11f1-a19c-826fb3d69a51','2','预算充足,同意采购','6','2026-12-10 10:06:01','0',NULL,3,'2026-12-10 10:06:00',6,'2026-12-10 10:06:01',NULL),(2,'000000','PR20261210-0002','市场部展会物料采购','市场物料',30000.00,'山东会展服务有限公司','年度行业展会物料制作',3,'黄仁勋','研发部门','4f6eff31-f43e-11f1-a19c-826fb3d69a51','2',NULL,NULL,NULL,'0',NULL,3,'2026-12-10 10:06:28',3,'2026-12-10 10:06:28',NULL),(3,'000000','PR20261210-0003','生产线自动化设备采购','生产设备',80000.00,'济南智能装备股份有限公司','产线升级,采购自动化装配设备一套',3,'黄仁勋','研发部门','789ada9d-f43e-11f1-a19c-826fb3d69a51','2','预算内支出,同意按合同付款','6','2026-12-10 10:07:52','0',NULL,3,'2026-12-10 10:07:37',6,'2026-12-10 10:09:10',NULL),(4,'000000','PR20261210-0004','集团数据中心服务器采购','IT 设备',300000.00,'浪潮电子信息产业股份有限公司','数据中心扩容,采购机架式服务器一批',3,'黄仁勋','研发部门','b20afca7-f43e-11f1-9756-826fb3d69a51','2','年度 IT 预算内,同意采购','6','2026-12-10 10:09:24','0',NULL,3,'2026-12-10 10:09:13',6,'2026-12-10 10:09:25',NULL),(5,'000000','PR20261210-0005','行政部办公家具采购(补充比价)','办公家具',15000.00,'济南曲美家居有限公司','新办公区家具配套,已附三家比价单',3,'黄仁勋','研发部门','baed4ea1-f43e-11f1-9756-826fb3d69a51','2',NULL,NULL,NULL,'0',NULL,3,'2026-12-10 10:09:28',3,'2026-12-10 10:09:29','已补充三家比价说明'),(6,'000000','PR20261210-0006','研发部测试设备采购','办公设备',3000.00,'图灵办公用品有限公司','研发测试用外设一套',3,'黄仁勋','研发部门','c4c54c29-f43e-11f1-9756-826fb3d69a51','2','预算内,同意','6','2026-12-10 10:13:06','0',NULL,3,'2026-12-10 10:09:45',6,'2026-12-10 10:13:06',NULL);
/*!40000 ALTER TABLE `biz_purchase_request` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `flow_cc`
--

LOCK TABLES `flow_cc` WRITE;
/*!40000 ALTER TABLE `flow_cc` DISABLE KEYS */;
INSERT INTO `flow_cc` VALUES (1,'000000','789ada9d-f43e-11f1-a19c-826fb3d69a51','采购申请审批','PR20261210-0003','81e95cc9-f43e-11f1-a19c-826fb3d69a51','总经理审批','2','8','大额采购合同请持续关注','1','2026-12-10 10:08:16','2026-12-10 10:08:16'),(2,'000000','789ada9d-f43e-11f1-a19c-826fb3d69a51','采购申请审批','PR20261210-0003','81e95cc9-f43e-11f1-a19c-826fb3d69a51','总经理审批','2','8','大额采购合同请持续关注','1','2026-12-10 10:09:10','2026-12-10 10:09:10');
/*!40000 ALTER TABLE `flow_cc` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `flow_notify`
--

LOCK TABLES `flow_notify` WRITE;
/*!40000 ALTER TABLE `flow_notify` DISABLE KEYS */;
INSERT INTO `flow_notify` VALUES (1,'000000','789ada9d-f43e-11f1-a19c-826fb3d69a51','采购申请审批','PR20261210-0003','总经理审批','3','2','请尽快处理当前审批任务','1','2026-12-10 10:08:16','2026-12-10 10:08:16'),(2,'000000','789ada9d-f43e-11f1-a19c-826fb3d69a51','采购申请审批','PR20261210-0003','总经理审批','3','2','请尽快处理当前审批任务','1','2026-12-10 10:09:10','2026-12-10 10:09:10');
/*!40000 ALTER TABLE `flow_notify` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `flow_attachment`
--

LOCK TABLES `flow_attachment` WRITE;
/*!40000 ALTER TABLE `flow_attachment` DISABLE KEYS */;
/*!40000 ALTER TABLE `flow_attachment` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;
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


-- ===== 2.0 T25 增量（2026-12-23）：库表/字典/参数/菜单/套餐 + 演示租户 100002 + 角色模板 =====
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

-- 2.0 full 增量：演示租户 100002（融合教育示范校 / 套餐 3005）
-- 仅 full 脚本包含；base 不包含演示数据
insert ignore into sys_tenant values(100002, '100002', '演示管理员', '0531-00000000', '融合教育示范校', null, '演示地址（虚构）', '2.0 融合教育普通学校演示租户', null, '2.0 演示租户', 3005, '2030-12-31', -1, '0', '0', 103, 1, sysdate(), null, null);
insert ignore into focus_org_profile values(21001, '100002', '融合教育示范校', '6', '0', null, null, null, null, null, '演示管理员', null, '演示地址（虚构）', '2.0 融合教育普通学校演示租户', '1', sysdate(), '2.0 演示租户预置', '0', 103, 1, sysdate(), null, null);
insert ignore into sys_dept values(21001, '100002', 0, '0', '融合教育示范校', null, 1, null, '05310000000', null, '0', '0', 103, 1, sysdate(), null, null);
insert ignore into sys_dept values(21002, '100002', 21001, '0,21001', '资源教室', null, 1, null, '05310000000', null, '0', '0', 103, 1, sysdate(), null, null);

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
