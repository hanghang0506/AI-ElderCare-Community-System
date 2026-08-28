# 颐养生活会员端

Vue 3 + Vite + Vant + Pinia + Vue Router 的移动端会员应用。

```bash
npm install
npm run dev
```

- 会员端：http://localhost:5174
- 管理端：http://localhost:5173
- 默认后端代理：http://localhost:8080

生产环境通过 `VITE_API_BASE_URL` 配置后端地址。会员数据归属由后端根据 JWT 判断，前端不会提交可任意修改的 `userId`。
