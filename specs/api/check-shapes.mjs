// API サーバーのテンプレート（templates/kotlin）が対応していない形を、OpenAPI から見つける。
// テンプレートは知らない形でも黙って間違ったコードを作るので、対応を確かめた形だけを許す。
// 新しい形が要るときは、テンプレートを直し、ApiResponseTest で応答を確かめてから、ここに足す。
import { readFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

const JSON_TYPE = "application/json";
const PROBLEM_TYPE = "application/problem+json";
const INT = { min: -(2 ** 31), max: 2 ** 31 - 1 };
const METHODS = new Set(["get", "put", "post", "delete", "options", "head", "patch", "trace"]);

/** 対応していない形を「場所: 理由」で並べる。なければ空 */
export function unsupportedShapes(openapi) {
  const found = [];
  const report = (where, reason) => found.push(`${where}: ${reason}`);
  const schemas = openapi.components?.schemas ?? {};

  const onlyKeys = (where, value, allowed) => {
    for (const key of Object.keys(value)) {
      if (!allowed.includes(key)) report(where, `${key} には対応していない`);
    }
    // 説明は Kotlin のコメントになる
    if (/\*\/|\/\*/u.test(value.description ?? "")) report(where, "説明に /* と */ は書けない");
  };

  const constant = (where, { type, enum: values }, required) => {
    if (values.length !== 1) report(where, "選べる値は1つだけにする");
    if (!required) report(where, "決まった値の項目は省略できない");
    for (const value of values) {
      const plain = typeof value === "string" ? type === "string" && !/["$\\\p{Cc}]/u.test(value) : Number.isInteger(value) && value >= INT.min && value <= INT.max;
      if (!plain) report(where, `決まった値 ${JSON.stringify(value)} は書けない`);
    }
  };

  const reference = (where, value) => {
    onlyKeys(where, value, ["$ref", "description"]);
  };

  const scalar = (where, value, extra = []) => {
    onlyKeys(where, value, ["type", "description", ...(value.type === "integer" ? ["format"] : []), ...extra]);
    if (!["string", "integer", "boolean"].includes(value.type)) report(where, `型 ${JSON.stringify(value.type)} には対応していない`);
    if (value.type === "integer" && !["int32", "int64"].includes(value.format)) report(where, "整数は int32 か int64 にする");
  };

  const property = (where, value, required) => {
    if (value.$ref) return reference(where, value);
    if (value.enum) {
      onlyKeys(where, value, ["type", "description", "enum"]);
      return constant(where, value, required);
    }
    if (value.type !== "array") return scalar(where, value);
    onlyKeys(where, value, ["type", "description", "items", "minItems"]);
    if (value.minItems !== undefined && !required) report(where, "件数の下限がある配列は省略できない");
    return value.items?.$ref ? reference(`${where}[]`, value.items) : scalar(`${where}[]`, value.items ?? {});
  };

  for (const [name, schema] of Object.entries(schemas)) {
    onlyKeys(name, schema, ["type", "description", "required", "properties", "x-problem"]);
    if (schema.type !== "object") report(name, `型 ${JSON.stringify(schema.type)} には対応していない`);
    // Orders.Item と OrdersItem のような名前は、Kotlin で同じ名前になり、片方が消える
    if (!/^[A-Z][a-zA-Z0-9]*$/u.test(name) || name === "ByteArray") {
      report(name, "model の名前は、大文字で始まる英数字にする（namespace で分けた model と ByteArray は使えない）");
    }
    if (Object.keys(schema.properties ?? {}).length === 0) report(name, "項目のない model は、本文が空になる");
    for (const [key, value] of Object.entries(schema.properties ?? {})) {
      const where = `${name}.${key}`;
      if (!/^[a-z][a-zA-Z0-9]*$/u.test(key)) report(where, "名前は、小文字で始まる英数字にする");
      property(where, value, schema.required?.includes(key) ?? false);
    }
  }

  const header = (where, { required, schema, description }) => {
    if (schema.enum) {
      // ヘッダーは渡された文字列をそのまま返すので、省略してもよい
      onlyKeys(where, { ...schema, ...(description && { description }) }, ["type", "description", "enum"]);
      return constant(where, schema, true);
    }
    if (schema.minimum !== undefined && !required) report(where, "下限がある値は省略できない");
    return scalar(where, schema, ["minimum"]);
  };

  const response = (where, status, { headers = {}, content = {} }) => {
    if (!/^[2-5]\d\d$/u.test(status)) report(where, "ステータスは1つずつ書く");
    for (const [name, value] of Object.entries(headers)) {
      if (name.toLowerCase() === "body") report(where, "body という名前のヘッダーは使えない");
      header(`${where} の ${name}`, value);
    }

    const bodies = Object.entries(content);
    if (bodies.length > 1) report(where, "Content-Type は1つだけにする");
    for (const [type, { schema }] of bodies) {
      const model = schemas[schema.$ref?.split("/").at(-1)];
      if (!model || Object.keys(schema).length !== 1) {
        report(where, "本文は、名前を付けた model 1つにする。配列は model の項目に入れる");
      } else if (["204", "205"].includes(status) || status.startsWith("3")) {
        report(where, "204、205、3xx には本文を付けられない");
      } else if (Number(status) < 400) {
        if (type !== JSON_TYPE) report(where, `Content-Type は ${JSON_TYPE} にする`);
      } else if (type !== PROBLEM_TYPE || !model["x-problem"] || model.properties?.status?.enum?.[0] !== Number(status)) {
        report(where, "エラーは、同じステータスの Problem（problem.tsp）にする");
      }
    }
    if (Number(status) >= 400 && bodies.length === 0) report(where, "エラーには Problem（problem.tsp）を付ける");
  };

  for (const [path, item] of Object.entries(openapi.paths ?? {})) {
    if (path.includes("*")) report(path, "パスに * は書けない");
    for (const [method, { responses, tags = [] }] of Object.entries(item).filter(([key]) => METHODS.has(key))) {
      // タグごとに別のファイルになり、名前によっては互いに上書きして、API が消える
      if (tags.length > 0) report(`${method.toUpperCase()} ${path}`, "@tag は使えない");
      for (const [status, value] of Object.entries(responses)) {
        response(`${method.toUpperCase()} ${path} の ${status}`, status, value);
      }
    }
  }
  return found;
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const found = unsupportedShapes(JSON.parse(readFileSync(process.argv[2], "utf8")));
  if (found.length > 0) {
    console.error(`API サーバーのコードを作るテンプレートが、次の形に対応していません。別の形で書けないときは、check-shapes.mjs の先頭の手順で対応を足してください\n${found.map((line) => `- ${line}`).join("\n")}`);
    process.exit(1);
  }
}
