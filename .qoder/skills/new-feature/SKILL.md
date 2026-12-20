---
name: new-feature
description: 在 turing-base-admin 标准项目上开发业务功能（业务表 + 后端 CRUD + 菜单权限 + ui-kit 前端页面），按单租户/多租户分支执行。当用户要求新增业务模块、业务功能、CRUD 页面，或为业务需求做前后端落地时使用。
---

# 业务功能开发

## 概述

标准项目是「无业务纯框架」，业务功能直接叠加，不 fork 工程、不新建工程。约束以根 `AGENTS.md`「业务功能开发」为准；范式文件、模板 API、两套后端对照见 `wiki/通用/业务开发指南.md`；UI 细则见 `wiki/通用/UI规范.md`。本 skill 只编排执行顺序与检查点。

开工前必读：根 `AGENTS.md` → 目标项目 `AGENTS.md` → `wiki/通用/业务开发指南.md`。

## 第 0 步：定范围与选型

1. 目标项目：`turing-single-admin`（单租户）/ `turing-tenant-admin`（多租户）/ 两者。只做一个时不要动另一项目。
2. 需求建模：实体名、字段清单（字段数决定弹窗档位）、状态/枚举（是否走字典）、是否需要导入导出、树形、快捷审批、是否走审批流程（走流程时状态列与详情状态必须显示当前流程节点，见 `wiki/通用/审批流程方案.md` 第 2.7 节）。
3. 交互容器（细则见 UI 规范第 2 节）：
   - ≤6 字段 → `base-modal-sm` + `base-form-grid-1`；7–14 → `md` + `grid-2`；15–27 → `lg` + `grid-3`；
   - ≥28 字段、需 URL 访问或数据量大 → 独立详情页（`BasePage` + `base-form-grid-4`）；
   - 快捷审批 → Drawer。
4. **定位复刻对象**（读历史功能，整段复刻后裁剪）：
   - 前端先例：列表页 `views/system/post`（sm 弹窗）、`views/system/notice`（sm 弹窗 + 删除）、`views/system/dept`（md 弹窗）；lg 弹窗 `views/system/tenant`（多租户）；独立详情页 `views/tool/gen/editTable`（多租户）；树表 `views/demo/tree`（多租户）。
   - 后端先例：单租户 `SysPost` 家族（domain / mapper + XML / service + impl / controller）；多租户 `SysPost` 家族（domain / bo / vo / mapper / service + impl / controller）。
   - `@base/ui-kit` 导出（模板 / BaseStatusTag / tone 工具）、`api/<域>.ts` 既有函数与类型、`api/system/dict.ts`。
   - `sys_menu` 现有图标与 `iconMap`（新增图标必须不重复且语义贴合）。
5. 复刻决策：选语义最接近的模块整文件复刻 → 重命名包/类/权限串/表名 → 删除不需要的字段/按钮/接口；模板用法、注解、分页、弹窗档位等结构保持原样。仅当 2+ 页面可复用的新能力才落 `@base/ui-kit`（并按同步规则双侧落地）。

## 第 1 步：数据、菜单与字典（先行落库）

1. 建表：
   - 单租户：审计字段 `create_by varchar(64)` / `create_time` / `update_by` / `update_time` / `remark`（对应 `BaseEntity`）。
   - 多租户：额外 `tenant_id bigint` / `create_dept` / `del_flag`。
   - 表名、接口前缀、权限串命名一致，如 `biz:order:list|query|add|edit|remove|export`。
2. `sys_menu`：目录（M）+ 菜单（C）+ 按钮（F：查询/新增/修改/删除/导出）；`component` 写 `模块/实体/index`，**必须与 `views/` 下文件路径一致**（不一致路由被静默丢弃）；icon 语义化且不重复（查重 SQL 见 `/sync-check`）；新图标名登记两项目 `iconMap`。
3. SQL 落位（不新增其他 SQL 文件）：
   - 单租户：DDL 与「菜单 + `sys_role_menu` 授权」同时追加基础库 `backend/sql/base/ry_20261117.sql` 与全量库 `backend/sql/full/ry_20261117.sql`（menu_id 用 2000+ 区段，同步调整文件结尾 `auto_increment`）；演示数据只追加全量库。
   - 多租户：DDL 与菜单同时追加基础库 `backend/script/sql/base/ry_vue_5.X.sql` 与全量库 `backend/script/sql/full/ry_vue_5.X.sql`；把新 menu_id 追加进目标套餐 `sys_tenant_package.menu_ids`；演示数据只追加全量库。
