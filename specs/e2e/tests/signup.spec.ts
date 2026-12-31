// 新規登録の画面の仕様。画面を操作するか、画面と API のやり取りを見れば確かめられることは、すべてここに置く。
// どの形のメールアドレスを受け付けるかは signup-email.spec.ts、画面の部品と文言は signup-screen.ts にある。
// 届くメールとアカウントの作成など、画面から確かめられないことは、apps/api-server のテストで確かめる
import { expect, test } from "@playwright/test";
import type { Page } from "@playwright/test";

import {
  REGISTERED_EMAIL,
  REGISTERED_PASSWORD,
  countSubmissions,
  openSignup,
  openSignupFailingOnce,
  openSignupSignedIn,
  shortenWait,
} from "./prototype.ts";
import {
  EMAIL,
  INVALID,
  FAILED,
  emailField,
  heading,
  link,
  errorMessage,
  submitButton,
  sendingButton,
  submit,
  expectGuide,
  expectRejected,
  expectStayed,
  expectGoneWhileSending,
} from "./signup-screen.ts";

async function expectLogin(page: Page, email: string, password: string): Promise<void> {
  await openSignup(page);
  await link(page, "ログイン").click();
  await expect(heading(page, "ログイン")).toBeVisible();
  await emailField(page).fill(email);
  await page.getByLabel("パスワード", { exact: true }).fill(password);
  await page.getByRole("button", { name: "ログインする", exact: true }).click();
  await expect(heading(page, "ホーム")).toBeVisible();
}

// 送信中の表示を確かめるテストに付ける。ほかのテストは、送信の待ち時間を短くする
const SENDING = { tag: "@sending" };

test.beforeEach(async ({ page }, { tags }) => {
  if (!tags.includes(SENDING.tag)) {
    await shortenWait(page);
  }
  await openSignup(page);
});

test("入力するのはメールアドレスだけで、パスワードは求めない", async ({ page }) => {
  const screen = page.getByRole("main");
  await expect(emailField(page)).toBeVisible();
  await expect(screen.getByRole("textbox")).toHaveCount(1);
  // パスワードの入力欄は textbox に数えられない
  await expect(screen.getByLabel("パスワード")).toHaveCount(0);
});

test("開いたときは、エラーは表示されていない", async ({ page }) => {
  await expect(emailField(page)).toBeVisible();
  await expect(errorMessage(page, INVALID)).toBeHidden();
  await expect(errorMessage(page, FAILED)).toBeHidden();
});

test("入力欄では、メール用のキーボードと自動入力が使え、先頭の大文字化、自動修正、スペルチェックは働かない", async ({
  page,
}) => {
  await openSignup(page);
  const field = emailField(page);
  await expect(field).toHaveAttribute("inputmode", "email");
  await expect(field).toHaveAttribute("autocomplete", "email");
  await expect(field).toHaveAttribute("autocapitalize", "none");
  await expect(field).toHaveAttribute("autocorrect", "off");
  await expect(field).toHaveAttribute("spellcheck", "false");
});

test("メールアドレスを送ると、確認メールの案内に進み、入力したメールアドレスが表示される", async ({ page }) => {
  await submit(page, EMAIL);
  await expectGuide(page, EMAIL);
});

// 登録済みかどうかを、他人に知られないようにするため。API の応答も同じにする（API のテストで確かめる）。
// プロトタイプは登録済みかどうかを区別しないので、必ず通る。製品で動かして初めて意味を持つ。
// 登録済みの人には、登録を進めるメールの代わりに、登録済みと知らせるメールが届く。それは API のテストで確かめる
test("登録済みのメールアドレスを送っても、未登録のときと同じ文言の案内が表示される", async ({ page }) => {
  await submit(page, EMAIL);
  await expectGuide(page, EMAIL);
  const unregistered = await page.getByRole("main").innerText();

  await openSignup(page);
  await submit(page, REGISTERED_EMAIL);
  await expectGuide(page, REGISTERED_EMAIL);
  const registered = await page.getByRole("main").innerText();
  expect(registered.replaceAll(REGISTERED_EMAIL, EMAIL)).toBe(unregistered);
});

// プロトタイプは、どのパスワードでもログインできるので、必ず通る。製品で動かして初めて意味を持つ
test("登録済みのメールアドレスで新規登録をしても、前と同じパスワードでログインできる", async ({ page }) => {
  await submit(page, REGISTERED_EMAIL);
  await expectGuide(page, REGISTERED_EMAIL);
  await expectLogin(page, REGISTERED_EMAIL, REGISTERED_PASSWORD);
});

// 同じ理由で、プロトタイプでは必ず通る
test("登録済みのメールアドレスの大文字と小文字だけを変えて新規登録をしても、同じ人として、前と同じパスワードでログインできる", async ({
  page,
}) => {
  const email = REGISTERED_EMAIL.toUpperCase();
  await submit(page, email);
  await expectGuide(page, email);
  await expectLogin(page, email, REGISTERED_PASSWORD);
});

