import { describe, expect, test } from "vitest";

import type { OrderEvent, OrderState } from "./order-state.ts";
import { initialState, next } from "./order-state.ts";

function after(events: readonly OrderEvent[], from: OrderState = initialState): OrderState {
  return events.reduce((state, event) => next(state, event), from);
}

const inputOf = (state: OrderState): string | undefined => (state.kind === "accepted" ? undefined : state.input);

const typed = (input: string): OrderEvent => ({ kind: "typed", input });
const submitted: OrderEvent = { kind: "submitted" };
const accepted: OrderEvent = { kind: "accepted" };
const undelivered: OrderEvent = { kind: "undelivered" };

const editing = after([typed("5")]);
const sending = after([typed("5"), submitted]);
const failed = after([typed("5"), submitted, undelivered]);
const done = after([typed("5"), submitted, accepted]);

describe("【サンプル】注文フォームの状態は、起きたことで次のように変わる", () => {
  test("最初は、何も入力されていない", () => {
    expect(initialState).toStrictEqual({ kind: "editing", input: "" });
  });

  test.each([
    { name: "入力中", from: editing, expected: { kind: "editing", input: "5" } },
    { name: "送信中", from: sending, expected: { kind: "sending", input: "5", quantity: 5 } },
    { name: "失敗", from: failed, expected: { kind: "failed", input: "5", reason: "undelivered" } },
    { name: "受け付け済み", from: done, expected: { kind: "accepted", quantity: 5 } },
  ])("$name の状態が持つもの", ({ from, expected }) => {
    expect(from).toStrictEqual(expected);
  });

  test.each([
    { name: "入力中", from: editing, expected: [after([typed("6")]), sending, editing, editing] },
    { name: "送信中", from: sending, expected: [sending, sending, done, failed] },
    { name: "失敗", from: failed, expected: [after([typed("6")]), sending, failed, failed] },
    { name: "受け付け済み", from: done, expected: [done, done, done, done] },
  ])("$name のときに、入力、送信、受け付け、送信の失敗が起きたあとの状態", ({ from, expected }) => {
    expect([typed("6"), submitted, accepted, undelivered].map((event) => next(from, event))).toStrictEqual(expected);
  });

  test("正しくない数量は送らず、入力を残して理由を伝える", () => {
    expect(after([typed("0"), submitted])).toStrictEqual({ kind: "failed", input: "0", reason: "invalid-quantity" });
  });
});

describe("【サンプル】注文フォームは、何がどの順番で起きても次を守る", () => {
  type Step = { readonly from: OrderState; readonly to: OrderState };

  const events = [typed("5"), typed("0"), submitted, accepted, undelivered];

  function stepsFrom(from: OrderState, remaining: number): readonly Step[] {
    return remaining === 0
      ? []
      : events.flatMap((event) => {
          const to = next(from, event);
          return [{ from, to }].concat(stepsFrom(to, remaining - 1));
        });
  }

  const steps = stepsFrom(initialState, 6);

  test("5種類の出来事が、1回から6回まで続くすべての順番を試している", () => {
    expect(steps).toHaveLength(5 + 5 ** 2 + 5 ** 3 + 5 ** 4 + 5 ** 5 + 5 ** 6);
  });

  test("送る数量は、画面に入力された数と同じ", () => {
    const sendings = steps.map(({ to }) => to).filter((to) => to.kind === "sending");

    expect(sendings.map(({ quantity }) => String(quantity))).toStrictEqual(sendings.map(({ input }) => input));
  });

  test("受け付け済みになるのは、送信中か、すでに受け付け済みのときだけ", () => {
    const before = steps.filter(({ to }) => to.kind === "accepted").map(({ from }) => from.kind);

    expect(new Set(before)).toStrictEqual(new Set(["sending", "accepted"]));
  });

  test("失敗しても、入力は変わらない", () => {
    const failures = steps.filter(({ to }) => to.kind === "failed");

    expect(failures.map(({ to }) => inputOf(to))).toStrictEqual(failures.map(({ from }) => inputOf(from)));
  });
});
