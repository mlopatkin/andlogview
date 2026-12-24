#!/bin/sh

# Checks that the checkout is configured properly:
# - core.autocrlf is false, as converting line endings breaks the hooks and the linter;
# - the installed hooks are up to date.
# HOOKS_SOURCE_DIR is set by the pre-commit script.

status=0

# "input" is a possible value too, so the option cannot be read as a boolean.
case "$(git config --get core.autocrlf | tr '[:upper:]' '[:lower:]')" in
    false|no|off|0) ;;
    *)
        echo "core.autocrlf must be false, run: git config core.autocrlf false" >&2
        status=1
        ;;
esac

# "python3" may be missing or be a non-working stub on Windows.
python=python3
"$python" -c '' >/dev/null 2>&1 || python=python
"$python" "${HOOKS_SOURCE_DIR:?}/install.py" --verify || status=1

exit "$status"
