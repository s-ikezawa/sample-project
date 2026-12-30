# コマンド

コマンドは必ずリポジトリのルートで実行する。アプリのフォルダに移動したり、`./gradlew` を直接実行したりせず、mise のタスクを使う。

| 操作 | コマンド |
|---|---|
| セットアップ（ツールと Git フック） | `mise trust && mise install --monorepo` |
| タスクの一覧 | `mise tasks --all` |
| 全アプリのテスト | `mise run '//...:test'` |
| 機密情報の検査（履歴全体。CI と同じ） | `mise exec -- betterleaks git . --include=merges --redact --no-banner` |

## apps/api-server

| 操作 | コマンド |
|---|---|
| 起動（`http://127.0.0.1:8080`。止めるまで終了しない） | `mise run //apps/api-server:dev` |
| ビルド、テスト、lint | `mise run //apps/api-server:build` |
| テスト | `mise run //apps/api-server:test` |
| 一部のテストだけ | `mise run //apps/api-server:test --tests MainTest` |
| lint（問題と複雑度は detekt、重複は jscpd） | `mise run //apps/api-server:lint` |
| 重複の検査だけ（コミット時にも動く） | `mise run //apps/api-server:duplicates` |
| 整形 | `mise run //apps/api-server:format` |
| 整形の検査（書き換えない。コミット時にも動く） | `mise run //apps/api-server:format-check` |

`src` の Kotlin には KDoc 以外のコメントを書かない。引数は1つでも名前付きで渡す（`get(path = "/health")`）。

KDoc には、制約、単位、エラーになる条件など、名前と型から分からないことを書く。名前を言い換えただけの説明は書かない。

複雑度や行数の上限に当たったら、早期 return や型での表現で複雑さそのものを減らす。処理を別の関数へ移すだけの分割はしない。減らせないときは、上限や検査の設定を変えずに、理由を添えて相談する。

タスクを追加・変更したら、この一覧も直す。タスクはアプリの `mise.toml` に定義し、ルートの `mise.toml` には書かない。
