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

  test.each(["", " ", "x", "+1", "01", "1.0", "1e1", "0x1", " 1", "１", "NaN"])(
    "半角の10進数でない「%s」は作れない",
    (text) => {
      expect(parseQuantity(text)).toBeUndefined();
    },
  );
});
