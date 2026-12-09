ENV_FILE ?= .env.prod

.PHONY: help infra-up infra-down backend-test frontend-test frontend-build e2e-test verify prod-build prod-up prod-down prod-logs prod-backup

help:
	@printf '%s\n' \
		'make infra-up      启动 MySQL 和 Redis' \
		'make infra-down    停止本地基础设施' \
		'make backend-test  运行后端测试' \
		'make frontend-test 运行前端测试' \
		'make frontend-build 构建前端' \
		'make e2e-test     运行 Playwright 端到端测试' \
		'make prod-build    构建生产容器镜像' \
		'make prod-up       启动生产容器栈' \
		'make prod-down     停止生产容器栈' \
		'make prod-backup   备份生产数据库与分享资源' \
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

prod-build:
	docker compose --env-file $(ENV_FILE) -f compose.prod.yaml build

prod-up:
	docker compose --env-file $(ENV_FILE) -f compose.prod.yaml up -d

prod-down:
	docker compose --env-file $(ENV_FILE) -f compose.prod.yaml down

prod-logs:
	docker compose --env-file $(ENV_FILE) -f compose.prod.yaml logs -f --tail=200

prod-backup:
	ENV_FILE=$(ENV_FILE) scripts/backup.sh

verify: backend-test frontend-test frontend-build
