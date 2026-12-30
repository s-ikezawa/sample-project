import { assert, integer, oneof, property, string } from "fast-check";
import { describe, expect, test } from "vitest";

import { parseQuantity } from "./quantity.ts";

describe("【サンプル】注文の数量は、1 から 100 までの整数だけを表す", () => {
  test("1 から 100 までは、どの整数でも作れる", () => {
    const values = Array.from({ length: 100 }, (_, index) => index + 1);

    expect(values.map((value) => parseQuantity(String(value)))).toStrictEqual(values);
  });

  test.each(["0", "101", "-1", "1.5"])("範囲の外や整数でない「%s」は作れない", (text) => {
    expect(parseQuantity(text)).toBeUndefined();
  });

  test("範囲の外の整数は、どれも作れない", async () => {
    await assert(
      property(oneof(integer({ max: 0 }), integer({ min: 101 })), (value) => {
        expect(parseQuantity(String(value))).toBeUndefined();
      }),
    );
  });

  test.each(["", " ", "x", "+1", "01", "1.0", "1e1", "0x1", " 1", "１", "NaN"])(
    "半角の10進数でない「%s」は作れない",
    (text) => {
      expect(parseQuantity(text)).toBeUndefined();
    },
  );

  test("正しい数量の前後に何か付いていれば、どれも作れない", async () => {
    const extra = string({ minLength: 1 }).filter((text) => !/^\d+$/u.test(text));

    await assert(
      property(integer({ min: 1, max: 100 }), extra, (value, text) => {
        expect([parseQuantity(`${text}${value}`), parseQuantity(`${value}${text}`)]).toStrictEqual([
          undefined,
          undefined,
        ]);
      }),
    );
  });
});
