import { array, assert, constantFrom, integer, oneof, property, string } from "fast-check";
import { describe, expect, test } from "vitest";

import type { OrderEvent, OrderState } from "./order-state.ts";
import { initialState, next } from "./order-state.ts";

function after(events: readonly OrderEvent[]): OrderState {
  return events.reduce((state, event) => next(state, event), initialState);
}

const typed = (input: string): OrderEvent => ({ kind: "typed", input });
const submitted: OrderEvent = { kind: "submitted" };
const accepted: OrderEvent = { kind: "accepted" };
const undelivered: OrderEvent = { kind: "undelivered" };

const EDITING = [typed("5")];
const SENDING = [typed("5"), submitted];
const FAILED = [typed("5"), submitted, undelivered];
const ACCEPTED = [typed("5"), submitted, accepted];
const RETYPED = [typed("6")];

describe("【サンプル】注文フォームの状態は、起きたことで次のように変わる", () => {
  test("最初は、何も入力されていない", () => {
    expect(initialState).toStrictEqual({ kind: "editing", input: "" });
  });

  test.each([
    { name: "入力中", events: EDITING, expected: { kind: "editing", input: "5" } },
    { name: "送信中", events: SENDING, expected: { kind: "sending", input: "5", quantity: 5 } },
    { name: "失敗", events: FAILED, expected: { kind: "failed", input: "5", reason: "undelivered" } },
    { name: "受け付け済み", events: ACCEPTED, expected: { kind: "accepted", quantity: 5 } },
  ])("$name の状態が持つもの", ({ events, expected }) => {
    expect(after(events)).toStrictEqual(expected);
  });

  test.each([
    { name: "入力中", events: EDITING, expected: [RETYPED, SENDING, EDITING, EDITING] },
    { name: "送信中", events: SENDING, expected: [SENDING, SENDING, ACCEPTED, FAILED] },
    { name: "失敗", events: FAILED, expected: [RETYPED, SENDING, FAILED, FAILED] },
    { name: "受け付け済み", events: ACCEPTED, expected: [ACCEPTED, ACCEPTED, ACCEPTED, ACCEPTED] },
  ])("$name のときに、入力、送信、受け付け、送信の失敗が起きたあとの状態", ({ events, expected }) => {
    const results = [typed("6"), submitted, accepted, undelivered].map((event) => after([...events, event]));

    expect(results).toStrictEqual(expected.map((same) => after(same)));
  });

  test("正しくない数量は送らず、入力を残して理由を伝える", () => {
    expect(after([typed("0"), submitted])).toStrictEqual({ kind: "failed", input: "0", reason: "invalid-quantity" });
  });

  test("どんな文字を入力しても、送れなかったあとに、そのまま残る", async () => {
    const anyInput = oneof(string({ unit: "grapheme" }), integer({ min: 1, max: 100 }).map(String));

    await assert(
      property(anyInput, (input) => {
        expect(after([typed(input), submitted, undelivered])).toMatchObject({ kind: "failed", input });
      }),
    );
  });
});

describe("【サンプル】注文フォームは、何がどの順番で起きても次を守る", () => {
  type Step = { readonly from: OrderState; readonly to: OrderState };

  const events = [typed("5"), typed("0"), submitted, accepted, undelivered];

  /** 出来事が1回から `remaining` 回まで続くすべての順番の、1つずつの変化。 */
  function stepsFrom(from: OrderState, remaining: number): readonly Step[] {
    return remaining === 0
      ? []
      : events.flatMap((event) => {
          const to = next(from, event);
          return [{ from, to }].concat(stepsFrom(to, remaining - 1));
        });
  }

  test("送る数量は、画面に入力された数と同じ", () => {
    const sendings = stepsFrom(initialState, 6)
      .map(({ to }) => to)
      .filter((to) => to.kind === "sending");

    expect(new Set(sendings.map(({ input, quantity }) => `${input} → ${quantity}`))).toStrictEqual(new Set(["5 → 5"]));
  });

  test("受け付け済みになるのは、送信中か、すでに受け付け済みのときだけ", () => {
    const before = stepsFrom(initialState, 6)
      .filter(({ to }) => to.kind === "accepted")
      .map(({ from }) => from.kind);

    expect(new Set(before)).toStrictEqual(new Set(["sending", "accepted"]));
  });

  test("受け付け済みになったら、そのあと何が起きても変わらない", async () => {
    await assert(
      property(array(constantFrom(...events)), (later) => {
        expect(after([...ACCEPTED, ...later])).toStrictEqual({ kind: "accepted", quantity: 5 });
      }),
    );
  });
});
