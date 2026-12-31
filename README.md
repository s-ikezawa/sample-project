# sample-project

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。clone したら、最初に次を実行してください。

```sh
mise trust
mise install --monorepo
```

`mise install --monorepo` で、各アプリのツールが入り、Git フックも登録されます。コミットのたびに、ステージした差分に機密情報がないかを [betterleaks](https://github.com/betterleaks/betterleaks) が検査します。push の前には、すべてのアプリの検査が動きます（`apps/prototype` だけの変更なら省きます）。

置いてよいファイルは [checks/allowed-files.txt](checks/allowed-files.txt) で決めています。足されたファイルをツールが設定として読み、検査が外れるのを防ぐためです。一覧にない種類のファイルを置くと、push の前と CI で止まります。必要なファイルなら、検査を弱めないことを人が確かめてから、一覧に足してください。

すでに clone してあって push の前の検査が動かないときは、`mise exec -- hk install --mise` で登録し直してください。

## アプリ

各アプリは、それぞれのフォルダの中だけで動きます。使い方は各アプリの README を見てください。

- [`apps/api-server`](apps/api-server/README.md): API サーバー（Kotlin / Ktor）
- [`apps/prototype`](apps/prototype/README.md): 画面と仕様を話し合うためのプロトタイプ（HTML / CSS / JavaScript）
- [`apps/web`](apps/web/README.md): 画面（React / Vite）

`apps/prototype` のほかは、タスクをルートからも `mise run //apps/<アプリ名>:<タスク名>` で実行できます。
