# database

アプリの PostgreSQL の、表の仕様です。`migrations` の SQL を順に適用すると、今の表になります。

表の形は、実装の前に設計で決めます。`apps/api-server` は、ここで決めた表を使うだけで、変えません。テストでも、ここの SQL を適用した本物の PostgreSQL を使います。

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 空のマイグレーションを作る | `mise run new add_order_note` | `mise run //specs/database:new add_order_note` |
| 一覧を更新する | `mise run hash` | `mise run //specs/database:hash` |
| 検査 | `mise run check` | `mise run //specs/database:check` |
| 手元の PostgreSQL に適用する | `mise run migrate` | `mise run //specs/database:migrate` |

## 表を変えるとき

1. `new` で `migrations` に空のファイルを作り、SQL を書きます。
2. `hash` で、一覧の `atlas.sum` を更新します。
3. `check` で、表や列の削除、長いロックなどの危険な変更がないかを確かめます（[Squawk](https://squawkhq.com/)）。`delete` や `truncate` でデータを消す SQL は見つけません。

`main` に入ったマイグレーションは変えられません。直すときも、新しいものを足します。

適用には [Atlas](https://atlasgo.io/) の無料版を使います。公開から6か月を過ぎた版は配布元から消えて入れられなくなるので、`mise.toml` の版を定期的に上げてください。

表を作るのは管理用の利用者（手元では `app`）です。API サーバーは、データの読み書きだけができる `api_server` でつなぎます。
