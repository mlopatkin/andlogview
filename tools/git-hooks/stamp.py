"""
Records of the files that were written somewhere, to tell the files that can be safely updated from
the ones that were changed since. Shared by the hooks installer and the project kickoff script.
"""

import hashlib
import os
import shutil
from pathlib import Path
from typing import NamedTuple


class Record(NamedTuple):
    """What the stamp file remembers about a written file."""

    sha256: str
    executable: bool


class Source(NamedTuple):
    """A file to write."""

    path: Path
    content: bytes  # As it gets written.
    record: Record


def is_executable(path):
    if os.name == "nt":
        # There is no executable bit, Git for Windows goes by the shebang.
        with open(path, "rb") as f:
            return f.read(2) == b"#!"
    return os.access(path, os.X_OK)


def make_record(content, executable):
    return Record(hashlib.sha256(content).hexdigest(), executable)


def matches(target, record):
    return (record is not None and target.is_file()
            and make_record(target.read_bytes(), is_executable(target)) == record)


def records_to_json(sources):
    return {name: source.record._asdict() for name, source in sorted(sources.items())}


def records_from_json(files, directory):
    """
    Parses the records of the files in the directory. Raises ValueError, KeyError, TypeError or
    AttributeError if they are malformed.
    """
    records = {name: Record(r["sha256"], r["executable"]) for name, r in files.items()}
    for name in records:
        # Files listed here may get deleted, so they must not point outside of the directory.
        # Only the parent is resolved: a file that is a symlink may point anywhere, as removing it
        # removes just the link.
        path = directory / name
        if path.name == ".." or not path.parent.resolve().is_relative_to(directory.resolve()):
            raise ValueError(f"unsafe path {name!r}")
    return records


def write_atomically(target, content, mode_source=None):
    """
    Writes the file so that it is never seen partially written or with the wrong permissions. A
    symlink at the target is replaced, not written through.
    """
    # The dot keeps a leftover from being run as a hook script.
    temp = target.with_name(f".{target.name}.tmp")
    temp.unlink(missing_ok=True)
    try:
        temp.write_bytes(content)
        if mode_source:
            shutil.copymode(mode_source, temp)
        temp.replace(target)
    finally:
        # Already gone if the replacement worked.
        temp.unlink(missing_ok=True)
