#!/bin/sh
# main にあるマイグレーションが変わっていないかと、足したものが最後に並ぶかを検査する。
# 使い方: ./checks/migrations.sh <比べる元のコミット>
# 適用済みの DB には、変更も、途中に足したものも反映されない。テストは毎回空の DB に適用するので、気づけない。
# atlas.sum も一緒に作り直すと Atlas でも気づけないので、Git の履歴と比べる。
set -eu
export LC_ALL=C
cd "$(dirname "$0")/.."
folder=specs/database/migrations
status=0

report() {
  [ -n "$2" ] || return 0
  printf '%s\n%s\n\n' "$1" "$2" >&2
  status=1
}

changed=$(git -c core.quotePath=false diff --name-only --no-renames --diff-filter=a "$1...HEAD" -- "$folder/*.sql")
report 'main にあるマイグレーションは、変更も削除もできません。元に戻して、直すための新しいマイグレーションを足してください' "$changed"

added=$(git -c core.quotePath=false diff --name-only --no-renames --diff-filter=A "$1...HEAD" -- "$folder/*.sql")
found=$(printf '%s\n' "$added" | grep -vE "^($folder/[0-9]{14}_[a-z0-9_]+\.sql)?\$" || true)
report 'マイグレーションの名前は、mise run //specs/database:new <英小文字の名前> で付けてください' "$found"

# 分岐したあとに main へ入ったものとも比べる
existing=$(git -c core.quotePath=false ls-tree --name-only "$1" "$folder/")
last=$(printf '%s\n' "$existing" | grep '\.sql$' | sort | tail -n 1 || true)
found=$(printf '%s\n' "$added" | while IFS= read -r file; do
  [ -z "$file" ] || [ -z "$last" ] || [ "$(printf '%s\n%s\n' "$file" "$last" | sort | tail -n 1)" != "$last" ] ||
    printf '%s\n' "$file"
done)
report "main の最後のマイグレーション（$last）より前に並んでいます。新しい日時の名前に変えて、mise run //specs/database:hash を実行してください" "$found"

# Atlas は番号だけで適用済みかを決めるので、同じ番号の片方が適用されない
all=$(git -c core.quotePath=false ls-tree --name-only HEAD "$folder/")
found=$(printf '%s\n%s\n' "$existing" "$all" | sort -u | sed -nE "s#^$folder/([0-9]{14})_.*\.sql\$#\1#p" | uniq -d)
report '同じ番号のマイグレーションがあります。新しい日時の名前に変えて、mise run //specs/database:hash を実行してください' "$found"

exit "$status"
