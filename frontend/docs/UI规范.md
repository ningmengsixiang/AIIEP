# UI 规范（全局强制）

适用范围：`apps/base-web` 全部业务页面。框架层实现位于 `packages/@base/ui-kit/src/styles/components.css`、`packages/@base/theme/src/index.css` 与应用 adapter，页面开发直接遵循本规范，不要重复手写样式。

## 0. 内容区（全局强制）

- **统一白底**：浅色模式下整个内容区（`main.bg-background-deep`）是一张白色圆角卡片（与侧栏卡片同语言，`@base/theme` 实现）。页面内所有区块一律铺在这张白底上，**不允许任何局部区域透出页面渐变底色**；禁止半透玻璃卡片（`color-mix` 透明底 + `backdrop-filter`）。
- 内容区内部卡片（表格卡、面板、列表项）：实底白 `hsl(var(--card))` + 细边框 `var(--base-line)` + 圆角，不再叠加投影制造"浮在渐变上"的层次。
- **无页面标题**：所有内容区一律不渲染页面级标题（`BasePage` / `BaseSearchTablePage` 等模板已移除 `title` prop）。页面身份由左侧菜单与顶部页签表达；页面级操作按钮放内容区左上角（`.base-action-bar`），统计胶囊等辅助信息放 `#extra` 插槽，二者渲染在同一操作条行内（操作居左、统计居右），不再单独占一行。
- 区块内部的分组小标题（如缓存监控的"基本信息/命令统计"）属于内容结构，不受此条限制。
- **滚动条常显**：全部滚动容器（内容区、表格、弹窗、抽屉等）使用全局定制滚动条——常显、18px 可点击区、品牌灰圆角 thumb（hover 加深、拖动时用主色）；禁止系统覆盖式滚动条（macOS 下滚动才出现、过细难拖），页面不要另写滚动条样式。实现：`packages/@base/theme/src/index.css`「滚动条」段落。
- 深色模式保持框架默认底色，不做白底覆写。

## 1. 表单控件宽度

- 表单内所有控件与文本输入框**同宽（100%）**，宽度固定，不随选中内容变化。
- 覆盖控件：Input、Select、TreeSelect、Cascader、DatePicker/RangePicker/TimePicker、InputNumber、AutoComplete、Mentions、ApiSelect/ApiTreeSelect/ApiCascader。
- **textarea 除外**（保持自身行高/宽度行为）。
- 实现（双保险，页面无需再写宽度）：
  - `apps/base-web/src/adapter/component/index.ts`：组件注册时注入 `style: { width: '100%' }`（vben useVbenForm 场景）。
  - `packages/@base/theme/src/index.css`「表单控件宽度统一」段落：`:is(.ant-form-item, form)` 作用域全局 CSS（手写 antd Form 与 vben form 均覆盖）。
- 例外：compact 组合控件（addon 内嵌下拉/数字框）保持内容宽度；搜索栏控件填满所属网格块，不受影响。
- 查询筛选条（`BaseSearchTablePage`）统一为 8 列网格：普通字段占 1 块，时间范围（RangePicker）占 2 块，查询/重置/展开按钮组固定占第 8 块；字段超出首行容量时自动折叠，可展开显示全部。所有查询页与后续新页面共用该模板，页面无需手写布局。
- 页面里遗留的 `class="w-full"`、`style="width:100%"` 属冗余，迁移时应删除。

## 2. 交互容器选型

| 场景 | 容器 | 说明 |
| --- | --- | --- |
| 简单编辑 / 详情查看 | **弹窗**（antd Modal） | 按字段数分档，见下表 |
| 少量记录的关联分配（如用户分配角色） | **弹窗**（antd Modal） | 信息摘要 + 勾选表格，归档 lg，见第 6 节 |
| 快捷审批 | **抽屉**（antd Drawer） | 宽度走全局规则 clamp(1000px, 62.5vw, 1200px) |
| ≥28 字段，或业务需通过浏览器地址（URL）访问，或数据量大到弹窗承载不适 | **独立详情页** | 见第 5 节；其余尽量用弹窗 |

