# sample-project

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。clone したら、最初に次を実行してください。

```sh
mise trust
mise install --monorepo
```

`mise install --monorepo` で、各アプリのツールが入り、Git フックも登録されます。コミットのたびに、ステージした差分に機密情報がないかを [betterleaks](https://github.com/betterleaks/betterleaks) が検査します。push の前には、すべてのアプリの検査が動きます。

すでに clone してあって push の前の検査が動かないときは、`mise exec -- hk install --mise` で登録し直してください。

## アプリ

各アプリは、それぞれのフォルダの中だけで動きます。使い方は各アプリの README を見てください。

- [`apps/api-server`](apps/api-server/README.md): API サーバー（Kotlin / Ktor）

タスクは、ルートからも `mise run //apps/<アプリ名>:<タスク名>` で実行できます。
