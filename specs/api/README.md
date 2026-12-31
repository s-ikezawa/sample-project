# api

`apps/web` が使い、`apps/api-server` が作る API の仕様です。[TypeSpec](https://typespec.io/) で書きます。人が決めます。

- `main.tsp`: 全体の入り口
- `problem.tsp`: エラーの応答。[RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html)（Problem Details）に沿います
- `signup.tsp`: 新規登録

箇条書きの1文が、API のテスト1つに対応します。型で表せない決まりは、必ず箇条書きで書きます。

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 検査（文法と参照、整形） | `mise run check` | `mise run //specs/api:check` |
| OpenAPI を `dist/openapi.yaml` に作る | `mise run build` | `mise run //specs/api:build` |
| 整形 | `mise run format` | `mise run //specs/api:format` |
| 整形の検査 | `mise run format-check` | `mise run //specs/api:format-check` |
