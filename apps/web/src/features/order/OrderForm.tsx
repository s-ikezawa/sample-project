import type { ReactNode } from "react";
import { useId, useReducer } from "react";

import type { OrderState } from "./order-state.ts";
import { initialState, next } from "./order-state.ts";
import type { Quantity } from "./quantity.ts";

type OrderFormProps = { readonly orderNumber: string; readonly send: (quantity: Quantity) => Promise<void> };

const FAILURE_MESSAGES = {
  "invalid-quantity": "数量は 1 から 100 までの整数で入力してください",
  undelivered: "注文を送れませんでした。もう一度お試しください",
} as const;

/**
 * 【サンプル実装】1つの注文の数量を入力して送るフォーム。
 *
 * `send` は、注文が受け付けられたら成功し、送れなければ失敗する Promise を返す。
 * `orderNumber` が変わると、別の注文として最初からやり直す。前の注文の入力や、遅れて届いた結果は残らない。
 * 送信中に別の注文へ移って戻ると、同じ注文をもう一度送れる。二重の受け付けは、注文番号を使って API が防ぐ。
 */
export function OrderForm({ orderNumber, send }: OrderFormProps): ReactNode {
  return (
    <SingleOrderForm
      key={orderNumber}
      orderNumber={orderNumber}
      send={send}
    />
  );
}

function useOrder(send: OrderFormProps["send"]): {
  readonly state: OrderState;
  readonly type: (input: string) => void;
  readonly submit: () => void;
} {
  const [state, dispatch] = useReducer(next, initialState);

  const deliver = async (quantity: Quantity): Promise<void> => {
    try {
      await send(quantity);
      dispatch({ kind: "accepted" });
    } catch {
      dispatch({ kind: "undelivered" });
    }
  };

  return {
    state,
    type: (input) => {
      dispatch({ kind: "typed", input });
    },
    submit: () => {
      const submitted = next(state, { kind: "submitted" });
      dispatch({ kind: "submitted" });
      if (submitted !== state && submitted.kind === "sending") {
        void deliver(submitted.quantity);
      }
    },
  };
}

function SingleOrderForm({ orderNumber, send }: OrderFormProps): ReactNode {
  const id = useId();
  const messageId = useId();
  const { state, type, submit } = useOrder(send);

  return (
    <section>
      <h2>注文 {orderNumber}</h2>
      {state.kind !== "accepted" && (
        <form
          onSubmit={(event) => {
            event.preventDefault();
            submit();
          }}
        >
          <label htmlFor={id}>数量</label>
          <input
            id={id}
            inputMode="numeric"
            value={state.input}
            readOnly={state.kind === "sending"}
            aria-invalid={state.kind === "failed" && state.reason === "invalid-quantity"}
            aria-describedby={messageId}
            onChange={(event) => {
              type(event.target.value);
            }}
          />
          <button
            type="submit"
            aria-disabled={state.kind === "sending"}
          >
            注文する
          </button>
          {state.kind === "failed" && (
            <p
              id={messageId}
              role="alert"
            >
              {FAILURE_MESSAGES[state.reason]}
            </p>
          )}
        </form>
      )}
      <output>
        {state.kind === "sending" && "送信中です"}
        {state.kind === "accepted" && `注文 ${orderNumber} を ${state.quantity} 個で受け付けました`}
      </output>
    </section>
  );
}
