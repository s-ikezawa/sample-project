# api-server

Kotlin と Ktor の API サーバーです。

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。このフォルダで次を実行してください。

```sh
mise trust
mise install
```

## タスク

| 操作 | このフォルダから | リポジトリのルートから |
|---|---|---|
| 起動 | `mise run dev` | `mise run //apps/api-server:dev` |
| ビルド、テスト、lint | `mise run build` | `mise run //apps/api-server:build` |
| テストだけ | `mise run test` | `mise run //apps/api-server:test` |
| lint | `mise run lint` | `mise run //apps/api-server:lint` |
| 重複の検査だけ | `mise run duplicates` | `mise run //apps/api-server:duplicates` |
| 整形 | `mise run format` | `mise run //apps/api-server:format` |
| 整形の検査 | `mise run format-check` | `mise run //apps/api-server:format-check` |

起動したら、`curl http://127.0.0.1:8080/health` で `OK` が返ります。

コミットのときに、変更した Kotlin のファイルが整形されているかを [ktlint](https://github.com/ktlint/ktlint) が検査します。止まったら「整形」を実行してください。コメントや KDoc の指摘は自動では直らないので、手で直します。

## コードの書き方

- 公開のクラス、関数、プロパティには KDoc が必須です。仕様書を生成するために使います。
- コンストラクターの説明は、クラスの KDoc に書きます。公開のプロパティは `@property`、private のプロパティとただの引数は `@param` です。
- `@property` か `@param` を1つでも書いたら、型引数も含めてすべて書きます。
- `src` の中に、KDoc 以外のコメントは書けません。
- 引数は1つでも名前付きで渡します。Java の関数など、名前を付けられない呼び出しは除きます。
- 複雑度などの上限は `config/detekt/detekt.yml` にあります。当たったときの直し方は `config/how-to-fix-lint.txt` にあります。
- 同じようなコードが2か所以上にあると、コミットが止まります。