test("メールアドレスが空のまま送ると、エラーが表示され、先に進まない", async ({ page }) => {
  await expectRejected(page, "");
});

test("形が正しくないメールアドレスを送ると、エラーが表示され、先に進まず、入力した内容は残る", async ({ page }) => {
  await expectRejected(page, "taro");
  await expect(emailField(page)).toHaveValue("taro");
});

// 失敗したのは API とのやり取りで、メールの配送ではない。メールを送れなかったことは、画面には出さない
test("サーバーとのやり取りに失敗すると、エラーが表示され、入力したメールアドレスは残る", async ({ page }) => {
  await openSignupFailingOnce(page);
  await submit(page, EMAIL);
  await expect(errorMessage(page, FAILED)).toBeVisible();
  await expect(emailField(page)).toHaveValue(EMAIL);
  await expectStayed(page);
});

test(
  "サーバーとのやり取りに失敗しても、入力し直さずにもう一度送ると、エラーが消えて案内に進む",
  SENDING,
  async ({ page }) => {
    await openSignupFailingOnce(page);
    await submit(page, EMAIL);
    await expect(errorMessage(page, FAILED)).toBeVisible();
    await submitButton(page).click();
    await expectGoneWhileSending(page, FAILED);
    await expectGuide(page, EMAIL);
  },
);

test("サーバーとのやり取りに失敗したあと、形が正しくないメールアドレスを送ると、前のエラーは消え、入力のエラーだけが表示される", async ({
  page,
}) => {
  await openSignupFailingOnce(page);
  await submit(page, EMAIL);
  await expect(errorMessage(page, FAILED)).toBeVisible();
  await submit(page, "taro");
  await expect(errorMessage(page, INVALID)).toBeVisible();
  await expect(errorMessage(page, FAILED)).toBeHidden();
});

test("入力のエラーは、入力を直しただけでは消えず、送り直すと消えて案内に進む", SENDING, async ({ page }) => {
  await submit(page, "taro");
  await expect(errorMessage(page, INVALID)).toBeVisible();
  await emailField(page).fill(EMAIL);
  await expect(errorMessage(page, INVALID)).toBeVisible();
  await submitButton(page).click();
  await expectGoneWhileSending(page, INVALID);
  await expectGuide(page, EMAIL);
});

test("送信中はボタンを押せず、続けて押しても1回しか送られない", SENDING, async ({ page }) => {
  const submissions = await countSubmissions(page);
  await openSignup(page);
  await emailField(page).fill(EMAIL);
  await submitButton(page).dblclick();
  await expect(sendingButton(page)).toBeDisabled();
  await emailField(page).press("Enter");
  await expectGuide(page, EMAIL);
  expect(submissions()).toBe(1);
});

test("チェックボックスはなく、規約に同意したとみなす文が表示され、利用規約とプライバシーポリシーを開ける", async ({
  page,
}) => {
  await expect(
    page.getByText(
      "会員登録またはログインすることで、サンプルの利用規約およびプライバシーポリシーに同意したものとみなされます。",
    ),
  ).toBeVisible();
  await expect(page.getByRole("main").getByRole("checkbox")).toHaveCount(0);
  await link(page, "利用規約").click();
  await expect(heading(page, "利用規約")).toBeVisible();
  await openSignup(page);
  await link(page, "プライバシーポリシー").click();
  await expect(heading(page, "プライバシーポリシー")).toBeVisible();
});

test("ログインの画面に移れる", async ({ page }) => {
  await link(page, "ログイン").click();
  await expect(heading(page, "ログイン")).toBeVisible();
});

test("ログイン中に開くと、ログイン後の画面に移る", async ({ page }) => {
  await openSignupSignedIn(page);
  await expect(heading(page, "ホーム")).toBeVisible();
});

// プロトタイプには API がないので、まだ確かめられない仕様。apps/web につないだら、1つずつテストにする。
// 全部がテストになるまで、apps/web の新規登録は完成ではない
const UNVERIFIED = [
  "API サーバーにつながらないと、エラーが表示され、入力したメールアドレスは残る",
  "API サーバーでエラーが起きると、つながらないときと同じエラーが表示され、入力したメールアドレスは残る",
  "送信の回数を制限されると、つながらないときと同じエラーが表示され、入力したメールアドレスは残る",
  "API が形の誤りで断ると、「メールアドレスを正しく入力してください」が表示され、先に進まない",
  "空と、受け付けない形のメールアドレスは、API に送らない",
  "前後に空白（全角も）があるメールアドレスは、空白を除いて API に送る",
  "入力したメールアドレスは、大文字と小文字を変えずに API に送る",
  "続けて押しても、API に送るのは1回だけ",
  "ログイン中かどうかを確かめている間は、「読み込み中…」と表示され、新規登録の画面は表示されない",
  "ログイン中かどうかを確かめるのに失敗すると、新規登録の画面が表示される",
];

for (const spec of UNVERIFIED) {
  test.fixme(spec, () => {});
}
