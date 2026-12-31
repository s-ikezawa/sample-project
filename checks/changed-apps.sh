#!/bin/sh
# 変更したフォルダの検査だけを動かすための、mise run に渡す引数を1行で出力する。検査が要らなければ、何も出力しない。
# 使い方: ./checks/changed-apps.sh [比べる元のコミット]。省くと、すべてを対象にする。
# 迷うときはすべてにする。フォルダをまたぐ依存を作ったら、affected に足す。
set -eu
# 文字として壊れた名前があっても、macOS の cut が失敗しないようにする
export LC_ALL=C
cd "$(dirname "$0")/.."

# 検査のタスクを出力する。検査のないフォルダでは何も出力せず、知らない名前なら失敗する
task() {
  case "$1" in
    apps/api-server | apps/web | specs/api | specs/database | specs/e2e) echo "//$1:check" ;;
    specs/prototype) ;;
    *) return 1 ;;
  esac
}

# 変えたフォルダと、それを使っているフォルダを出力する
affected() {
  echo "$1"
  case "$1" in
    specs/api) printf '%s\n' apps/api-server apps/web ;;
    specs/database) echo apps/api-server ;;
  esac
}

# フォルダのタスクを、mise run の区切り（:::）でつなぐ
print_tasks() {
  tasks=
  for folder in "$@"; do
    one=$(task "$folder")
    tasks="$tasks${one:+${tasks:+ ::: }$one}"
  done
  printf '%s\n' "$tasks"
}

# //...:check にすると、ルートの mise.toml に足し忘れたフォルダを、何も言わずに飛ばす
all() {
  # 下で、登録した名前だけなのを確かめてから使うので、空白で分けてよい
  # shellcheck disable=SC2086
  print_tasks $folders
  exit 0
}

folders=$(git -c core.quotePath=false ls-tree -d --name-only HEAD apps/ specs/)
unknown=$(printf '%s\n' "$folders" | while IFS= read -r folder; do
  task "$folder" > /dev/null || printf '%s\n' "$folder"
done)
if [ -n "$unknown" ]; then
  printf '%s\n%s\n' 'apps か specs にフォルダを足したら、ルートの mise.toml の config_roots と、checks/changed-apps.sh の task に足してください' "$unknown" >&2
  exit 1
fi

[ $# -gt 0 ] || all
# 名前の変更は、元の場所の削除と、新しい場所の追加として扱う
changed=$(git -c core.quotePath=false diff --name-only --no-renames "$1...HEAD" --) || all
[ -n "$changed" ] || all

# ほかの場所のファイルは、すべてに影響しうる。引用符などを含む名前は " で始まるので、ここに当たる
if printf '%s\n' "$changed" | grep -qvE '^(apps/(api-server|web)|specs/(api|database|e2e|prototype))/'; then
  all
fi

# 引数の中で直接呼ぶと、失敗しても止まらず、検査なしになる
changed=$(printf '%s\n' "$changed" | cut -d/ -f1,2 | sort -u) || all
[ -n "$changed" ] || all
# 名前は上の grep で確かめたので、空白で分けてよい
# shellcheck disable=SC2086
targets=$(for folder in $changed; do affected "$folder"; done | sort -u) || all
[ -n "$targets" ] || all
# shellcheck disable=SC2086
print_tasks $targets
