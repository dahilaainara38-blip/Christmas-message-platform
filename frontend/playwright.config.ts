import { defineConfig } from '@playwright/test'

const frontendUrl = process.env.E2E_FRONTEND_URL ?? 'http://127.0.0.1:5173'
const backendUrl = process.env.E2E_BACKEND_URL ?? 'http://127.0.0.1:8080'
const databaseUrl =
  process.env.E2E_DB_URL ??
  'jdbc:mysql://127.0.0.1:3307/christmas_wish?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC'
const redisHost = process.env.E2E_REDIS_HOST ?? '127.0.0.1'
const redisPort = process.env.E2E_REDIS_PORT ?? '6379'
const reuseExistingServer = !process.env.CI
const webServers =
  process.env.E2E_SKIP_WEBSERVER === '1'
    ? undefined
    : [
        {
          command: './mvnw -q spring-boot:run',
          cwd: '../backend',
          url: `${backendUrl}/actuator/health`,
          timeout: 120_000,
          reuseExistingServer,
          env: {
            SPRING_PROFILES_ACTIVE: 'local',
            DB_URL: databaseUrl,
            DB_USERNAME: process.env.E2E_DB_USERNAME ?? 'christmas',
            DB_PASSWORD: process.env.E2E_DB_PASSWORD ?? 'christmas_dev',
            REDIS_HOST: redisHost,
            REDIS_PORT: redisPort,
            MESSAGE_ENCRYPTION_KEY:
              process.env.MESSAGE_ENCRYPTION_KEY ??
              'VGhpcy1pcy1hLWRldi1vbmx5LWtleS0zMi1ieXRlcyE=',
            PUBLIC_BASE_URL: frontendUrl,
            SHARE_ASSET_DIR: 'target/e2e-share-assets',
          },
        },
        {
          command: 'npm run dev -- --host 127.0.0.1',
          url: frontendUrl,
          timeout: 60_000,
          reuseExistingServer,
        },
      ]

export default defineConfig({
  testDir: './tests/e2e',
  fullyParallel: false,
  workers: 1,
  retries: process.env.CI ? 1 : 0,
  timeout: 60_000,
  expect: {
    timeout: 10_000,
  },
  reporter: [
    ['list'],
    ['html', { open: 'never', outputFolder: 'playwright-report' }],
  ],
  outputDir: 'test-results',
  use: {
    baseURL: frontendUrl,
    channel: 'chrome',
    viewport: { width: 1440, height: 1000 },
    locale: 'zh-CN',
    timezoneId: 'Asia/Shanghai',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'off',
  },
  webServer: webServers,
})
