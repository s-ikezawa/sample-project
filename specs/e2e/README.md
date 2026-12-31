# e2e

合意した受け入れ基準を、[Playwright](https://playwright.dev/) で画面を動かして確かめるテストです。

今は [`specs/prototype`](../prototype/README.md) の画面を直接開いて確かめます。`apps/web` に同じ画面ができたら、同じテストを `apps/web` でも動かします。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

## タスク

ライブラリーとブラウザーは、タスクの前に自動で入ります。

対象は Chrome、Edge、Safari、Firefox の最新版です。テストは、Chrome（Edge も同じエンジン）、Safari、Firefox に当たる3つのブラウザーで動きます。1つだけで動かすには、`mise run test --project=firefox` のように指定します。

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| テスト | `mise run test` | `mise run //specs/e2e:test` |
| コードの検査（型、lint、整形） | `mise run check` | `mise run //specs/e2e:check` |
| 型の検査 | `mise run typecheck` | `mise run //specs/e2e:typecheck` |
| lint | `mise run lint` | `mise run //specs/e2e:lint` |
| 整形 | `mise run format` | `mise run //specs/e2e:format` |
| 整形の検査 | `mise run format-check` | `mise run //specs/e2e:format-check` |

テストは時間がかかるので、CI では動かしません。`specs/e2e` を変えたときに、push の前に動きます。ほかのときは、上のコマンドで動かしてください。`specs/prototype` だけを変えたときに動かないのは、プロトタイプは、合意した仕様より先に変わってよいためです。コードの検査は CI でも動きます。

## どこで何を確かめるか

e2e は、画面の仕様書です。画面の仕様は、`apps/web` ができたあとも、ずっとここに置きます。

基準ごとに、次の2つを問います。両方が「はい」なら、両方に書きます。

1. 画面を操作するか、画面と API のやり取りを見れば、確かめられるか → `specs/e2e`
   - 例: 送ると案内に進む。どの形のメールアドレスを受け付けるか。続けて押しても1回だけ送る
2. 画面から確かめられないか、画面を通さずに API を直接呼ばれても守ることか → `apps/api-server`
   - 例: だれにどのメールを送るか。登録済みでも同じ応答を返す。形が正しくないメールアドレスを断る

`apps/web` のテストは、部品や関数を正しく作るためのものです。e2e と重なってもかまいませんが、e2e の代わりにはしません。作らないと決めた機能は、画面のメモにだけ書きます。

プロトタイプではまだ確かめられない仕様は、`test.fixme` で名前だけを書きます。実行するたびに、残りの数（3つのブラウザーの合計）が skipped と出ます。`apps/web` の画面は、同じテストがすべて通り、skipped が0になったら完成です。

## 置き場所

- `tests/<画面>.spec.ts`: 受け入れ基準。プロトタイプでも製品でも、同じものを動かします。
- `tests/<画面>-<観点>.spec.ts`: 受け入れ基準のうち、例の一覧など、数が多いもの。
- `tests/<画面>-screen.ts`: 画面の部品と操作、文言。
- `tests/prototype.ts`: 画面の開き方や、失敗の起こし方など、プロトタイプだけで違うもの。

## `apps/web` につなぐときにすること

- 登録済みのメールアドレスとパスワードを、実際に用意する。プロトタイプは区別しないので、登録済みのテストは必ず通っている。
- やり取りの失敗は、通信を止めて起こす。応答を遅らせて、「送信中…」の表示を確かめる。
- 送った回数は、API への送信で数える。
- 回数の制限（`specs/api/signup.tsp`）に当たらないように、API サーバーの設定で上限を大きくする。既定の上限は、API のテストで確かめる。
- ログイン中の状態は、URL ではなく、実際にログインして作る。
- `UNVERIFIED` を1つずつテストにする。
- `apps/web` か `apps/api-server` を変えたときにも、push の前にテストを動かす。
