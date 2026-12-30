# web

React と Vite の画面です。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

## タスク

ライブラリーは、タスクの前に自動で入ります。

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 起動 | `mise run dev` | `mise run //apps/web:dev` |
| ビルド | `mise run build` | `mise run //apps/web:build` |
| 型の検査（[tsrs](https://github.com/oxc-project/tsrs)） | `mise run typecheck` | `mise run //apps/web:typecheck` |
| すべての検査 | `mise run check` | `mise run //apps/web:check` |

起動したら、ブラウザーで `http://127.0.0.1:5173` を開きます。

push の前には、すべての検査が動きます。1つでも失敗すると push が止まります。CI でも同じ検査をします。

## ライブラリーの追加

依存は、必要になったものだけを足します。版は1つに決めて書きます。公開から1日たっていない版は入りません。

```sh
mise exec -- pnpm add <名前>
```
