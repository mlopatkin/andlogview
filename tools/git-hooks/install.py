#!/usr/bin/env python3

# A one-per-checkout installer for the git hooks.
# Git doesn't allow the repository to define its own hooks, so every checkout must be configured manually.
#
# A hook consists of the script named after it and of the files in its ".d" directory.
# A "HOOKS_SOURCE_DIR=..." line in any of these is pointed at the directory of this installer.
#
# What gets installed is recorded in a stamp file in the hooks directory. Files that still match
# their record are updated or removed without --force, other existing files are left alone.
#
# Warns if core.autocrlf isn't false, as the hooks need LF line endings.
#
# With --verify nothing is changed, the installed hooks are only checked to be up to date.

import argparse
import io
import json
import os
import re
import shlex
import subprocess
import sys
from pathlib import Path

from git import Git
from stamp import (
    Source,
    is_executable,
    make_record,
    matches,
    records_from_json,
    records_to_json,
    write_atomically,
)

SCRIPT_DIR = Path(__file__).resolve().parent
HOOKS = ("pre-commit",)
STAMP_NAME = "install-stamp.json"


def die(message):
    sys.exit(f"error: {message}")


def find_hooks_dir(git):
    """Returns the hooks directory of the repository, failing if it isn't local to it."""

    def rev_parse(*args):
        return Path(git("rev-parse", "--path-format=absolute", *args))

    # Asking git handles worktrees (which share the main repository's hooks) and core.hooksPath.
    hooks_dir = rev_parse("--git-path", "hooks")
    # core.hooksPath may point anywhere, e.g. to a directory shared by all repositories. The hooks
    # of this repository must not end up there. The common git directory is outside of the root
    # in worktrees.
    local_dirs = (git.root, rev_parse("--git-common-dir"))
    if not any(hooks_dir.resolve().is_relative_to(d.resolve()) for d in local_dirs):
        die(f"the hooks directory {hooks_dir} is outside of the repository, check where it is set: "
            "git config --show-origin core.hooksPath")
    return hooks_dir


def set_hooks_source_dir(content, hooks_source_dir):
    """Returns the content of a hook file with the HOOKS_SOURCE_DIR line, if any, set to the path."""
    line = os.fsencode(f"HOOKS_SOURCE_DIR={shlex.quote(hooks_source_dir)}")
    # A function as the replacement keeps backslashes in the path as they are.
    return re.sub(rb"(?m)^HOOKS_SOURCE_DIR=[^\r\n]*", lambda _: line, content)


def files_of(git, hook):
    """Lists the files of the hook, as paths relative to the hooks directory."""
    yield Path(hook)
    hook_d = Path(f"{hook}.d")
    script_dir = SCRIPT_DIR.relative_to(git.root)
    for file in git.list_files((script_dir / hook_d).as_posix()):
        name = file.relative_to(script_dir)
        # The hook script doesn't look into subdirectories.
        if name.parent == hook_d:
            yield name


def collect_sources(git, hooks_source_dir):
    """Returns the files to install, keyed by their paths relative to the hooks directory."""
    sources = {}
    for hook in HOOKS:
        main_script = SCRIPT_DIR / hook
        if not main_script.is_file():
            die(f"no hook to install at {main_script}")
        # Git ignores a hook that isn't executable.
        if not is_executable(main_script):
            die(f"{main_script} is not executable")

        for name in files_of(git, hook):
            path = SCRIPT_DIR / name
            content = set_hooks_source_dir(path.read_bytes(), hooks_source_dir)
            record = make_record(content, is_executable(path))
            sources[name.as_posix()] = Source(path, content, record)
    return sources


def read_stamp(hooks_dir):
    """Returns the records of the installed files, keyed like the sources."""
    stamp = hooks_dir / STAMP_NAME
    if not os.path.lexists(stamp):
        return {}
    try:
        return records_from_json(json.loads(stamp.read_bytes())["files"], hooks_dir)
    except (ValueError, KeyError, TypeError, AttributeError) as e:
        raise ValueError(f"cannot read {stamp}: {e}") from e


def write_stamp(hooks_dir, sources):
    content = json.dumps({"files": records_to_json(sources)}, indent=2) + "\n"
    write_atomically(hooks_dir / STAMP_NAME, content.encode())


