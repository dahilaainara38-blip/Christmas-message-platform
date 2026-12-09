# Christmas Wish Web

Christmas Wish 的 Vue 3 H5 前端。

```bash
npm install
npm run dev
```

本地开发服务器会把 `/api`、`/share` 和 `/actuator` 代理到 `http://localhost:8080`。

```bash
npm run test
npm run build
```

端到端测试需要根目录 MySQL 和 Redis 已启动：

```bash
cd .. && docker compose up -d mysql redis
cd frontend
npm run test:e2e
```

Playwright 会自动启动后端和 Vite。失败时会保留 Trace、截图和 HTML 报告。
