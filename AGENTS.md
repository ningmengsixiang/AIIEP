# AGENTS.md（aiep-focus-admin · AI-IEP 康教业务平台）

本文件是派生后的单项目 AI 开发约束。**动手前先读本文件、`开发进度.md` 与 `../docs/开发标准文档/04_AI开发与验证手册_v1.0.xml`（十二条铁律、切片任务卡、AC 总表）。**

## 项目身份

| 项 | 值 |
| --- | --- |
| 工程 | `aiep-focus-admin`（由 turing-tenant-admin 多租户版派生） |
| 后端 | `backend/`，RuoYi-Vue-Plus 5.6.2，端口 8085，包根 `org.dromara`，业务模块 `ruoyi-modules/ruoyi-focus`（包 `org.dromara.focus`） |
| 管理端 | `frontend/apps/base-web`，端口 5778，`VITE_APP_TITLE=AI-IEP 康教工作平台`，`VITE_APP_NAMESPACE=aiep-focus-web` |
| 儿童端 | `frontend/apps/focus-child`，端口 5780（T13 创建） |
| 数据库 | MySQL `aiep_focus`；Redis db 2；SQL 仅两份主脚本 `backend/script/sql/base|full/ry_vue_5.X.sql` |
| 设计依据 | `../docs/开发标准文档/`：01 PRD v1.1（多机构版）、02 DDD、03 SDD、04 手册 |

## 业务铁律（与手册第 1.2 节一致，违反即不合格）

1. **先读后写**：写代码前读本切片 PRD 的 F/R、DDD 聚合、SDD 章节与图灵 wiki。
2. **不新增框架**：依赖只用既有基线；确需新增走 ADR。
3. **租户先想到**：业务表继承 `TenantEntity` 带 `tenant_id`；仅 `focus_data_grant` 在 `tenant.excludes` 中，服务层必须显式校验；禁止用 `TenantHelper.ignore` 绕开业务查询。
4. **权限双保险**：接口 `@SaCheckPermission`；列表/详情调用 `ChildScopeService` 过滤与 `assert`；新增按钮要补 `sys_menu` 并追加进 4 个租户套餐（3001–3004）。
5. **不变量在服务里守**：状态迁移先查前置状态与角色，失败抛 `ServiceException` + `FocusErrorCode`（即 SDD 的 BizException 错误码）。
6. **软删除**：不写物理删除。
7. **合规红线**：无同意不采集；无「治愈/根治/疗效」等禁用词；模拟数据仅演示（`focus.demo-enabled`）；AI 输出带标识且不自动生效。
8. **来源必标**：评估、训练、观察、报告写 `data_source`；报告与导出保留合规声明。
9. **UI 守规范**：管理端按 `wiki/通用/UI规范.md`（白底无页面标题、控件同宽、弹窗 sm/md/lg 分档、`base-form-grid-*`）；业务视图禁引 `@vben/common-ui` 与 `@vben-core/**`，只用 antd + `@base/ui-kit` 模板 + vxe-table。
10. **SQL 双份**：表、菜单、字典、参数、套餐改动同时追加 `base` 与 `full`；演示数据只入 `full`。
11. **质量门禁**：`mvn -DskipTests compile`、`pnpm lint`、`pnpm check:type` 必须通过，不得 `--no-verify`。
12. **证据说话**：每个 AC 有可复现的验证命令与输出，记入 `docs/验收记录/{切片}.md`。

## 后端范式（多租户）

- 实体 `extends TenantEntity`（`focus_number_seq`、`focus_audit_log`、`focus_ai_generation_log` 可自管审计列）；BO/VO 分文件；Mapper `extends BaseMapperPlus<Entity, Vo>`；复杂 SQL 放 `resources/mapper/focus/`。
- 控制器 `@SaCheckPermission` + `@Validated`；统一返回 `R<T>`；错误用 `FocusErrorCode.XXX.exception(...)`。
- 新增模块接线：`ruoyi-modules/pom.xml`、根 `pom.xml` dependencyManagement、`ruoyi-admin/pom.xml`（已完成）。
- 业务表前缀 `focus_`，接口前缀 `/focus`，儿童端 `/focus/child-api`。

## 前端范式（管理端）

- 页面模板只用 `@base/ui-kit`（BaseSearchTablePage / BaseListPage / BaseCardPage / BasePage）；API 按域放 `apps/base-web/src/api/focus/*.ts`；字典用 `getDictsApi`。
- 菜单 `sys_menu.component` 必须与 `apps/base-web/src/views/<component>.vue` 路径严格一致，否则路由被丢弃；图标只用 `menu.ts` 的 `iconMap` 既有 key。
- 禁止修改 `frontend/packages/@core`、`frontend/packages/effects`；颜色用 `--base-*` 变量。

## SQL 与菜单

- `base` 脚本已含：32 张 `focus_*` 表、菜单 20000–20093（43 行）+ 按钮 30001–30074、字典 38 类 158 项（000000 母版）、`focus.*` 参数 13 条、租户套餐 3001–3004、000000 母版种子（9 维度 / 9 任务 / 阈值 v1 / 4 关卡 / 18 目标 / 5 模板）。
- 开发新菜单时：menu_id 顺延（菜单 ≥ 20094，按钮 ≥ 30075），图标不得与已有重复。

## 验收与提交

- 提交信息：`feat(focus): T0x 说明 (Sx)`，例 `feat(focus): T03 租户初始化 (S0)`。
- 验收方式默认按手册 L0–L4：编译 → 前端门禁 → 启动自检 → 冒烟 → AC 走查，输出记录。
- 文档类文件用中文文件名；`AGENTS.md`/`README.md` 保留英文名。