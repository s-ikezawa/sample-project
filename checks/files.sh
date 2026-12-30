#!/bin/sh
# ほかの検査を外せるファイルや書き方がないかを検査する。
# mise や Gradle の設定で差し替えられないように、Git とシェルだけで動かす。
set -eu
cd "$(dirname "$0")/.."
status=0

report() {
  [ -n "$2" ] || return 0
  printf '%s\n%s\n\n' "$1" "$2" >&2
  status=1
}

# 見つからないとき（終了コード 1）だけを合格にする。検索そのものの失敗は、合格にしない
search() {
  code=0
  git -c core.quotePath=false grep --untracked -nE "$@" -- 'apps/*.kt' || code=$?
  [ "$code" -le 1 ] || echo "検索に失敗しました（終了コード $code）"
}

set -- .
while IFS= read -r pattern; do
  case "$pattern" in
    '' | '#'*) ;;
    *) set -- "$@" ":(exclude,glob)$pattern" ;;
  esac
done < checks/allowed-files.txt

report '置いてよいファイルの一覧（checks/allowed-files.txt）にありません。必要なファイルなら、一覧に足してよいかを人に確認してください' \
  "$(git -c core.quotePath=false ls-files --cached --others --exclude-standard -- "$@")"

report '.gitignore の対象なのに Git に登録されています。検査のツールが読み飛ばすので、登録を外すか、置き場所を変えてください' \
  "$(git -c core.quotePath=false ls-files --cached --ignored --exclude-standard)"

report 'シンボリックリンクは置けません。検査のツールが読み飛ばします' \
  "$(git -c core.quotePath=false ls-files --stage | grep '^120000' || true)"

report '検査を黙らせる書き方は使えません。抑制せずにコードを直してください' \
  "$(search -w 'Suppress|SuppressWarnings')"

report '重複の検査を外す指示は書けません。重複を1か所にまとめてください' \
  "$(search -i 'jscpd:ignore')"

exit "$status"
