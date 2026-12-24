#!/bin/sh

# Runs lint.py on the staged content of the staged text files, exported into a temporary directory.
# Git runs hooks from the root of the working tree.
# HOOKS_SOURCE_DIR is set by the pre-commit script.

# "python3" may be missing or be a non-working stub on Windows.
python=python3
"$python" -c '' >/dev/null 2>&1 || python=python

lint_py=$PWD/${HOOKS_SOURCE_DIR:?}/lint/lint.py

# Without the template mktemp may ignore TMPDIR on macOS.
tmp=$(mktemp -d "${TMPDIR:-/tmp}/lint.XXXXXX") || exit 1
trap 'rm -rf -- "$tmp"' EXIT
trap 'exit 1' HUP INT TERM
mkdir "$tmp/staged" || exit 1

# git grep -I narrows the staged files down to the non-binary ones. Without the check for "$#" it
# would list the whole repository when nothing is staged.
# checkout-index converts line endings according to .gitattributes, like a checkout does. However, it
# prefers .gitattributes of the working copy to the staged ones.
git diff --cached --diff-filter=ACMR --name-only -z |
    xargs -0 sh -c '[ "$#" -eq 0 ] || git --literal-pathspecs grep --cached -I -z --name-only -e "" -- "$@" || true' sh |
    tee "$tmp/files" |
    git checkout-index -z --stdin --prefix="$tmp/staged/" || exit 1

# The staged .nolint applies even if this commit doesn't change it. It may be exported already, hence -f.
if git ls-files --error-unmatch .nolint >/dev/null 2>&1; then
    git checkout-index -f --prefix="$tmp/staged/" .nolint || exit 1
fi

# Running from the export makes the reported paths relative to the repository root.
(cd "$tmp/staged" && xargs -0 "$python" "$lint_py" --ignored-files-list .nolint -- <"$tmp/files") && exit

unstaged=$(xargs -0 git -c core.quotePath=false --literal-pathspecs diff --name-only -- .nolint <"$tmp/files")
if [ -n "$unstaged" ]; then
    echo "Only the staged content is checked, but these files have unstaged changes too:" >&2
    echo "$unstaged" >&2
fi
exit 1
