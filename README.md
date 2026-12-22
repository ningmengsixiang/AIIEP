# aiep-focus-admin（AI-IEP 康教业务平台）

儿童智能评估与游戏化康复系统「多机构版」工程：由「图灵软件工厂」多租户标准项目 `turing-tenant-admin` 派生，后端 RuoYi-Vue-Plus 5.6.2（Java 17 + Spring Boot 3.5），前端 Vben Admin 5.7（pnpm + turbo），多租户（`tenant.enable=true`）。

| 项 | 值 |
| --- | --- |
| 后端端口 | 8085 |
| 管理端（apps/base-web） | 5778，标题「AI-IEP 康教工作平台」，命名空间 `aiep-focus-web` |
| 儿童端（apps/focus-child） | 5780（S2 切片 T13 创建） |
| 数据库 | MySQL `aiep_focus`（脚本 `backend/script/sql/{base,full}/ry_vue_5.X.sql`） |
| 业务模块 | `backend/ruoyi-modules/ruoyi-focus`，包 `org.dromara.focus` |
| 平台账号 | admin / admin123（租户号 000000） |
| 演示机构账号 | 济宁智善儿童康复医院：租户号 813599，管理员 zhishan / Zs@123456；教师 zhishan_teacher_a、zhishan_teacher_b（同密码） |
| 儿童端演示 | 儿童端 5780 用上列教师账号登录（租户 813599）：教师A 可见陈小满进行中评估 + 3 个训练关卡，教师B 可见周宇航进行中评估 + 2 个训练关卡 |

## 快速开始

```bash
# 1. 建库并导入 SQL（base 为生产基础库，full 含演示数据）
mysql -h127.0.0.1 -uroot -p -e "CREATE DATABASE aiep_focus DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -h127.0.0.1 -uroot -p aiep_focus < backend/script/sql/base/ry_vue_5.X.sql

# 2. 后端
cd backend && mvn -DskipTests compile
# 启动 ruoyi-admin（Application），默认 dev profile，端口 8085

# 3. 前端
cd frontend && pnpm install
VITE_API_TARGET=http://localhost:8085 pnpm -F base-web dev
```

## 文档

- 标准开发文档（PRD v1.1 / DDD / SDD / AI 开发与验证手册）在仓库外 `../docs/开发标准文档/`，索引 `../docs/开发标准文档/00_标准开发文档索引.md`。
- 开发进度与任务台账：`开发进度.md`。
- `AGENTS.md`：本项目 AI 开发约束（必读）。
- `wiki/通用/`：架构总览、业务开发指南、UI 规范、依赖版本基线、开发环境。
- `.qoder/skills/`：`/new-feature`（业务功能开发）、`/start-acceptance`（启动验收）。