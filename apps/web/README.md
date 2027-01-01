# web

React と Vite の画面です。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

## タスク

ライブラリーは、タスクの前に自動で入ります。テストで使うブラウザー（Chromium）も、最初のテストの前に自動で入ります。

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 起動 | `mise run dev` | `mise run //apps/web:dev` |
| ビルド | `mise run build` | `mise run //apps/web:build` |
| 型の検査（[tsrs](https://github.com/oxc-project/tsrs)） | `mise run typecheck` | `mise run //apps/web:typecheck` |
| テスト（[Vitest](https://vitest.dev/)） | `mise run test` | `mise run //apps/web:test` |
| ミューテーションテスト（[Stryker](https://stryker-mutator.io/)） | `mise run mutation` | `mise run //apps/web:mutation` |
| すべての検査 | `mise run check` | `mise run //apps/web:check` |
| API の仕様から、通信の関数と応答の型を作る（[Orval](https://orval.dev/)。ほかのタスクの前に自動で動く） | `mise run generate` | `mise run //apps/web:generate` |
| lint（[Oxlint](https://oxc.rs/docs/guide/usage/linter)） | `mise run lint` | `mise run //apps/web:lint` |
| 重複の検査だけ | `mise run duplicates` | `mise run //apps/web:duplicates` |
| 整形（[Oxfmt](https://oxc.rs/docs/guide/usage/formatter)） | `mise run format` | `mise run //apps/web:format` |
| 整形の検査 | `mise run format-check` | `mise run //apps/web:format-check` |

起動したら、ブラウザーで `http://127.0.0.1:5173` を開きます。

コミットのときに、lint と整形の検査が動きます。整形で止まったら「整形」を実行してください。

push の前には、すべての検査が動きます。1つでも失敗すると push が止まります。CI でも同じ検査をします。

## コードとテストの書き方

[CLAUDE.md](CLAUDE.md) にまとめています。lint の規則は [.oxlintrc.json](.oxlintrc.json) に、Oxlint にない規則は [lint-rules.ts](lint-rules.ts)、[lint-rules-state.ts](lint-rules-state.ts)、[lint-rules-structure.ts](lint-rules-structure.ts) にあります。

## ライブラリーの追加

依存は、必要になったものだけを足します。版は1つに決めて書きます。公開から1日たっていない版は入りません。

```sh
mise exec -- pnpm add <名前>
```