4. 字典：`sys_dict_type` / `sys_dict_data` 同时追加 `base/` 与 `full/` 两份主 SQL 种子；多租户 `tenant_id = '000000'`。
5. 演示数据：拟真命名（`wiki/标准项目/演示数据规范.md`），禁止测试化命名；演示/业务数据只写入全量库 SQL（`full/`）。
6. 执行到本地库（连接信息见 `wiki/通用/开发环境.md`，中文务必加 `--default-character-set=utf8mb4`）；本地数据改动必须同步复刻进全量库 SQL（根 AGENTS「本地库即全量库」）。
7. 多租户后续动作：已有租户执行「同步套餐」（`GET /system/tenant/syncTenantPackage`，超管）与「同步租户字典」；新建租户选套餐即自动获得菜单。

## 第 2 步：后端

### 单租户（RuoYi-Vue）

1. 结构：domain / mapper / service / impl → `ruoyi-system`；Controller → `ruoyi-admin/src/main/java/com/ruoyi/web/controller/<模块>/`；XML → `ruoyi-system/src/main/resources/mapper/<模块>/`。
2. 写法（照 `SysPostController` / `SysPostServiceImpl`）：
   - domain extends `BaseEntity`；
   - Controller extends `BaseController`，每接口 `@PreAuthorize("@ss.hasPermi('biz:order:xxx')")`，写操作加 `@Log(title="...", businessType=BusinessType.XXX)`；
   - 列表 `startPage(); ...; return getDataTable(list);`；详情 `success(data)`；写操作 `toAjax(...)`；导出用 `ExcelUtil`；
   - 审计字段在 Controller 手工 `setCreateBy(getUsername())` / `setUpdateBy(...)`。
3. 复刻方式：复制 `SysPost` 家族到新包，逐文件重命名（类名/包名/权限串/表名/字段），保留注解与分页结构；不使用代码生成器。
4. 走审批流程的业务单据：domain 增加非持久化 `currentNodeName` 字段，列表接口照 `PurchaseRequestController.markCurrentNode` 批量填充（`FlowTaskService.activeNodeNameMapOf`，同节点去重、并行节点以「、」连接）；流程结束回写状态参照 `PurchaseProcessSyncListener`。接入细则见 `wiki/通用/审批流程方案.md` 第 2.7 节。

### 多租户（RuoYi-Vue-Plus）

1. 结构：新业务模块放 `ruoyi-modules/ruoyi-xxx`（复制 `ruoyi-demo` 结构）；三处 pom 接线：`ruoyi-modules/pom.xml` 的 modules、根 `backend/pom.xml` 的 dependencyManagement、`ruoyi-admin/pom.xml` 的 dependencies。
2. 写法（照 `SysPostController` 家族）：
   - domain `@TableName` + extends `TenantEntity`（自动 `tenant_id`，租户过滤由 `TenantLineInnerInterceptor` 完成）；
   - bo extends `BaseEntity` + `@AutoMapper(target = 实体.class)`，校验注解在 BO 字段；
   - vo implements Serializable + `@AutoMapper`，关联展示字段用 `@Translation`；
   - Mapper extends `BaseMapperPlus<Entity, Vo>`，查询用 LambdaQueryWrapper，通常无需 XML；
   - Controller extends `BaseController`，`@SaCheckPermission("biz:order:xxx")` + `@Log` + `@RepeatSubmit`，分页入参 `PageQuery`，列表返回 `TableDataInfo.build(page)`；
   - 全局表（不隔离）登记 `tenant.excludes`；跨租户操作用 `TenantHelper.ignore(...)`。
3. 复刻方式：复制 `SysPost` 家族或 `ruoyi-demo` 模块结构，逐文件重命名（类名/包名/权限串/表名/字段），保留 `TenantEntity` / BO / VO / `BaseMapperPlus` 结构与三处 pom 接线；不使用代码生成器。

### 流程业务按采购审批标准（强制）

新增走审批流程的业务模块，一律以采购审批（`views/business/purchase/**`、`api/purchase.ts`、后端 `PurchaseRequest*` 家族、BPMN `purchase_approval`）为标准范式，整段复刻后裁剪：

1. **业务表 + 流程联动字段**：业务表含 `process_instance_id`、`status`（0 草稿 / 1 审批中 / 2 已通过 / 9 已驳回等）及业务页签字段（如预算意见）；流程结束由监听器 `PurchaseProcessSyncListener`（多租户同名类）回写状态。
2. **详情页 + 业务页签**：详情页内注册业务 Tab（参照 `PurchaseBudgetTab`）与 `FlowTabValidator`（如 `PurchaseBudgetTabValidator`，tabKey `budget`），节点通过 BPMN `flowable:nodeTabs` 控制显隐 / 可写；审批按钮提交前校验页签数据。
3. **BPMN 配置**：`flowable:initiator` 指定发起人节点；节点按需配置 `taskButtons`（加签 / 减签 / 转办 / 委派）、`nodeTabs`、`rejectStrategy`（any / previous / initiator）；超时提醒用非中断边界定时器 + `timeoutReminderDelegate`。
4. **当前节点展示**：列表状态列审批中显示 `currentNodeName`（`FlowTaskService.activeNodeNameMapOf` 批量填充，并行节点「、」连接），详情 / 时间线运行中同样显示当前节点，禁止只显示「审批中」。
5. **列表入口**：详情入口走主名称列超链接；操作列按权限收敛为处理 / 编辑 / 查看 / 删除，提交、撤回、审批等动作收进详情页。
6. **测试流程**：同步提供可导入的演示 BPMN 与演示单据（只入 full 库），角色 / 账号按项目演示数据规范拟真。

