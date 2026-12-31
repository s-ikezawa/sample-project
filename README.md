# sample-project

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。clone したら、最初に次を実行してください。

```sh
mise trust
mise install --monorepo
```

`mise install --monorepo` で、各アプリのツールが入り、Git フックも登録されます。コミットのたびに、ステージした差分に機密情報がないかを [betterleaks](https://github.com/betterleaks/betterleaks) が検査します。push の前と、main に向けた PR の CI では、変更したアプリの検査が動きます（`apps/prototype` には検査がありません）。`apps` の外を変えたときと、ほかの CI では、すべてのアプリを検査します。

置いてよいファイルは [checks/allowed-files.txt](checks/allowed-files.txt) で決めています。足されたファイルをツールが設定として読み、検査が外れるのを防ぐためです。一覧にない種類のファイルを置くと、push の前と CI で止まります。必要なファイルなら、検査を弱めないことを人が確かめてから、一覧に足してください。

すでに clone してあって push の前の検査が動かないときは、`mise exec -- hk install --mise` で登録し直してください。

## 手元で動かす

Docker と Docker Compose が必要です。Docker を起動してから、リポジトリのルートで次を実行すると、開発に使うものがすべて起動し、アプリの表も用意されます。

```sh
mise exec -- process-compose up
```

| 動くもの | 接続先 | ユーザー名 / パスワード |
|---|---|---|
| 画面（`apps/web`） | <http://127.0.0.1:5173> | |
| API サーバー（`apps/api-server`） | <http://127.0.0.1:8080> | |
| PostgreSQL（アプリのデータ） | `127.0.0.1:5432`、データベースは `app` | `app`（API サーバーは `api_server`）。パスワードはなし |
| Keycloak（ユーザーの保存と認証） | <http://127.0.0.1:8081> | 下の説明を見て、各自で決める |
| Mailpit（送ったメールが、外に出ずにここに届く） | <http://127.0.0.1:8025>、SMTP は 1025 番 | |

アプリのデータが流出しても個人が分からないように、メールアドレスなどの個人情報は、Keycloak 専用の別の PostgreSQL に分けて保存します。こちらには、Keycloak からしかつながりません。

終わるときは F10 を押し、確認で Enter を押します。PostgreSQL と Keycloak のデータは、次に起動したときも残っています。すべて消して最初からやり直すときは、`docker compose down --volumes` を実行します。

Keycloak の管理画面を使うときは、最初の起動の前に、リポジトリのルートに `.env` を作り、`KC_BOOTSTRAP_ADMIN_USERNAME` と `KC_BOOTSTRAP_ADMIN_PASSWORD` の値を書きます（`.env` は Git に入りません）。管理者は、Keycloak のデータが空のときだけ作られます。あとから足すときは、データをすべて消してから起動し直します。

マイグレーションか API サーバーが「role "api_server" does not exist」やパスワードのエラーで失敗するときは、PostgreSQL のデータが、今の設定より前に作られたものです。`docker compose down --volumes` で消してから起動してください。

PostgreSQL、Keycloak、Mailpit だけを使うときは、`docker compose up` で起動します。

## アプリ

各アプリは、それぞれのフォルダの中だけで動きます。使い方は各アプリの README を見てください。

- [`apps/api-server`](apps/api-server/README.md): API サーバー（Kotlin / Ktor）
- [`apps/e2e`](apps/e2e/README.md): 受け入れ基準のテスト（Playwright）
- [`apps/prototype`](apps/prototype/README.md): 画面と仕様を話し合うためのプロトタイプ（HTML / CSS / JavaScript）
- [`apps/web`](apps/web/README.md): 画面（React / Vite）

`apps/prototype` のほかは、タスクをルートからも `mise run //apps/<アプリ名>:<タスク名>` で実行できます。