### 详情入口（名称超链接 + 操作列导航化）

- 列表行的详情入口统一放在**主名称列**（流程名称、单据标题等业务主名）：单元格渲染为超链接（`<Button size="small" type="link">`），点击打开详情弹窗或跳转独立详情页。
- 主名称超链接列固定为**首个数据列**（序号/勾选列之后）。
- **操作列不得为空**：详情入口已上移到名称列的列表，操作列按权限收敛显示「处理」（本人待办 → 流程任务详情）、「编辑」（本人草稿 / 驳回退回单 → 详情页再编辑）、「查看」（无编辑/处理权限时兜底）与「删除」（仅草稿本人 / 管理员），列宽按实际按钮数贴合，不预留冗余宽度。
- **流程执行动作禁止放列表**：提交审批、撤回、催办、重新提交、同意/驳回等直接推进流程的按钮一律收进详情页（或任务详情页），防止不阅读内容直接操作；处理 / 查看 / 编辑均属导航类入口，可留在列表。
- 先例：我的流程（待办 / 已办 / 已发）与流程实例列表点击「流程名称」打开流程实例详情弹窗。

### 弹窗尺寸分档

业务弹窗必须显式归档：`<Modal wrap-class-name="base-modal-sm|md|lg" ...>`，**不要再写 `:width`**。

| 档位 | 字段数 | 表单列数 | 宽度 | 高度 |
| --- | --- | --- | --- | --- |
| `base-modal-sm` | ≤6 | 1 列 | 640px | 自适应，上限 80vh |
| `base-modal-md` | 7–14 | 2 列 | 1040px | 自适应，上限 80vh |
| `base-modal-lg` | 15–27 | 3 列 | clamp(1280px, 90vw, 1680px) | 固定 80vh |

- 字段数按"最多同时可见"的字段计（条件字段取最大分支）。
- lg 宽度上限 1680px，保证超宽屏下单列仍为约 400–530px 舒适宽度；窄屏（<1280px）3/4 列自动降 2 列。
- 所有弹窗（含未归档的临时小对话框）：**标题与底部按钮固定，只滚动中间内容区**，高度上限 80vh（全局 CSS 已实现）。
- 只读详情弹窗同样归档（字段多 → lg），内部可用 Descriptions，列数与档位对齐（lg → 3 列）。

### 豁免机制

- `Modal.confirm / info / success / error / warning`：确认框，自动不受尺寸规则影响。
- 特殊弹窗（裁剪、预览等需要自定义尺寸）：`wrap-class-name="base-modal-raw"` 整窗豁免。
- 复杂双栏布局（如角色编辑：左基本信息 + 右权限树）：归档 lg 后可保留自定义网格（如 `320px + 1fr`），需在代码注释说明原因。
- Vben 偏好设置等自研 popup-ui 弹层不使用 `.ant-modal`，天然不受影响。

## 3. 表单网格布局

标准类（`@base/ui-kit` 全局提供）：

```html
<!-- 弹窗 md 档：2 列 -->
<form layout="vertical">
  <div class="base-form-grid-2">
    <FormItem label="名称">...</FormItem>
    <FormItem label="编码">...</FormItem>
    <FormItem class="base-col-span-full" label="备注">
      <textarea />
    </FormItem>
  </div>
</form>
```

| 类 | 用途 |
| --- | --- |
| `base-form-grid-1` | 1 列（sm 档弹窗） |
| `base-form-grid-2` | 2 列（md 档弹窗） |
| `base-form-grid-3` | 3 列（lg 档弹窗） |
| `base-form-grid-4` | 4 列（独立详情页） |
| `base-col-span-2` / `base-col-span-3` | 跨 2/3 列 |
| `base-col-span-full` | 跨整行（textarea、富文本、整行字段必用） |

