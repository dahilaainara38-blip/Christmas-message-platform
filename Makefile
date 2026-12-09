.PHONY: help infra-up infra-down backend-test frontend-test frontend-build e2e-test verify

help:
	@printf '%s\n' \
		'make infra-up      启动 MySQL 和 Redis' \
		'make infra-down    停止本地基础设施' \
		'make backend-test  运行后端测试' \
		'make frontend-test 运行前端测试' \
		'make frontend-build 构建前端' \
		'make e2e-test     运行 Playwright 端到端测试' \
		'make verify        执行当前全部检查'

infra-up:
	docker compose up -d mysql redis

infra-down:
	docker compose down

backend-test:
	cd backend && ./mvnw test

frontend-test:
	cd frontend && npm run test

frontend-build:
	cd frontend && npm run build

e2e-test:
	cd frontend && npm run test:e2e

verify: backend-test frontend-test frontend-build
