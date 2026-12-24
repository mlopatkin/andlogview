"""
Git helpers shared by the hooks installer and the project kickoff script.
"""

import os
import subprocess
from pathlib import Path

# These would redirect git away from the requested repository, e.g. when called from a hook.
_LOCATION_VARS = ("GIT_DIR", "GIT_WORK_TREE", "GIT_COMMON_DIR", "GIT_INDEX_FILE")


class Git:
    """Git in the repository with the given root."""

    def __init__(self, root):
        self.root = Path(root).resolve()

    @classmethod
    def containing(cls, directory):
        """Finds the repository that the directory belongs to."""
        return cls(cls(directory)("rev-parse", "--show-toplevel"))

    def __call__(self, *args):
        """Runs a git command and returns its output."""
        env = {k: v for k, v in os.environ.items() if k not in _LOCATION_VARS}
        output = subprocess.check_output(["git", "-C", str(self.root), *args], env=env)
        return os.fsdecode(output).rstrip("\r\n")

    def config(self, name, *options):
        """Returns the effective value of the config option, or None if it isn't set."""
        try:
            return self("config", *options, "--get", name)
        except subprocess.CalledProcessError as e:
            if e.returncode == 1:
                return None
            raise

    def is_autocrlf_disabled(self):
        """Checks if core.autocrlf is explicitly set to false, at any level."""
        # "input" is a possible value too, so the option cannot be read as a boolean.
        value = self.config("core.autocrlf")
        return value is not None and value.lower() in ("false", "no", "off", "0")

    def list_files(self, *pathspecs):
        """
        Lists the files that aren't gitignored, whether they are committed already or not. The paths
        are relative to the root.
        """
        listing = self("ls-files", "-z", "--cached", "--others", "--exclude-standard", "--",
                       *pathspecs)
        # A tracked file may be deleted locally.
        return sorted({Path(n) for n in listing.split("\0") if n and (self.root / n).is_file()})
