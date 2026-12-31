// 新規登録で、どの形のメールアドレスを受け付けるかの仕様
import { test } from "@playwright/test";

import { openSignup, shortenWait } from "./prototype.ts";
import { submit, expectGuide, expectRejected } from "./signup-screen.ts";

test.beforeEach(async ({ page }) => {
  await shortenWait(page);
  await openSignup(page);
});

// 前後の空白（全角も）を除いてから、HTML の標準の判定式（input の type="email" と同じもの）で判定する。
// 除く空白は、JavaScript の trim() が除く文字と同じ。
// ただし、日本語のドメインは、xn-- で始まる表記も含めて断る。@ の後ろの全角の文字も、半角に直さずに断る。
// 長さは254文字まで。
// API も、画面を通さずに直接呼ばれたときのために、前後の空白を除くことも含めて、同じ判定をする
const ACCEPTED: { email: string; form: string; shown?: string }[] = [
  { email: "taro@example.com", form: "基本の形" },
  { email: "Taro@Example.com", form: "大文字を含む" },
  { email: "taro.yamada+news@example.com", form: "@ の前に . や + がある" },
  { email: "taro..y@example.com", form: "@ の前で . が続く" },
  { email: ".taro@example.com", form: "先頭が ." },
  { email: "taro@mail.example.co.jp", form: "@ の後ろに . がいくつもある" },
  { email: "taro@example", form: "@ の後ろに . がない" },
  { email: "  taro@example.com  ", form: "前後の空白は除く", shown: "taro@example.com" },
  { email: "　taro@example.com　", form: "前後の全角の空白も除く", shown: "taro@example.com" },
  { email: "o'neil_x/y@example.com", form: "@ の前に ' や / などの記号がある" },
];

const REJECTED = [
  { email: "   ", form: "空白だけ" },
  { email: "taro", form: "@ がない" },
  { email: "taro@", form: "@ の後ろがない" },
  { email: "@example.com", form: "@ の前がない" },
  { email: "taro@@example.com", form: "@ が2つある" },
  { email: "ta ro@example.com", form: "途中に空白がある" },
  { email: "taro@example..com", form: "@ の後ろで . が続く" },
  { email: "taro@.example.com", form: "@ のすぐ後ろが ." },
  { email: "taro@example.com,jiro@example.com", form: "2つ書いてある" },
  { email: "taro＠example.com", form: "@ が全角" },
  { email: "太郎@example.com", form: "@ の前に日本語がある" },
  { email: "taro@-example.com", form: "@ の後ろの区切りが - で始まる" },
  { email: "taro@exam_ple.com", form: "@ の後ろに _ がある" },
  { email: "taro@example.com.", form: "末尾が ." },
  { email: "taro@例え.jp", form: "日本語のドメイン" },
  { email: "taro@xn--r8jz45g.jp", form: "日本語のドメインを英数字に変えたもの" },
  { email: "taro@example-.com", form: "@ の後ろの区切りが - で終わる" },
  { email: "taro@XN--r8jz45g.jp", form: "日本語のドメインを英数字に変えたもの（大文字）" },
  { email: "taro@mail.xn--r8jz45g.jp", form: "途中の区切りが xn-- で始まる" },
  { email: "taro@ｅxample.com", form: "@ の後ろに全角の英字がある" },
  { email: "taro@example。com", form: "@ の後ろに 。 がある" },
];

for (const { email, form, shown = email } of ACCEPTED) {
  test(`受け付ける形: 「${email}」${form}`, async ({ page }) => {
    await submit(page, email);
    await expectGuide(page, shown);
  });
}

for (const { email, form } of REJECTED) {
  test(`受け付けない形: 「${email}」${form}`, async ({ page }) => {
    await expectRejected(page, email);
  });
}

// 目に見えない文字なので、番号で書く
const INVISIBLE_SPACES = [
  { space: "\u00A0", name: "前後の改行しない空白（U+00A0）も除く" },
  { space: "\uFEFF", name: "前後の BOM（U+FEFF）も除く" },
  { space: "\t", name: "前後のタブも除く" },
  { space: "\u2003", name: "前後の幅の広い空白（U+2003）も除く" },
];

for (const { space, name } of INVISIBLE_SPACES) {
  test(`受け付ける形: ${name}`, async ({ page }) => {
    await submit(page, `${space}taro@example.com${space}`);
    await expectGuide(page, "taro@example.com");
  });
}

test("受け付けない形: 前後にゼロ幅スペース（U+200B）がある", async ({ page }) => {
  await expectRejected(page, "\u200Btaro@example.com\u200B");
});

function emailOfLength(length: number): string {
  const start = `${"a".repeat(64)}@${"b".repeat(63)}.${"c".repeat(63)}.`;
  return start + "d".repeat(length - start.length);
}

test("受け付ける形: 254文字", async ({ page }) => {
  await submit(page, emailOfLength(254));
  await expectGuide(page, emailOfLength(254));
});

test("受け付けない形: 255文字", async ({ page }) => {
  await expectRejected(page, emailOfLength(255));
});

test("受け付けない形: @ の後ろの区切りが64文字", async ({ page }) => {
  await expectRejected(page, `taro@${"b".repeat(64)}.com`);
});