def check_install(hooks_dir, sources, stamp):
    """Returns the descriptions of what installing would destroy."""
    conflicts = []
    for hook in HOOKS:
        target_d = hooks_dir / f"{hook}.d"
        if os.path.lexists(target_d) and not target_d.is_dir():
            conflicts.append(f"{target_d} already exists")

    for name in sorted(sources.keys() | stamp.keys()):
        target = hooks_dir / name
        if target.is_dir() and not target.is_symlink():
            die(f"{target} is a directory")
        if not os.path.lexists(target):
            continue
        if name in sources and matches(target, sources[name].record):
            continue
        if matches(target, stamp.get(name)):
            continue
        reason = "was modified after installation" if name in stamp else "already exists"
        conflicts.append(f"{target} {reason}")
    return conflicts


def verify_install(hooks_dir, sources, stamp):
    """
    Returns the descriptions of how the installed files differ from what installing would produce.
    Files that were never installed don't matter.
    """
    problems = []
    for name, source in sources.items():
        target = hooks_dir / name
        if not target.is_file():
            problems.append(f"{target} is missing")
        elif target.read_bytes() != source.content:
            problems.append(f"{target} differs from {source.path}")
        elif is_executable(target) != source.record.executable:
            problems.append(f"{target} and {source.path} differ in being executable")
    for name in sorted(stamp.keys() - sources.keys()):
        if os.path.lexists(hooks_dir / name):
            problems.append(f"{hooks_dir / name} is left over from an earlier installation")
    return problems


def install(hooks_dir, sources, stamp):
    for name in sorted(stamp.keys() - sources.keys()):
        target = hooks_dir / name
        if os.path.lexists(target):
            target.unlink()
            print(f"Removed {target}", flush=True)

    for hook in HOOKS:
        target_d = hooks_dir / f"{hook}.d"
        if not target_d.is_dir():
            if os.path.lexists(target_d):
                target_d.unlink()
            target_d.mkdir(parents=True)

    for name, source in sources.items():
        target = hooks_dir / name
        if not source.record.executable:
            print(f"warning: {name} is not executable, the hook will not run it", file=sys.stderr)
        if matches(target, source.record):
            print(f"Already installed: {target}", flush=True)
            continue
        write_atomically(target, source.content, source.path)
        print(f"Installed {target}", flush=True)

    # Last, so that an interrupted installation can be run again.
    write_stamp(hooks_dir, sources)


def main():
    parser = argparse.ArgumentParser(description="Installs the git hooks into this checkout.")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("-f", "--force", action="store_true",
                      help="overwrite the existing files")
    mode.add_argument("--verify", action="store_true",
                      help="only check that the installed hooks are up to date")
    args = parser.parse_args()

    # A file name that the console encoding lacks mustn't crash the installation halfway.
    if isinstance(sys.stdout, io.TextIOWrapper):
        sys.stdout.reconfigure(errors="backslashreplace")

    # Target the repository containing this script, not the one we're called from.
    git = Git.containing(SCRIPT_DIR)
    hooks_dir = find_hooks_dir(git)
    hooks_source_dir = SCRIPT_DIR.relative_to(git.root).as_posix()

    sources = collect_sources(git, hooks_source_dir)
    try:
        stamp = read_stamp(hooks_dir)
    except ValueError as e:
        if not args.force:
            die(f"{e}, use --force to discard it")
        print(f"warning: {e}, discarding it", file=sys.stderr)
        stamp = {}

    if args.verify:
        problems = verify_install(hooks_dir, sources, stamp)
        if problems:
            for problem in problems:
                print(problem, file=sys.stderr)
            python = "python" if os.name == "nt" else "python3"
            installer = shlex.quote(f"{hooks_source_dir}/{Path(__file__).name}")
            die(f"the installed hooks are out of date, run: {python} {installer}")
        return

    # Check everything before touching anything, to not leave a partial installation behind.
    conflicts = check_install(hooks_dir, sources, stamp)
    if conflicts and not args.force:
        for conflict in conflicts:
            print(conflict, file=sys.stderr)
        die("nothing was installed, use --force to overwrite")

    install(hooks_dir, sources, stamp)

    if not git.is_autocrlf_disabled():
        print("warning: core.autocrlf is not false, commits will be rejected. "
              "Run: git config core.autocrlf false", file=sys.stderr)


if __name__ == "__main__":
    try:
        main()
    except (OSError, subprocess.CalledProcessError) as e:
        die(e)
