# 图灵多租户管理平台 · 前端

基于 Vue Vben Admin v5.7.0 的企业级中后台前端（pnpm + turbo monorepo），业务应用为 `apps/base-web`，配套 `../backend`（RuoYi-Vue-Plus 5.6.2，本机约定端口 8085、代码默认 8080，MySQL `ry-plus`）。

开发前必读：仓库根 `AGENTS.md`（定制铁律与 UI 规范）、`docs/UI规范.md`（页面开发权威规范，含第 9 节「组件选型边界」）。

## 技术基线

| 依赖 | 版本 / 来源 | 说明 |
| --- | --- | --- |
| Vue Vben Admin | v5.7.0 | 布局、路由菜单、权限、工程化（基线代码不修改） |
| Ant Design Vue | v4.2.6 | 唯一业务控件库（品牌主题经 ConfigProvider 注入） |
| VXE Table | 随 vben 插件 | 主数据表格（经 `@vben/plugins` 适配） |
| `@base/theme` | workspace | 品牌 token（`--base-*`）与全局 CSS |
| `@base/ui-kit` | workspace | 页面模板（BaseSearchTablePage 等）与全局组件样式 |

## 目录结构

```
apps/base-web/             # 业务应用（dev 端口 5778，/api 默认代理 → http://localhost:8082）
packages/@base/theme/      # 品牌 token + 全局 CSS
packages/@base/ui-kit/     # 组件封装 + 页面模板 + 全局组件样式
packages/@core/ effects/   # vben 基线，禁止修改
docs/UI规范.md             # 页面开发权威规范
```

**定制边界**：不修改 `@core`、`effects` 等 vben 基线；定制一律走 `@base/ui-kit`、`@base/theme` 与 `apps/base-web/src/adapter`；颜色只经 `--base-*` 变量。业务页面组件选型见 `docs/UI规范.md` 第 9 节：业务层只用 antd + ui-kit 模板 + vxe-table，禁 vben shadcn 组件（`@vben/common-ui` / `@vben-core`），eslint 已强制。

## 快速开始

环境要求：Node.js 22（见 `.node-version`），pnpm 10（corepack 自动切换，版本由 `packageManager` 锁定）。

```bash
pnpm install
pnpm -F base-web dev        # 启动前端，默认 http://localhost:5778
pnpm -F base-web build      # 生产构建
pnpm -F base-web typecheck  # 应用级类型检查
```

本机后端约定 8085（代码默认 8080），代理默认指向 8082，启动时用环境变量覆盖：

```bash
VITE_API_TARGET=http://localhost:8085 pnpm -F base-web dev
```

## 常用命令

```bash
pnpm lint          # 全仓 lint（eslint + stylelint，pre-commit 自动执行）
pnpm check:type    # 全仓类型检查
pnpm check:cspell  # 拼写检查
```

## 构建与部署

1. 构建前检查 `apps/base-web/.env.production`（接口地址 `VITE_GLOB_API_URL`、路由模式 hash、压缩 `VITE_COMPRESS`）。
2. 执行 `pnpm -F base-web build`，产物为 `apps/base-web/dist/` 与 `dist.zip`（`VITE_ARCHIVER=true`）。
3. 将 `dist/` 部署到静态服务器，nginx 反代 `/api` 到后端；hash 路由无需 rewrite，改为 browser 模式需配置 `try_files`。

## 提交约定

- Conventional Commits：`feat(tenant): ...`、`fix(tenant): ...`、`feat(root): ...`。
- pre-commit 按改动所属项目执行 `pnpm lint` 与 `pnpm check:type`，不得跳过。
- 共享 UI 基建（components.css / theme / adapter / 模板 / eslint.config.mjs / UI规范）改动必须与单租户项目同提交同步，清单见仓库根 `wiki/标准项目/同步规则.md`。
