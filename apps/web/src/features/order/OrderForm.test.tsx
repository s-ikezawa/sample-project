import axe from "axe-core";
import { describe, expect, test } from "vitest";
import type { RenderResult } from "vitest-browser-react";
import { render } from "vitest-browser-react";
import { userEvent } from "vitest/browser";

import { OrderForm } from "./OrderForm.tsx";
import type { Quantity } from "./quantity.ts";

type Reply = { readonly accept: () => void; readonly fail: () => void };

/** 送られた数量を記録し、返事をいつ返すかをテストが決められる送信先。 */
function manualSender(): {
  readonly sent: readonly Quantity[];
  readonly replies: readonly Reply[];
  readonly send: (quantity: Quantity) => Promise<void>;
} {
  const sent: Quantity[] = [];
  const replies: Reply[] = [];
  const send = (quantity: Quantity): Promise<void> => {
    sent.push(quantity);
    return new Promise((resolve, reject) => {
      replies.push({
        accept: resolve,
        fail: () => {
          reject(new Error("通信の失敗"));
        },
      });
    });
  };
  return { sent, replies, send };
}

async function violations(container: HTMLElement): Promise<readonly string[]> {
  const result = await axe.run(container);
  return result.violations.map(({ id }) => id);
}

async function openForm(): Promise<ReturnType<typeof manualSender> & { readonly screen: RenderResult }> {
  const sender = manualSender();
  const screen = await render(
    <OrderForm
      orderNumber="A-0001"
      send={sender.send}
    />,
  );
  return { ...sender, screen };
}

describe("【サンプル】注文フォーム", () => {
  test("数量を入力して送ると、送信中と伝え、受け付けられたら数量を伝える", async () => {
    const { sent, replies, screen } = await openForm();

    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).click();
    await expect.element(screen.getByRole("status")).toHaveTextContent("送信中です");
    expect(sent).toStrictEqual([5]);

    replies[0]?.accept();
    await expect.element(screen.getByRole("status")).toHaveTextContent("注文 A-0001 を 5 個で受け付けました");
  });

  test("送信中と受け付けの知らせは、読み上げソフトが気づけるように、最初からある同じ要素に出す", async () => {
    const { replies, screen } = await openForm();
    const status = screen.getByRole("status").element();

    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).click();
    await expect.element(status).toHaveTextContent("送信中です");

    replies[0]?.accept();
    await expect.element(status).toHaveTextContent("注文 A-0001 を 5 個で受け付けました");
  });

  test("キーボードだけで入力して送れる", async () => {
    const { sent, screen } = await openForm();

    await userEvent.tab();
    await userEvent.keyboard("12");
    await userEvent.tab();
    await expect.element(screen.getByRole("button", { name: "注文する" })).toHaveFocus();
    await userEvent.keyboard("{Enter}");

    await expect.element(screen.getByRole("status")).toHaveTextContent("送信中です");
    expect(sent).toStrictEqual([12]);
  });

  test("送信中は、何度送信しても1回しか送らず、入力も変えられない", async () => {
    const { sent, screen } = await openForm();

    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).tripleClick();
    await expect.element(screen.getByRole("button", { name: "注文する" })).toHaveAttribute("aria-disabled", "true");
    await expect.element(screen.getByLabelText("数量")).toHaveAttribute("readonly");
    await screen.getByLabelText("数量").click();
    await userEvent.keyboard("6{Enter}");

    await expect.element(screen.getByLabelText("数量")).toHaveValue("5");
    expect(sent).toStrictEqual([5]);
  });

  test("送れなかったら、入力を残して理由を伝え、もう一度送れる", async () => {
    const { sent, replies, screen } = await openForm();

    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).click();
    replies[0]?.fail();
    await expect.element(screen.getByRole("alert")).toHaveTextContent("注文を送れませんでした。もう一度お試しください");
    await expect.element(screen.getByLabelText("数量")).toHaveValue("5");

    await screen.getByRole("button", { name: "注文する" }).click();
    replies[1]?.accept();
    await expect.element(screen.getByRole("status")).toHaveTextContent("注文 A-0001 を 5 個で受け付けました");
    expect(sent).toStrictEqual([5, 5]);
  });

  test("正しくない数量は送らずに理由を伝え、入力し直すと理由を消す", async () => {
    const { sent, screen } = await openForm();

    await screen.getByLabelText("数量").fill("0");
    await screen.getByRole("button", { name: "注文する" }).click();
    await expect.element(screen.getByRole("alert")).toHaveTextContent("数量は 1 から 100 までの整数で入力してください");
    await expect.element(screen.getByLabelText("数量")).toHaveAttribute("aria-invalid", "true");
    await expect
      .element(screen.getByLabelText("数量"))
      .toHaveAccessibleDescription("数量は 1 から 100 までの整数で入力してください");
    expect(sent).toStrictEqual([]);

    await screen.getByLabelText("数量").fill("1");
    await expect.element(screen.getByRole("alert")).not.toBeInTheDocument();
  });

  test("別の注文に切り替えると、前の注文の入力は残らない", async () => {
    const { send, screen } = await openForm();

    await screen.getByLabelText("数量").fill("5");
    await screen.rerender(
      <OrderForm
        orderNumber="A-0002"
        send={send}
      />,
    );

    await expect.element(screen.getByRole("heading")).toHaveTextContent("注文 A-0002");
    await expect.element(screen.getByLabelText("数量")).toHaveValue("");
  });

  test("別の注文に切り替えたあとに前の注文の結果が届いても、今の注文の結果だけを伝える", async () => {
    const { replies, send, screen } = await openForm();
    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).click();
    await screen.rerender(
      <OrderForm
        orderNumber="A-0002"
        send={send}
      />,
    );
    await screen.getByLabelText("数量").fill("7");
    await screen.getByRole("button", { name: "注文する" }).click();

    replies[1]?.accept();
    await expect.element(screen.getByRole("status")).toHaveTextContent("注文 A-0002 を 7 個で受け付けました");
    replies[0]?.fail();
    await screen.rerender(
      <OrderForm
        orderNumber="A-0002"
        send={send}
      />,
    );

    await expect.element(screen.getByRole("status")).toHaveTextContent("注文 A-0002 を 7 個で受け付けました");
    await expect.element(screen.getByRole("alert")).not.toBeInTheDocument();
  });

  test("入力中、送信中、失敗、受け付け済みのどの画面にも、axe が見つける見づらさや使いづらさがない", async () => {
    const { replies, screen } = await openForm();
    expect(await violations(screen.container)).toStrictEqual([]);

    await screen.getByLabelText("数量").fill("5");
    await screen.getByRole("button", { name: "注文する" }).click();
    await expect.element(screen.getByRole("status")).toHaveTextContent("送信中です");
    expect(await violations(screen.container)).toStrictEqual([]);

    replies[0]?.fail();
    await expect.element(screen.getByRole("alert")).toBeVisible();
    expect(await violations(screen.container)).toStrictEqual([]);

    await screen.getByRole("button", { name: "注文する" }).click();
    replies[1]?.accept();
    await expect.element(screen.getByRole("status")).toHaveTextContent("注文 A-0001 を 5 個で受け付けました");
    expect(await violations(screen.container)).toStrictEqual([]);
  });
});
