# api-server

Kotlin と Ktor の API サーバーです。データは PostgreSQL に保存します。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

テストは、Docker で本物の PostgreSQL を起動して使います。Docker を起動しておいてください。

colima を使っていて「Could not find a valid Docker environment」と出るときは、シェルの設定に次を足します。

```sh
export DOCKER_HOST="$(docker context inspect --format '{{.Endpoints.docker.Host}}')"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 起動 | `mise run dev` | `mise run //apps/api-server:dev` |
| ビルド、テスト、ミューテーションテスト、lint | `mise run build` | `mise run //apps/api-server:build` |
| すべての検査（整形も含む） | `mise run check` | `mise run //apps/api-server:check` |
| テストだけ | `mise run test` | `mise run //apps/api-server:test` |
| ミューテーションテスト | `mise run mutation` | `mise run //apps/api-server:mutation` |
| lint | `mise run lint` | `mise run //apps/api-server:lint` |
| 重複の検査だけ | `mise run duplicates` | `mise run //apps/api-server:duplicates` |
| 空のマイグレーションを作る | `mise run new-migration add_order_note` | `mise run //apps/api-server:new-migration add_order_note` |
| マイグレーションの一覧を更新する | `mise run migration-hash` | `mise run //apps/api-server:migration-hash` |
| マイグレーションの検査だけ | `mise run migration-lint` | `mise run //apps/api-server:migration-lint` |
| 手元の PostgreSQL にマイグレーションを適用する | `mise run migrate` | `mise run //apps/api-server:migrate` |
| 整形 | `mise run format` | `mise run //apps/api-server:format` |
| 整形の検査 | `mise run format-check` | `mise run //apps/api-server:format-check` |

起動の前に、ルートの README の手順で PostgreSQL を起動し、マイグレーションを適用しておきます（ルートの `process-compose up` なら、まとめて行います）。起動したら、`curl http://127.0.0.1:8080/health` で `OK` が返ります。

コミットのときに、変更した Kotlin のファイルが整形されているかを [ktlint](https://github.com/ktlint/ktlint) が検査します。止まったら「整形」を実行してください。コメントや KDoc の指摘は自動では直らないので、手で直します。

push の前には、すべての検査が動きます。1つでも失敗すると push が止まります。CI でも同じ検査をします。

## 表を変えるとき

1. `new-migration` で `migrations` に空のファイルを作り、SQL を書きます。
2. `migration-hash` で、一覧の `atlas.sum` を更新します。
3. `migration-lint` で、表や列の削除、長いロックなどの危険な変更がないかを確かめます（[Squawk](https://squawkhq.com/)）。`delete` や `truncate` でデータを消す SQL は見つけません。

`main` に入ったマイグレーションは変えられません。直すときも、新しいものを足します。

適用には [Atlas](https://atlasgo.io/) の無料版を使います。公開から6か月を過ぎた版は配布元から消えて入れられなくなるので、`mise.toml` の版を定期的に上げてください。

表を作るのは管理用の利用者（手元では `app`）です。API サーバーは、データの読み書きだけができる `api_server` でつなぎます。

## コードの書き方

[CLAUDE.md](CLAUDE.md) にまとめています。検査の上限は [config/detekt/detekt.yml](config/detekt/detekt.yml) にあります。
