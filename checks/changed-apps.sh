#!/bin/sh
# 変更したアプリの検査だけを動かすための、mise run に渡す引数を1行で出力する。検査が要らなければ、何も出力しない。
# 使い方: ./checks/changed-apps.sh [比べる元のコミット]。省くと、全アプリを対象にする。
# 迷うときは全アプリにする。アプリをまたぐ依存を作ったら、ここに足す。
set -eu
# 文字として壊れた名前があっても、macOS の cut が失敗しないようにする
export LC_ALL=C
cd "$(dirname "$0")/.."

# 検査のタスクを出力する。検査のないアプリでは何も出力せず、知らない名前なら失敗する
task() {
  case "$1" in
    api-server | e2e | web) echo "//apps/$1:check" ;;
    prototype) ;;
    *) return 1 ;;
  esac
}

# 引数のアプリ（web か apps/web）のタスクを、mise run の区切り（:::）でつなぐ
print_tasks() {
  tasks=
  for app in "$@"; do
    one=$(task "${app#apps/}")
    tasks="$tasks${one:+${tasks:+ ::: }$one}"
  done
  printf '%s\n' "$tasks"
}

# //...:check にすると、ルートの mise.toml に足し忘れたアプリを、何も言わずに飛ばす
all() {
  # 下で、登録した名前だけなのを確かめてから使うので、空白で分けてよい
  # shellcheck disable=SC2086
  print_tasks $folders
  exit 0
}

folders=$(git -c core.quotePath=false ls-tree -d --name-only HEAD apps/)
unknown=$(printf '%s\n' "$folders" | while IFS= read -r folder; do
  task "${folder#apps/}" > /dev/null || printf '%s\n' "$folder"
done)
if [ -n "$unknown" ]; then
  printf '%s\n%s\n' 'アプリを足したら、ルートの mise.toml の config_roots と、checks/changed-apps.sh の task に足してください' "$unknown" >&2
  exit 1
fi

[ $# -gt 0 ] || all
# 名前の変更は、元の場所の削除と、新しい場所の追加として扱う
changed=$(git -c core.quotePath=false diff --name-only --no-renames "$1...HEAD" --) || all
[ -n "$changed" ] || all

# アプリの外のファイルは、すべてのアプリに影響しうる。引用符などを含む名前は " で始まるので、ここに当たる
if printf '%s\n' "$changed" | grep -qvE '^apps/(api-server|e2e|prototype|web)/'; then
  all
fi

# 引数の中で直接呼ぶと、失敗しても止まらず、検査なしになる
apps=$(printf '%s\n' "$changed" | cut -d/ -f2 | sort -u) || all
[ -n "$apps" ] || all
# 名前は上の grep で確かめたので、空白で分けてよい
# shellcheck disable=SC2086
print_tasks $apps
