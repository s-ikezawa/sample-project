import react from "@vitejs/plugin-react";
import { playwright } from "@vitest/browser-playwright";
import { defineConfig } from "vitest/config";
import type { Reporter, TestCase } from "vitest/node";

function isUntrustworthy(test: TestCase): boolean {
  const { fails, repeats, retry } = test.options;
  return test.result().state === "skipped" || [fails, repeats, retry].some(Boolean);
}

// 書き方がいろいろあって lint では止めきれないので、動かした結果で調べる
const rejectUntrustworthyTests: Reporter = {
  onTestRunEnd(modules, _errors, reason) {
    // 準備の失敗などで動かなかったテストも飛ばした扱いになるので、元の失敗だけを見せる
    if (reason !== "passed") {
      return;
    }
    const names = modules
      .flatMap((module) => [...module.children.allTests()])
      .filter((test) => isUntrustworthy(test))
      .map((test) => `- ${test.module.relativeModuleId} > ${test.fullName}`);
    if (names.length > 0) {
      throw new Error(
        `飛ばしたテストと、fails、retry、repeats を付けたテストは置けません。1つだけ動かすときは、-t ではなくファイルの名前で絞ってください\n${names.join("\n")}`,
      );
    }
  },
};

export default defineConfig({
  plugins: [react()],
  // 番号が使われていたら、別の番号に変えずに失敗する
  server: { host: "127.0.0.1", port: 5173, strictPort: true },
  test: {
    // 1つに絞ったまま残ったテストと、何も確かめないテストを失敗させる
    allowOnly: false,
    expect: { requireAssertions: true },
    reporters: ["default", rejectUntrustworthyTests],
    // 画面が期待どおりにならないときは、この時間まで待ってから失敗する
    testTimeout: 5000,
    // server の strictPort を引き継ぐと、ほかの場所で同時に動かしたテストが失敗する
    api: { strictPort: false },
    projects: [
      { extends: true, test: { name: "unit", environment: "node", include: ["src/**/*.test.ts"] } },
      {
        extends: true,
        test: {
          name: "browser",
          include: ["src/**/*.test.tsx"],
          setupFiles: ["./vitest.setup.ts"],
          browser: {
            enabled: true,
            headless: true,
            provider: playwright(),
            instances: [{ browser: "chromium" }],
            screenshotFailures: false,
          },
        },
      },
    ],
  },
});
