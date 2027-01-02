# api-server

Kotlin と Ktor の API サーバーです。データは PostgreSQL に保存します。表の仕様は [`specs/database`](../../specs/database/README.md) にあります。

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
| ビルド、テスト、`domain` のミューテーションテスト、lint | `mise run build` | `mise run //apps/api-server:build` |
| push の前の検査（整形も含む） | `mise run check` | `mise run //apps/api-server:check` |
| テストだけ | `mise run test` | `mise run //apps/api-server:test` |
| すべての層のミューテーションテスト | `mise run mutation` | `mise run //apps/api-server:mutation` |
| lint | `mise run lint` | `mise run //apps/api-server:lint` |
| 重複の検査だけ | `mise run duplicates` | `mise run //apps/api-server:duplicates` |
| 整形 | `mise run format` | `mise run //apps/api-server:format` |
| 整形の検査 | `mise run format-check` | `mise run //apps/api-server:format-check` |

起動の前に、ルートの README の手順で PostgreSQL を起動し、マイグレーションを適用しておきます（ルートの `process-compose up` なら、まとめて行います）。起動したら、`curl http://127.0.0.1:8080/health` で `OK` が返ります。

コミットのときに、変更した Kotlin のファイルが整形されているかを [ktlint](https://github.com/ktlint/ktlint) が検査します。止まったら「整形」を実行してください。コメントや KDoc の指摘は自動では直らないので、手で直します。

push の前には、上の「push の前の検査」が動きます。1つでも失敗すると push が止まります。PR の CI では、同じ検査に加えて、すべての層のミューテーションテストを10個に分けて動かします。

## コードの書き方

[CLAUDE.md](CLAUDE.md) にまとめています。検査の上限は [config/detekt/detekt.yml](config/detekt/detekt.yml) にあります。
