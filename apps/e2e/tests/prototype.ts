// プロトタイプでだけ違う、画面の開き方と、状況の作り方。製品で動かすときは、同じものを製品向けに作る。
// 製品では、登録済みのメールアドレスを実際に用意し、やり取りの失敗は通信を止めて起こし、送った回数は API への送信で数える
import type { Page } from "@playwright/test";

// プロトタイプは登録済みかどうかを区別しないので、このメールアドレスを使うテストは必ず通る
export const REGISTERED_EMAIL = "registered@example.com";
// プロトタイプのログインは、どのパスワードも受け付ける
export const REGISTERED_PASSWORD = "xxxxxxxx";

// 人が触るときのための、送信の待ち時間（0.8秒）を短くする。製品では何もしない
export async function shortenWait(page: Page): Promise<void> {
  await page.addInitScript({
    content: "const original = window.setTimeout; window.setTimeout = (handler) => original(handler, 20);",
  });
}

export async function openSignup(page: Page): Promise<void> {
  await page.goto("auth/signup.html");
}

// 1回目に送ったときだけ、サーバーとのやり取りに失敗する
export async function openSignupFailingOnce(page: Page): Promise<void> {
  await page.goto("auth/signup.html?fail-once");
}

// ログインの状態を持たないので、URL で伝える
export async function openSignupSignedIn(page: Page): Promise<void> {
  await page.goto("auth/signup.html?signed-in");
}

// 通信がないので、送信の待ち時間が始まった回数を数える。このあとに開いた画面から数える
export async function countSubmissions(page: Page): Promise<() => number> {
  const mark = "submission started";
  await page.addInitScript({
    content: `const wait = window.setTimeout; window.setTimeout = (...args) => { console.debug("${mark}"); return wait(...args); };`,
  });
  let count = 0;
  page.on("console", (message) => {
    if (message.text() === mark) {
      count += 1;
    }
  });
  return () => count;
}
