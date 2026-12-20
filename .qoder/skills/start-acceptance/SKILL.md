---
name: start-acceptance
description: 启动 turing-base-admin 两项目（单租户 8080/5777、多租户 8085/5778）供用户验收：服务检查、后端构建与启动、前端 dev、就绪探针、浏览器冒烟截图。当用户要求启动项目、验收、看效果、冒烟页面时使用。
---

# 启动验收

## 概述

从仓库根启动两项目并验证到浏览器可见登录页。环境事实（路径/账号/端口）以 `wiki/通用/开发环境.md` 为准；本 skill 只承载已验证的启动流程。

## 进程保活（强制）

四个服务（两后端 + 两前端 dev）都是**常驻进程**，一律用 **detached 方式启动**：

```bash
(cd <项目目录> && nohup <启动命令> > /tmp/<服务名>.log 2>&1 < /dev/null &)
```

- **禁止用 Bash `run_in_background` 启动常驻服务**：后台任务默认 600 秒超时会被强制终止，服务随之被杀（已实测发生：前端 dev 与后端在 10 分钟节点被回收，用户侧表现为「服务自动停了」）。
- 启动命令本身用普通前台 Bash 调用，`&` 让进程脱离；`nohup` + 重定向 `< /dev/null` 保证会话结束不被挂断。
- 启动后用 `pgrep -fl "ruoyi-admin.jar|vite/bin/vite"` 与端口探针确认存活，再向用户报告。
- detached 进程不受任务管理回收，**验收结束不会自动清理**，需按端口找 PID 手动停止（见文末「停止服务」）。

## 流程

1. **服务检查**（本机 MySQL/Redis 为 brew 服务，通常已在运行）：

   ```bash
   mysql -h127.0.0.1 -uruoyi -p'RuoYi@2026' --default-character-set=utf8mb4 -e "select 1"
   redis-cli --no-auth-warning -a ruoyi123 ping
   ```

2. **后端 jar**：若 `<项目>/backend/ruoyi-admin/target/ruoyi-admin.jar` 不存在或源码有未打包改动，先在对应 backend 目录 `mvn -q package -DskipTests`（两项目可并行执行）。
3. **detached 启动后端**（按「进程保活」要求的格式，勿重复启动已在跑的服务）：

   ```bash
   (cd turing-single-admin/backend && nohup java -jar ruoyi-admin/target/ruoyi-admin.jar > /tmp/turing-single-backend.log 2>&1 < /dev/null &)
   (cd turing-tenant-admin/backend && nohup java -jar ruoyi-admin/target/ruoyi-admin.jar --server.port=8085 > /tmp/turing-tenant-backend.log 2>&1 < /dev/null &)
   ```

4. **detached 启动前端**（node_modules 缺失先 `pnpm install`）：

   ```bash
   (cd turing-single-admin/frontend && nohup pnpm -F base-web dev > /tmp/turing-single-frontend.log 2>&1 < /dev/null &)
   (cd turing-tenant-admin/frontend && VITE_API_TARGET=http://localhost:8085 nohup pnpm -F base-web dev > /tmp/turing-tenant-frontend.log 2>&1 < /dev/null &)
   ```

5. **就绪探针**（轮询直到就绪，不要盲 sleep；可放 `run_in_background` 做短时轮询）：
   - 单租户后端：`curl -s http://localhost:8080/captchaImage` 返回含 `captchaEnabled`
   - 多租户后端：`curl -s http://localhost:8085/auth/code` 返回含 `captchaEnabled` / `img`
   - 两前端：`curl -s -o /dev/null -w "%{http_code}" http://localhost:5777/`（5778 同理）返回 200
6. **浏览器冒烟**：Playwright headless 用本机 Google Chrome（`chromium.launch({ channel: 'chrome', headless: true })`），经 `NODE_PATH=<前端>/node_modules` 引用 frontend 自带 playwright。打开两登录页时**先 `waitForSelector('input', { timeout: 90000 })`**（Vite 首次编译，加载页停留较久），再截图并 Read 查看：标题应为「登录 - 图灵软件工厂管理平台」/「登录 - 图灵软件工厂多租户平台」，多租户多一个租户号输入框（默认 000000），两页用户名均已预填 admin。临时截图与脚本用完删除。
7. **报告**：给用户 URL 与账号——单租户 admin/admin123 + 验证码；多租户租户号 000000 + admin/admin123 + 验证码。说明四服务以 detached 进程运行、日志路径，可随时开始验收。

## 停止服务

按端口定位 PID 后 SIGTERM；先停前端再停后端，确认端口释放：

```bash
for port in 5777 5778 8080 8085; do
  pid=$(lsof -tnP -iTCP:$port -sTCP:LISTEN); [ -n "$pid" ] && kill $pid
done
```

## 验证码处理（登录后验证类任务）

优先不关闭开关：直接从 Redis 读取当次验证码答案完成自动化登录。

- 单租户：`GET /captchaImage` 返回 `uuid`，答案在 Redis db1 键 `captcha_codes:<uuid>`。
- 多租户：`GET /auth/code` 返回 `uuid`，答案在 Redis db2 键 `global:captcha_codes:<uuid>`（库号以 `application-dev.yml` 为准，Redis 密码以本机为准）。
- 浏览器自动化：用 Playwright 拦截 `/captchaImage` 或 `/auth/code` 响应取当次 `uuid`，再从 Redis 读答案填入。

确需临时关闭验证码时（任务结束必须恢复）：

- 单租户（动态生效，无需重启）：`update ry-vue.sys_config set config_value='false' where config_key='sys.account.captchaEnabled';` 并删 Redis db1 键 `sys_config:sys.account.captchaEnabled`；恢复时改回 `'true'` 并再次删缓存。
- 多租户（`captcha.enable` 属性配置，需重启）：重启后端追加 `--captcha.enable=false`；恢复时去掉该参数重启。

纪律：无论采用哪种方式，任务结束必须确认验证码已恢复开启（并清理相关缓存）。

## 注意

- 多租户后端代码默认 8080，必须 `--server.port=8085` 覆盖；前端代理默认 8082，必须 `VITE_API_TARGET` 覆盖。
- 首次建库的初始化 SQL 见各项目 README 与 wiki 项目页，本流程假设库已就绪。
