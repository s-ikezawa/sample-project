# api-server

Kotlin と Ktor の API サーバーです。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 起動 | `mise run dev` | `mise run //apps/api-server:dev` |
| ビルドとテスト | `mise run build` | `mise run //apps/api-server:build` |
| テストだけ | `mise run test` | `mise run //apps/api-server:test` |

起動したら、`curl http://127.0.0.1:8080/health` で `OK` が返ります。
