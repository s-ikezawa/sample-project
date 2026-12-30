#!/bin/sh
# Claude Code が作業を終えるときに、hk.pkl の check を動かす（.claude/settings.json の Stop）。
# 検査の失敗は hk が JSON で Claude に返す。hk 自体が動かないときは、終了コード 2 で返す。
input=$(cat)

# セッションの途中で worktree に入ると CLAUDE_PROJECT_DIR は元のフォルダのままなので、今のフォルダから求める
repository() { git -C "$1" rev-parse --path-format=absolute --git-common-dir 2>/dev/null; }
root=$CLAUDE_PROJECT_DIR
if [ "$(repository .)" = "$(repository "$root")" ]; then
  root=$(git rev-parse --show-toplevel)
fi
cd "$root" || exit 2

printf '%s' "$input" | mise exec -- hk agent stop-hook --target claude-code --timeout 170 && exit 0

# 直せないまま差し戻しを繰り返さないように、2回目は止めない
case "$(printf '%s' "$input" | jq -r '.stop_hook_active')" in
  true) exit 0 ;;
esac
echo "作業の終わりの検査を動かせませんでした" >&2
exit 2
