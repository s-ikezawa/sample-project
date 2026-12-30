import type { Quantity } from "./quantity.ts";
import { parseQuantity } from "./quantity.ts";

/** 【サンプル実装】注文フォームの状態。`input` は、画面に入力された文字のまま持つ。 */
export type OrderState =
  | { readonly kind: "editing"; readonly input: string }
  | { readonly kind: "sending"; readonly input: string; readonly quantity: Quantity }
  | { readonly kind: "failed"; readonly input: string; readonly reason: "invalid-quantity" | "undelivered" }
  | { readonly kind: "accepted"; readonly quantity: Quantity };

/** 【サンプル実装】注文フォームに起きること。`accepted` と `undelivered` は、送信の結果。 */
export type OrderEvent =
  | { readonly kind: "typed"; readonly input: string }
  | { readonly kind: "submitted" }
  | { readonly kind: "accepted" }
  | { readonly kind: "undelivered" };

function submit(input: string): OrderState {
  const quantity = parseQuantity(input);
  return quantity === undefined
    ? { kind: "failed", input, reason: "invalid-quantity" }
    : { kind: "sending", input, quantity };
}

/** 【サンプル実装】フォームを開いたときの状態。 */
export const initialState: OrderState = { kind: "editing", input: "" };

/** 【サンプル実装】何かが起きたあとの状態を返す。今の状態で受け付けないことなら、状態を変えない。 */
export function next(state: OrderState, event: OrderEvent): OrderState {
  switch (state.kind) {
    case "editing":
    case "failed": {
      if (event.kind === "typed") {
        return { kind: "editing", input: event.input };
      }
      return event.kind === "submitted" ? submit(state.input) : state;
    }
    case "sending": {
      if (event.kind === "accepted") {
        return { kind: "accepted", quantity: state.quantity };
      }
      return event.kind === "undelivered" ? { kind: "failed", input: state.input, reason: "undelivered" } : state;
    }
    case "accepted": {
      return state;
    }
  }
}
