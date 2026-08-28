# AI 智能养老社区管理系统

面向养老社区业务场景的前后端分离管理系统，独立完成需求分析、数据库设计、后端接口、会员端与管理端开发。系统覆盖会员管理、健康档案、体检预约、社区活动、积分、站内消息与 AI 健康咨询等功能。

## 技术栈

- 后端：Java 21、Spring Boot、MyBatis、MySQL、Redis、Spring AI、DeepSeek
- 管理端：Vue 3、Vite、Element Plus、Axios、Pinia
- 会员端：Vue 3、Vite、Vant、Axios、Pinia
- 工程化：Maven、OpenAPI / Swagger、JUnit

## 项目结构

```text
.
├─ backend/       Spring Boot 后端
├─ admin-web/     社区管理端
├─ member-web/    会员端
├─ db/            数据库初始化与迁移脚本
└─ docs/          需求、设计与项目分析文档
```

## 核心能力

- Access Token 与 Refresh Token 双令牌机制，结合 Redis 黑名单完成无感刷新与登出失效。
- Spring AI 接入 DeepSeek，通过 SSE 实现流式对话、上下文记忆和异常恢复。
- 使用 Redis 完成热点缓存、验证码、接口限流和幂等控制。
- 使用事务、行锁与原子 SQL 保证预约名额和积分数据一致性。
- 支持健康档案、预约、活动、问卷评估、消息通知及后台运营管理。

## 本地运行

### 1. 准备环境

- JDK 21
- MySQL 8
- Redis
- Node.js 20+

### 2. 初始化数据库

执行 `db/eldercare_init.sql`，并按需执行 `db/migration/` 中的迁移脚本。

### 3. 配置环境变量

参考根目录 `.env.example` 配置数据库、JWT、DeepSeek、邮件及 OSS 参数。仓库不包含任何真实密钥。

### 4. 启动后端

```bash
cd backend
./mvnw spring-boot:run
```

Windows 可使用：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

### 5. 启动前端

管理端：

```bash
cd admin-web
npm install
npm run dev
```

会员端：

```bash
cd member-web
npm install
npm run dev
```

## 安全说明

所有外部服务凭据均通过环境变量注入。请勿将 `.env`、本地配置或真实密钥提交到仓库。

## 作者

常航 · 山东理工大学 · Java 后端开发方向
