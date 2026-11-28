# ArabTerm first-run. Sourced from ~/.bashrc (bash, interactive shells only).
[ -n "$PS1" ] || return 0
alias menu='sh "$HOME/arabterm/menu.sh"'
PS1='\[\e[1;32m\]arabterm\[\e[0m\]:\[\e[32m\]\w\[\e[0m\] \$ '
export USE_BUILTIN_RIPGREP=0
READY="$HOME/.arabterm_ready"
[ -f "$READY" ] && return 0

arabterm_setup() {
  echo "== ArabTerm: first-time setup (needs internet, a few minutes) =="
  echo "   Ctrl+C to skip. It will ask again next time you open the app."
  export DEBIAN_FRONTEND=noninteractive
  pkg update -y || return 1
  yes | pkg upgrade -y || return 1
  pkg install -y nodejs git python curl wget nano openssh ripgrep zip unzip || return 1
  npm install -g @anthropic-ai/claude-code || echo "!! Claude Code install failed. Retry: menu -> 6 -> 2"
  command -v node >/dev/null 2>&1 && touch "$READY"
  echo "== Done. Type: menu   (storage access: termux-setup-storage) =="
}
arabterm_setup
unset -f arabterm_setup
