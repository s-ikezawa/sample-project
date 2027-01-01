#!/bin/sh
# ほかの検査を外せるファイルや書き方がないかを検査する。
# mise や Gradle の設定で差し替えられないように、Git とシェルだけで動かす。
set -eu
# 文字として壊れたバイトがあっても、その行を読み飛ばさない
export LC_ALL=C
# 設定されていると、cd が移動先を出力する
unset CDPATH
cd "$(dirname "$0")/.."
status=0

report() {
  [ -n "$2" ] || return 0
  printf '%s\n%s\n\n' "$1" "$2" >&2
  status=1
}

# git の失敗を見落とさないように、結果は必ず変数に入れてから使う（引数の中で呼ぶと set -e が効かない）
files() {
  git -c core.quotePath=false ls-files "$@"
}

# 見つからないとき（終了コード 1）だけを合格にする。検索そのものの失敗は、合格にしない
search() {
  code=0
  git -c core.quotePath=false -c submodule.recurse=false grep --untracked -n "$@" -- 'apps/*.kt' 'apps/*.ts' 'apps/*.tsx' 'specs/*.ts' || code=$?
  [ "${code}" -le 1 ] || return "${code}"
}

set -- .
while IFS= read -r pattern || [ -n "$pattern" ]; do
  case "$pattern" in
    '' | '#'*) ;;
    *) set -- "$@" ":(exclude,glob)$pattern" ;;
  esac
done < checks/allowed-files.txt

found=$(files --cached --others --exclude-standard -- "$@")
report '置いてよいファイルの一覧（checks/allowed-files.txt）にありません。要らないファイルなら消し、必要なら一覧に足してよいかを人に確認してください。自分が作っていないファイルは、消さずに確認してください' "$found"

found=$(files --cached --ignored --exclude-per-directory=.gitignore)
report '.gitignore の対象なのに Git に登録されています。検査のツールが読み飛ばすので、登録を外すか、置き場所を変えてください' "$found"

entries=$(files --stage)
found=$(printf '%s\n' "$entries" | grep -E '^1[26]0000 ' || true)
report 'シンボリックリンクとサブモジュールは置けません。検査のツールが読み飛ばします' "$found"

# ツールは、隠しフォルダや test という名前のフォルダなどを、名前だけで検査の対象から外す
kotlin=$(files --cached --others --exclude-standard -- '*.kt')
found=$(printf '%s\n' "$kotlin" |
  grep -vE '^apps/[^/]+/(ktlint-rules/)?src/(main|test)/kotlin/([a-z][a-z0-9]*/)*[A-Z][A-Za-z0-9]*\.kt$' || true)
report 'Kotlin のフォルダ名は英小文字と数字、ファイル名は大文字で始まる英数字にしてください' "$found"

found=$(printf '%s\n' "$kotlin" | grep -E '/src/main/kotlin/(.*/)?((test|spec)s?/|[^/]*Tests?\.kt$)' || true)
report 'src/main では、test・tests・spec・specs というフォルダ名と、Test・Tests で終わるファイル名は使えません。検査が一部外れます' "$found"

found=$(printf '%s\n' "$kotlin" | grep -iE '/src/main/kotlin/adapter/http/api/' || true)
report 'adapter/http/api は、API の仕様から自動で作るコードの場所です。ミューテーションテストの対象にならないので、手で書くコードは adapter/http など、ほかの場所に置いてください' "$found"

typescript=$(files --cached --others --exclude-standard -- 'apps/*/src/*.ts' 'apps/*/src/*.tsx')
found=$(printf '%s\n' "$typescript" |
  grep -vE '^(apps/[^/]+/src/([a-z][a-z0-9-]*/)*[A-Za-z][A-Za-z0-9-]*(\.test|\.d)?\.tsx?)?$' || true)
report 'TypeScript のフォルダ名は英小文字で始め、英小文字と数字とハイフンだけに、ファイル名は英数字とハイフンだけにしてください。検査のツールが読み飛ばすことがあります' "$found"

