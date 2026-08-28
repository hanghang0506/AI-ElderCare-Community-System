# 颐养云管理中心

AI 智能养老社区管理系统的管理员 Web 端。技术栈为 Vue 3、Vite、Element Plus、Pinia、Vue Router、Axios 与 ECharts。

## 已实现模块

- 管理员登录、图形验证码、Bearer JWT、Refresh Token 自动轮换、退出登录
- 运营仪表盘与 ECharts 图表
- 会员分页筛选、详情、启禁用、等级、积分和密码管理
- 系统配置查询与修改
- 站内消息单发、批量发送、投递任务和失败重试
- 社区活动、报名名单和活动状态管理
- 体检套餐、预约时段、预约状态和 PDF 报告上传
- 健康评测问卷、题目和发布状态管理
- 桌面端与移动端自适应、亮色与暗色主题
- Element Plus 组件与样式按需引入，业务页面按路由拆包
- 页面级 ADMIN 路由守卫和按钮级权限指令
- 加载、空数据、失败重试、危险操作确认和限流冷却提示

## 本地启动

先确保以下服务可用：

1. MySQL 已启动并完成项目 SQL 初始化。
2. Redis 监听 `127.0.0.1:6379`，验证码、限流和 Token 黑名单都依赖它。
3. 后端运行于 `http://localhost:8080`。

然后启动前端：

```powershell
cd "D:\QQ下载\8月\AI智能养老社区管理系统\admin-web"
npm install
npm run dev
```

访问 `http://localhost:5173`。开发环境会把 `/api` 和 `/login/v1` 代理到后端，因此不会把 Access Key、JWT 密钥等后端机密放进前端环境变量。

初始化管理员账号来自后端 SQL：

- 手机号：`13800000000`
- 密码：`Admin@123456`
- 验证码：以登录页实时图片为准

## 环境配置

开发环境位于 `.env.development`：

```dotenv
VITE_APP_TITLE=颐养云管理中心
VITE_API_BASE_URL=
VITE_PROXY_TARGET=http://localhost:8080
VITE_REQUEST_TIMEOUT=15000
```

生产环境建议通过 Nginx 将 `/api` 和 `/login/v1` 反向代理到后端；也可以将 `VITE_API_BASE_URL` 设置为后端公开地址。凡是以 `VITE_` 开头的值都会进入浏览器构建产物，不得填写数据库密码、OSS Secret、JWT Secret 或 AI API Key。

## 认证流程

1. 登录页先生成 `captchaId`，用它获取图形验证码。
2. 登录成功后，Access Token 和 Refresh Token 保存于浏览器本地存储。
3. Axios 请求拦截器自动添加 `Authorization: Bearer <Access Token>`。
4. 受保护请求返回 HTTP 401 时，只发起一次刷新请求；并发失败的请求共同等待该结果。
5. 刷新成功后保存新双 Token，并重放原请求；刷新失败则清空身份并返回登录页。
6. 路由守卫只允许 JWT 中 `role=ADMIN` 的用户进入管理页面。
7. 退出时后端将 Access Token 的 `jti` 加入 Redis 黑名单，并撤销 Refresh Token。

## 质量检查

```powershell
npm run check
npm run build
```

构建产物输出到 `dist`，该目录与 `node_modules` 均已加入 `.gitignore`。

## 接口调试示例

获取验证码：

```http
GET http://localhost:8080/login/v1?id=apifox-admin-login-001
```

登录请求体：

```json
{
  "phone": "13800000000",
  "password": "Admin@123456",
  "captchaId": "apifox-admin-login-001",
  "captcha": "填写图片中的4位验证码"
}
```

登录成功后，将 `data.accessToken` 配置为接口调试工具的 Bearer Token。Refresh Token 仅用于：

```http
POST http://localhost:8080/login/v1/refresh
Content-Type: application/json
```

```json
{
  "refreshToken": "填写登录返回的 data.refreshToken"
}
```
