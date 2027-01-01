// 対応していない形を見逃すと、API サーバーのコードが黙って間違うので、形ごとに確かめる
import assert from "node:assert/strict";
import { test } from "node:test";

import { unsupportedShapes } from "./check-shapes.mjs";

const problem = (status) => ({
  type: "object",
  required: ["type", "status"],
  properties: { type: { type: "string", enum: ["about:blank"] }, status: { type: "number", enum: [status] } },
  "x-problem": true,
});
const ref = (name) => ({ $ref: `#/components/schemas/${name}` });
const json = (schema, type = "application/json") => ({ content: { [type]: { schema } } });
const withResponse = (status, response, schemas = {}) => ({
  paths: { "/items": { get: { responses: { [status]: response } } } },
  components: { schemas: { Item: { type: "object", properties: { name: { type: "string" } } }, NotFound: problem(404), ...schemas } },
});
const withOperation = (operation, path = "/items") => ({ paths: { [path]: { get: { responses: { 202: {} }, ...operation } } } });
const withProperty = (property, { name = "value", required = [name] } = {}) => ({
  components: { schemas: { Item: { type: "object", required, properties: { [name]: property } } } },
});
const withHeader = (schema, required = true) => withResponse(202, { headers: { "x-value": { required, schema } } });

const supported = {
  本文がない: withResponse(202, {}),
  "本文が model": withResponse(200, json(ref("Item"))),
  "エラーが Problem": withResponse(404, json(ref("NotFound"), "application/problem+json")),
  文字列: withProperty({ type: "string" }),
  省略できる文字列: withProperty({ type: "string" }, { required: [] }),
  整数: withProperty({ type: "integer", format: "int32" }),
  "Int の上限の値": withProperty({ type: "number", enum: [2 ** 31 - 1] }),
  タグのない操作: withOperation({}),
  決まった値: withProperty({ type: "string", enum: ["about:blank"] }),
  "model の配列": withProperty({ type: "array", items: ref("Item"), minItems: 1 }),
  下限がある整数のヘッダー: withHeader({ type: "integer", format: "int32", minimum: 1 }),
  省略できる決まった値のヘッダー: withHeader({ type: "string", enum: ["identity"] }, false),
};

const unsupported = {
  本文が配列: withResponse(200, json({ type: "array", items: ref("Item") })),
  本文が文字列: withResponse(200, json({ type: "string" })),
  "本文が Record": withResponse(200, json({ type: "object", additionalProperties: { type: "string" } })),
  "JSON でない本文": withResponse(200, json(ref("Item"), "application/vnd.x+json")),
  "Content-Type が2つ": withResponse(200, { content: { ...json(ref("Item")).content, ...json(ref("Item"), "text/json").content } }),
  本文のないエラー: withResponse(400, {}),
  "エラーが text/plain": withResponse(400, json({ type: "string" }, "text/plain")),
  "エラーが Problem でない": withResponse(404, json(ref("Item"), "application/problem+json")),
  "エラーが application/json": withResponse(404, json(ref("NotFound"))),
  ステータスと中身が違う: withResponse(403, json(ref("NotFound"), "application/problem+json")),
  ステータスの範囲: withResponse("4XX", json(ref("NotFound"), "application/problem+json")),
  "enum の型": { components: { schemas: { Color: { type: "string", enum: ["red", "green"] } } } },
  選べる値が2つ: withProperty({ type: "string", enum: ["red", "green"] }),
  省略できる決まった値: withProperty({ type: "string", enum: ["fixed"] }, { required: [] }),
  "$ を含む値": withProperty({ type: "string", enum: ["$color"] }),
  引用符を含む値: withProperty({ type: "string", enum: ['a"b'] }),
  "Int に入らない値": withProperty({ type: "number", enum: [2 ** 31] }),
  タグ: withOperation({ tags: ["商品"] }),
  "パスの *": withOperation({}, "/files/*"),
  "204 の本文": withResponse(204, json(ref("Item"))),
  "namespace で分けた model": withResponse(202, {}, { "Orders.Item": { type: "object", properties: { a: { type: "string" } } } }),
  "アンダースコアのある model": withResponse(202, {}, { Order_Item: { type: "object", properties: { a: { type: "string" } } } }),
  "ByteArray という model": withResponse(202, {}, { ByteArray: { type: "object", properties: { a: { type: "string" } } } }),
  "3xx の本文": withResponse(300, json(ref("Item"))),
  "body という名前のヘッダー": withResponse(202, { headers: { body: { schema: { type: "string" } } } }),
  小数の値: withProperty({ type: "number", enum: [1.5] }),
  "null を許す": withProperty({ type: ["string", "null"] }),
  "null を許す（anyOf）": withProperty({ anyOf: [{ type: "string" }, { type: "null" }] }),
  小数: withProperty({ type: "number" }),
  日時: withProperty({ type: "string", format: "date-time" }),
  長さの上限: withProperty({ type: "string", maxLength: 10 }),
  既定の値: withProperty({ type: "string", default: "a" }),
  配列の配列: withProperty({ type: "array", items: { type: "array", items: { type: "string" } } }),
  アンダースコアのある名前: withProperty({ type: "string" }, { name: "user_name" }),
  "親の型": { components: { schemas: { Cat: { type: "object", allOf: [ref("Item")], properties: { name: { type: "string" } } } } } },
  "項目のない model": { components: { schemas: { Empty: { type: "object", properties: {} } } } },
  コメントを閉じる説明: withProperty({ type: "string", description: "a */ b" }),
  配列のヘッダー: withHeader({ type: "array", items: { type: "string" } }),
  省略できる下限があるヘッダー: withHeader({ type: "integer", format: "int32", minimum: 1 }, false),
};

for (const [name, openapi] of Object.entries(supported)) {
  test(`許す: ${name}`, () => assert.deepEqual(unsupportedShapes(openapi), []));
}
for (const [name, openapi] of Object.entries(unsupported)) {
  test(`止める: ${name}`, () => assert.notDeepEqual(unsupportedShapes(openapi), []));
}