# a.ts と a.tsx のように並ぶと、型の検査は片方だけを読む
found=$(printf '%s\n' "$typescript" | sed -E 's/(\.d)?\.tsx?$//' | sort | uniq -d)
report '拡張子だけが違う同じ名前のファイルは置けません。型の検査が片方を読み飛ばします' "$found"

# UTF-8 の仕様で正しいバイトの並び。1〜2バイト、3バイト、4バイトの文字の順
utf8='[\x00-\x7f]|[\xc2-\xdf][\x80-\xbf]'
utf8="$utf8"'|\xe0[\xa0-\xbf][\x80-\xbf]|[\xe1-\xec\xee\xef][\x80-\xbf]{2}|\xed[\x80-\x9f][\x80-\xbf]'
utf8="$utf8"'|\xf0[\x90-\xbf][\x80-\xbf]{2}|[\xf1-\xf3][\x80-\xbf]{3}|\xf4[\x80-\x8f][\x80-\xbf]{2}'
found=$(search -lvP "^($utf8)*+\$")
report 'UTF-8 として読めません。検査のツールが読み飛ばします' "$found"

found=$(search -wE 'Suppress|SuppressWarnings')
report '検査を黙らせる書き方は使えません。抑制せずにコードを直してください' "$found"

found=$(search -iE '(oxlint|eslint)-(disable|enable)|(oxfmt|prettier)-ignore|stryker (disable|restore)')
report '検査を黙らせる書き方は使えません。抑制せずにコードを直してください' "$found"

found=$(search -iE 'jscpd:ignore')
report '重複の検査を外す指示は書けません。重複を1か所にまとめてください' "$found"

code=0
found=$(git -c core.quotePath=false grep --untracked -n -iE 'squawk-ignore' -- 'specs/*.sql') || code=$?
[ "$code" -le 1 ] || exit "$code"
report 'マイグレーションの検査を黙らせる書き方は使えません。書き方を直し、どうしても必要なら、.squawk.toml の excluded_paths に足してよいかを人に確認してください' "$found"

code=0
found=$(git -c core.quotePath=false grep --untracked -n -E '#[[:space:]]*(suppress|//|/\*)|(prettier|format)-ignore' -- 'specs/*.tsp') || code=$?
[ "$code" -le 1 ] || exit "$code"
report 'API の仕様の検査を黙らせる書き方は使えません。抑制せずに仕様を直してください' "$found"

# checkpoint などの指示があると、適用済みの DB では飛ばされ、空の DB で動くテストでは気づけない
code=0
matches=$(git -c core.quotePath=false grep --untracked -n -i 'atlas:' -- 'specs/*.sql') || code=$?
[ "$code" -le 1 ] || exit "$code"
found=$(printf '%s\n' "$matches" | grep -vE '^([^:]+:[0-9]+:-- atlas:txmode none)?$' || true)
report 'マイグレーションに書ける Atlas の指示は「-- atlas:txmode none」だけです' "$found"

matches=$(search -w 'AssertionMode')
found=$(printf '%s\n' "$matches" | grep -v '/src/test/kotlin/io/kotest/provided/ProjectConfig\.kt:' || true)
report '何も確かめないテストを許す設定は書けません。テストで期待する結果を確かめてください' "$found"

runs_as_test() {
  case "$1" in
    *Test.kt) grep -qF 'FunSpec({' "$1" && ! grep -qE '^[a-z ]*abstract [a-z ]*class' "$1" ;;
    *) ! grep -qF 'FunSpec(' "$1" ;;
  esac
}
found=$(printf '%s\n' "$kotlin" | grep -E '^apps/[^/]+/src/test/kotlin/' | while IFS= read -r file; do
  [ ! -f "$file" ] || runs_as_test "$file" || printf '%s\n' "$file"
done)
report 'テストは、名前が Test で終わるファイルに、abstract でないクラスで FunSpec({ … }) の形で書いてください。ほかの形は、動かないまま合格することがあります' "$found"