## 第 3 步：前端（两项目同构）

1. API：在 `apps/base-web/src/api/<域>.ts` 追加（不按实体新建文件）：
   - `export interface BizOrder {...}`；
   - `getOrderListApi(page, formValues)` 返回 `{ items, total }`，空参数用 `|| undefined` 清洗；
   - `add/update/deleteOrderApi`；
   - 统一 `import { requestClient } from '#/api/request'`。
2. 页面：`apps/base-web/src/views/<模块>/<实体>/index.vue`：
   - `defineOptions({ name: 'XxxView' })`；
   - `<BaseSearchTablePage :form-options="formOptions" :grid-options="gridOptions">`，类型来自 `#/adapter/form` 与 `#/adapter/vxe-table`；
   - grid 固定套路：`height:'auto'`、`keepSource:true`、`pagerConfig:{}`、`toolbarConfig:{custom:true,refresh:true}`，`proxyConfig.ajax.query: async ({ page }, formValues) => ...`；
   - `#actions` 放新增/导出；行操作用 `slots:{default:'action'}` + 页内同名插槽；状态列用 `BaseStatusTag`；走审批流程的单据，审批中行显示当前流程节点（`currentNodeName`），结束/终止显示终态；
   - 保存成功用 `refreshKey.value++` 或 `pageRef` 重载。
3. 弹窗：antd `Modal`（禁用 `useVbenModal`），`v-model:open` + `wrap-class-name="base-modal-sm|md|lg"` + `Form layout="vertical"` + `base-form-grid-1/2/3`；整行字段 `base-col-span-full`；删除用 `Modal.confirm`。
4. 独立详情页：`BasePage` + `base-form-grid-4`，操作按钮放左上 `.base-action-bar`。
5. 字典下拉：`getDictsApi(dictType)`（`api/system/dict.ts`）转 options，不写死可维护枚举。
6. 路由：后端下发，不新增前端路由文件；菜单 `component` 与 views 文件一致即可；隐藏访问页（如详情）也需 `sys_menu` 记录（`visible='1'`）。

## 第 4 步：验收

测试方式按开工前用户三选一的结果执行（根 `AGENTS.md`「验收与自动化」）。

1. 用户选「AI 无头浏览器自测」：用 `/start-acceptance` 启动（需登录时临时关验证码，结束必须恢复），走查列表/搜索/分页/新增/编辑/删除/导出、空态与校验提示、无权限拦截；多租户加测数据隔离。
2. 用户选「给出测试用例」：按上述范围输出可执行测试用例清单（步骤 + 预期结果），不做浏览器走查。
3. 用户选「完全由用户自测」：不做浏览器测试，汇报时明确列出未验证项。
4. 质量门禁（所有方式均执行）：改动项目 `pnpm lint && pnpm check:type`。
5. 共享基建若被改动：按 `/sync-check` 双侧同步并同提交。
6. 汇报：新增/修改文件清单、需执行的 SQL、已验证与未验证项。

## 完工自检（防多余代码）

- [ ] 未新增 npm / maven 依赖
- [ ] 未新建与既有重复的组件、工具、请求封装
- [ ] 无未使用的字段、接口、菜单、按钮、配置
- [ ] 复刻残留已清理（旧类名、权限串、接口路径、菜单 component 无残留）
- [ ] 流程驱动业务列表状态列审批中显示当前节点、结束/终止显示终态（见审批流程方案 2.7）
- [ ] 流程业务按采购标准复刻：业务表流程字段 + 业务页签 / FlowTabValidator + BPMN 节点配置 + 演示流程与单据入 full 库
- [ ] SQL 已同时落本地库与种子文件
- [ ] 演示数据拟真、图标不重复且已登记 iconMap

## 资源

- `wiki/通用/业务开发指南.md`：模板 API、范式文件路径、两套后端对照表
- `wiki/通用/开发环境.md`：MySQL / Redis 连接与启动
- `wiki/标准项目/演示数据规范.md`：拟真数据清单
- `.qoder/skills/sync-check`：图标查重 SQL、双侧质量门禁
