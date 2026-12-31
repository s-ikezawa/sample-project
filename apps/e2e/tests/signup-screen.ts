// 新規登録の画面の部品と操作。文言の仕様もここにある
import { expect } from "@playwright/test";
import type { Locator, Page } from "@playwright/test";

import { countSubmissions, openSignup } from "./prototype.ts";

export const EMAIL = "taro@example.com";
export const INVALID = "メールアドレスを正しく入力してください";
export const FAILED = "送信できませんでした。もう一度お試しください";

export function emailField(page: Page): Locator {
  return page.getByLabel("メールアドレス", { exact: true });
}

// プロトタイプでは、画面の横のメモにも似た見出し、リンク、エラーの文があるので、全文で探す
export function heading(page: Page, name: string): Locator {
  return page.getByRole("heading", { name, exact: true });
}

export function link(page: Page, name: string): Locator {
  return page.getByRole("link", { name, exact: true });
}

export function errorMessage(page: Page, text: string): Locator {
  return page.getByText(text, { exact: true });
}

export function submitButton(page: Page): Locator {
  return page.getByRole("button", { name: "確認メールを送る", exact: true });
}

export function sendingButton(page: Page): Locator {
  return page.getByRole("button", { name: "送信中…", exact: true });
}

export async function submit(page: Page, email: string): Promise<void> {
  await emailField(page).fill(email);
  await submitButton(page).click();
}

export async function expectGuide(page: Page, email: string): Promise<void> {
  await expect(heading(page, "メールを確認してください")).toBeVisible();
  await expect(
    page.getByText(
      `${email} に確認メールを送りました。メールのリンクを開いて、パスワードを決めると、登録が完了します。`,
      { exact: true },
    ),
  ).toBeVisible();
}

// ボタンが送信中のままにならず、また押せることも確かめる
export async function expectStayed(page: Page): Promise<void> {
  await expect(submitButton(page)).toBeEnabled();
  await expect(heading(page, "新規登録")).toBeVisible();
}

// 送信が1回も始まらなかったことも確かめる。エラーを出したあと、遅れて次へ進む間違いを見逃さないため
export async function expectRejected(page: Page, email: string): Promise<void> {
  const submissions = await countSubmissions(page);
  await openSignup(page);
  await submit(page, email);
  await expect(errorMessage(page, INVALID)).toBeVisible();
  await expectStayed(page);
  expect(submissions()).toBe(0);
}

// 案内に進むと必ず消えるので、進む前の、送信中のうちに確かめる
export async function expectGoneWhileSending(page: Page, error: string): Promise<void> {
  await expect(sendingButton(page)).toBeVisible();
  await expect(errorMessage(page, error)).toBeHidden({ timeout: 300 });
}
