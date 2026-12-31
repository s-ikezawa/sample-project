# コマンド

コマンドは必ずリポジトリのルートで実行する。アプリのフォルダに移動したり、`./gradlew` を直接実行したりせず、mise のタスクを使う。

| 操作 | コマンド |
|---|---|
| セットアップ（ツールと Git フック） | `mise trust && mise install --monorepo` |
| タスクの一覧 | `mise tasks --all` |
| 全アプリのテスト | `mise run '//...:test'` |
| 全アプリのすべての検査（push の前と main 向けの PR の CI では、変更したアプリだけが動く。`apps` の外を変えたら全アプリ） | `mise run '//...:check'` |
| 置いてよいファイルと、検査を外す書き方の検査（push の前にも動く。CI と同じ） | `./checks/files.sh` |
| 機密情報の検査（履歴全体。CI と同じ） | `mise exec -- betterleaks git . --include=merges --redact --no-banner` |

## apps/api-server

| 操作 | コマンド |
|---|---|
| 起動（`http://127.0.0.1:8080`。止めるまで終了しない） | `mise run //apps/api-server:dev` |
| ビルド、テスト、ミューテーションテスト、lint | `mise run //apps/api-server:build` |
| すべての検査（ビルド、テスト、ミューテーションテスト、lint、整形） | `mise run //apps/api-server:check` |
| テスト | `mise run //apps/api-server:test` |
| 一部のテストだけ（クラスの単位で指定する。`context` や `test` まで絞ると失敗する） | `mise run //apps/api-server:test --tests MainTest` |
| ミューテーションテスト（製品コードをわざと壊し、テストが気づくかを確かめる） | `mise run //apps/api-server:mutation` |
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
| lint（問題と複雑度は Oxlint、重複は jscpd。コミット時にも動く） | `mise run //apps/web:lint` |
| 重複の検査だけ | `mise run //apps/web:duplicates` |
| 整形 | `mise run //apps/web:format` |
| 整形の検査（書き換えない。コミット時にも動く） | `mise run //apps/web:format-check` |

タスクを追加・変更したら、この一覧も直す。タスクはアプリの `mise.toml` に定義し、ルートの `mise.toml` には書かない。