- 列数与弹窗档位联动，不要手写 `grid-template-columns` 或 tailwind `grid-cols-*`。
- 窄屏（<1280px）`base-form-grid-3/4` 自动降为 2 列。

## 4. 抽屉（快捷审批）

- 仅用于快捷审批类场景；编辑/详情一律用弹窗。
- 宽度由全局规则统一：`clamp(1000px, 62.5vw, 1200px)`，页面不要写死宽度。
- 标题栏操作按钮组用 `.base-drawer-actions`（保存/关闭固定顶部，内容区独立滚动）。

## 5. 独立详情页

触发条件（满足其一；**其余场景尽量用弹窗**）：

1. ≥28 字段；
2. 业务上需要通过浏览器地址（URL）访问：可分享、可刷新、可收藏、可新标签打开（如流程设计器、代码生成编辑表）；
3. 数据量大到弹窗承载不适：候选记录需分页/搜索/多表格联动等（见第 6 节）。

**交互形态不是判据**：分步编辑、树+表联动等只要数据量不大，弹窗（lg 档）即可承载；核心看字段数、URL 访问需求与数据量，以及业务上是否确实需要详情页。

- 表单用 `base-form-grid-4`（4 列），整行字段 `base-col-span-full`。
- **不渲染页面标题**（见第 0 节）；**操作按钮放内容区左上角**（`.base-action-bar`），不放在底部。
- 页面结构：顶部操作区固定，下方内容区滚动，整体铺在统一白底上。
- 路由页面承载，不用弹窗/抽屉。

## 6. 关联分配弹窗（用户分配角色等）

少量记录的关联分配（候选记录一屏可览、无复杂联动）用弹窗而非独立详情页：

- 归档 `base-modal-lg`（内含勾选表格，按表格类弹窗对待）。
- 结构：对象信息摘要（Descriptions）+ 候选记录勾选表格（antd Table row-selection），提交/取消走弹窗底部按钮。
- 先例：用户管理「分配角色」（`system/user/index.vue` 内置弹窗，`GET/PUT /system/user/authRole`）。
- 候选记录需要分页/搜索/多表格联动时（如角色「分配用户」），仍用独立详情页。

## 7. 现有页面迁移对照（已完成）

| 页面                    | 档位 | 网格                             |
| ----------------------- | ---- | -------------------------------- |
| system/user 编辑        | md   | base-form-grid-2                 |
| system/user 分配角色    | lg   | 关联分配（摘要 + 勾选表格）      |
| system/menu             | md   | base-form-grid-2（路由参数整行） |
| system/role 编辑        | md   | 双栏豁免（320px + 权限树）       |
| system/role 分配用户    | lg   | 关联分配（搜索 + 勾选表格）      |
| system/tenant           | lg   | base-form-grid-3                 |
| system/tenantPackage    | md   | 双栏豁免（320px + 菜单树）       |
| system/client           | md   | base-form-grid-2                 |
| system/oss 配置         | md   | base-form-grid-2                 |
| system/notice           | sm   | 1 列                             |
| system/dict 类型弹窗    | sm   | 1 列                             |
| system/dict 数据列表    | lg   | 表格                             |
| system/dict 数据编辑    | sm   | 1 列（备注整行）                 |
| system/config           | sm   | 1 列（键值/备注整行）            |
| system/post             | sm   | 1 列（备注整行）                 |
| system/dept             | md   | base-form-grid-2                 |
| monitor/operlog 详情    | md   | Descriptions 2 列                |
| monitor/logininfor 解锁 | sm   | 单字段                           |
| monitor/cache 缓存内容  | lg   | pre 内容滚动                     |
| tool/gen 导入/预览      | lg   | 表格 / 预览                      |

## 8. 菜单图标

