// ユニットテストの設定。ふだんのテスト（vite.config.ts）と、ミューテーションテスト（stryker.config.json）の両方が読む
import { defineProject } from "vitest/config";

export default defineProject({
  test: {
    name: "unit",
    environment: "node",
    include: ["src/**/*.test.ts"],
    setupFiles: ["./vitest.unit.setup.ts"],
    // vite.config.ts の設定は引き継がれないので、ここにも書く
    allowOnly: false,
    expect: { requireAssertions: true },
  },
});
