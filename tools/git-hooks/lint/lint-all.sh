#!/bin/sh

# Checks every non-binary file in the repository, except the gitignored ones.

# lint.py lives next to this script, wherever the two are copied to.
script_dir=$(dirname -- "$0")

# "python3" may be missing or be a non-working stub on Windows.
python=python3
"$python" -c '' >/dev/null 2>&1 || python=python

root=$(git rev-parse --show-toplevel) || exit 1

# List all non-empty text files in the working copy, regardless of the current dir.
git grep -z -e "" -I --name-only --untracked -- :/  | xargs -0 \
  "$python" "$script_dir/lint.py" --ignored-files-list "$root/.nolint" -- || exit 1