- 图标贴合菜单语义，同一项目内可见菜单图标不重复（细则见根 AGENTS.md「菜单图标规范」）。
- RuoYi 图标名经 `apps/base-web/src/api/core/menu.ts` 的 iconMap 统一映射为 iconify（lucide）；新增图标名必须登记 iconMap，两项目基线一致。
- 改图标同步更新数据库 sys_menu 与后端种子 SQL。
- 语义先例：待办=waiting(inbox)、已办=finish(check-check)、已发=send(send)、我的流程=my-task(rocket)、流程模型=model(shapes)、流程定义=process-definition(file-stack)、流程实例=instance(circle-play)、操作日志=operlog(scroll-text)、租户=tenant-list(building-2)、租户套餐=package(package)、客户端=client(app-window)、文件=oss(upload)、Admin 监控=admin-monitor(gauge)。

## 9. 组件选型边界（antd / vben / vxe）

业务页面可视层只有一套设计语言：**antd**。所有控件经 ConfigProvider（`baseAntdTheme` + preferences token）与 `--base-*` 变量统一形态与配色。vben 自带的 shadcn 风格组件（`@vben/common-ui` 的 VbenButton / VbenInput / VbenModal 等）是另一套设计语言，不消费 `baseAntdTheme` / `--base-*`，混入业务页面会破坏「白底卡片 + 控件同宽 + 弹窗分档」的整体感，**只允许出现在框架自带页面（`views/_core`）与布局内部**。

vxe-table 经 `@vben/plugins` 适配（`useVbenVxeGrid`）并与 antd token 对齐，属于同一视觉体系，是主数据表格的唯一选择。

### 选型决策表

| 场景 | 用什么 | 说明 |
| --- | --- | --- |
| 查询 + 表格页（默认形态） | `BaseSearchTablePage`（formOptions + gridOptions） | 不要裸用 useVbenForm / useVbenVxeGrid 搭页面骨架 |
| 卡片页 / 普通列表页 | `BaseCardPage` / `BaseListPage` | 白底 / 无页面标题 |
| 自定义布局页 | `BasePage` | 白底 / 无页面标题 / `.base-action-bar` |
| 查询区表单 | schema 表单，`component` 只用 adapter 注册名（`Input`、`Select`、`DatePicker`…） | 禁用 `VbenInput` 等 shadcn 字段组件名 |
| 主数据表格 | vxe-table（`VxeTableGridOptions`） | 禁用 antd `Table` 充当页面主表 |
| 弹窗 / 抽屉 | antd `Modal` / `Drawer` + `base-modal-*` / `base-form-grid-*` | 禁用 `useVbenModal` / `useVbenDrawer` |
| 业务控件 / 按钮 / 提示 | antd（`Button`、`Input`、`Select`、`message`…） | 唯一业务控件库 |
| 状态标签 | `BaseStatusTag` | 不手写 `Tag` + 自选色 |
| 弹窗内勾选表格、监控明细 | antd `Table`（少量数据、无分页） | 允许的例外（见第 6 节） |
| 框架页 `views/_core`、布局内部 | `@vben/common-ui` | 保持 vben 基线，不改造；业务页面禁止引用 |
| 流程模型设计器 | bpmn-js | 第三方全屏编辑器，豁免本规范 |

### 硬约束

- `apps/base-web/src/views/**`（`_core` 除外）禁止 import `@vben/common-ui`（含子路径）与 `@vben-core/**`，由 `frontend/eslint.config.mjs` 的 `no-restricted-imports` 强制，`pnpm lint` 直接报错。
- 需要 vben 表单/表格类型时从 `#/adapter/form`、`#/adapter/vxe-table` 引入，不从 `@vben/common-ui` 直接引入。
- 修正判据：页面代码出现 `VbenButton`、`VbenInput`、`useVbenModal`、`useVbenDrawer`、`@vben-core` 即违规，替换为 antd 对应组件或 `@base/ui-kit` 模板。
