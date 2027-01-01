// API の仕様（specs/api）から、通信の関数と応答の型を作る設定。mise の generate が使う
import { defineConfig } from "orval";

export default defineConfig({
  api: {
    input: "../../specs/api/dist/openapi.yaml",
    output: {
      target: "./src/shared/api/api.ts",
      client: "fetch",
      // 付けないと、/ や ? を含む値で、別の API を呼ぶ
      urlEncodeParameters: true,
      // 付けないと、仕様で必須のヘッダーが引数に出ず、渡し忘れに気づけない
      headers: true,
    },
  },
});
