declare const quantityBrand: unique symbol;

/** 【サンプル実装】注文の数量。1 から 100 までの整数だけを表す。{@link parseQuantity} で作る。 */
export type Quantity = number & { readonly [quantityBrand]: true };

function isQuantity(value: number): value is Quantity {
  return Number.isInteger(value) && value >= 1 && value <= 100;
}

/** 【サンプル実装】入力された文字から数量を作る。半角の10進数でないか、範囲の外なら undefined を返す。`+1` や `01` も受け取らない。 */
export function parseQuantity(text: string): Quantity | undefined {
  const value = Number(text);
  return String(value) === text && isQuantity(value) ? value : undefined;
}
