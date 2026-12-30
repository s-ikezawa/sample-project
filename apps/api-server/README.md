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
| ビルド、テスト、lint | `mise run build` | `mise run //apps/api-server:build` |
| テストだけ | `mise run test` | `mise run //apps/api-server:test` |
| lint | `mise run lint` | `mise run //apps/api-server:lint` |
| 整形 | `mise run format` | `mise run //apps/api-server:format` |
| 整形の検査 | `mise run format-check` | `mise run //apps/api-server:format-check` |

起動したら、`curl http://127.0.0.1:8080/health` で `OK` が返ります。

コミットのときに、変更した Kotlin のファイルが整形されているかを [ktlint](https://github.com/ktlint/ktlint) が検査します。止まったら「整形」を実行してください。
