# sample-project

## セットアップ

[mise](https://mise.jdx.dev/) が必要です。clone したら、最初に次を実行してください。

```sh
mise trust
mise install
```

`mise install` で Git フックも登録されます。コミットのたびに、ステージした差分に機密情報がないかを [betterleaks](https://github.com/betterleaks/betterleaks) が検査します。
