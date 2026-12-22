# SQL 目录说明

| 目录 | 用途 |
| --- | --- |
| `base/` | 基础数据库（生产使用）：全部表结构 + 必须数据（菜单/字典/参数/权限/内置租户/部门/角色/账号/公告、SnailJob 表、Flowable 菜单），不含演示/业务数据 |
| `full/` | 全量数据库：`base/` 全部内容 + 全部演示数据（业务表数据、演示定时任务、演示流程等），是本地/测试数据库的全量复刻 |
| `upgrade/` | 已有库的幂等增量脚本（`if not exists` / `insert ignore` / `on duplicate key update`），不替代 `base/` 与 `full/` 主脚本 |

## 导入（在本目录执行，一套库只导一个文件）

基础数据库（生产）：

```bash
mysql -u<用户> -p --default-character-set=utf8mb4 <库名> < base/ry_vue_5.X.sql
```

全量数据库（开发/测试/演示）：

```bash
mysql -u<用户> -p --default-character-set=utf8mb4 <库名> < full/ry_vue_5.X.sql
```

- 结构与必须数据同时维护在 `base/` 与 `full/` 两份主脚本，演示数据只入 `full/`。
- 演示数据不限于业务表行：演示定时任务（`sj_job` 任务定义）、演示流程（BPMN 资源/设计器部署）同样只入 `full/`。
- 全量库为本地库完整副本，零排除项：包含 Flowable 引擎表（`ACT_*`/`FLW_*`）与运行期日志（`sys_oper_log`/`sys_logininfor`）的结构与数据；基础库不手写引擎表 SQL，由引擎启动时自动创建。
- 全量库与本地/测试数据库等价：本地数据改动（含演示数据）必须复刻进 `full/` 主脚本。
- 除 `upgrade/` 下的增量脚本外，不新增其他 SQL 文件。2.0 增量脚本顺序：`20261223_V2_0_01__schema.sql` → `__dict_config_seq.sql` → `__menu_package.sql` → `__role_template.sql`；`20261223_V2_0_demo_100002.sql` 仅用于 full/演示环境。增量脚本要求可重复执行且结果一致。