matches=$(search -E "from ['\"]vitest")
found=$(printf '%s\n' "$matches" | grep '/src/' | grep -vE '^[^:]+\.test\.tsx?:' || true)
report 'Vitest は、名前が .test.ts か .test.tsx で終わるファイルだけで使えます。ほかの名前のファイルに書いたテストは動きません' "$found"

# ミューテーションテストは、部品（.tsx）とテストのファイルに書いた処理を調べない
matches=$(search -E "['\"][./][^'\"]*\.tsx['\"]")
found=$(printf '%s\n' "$matches" | grep -E '^[^:]+/src/[^:]+\.ts:' || true)
report '.ts から .tsx は読み込めません。部品でない処理は .ts に移し、部品は .test.tsx で確かめてください' "$found"

found=$(search -E "['\"][./][^'\"]*\.test\.tsx?['\"]")
report 'テストのファイルは、ほかのファイルから読み込めません。製品の処理は、テストでないファイルに書いてください' "$found"

# .js と書いても .tsx が読み込まれる。Oxlint の import/extensions は、.js と、import() での省略を止めない
matches=$(search -E "(from|import) *\(? *['\"]\.[^'\"]*['\"]")
found=$(printf '%s\n' "$matches" | grep -vE "['\"]\.[^'\"]*\.(tsx?|css|json|svg|png)(\?[^'\"]*)?['\"]" || true)
report '読み込むファイルの拡張子は、.ts や .tsx のように、実際のファイルのとおりに書いてください' "$found"

# apps/web/src/features/order/… なら apps/web/src/features/order。app の中は1つの範囲とみなす
area() {
  printf '%s\n' "$1" | sed -E 's#^(.*/src/(app|(features|shared)/[^/]+))/.*$#\1#'
}

# 画面の全体は main.tsx だけが使うので、同じ app の中でも外から使うとみなす
used_from_outside() {
  case "$1" in
    */src/app/main.tsx) return 0 ;;
  esac
  [ "$(area "$1")" != "$(area "$2")" ]
}

# 部品はミューテーションテストの対象でないので、テストがなくても気づけない
matches=$(search -oE "['\"]\.[^'\"]*\.tsx['\"]")
found=$(printf '%s\n' "$matches" | grep -vE '^[^:]+\.test\.tsx:' | tr -d "'\"" | while IFS=: read -r file _ source; do
  [ -f "$(dirname "$file")/$source" ] || continue
  component=$(cd "$(dirname "$file")/$(dirname "$source")" && pwd)/$(basename "$source")
  component=${component#"$PWD/"}
  if used_from_outside "$file" "$component" && [ ! -f "${component%.tsx}.test.tsx" ]; then
    printf '%s\n' "$component"
  fi
done | sort -u)
report 'フォルダの外か main.tsx から使う部品には、隣に同じ名前の .test.tsx が必要です。中だけで使う部品は、それを使う部品のテストで確かめてください' "$found"

# 試す値の決め方は vitest.unit.setup.ts でそろえる。変えると、毎回違う値を試したり、試す数が減ったりする
matches=$(search -E "['\"]fast-check['\"]")
found=$(printf '%s\n' "$matches" | grep '/src/' | grep -vE '^[^:]+\.test\.ts:' || true)
report 'fast-check は .test.ts だけで使えます。ほかのファイルでは seed が固定されません' "$found"

matches=$(search --all-match -wE -e 'configureGlobal|numRuns|seed|[a-zA-Z]+AfterTimeLimit' -e 'fast-check')
found=$(printf '%s\n' "$matches" | grep -E '^[^:]+\.test\.ts:' | grep -wE 'configureGlobal|numRuns|seed|[a-zA-Z]+AfterTimeLimit' || true)
report 'fast-check が試す値の決め方は、テストの中で変えられません' "$found"

exit "$status"
