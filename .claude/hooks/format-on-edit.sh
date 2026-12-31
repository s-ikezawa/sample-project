#!/bin/sh
# Claude Code がコードを編集した直後に、アプリの format-files で整形する（.claude/settings.json の PostToolUse）。
# 自動で直せない指摘は、終了コード 2 と標準エラー出力で Claude に返す。
file=$(jq -r '.tool_input.file_path // empty') || {
  echo "フックの入力を jq で読めませんでした" >&2
  exit 2
}

case "$file" in
  *.kt | *.kts | *.ts | *.tsx) ;;
  *) exit 0 ;;
esac
[ -f "$file" ] || exit 0

# セッションの途中で worktree に入ると CLAUDE_PROJECT_DIR は元のフォルダのままなので、ファイルの場所から求める
repository() { git -C "$1" rev-parse --path-format=absolute --git-common-dir 2>/dev/null; }
directory=$(dirname "$file")
[ "$(repository "$directory")" = "$(repository "$CLAUDE_PROJECT_DIR")" ] || exit 0
path=$(git -C "$directory" rev-parse --show-prefix)$(basename "$file")
root=$(git -C "$directory" rev-parse --show-toplevel)

case "$path" in
  # プロトタイプは整形しない
  specs/prototype/*) exit 0 ;;
  apps/*/* | specs/*/*) ;;
  *) exit 0 ;;
esac
inside=${path#*/*/}
cd "$root/${path%"/$inside"}" || exit 2

output=$(mise run --quiet format-files "$inside" 2>&1) && exit 0
findings=$(printf '%s\n' "$output" | grep -E '\.(kts?|tsx?):[0-9]+:[0-9]+:' | sort -u)
printf '%s\n' "${findings:-$output}" >&2
exit 2
