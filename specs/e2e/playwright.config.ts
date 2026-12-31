import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "tests",
  fullyParallel: true,
  reporter: "list",
  // 1つに絞ったまま残ったテストを失敗させる
  forbidOnly: true,
  // やり直して通ったテストを、合格とみなさない
  retries: 0,
  // 画面が期待どおりにならないときは、この時間まで待ってから失敗する
  expect: { timeout: 3000 },
  timeout: 15_000,
  use: {
    baseURL: new URL("../prototype/", import.meta.url).href,
    // 落ちたテストだけ、操作と画面の記録を test-results に残す。次に動かすと消える
    trace: "retain-on-failure",
  },
  // 対象は Chrome、Edge、Safari、Firefox の最新版。Edge は、同じエンジンの Chrome で代表する
  projects: [
    { name: "chrome", use: devices["Desktop Chrome"] },
    { name: "safari", use: devices["Desktop Safari"] },
    { name: "firefox", use: devices["Desktop Firefox"] },
  ],
});
