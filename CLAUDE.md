# ゴール

人間が決めるのは、プロトタイプ、e2e、API の仕様まで。それより後の実装は、AI が人間に質問せずに行い、これらのテストが通っていれば、人間がレビューしなくてもよい状態を目指す。

- 仕様は、検証できる形（そのままテストになる文とテスト）で書く。
- 仕様とテストの良し悪しは、「それだけを読んだ AI が、質問なしで正しく作れるか」「間違った実装なら必ず落ちるか」で判断する。
- 実装で迷いそうな点は、仕様を決める段階で人間に確かめる。

# フォルダの分け方

- `specs`: 実装の前に決め、実装では変えないもの。`prototype`、`e2e`、`api` は人が決める。`database` は設計で決める。
- `apps`: 仕様をもとに作るもの。実装で仕様の変更が必要だと分かったら、自分で変えずに報告する。

# コマンド

コマンドは必ずリポジトリのルートで実行する。アプリのフォルダに移動したり、`./gradlew` を直接実行したりせず、mise のタスクを使う。

| 操作 | コマンド |
|---|---|
| セットアップ（ツールと Git フック） | `mise trust && mise install --monorepo` |
| タスクの一覧 | `mise tasks --all` |
| すべて起動（`web`、API サーバー、PostgreSQL、Keycloak、Mailpit。Docker が要る。止めるまで終了しない。接続先は `README.md`） | `mise exec -- process-compose up -t=false` |
| すべてのテスト | `mise run '//...:test'` |
| push の前の検査（push の前と main 向けの PR の CI では、変更したフォルダと、それを使うフォルダだけが動く。`apps` と `specs` の外を変えたら全部。CI では、`//apps/api-server:mutation` も分けて動く） | `mise run '//...:check'` |
| 置いてよいファイルと、検査を外す書き方の検査（push の前にも動く。CI と同じ） | `./checks/files.sh` |
| `main` にあるマイグレーションを変えていないかの検査（コミットしたものだけが対象。push の前にも動く） | `./checks/migrations.sh origin/main` |
| 機密情報の検査（履歴全体。CI と同じ） | `mise exec -- betterleaks git . --include=merges --redact --no-banner` |

## apps/api-server

| 操作 | コマンド |
|---|---|
| 起動（`http://127.0.0.1:8080`。止めるまで終了しない。先に PostgreSQL の起動と、`//specs/database:migrate` が要る） | `mise run //apps/api-server:dev` |
| ビルド、テスト、`domain` のミューテーションテスト、lint | `mise run //apps/api-server:build` |
| push の前の検査（ビルド、テスト、`domain` のミューテーションテスト、lint、整形） | `mise run //apps/api-server:check` |
| テスト（Docker が要る） | `mise run //apps/api-server:test` |
| 一部のテストだけ（クラスの単位で指定する。`context` や `test` まで絞ると失敗する） | `mise run //apps/api-server:test --tests MainTest` |
| すべての層のミューテーションテスト（製品コードをわざと壊し、テストが気づくかを確かめる。`domain` のほかは push の前に動かず、PR の CI で初めて動く） | `mise run //apps/api-server:mutation` |
| ミューテーションテストの一部だけ（10個に分けた3つ目。CI で落ちた組を手元で確かめるときに使う） | `mise run //apps/api-server:mutation -PmutationPart=3/10` |
| lint（問題と複雑度は detekt、重複は jscpd） | `mise run //apps/api-server:lint` |
| 重複の検査だけ（コミット時にも動く） | `mise run //apps/api-server:duplicates` |
| 整形 | `mise run //apps/api-server:format` |
| 整形の検査（書き換えない。コミット時にも動く） | `mise run //apps/api-server:format-check` |

## apps/web

| 操作 | コマンド |
|---|---|
| 起動（`http://127.0.0.1:5173`。止めるまで終了しない） | `mise run //apps/web:dev` |
| ビルド | `mise run //apps/web:build` |
| 型の検査 | `mise run //apps/web:typecheck` |
| テスト（`*.test.ts` は Node.js、`*.test.tsx` はブラウザー） | `mise run //apps/web:test` |
| 一部のテストだけ（ファイルの名前の一部で指定する） | `mise run //apps/web:test OrderForm` |
| ミューテーションテスト（部品のほかの製品コードをわざと壊し、テストが気づくかを確かめる） | `mise run //apps/web:mutation` |
| すべての検査（型、lint、整形、テスト、ミューテーションテスト、ビルド） | `mise run //apps/web:check` |
| API の仕様から、通信の関数と応答の型を作る（ほかのタスクの前に自動で動く） | `mise run //apps/web:generate` |
| lint（問題と複雑度は Oxlint、重複は jscpd。コミット時にも動く） | `mise run //apps/web:lint` |
| 重複の検査だけ | `mise run //apps/web:duplicates` |
| 整形 | `mise run //apps/web:format` |
| 整形の検査（書き換えない。コミット時にも動く） | `mise run //apps/web:format-check` |

## specs/api

| 操作 | コマンド |
|---|---|
| 検査（文法と参照、対応していない形、整形。コミット時にも動く） | `mise run //specs/api:check` |
| OpenAPI を `specs/api/dist/openapi.yaml` に作る | `mise run //specs/api:build` |
| 整形 | `mise run //specs/api:format` |
| 整形の検査（書き換えない） | `mise run //specs/api:format-check` |

## specs/database

| 操作 | コマンド |
|---|---|
| 空のマイグレーションを作る | `mise run //specs/database:new add_order_note` |
| 一覧（`atlas.sum`）を更新する（SQL を書いたら、必ず実行する） | `mise run //specs/database:hash` |
| マイグレーションの検査（コミット時にも動く） | `mise run //specs/database:check` |
| 手元の PostgreSQL に適用する | `mise run //specs/database:migrate` |

## specs/e2e

| 操作 | コマンド |
|---|---|
| テスト（受け入れ基準を `specs/prototype` の画面で確かめる。`check` と CI には含まれない。`specs/e2e` を変えたら push の前に動く） | `mise run //specs/e2e:test` |
| 一部のテストだけ（ファイルの名前の一部で指定する） | `mise run //specs/e2e:test signup` |
| すべてのコードの検査（型、lint、整形） | `mise run //specs/e2e:check` |
| 型の検査 | `mise run //specs/e2e:typecheck` |
| lint（コミット時にも動く） | `mise run //specs/e2e:lint` |
| 整形 | `mise run //specs/e2e:format` |
| 整形の検査（書き換えない。コミット時にも動く） | `mise run //specs/e2e:format-check` |

タスクを追加・変更したら、この一覧も直す。タスクは各フォルダの `mise.toml` に定義し、ルートの `mise.toml` には書かない。
