# api

`apps/web` が使い、`apps/api-server` が作る API の仕様です。[TypeSpec](https://typespec.io/) で書きます。人が決めます。

- `main.tsp`: 全体の入り口
- `problem.tsp`: エラーの応答。[RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html)（Problem Details）に沿います
- `signup.tsp`: 新規登録

箇条書きの1文が、API のテスト1つに対応します。型で表せない決まりは、必ず箇条書きで書きます。

## 自動で作るコード

| 使う所 | 作るもの | 作る道具 |
|---|---|---|
| `apps/api-server` | 応答の型と、それを返す `respondWith`（`build/generated/api`） | OpenAPI Generator と `templates/kotlin` |
| `apps/web` | 通信の関数と、応答の型（`src/shared/api`） | [Orval](https://orval.dev/) |

API サーバーのテンプレートが対応している形は `check-shapes.mjs` が決めていて、ほかの形は検査で止まります。たとえば、本文を配列にせず、model の項目に入れます。リクエストの model も同じ形に限るので、長さの上限などは説明の箇条書きに書きます。

どちらもビルドやテストの前に作られ、Git には入れません。リクエストの読み取りと、400、413、415、422 の判定は作られません。

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 検査（文法と参照、対応していない形、整形） | `mise run check` | `mise run //specs/api:check` |
| OpenAPI を `dist/openapi.yaml` に作る | `mise run build` | `mise run //specs/api:build` |
| 整形 | `mise run format` | `mise run //specs/api:format` |
| 整形の検査 | `mise run format-check` | `mise run //specs/api:format-check` |
