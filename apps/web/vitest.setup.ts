// ブラウザーのテスト（*.test.tsx）の前に読まれる
import { afterEach, expect } from "vitest";
import { cleanup, configure } from "vitest-browser-react/pure";

// state の更新などが2回呼ばれるので、前の値を書き換える間違いが結果に出る
configure({ reactStrictMode: true });

// React は、間違った使い方を console.error で知らせるだけなので、出たらテストを失敗させる
const errors: (readonly unknown[])[] = [];
console.error = (...values: readonly unknown[]): void => {
  errors.push(values);
};

afterEach(async () => {
  // 部品を外すときのエラーも、そのテストの失敗にする
  await cleanup();
  expect(
    errors.splice(0),
    "console.error が出ました。下に出ている原因を直してください。部品が投げた例外をわざと確かめるテストなら、render の createRootOptions の onCaughtError で受け取ってください",
  ).toStrictEqual([]);
});
