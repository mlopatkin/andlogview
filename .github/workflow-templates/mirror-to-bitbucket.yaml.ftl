name: Mirror to Bitbucket

on:
  push:
    branches:
      - master
      - release/*
    tags:
      - '**'

  # The releasing workflow moves the "nightly" tag, but tags pushed with GITHUB_TOKEN do not trigger the push event above.
  # Mirror again when it finishes, even if it fails, because the tag may have been moved already.
  workflow_run:
    # Must match the name in releasing.yaml
    workflows:
      - "Run releasing action (snapshot or release)"
    types:
      - completed

  # Allows catching up manually, e.g. after re-enabling the mirroring.
  workflow_dispatch:

permissions:
  contents: read

# Simultaneous pushes to the mirror conflict with each other, so only allow one at a time.
# A newer run replaces the one already waiting in the queue. This is fine, because every run pushes all branches and tags,
# not only the ref that triggered it. Do not cancel in-progress runs to avoid interrupting the push.
concurrency:
  group: "mirror-to-bitbucket"
  cancel-in-progress: false

jobs:
  mirror-to-bitbucket:
    runs-on: ubuntu-latest
    # The switch: mirroring only runs if the repository variable BITBUCKET_MIRROR_ENABLED is set to "true".
    # See Settings -> Secrets and variables -> Actions -> Variables.
    if: vars.BITBUCKET_MIRROR_ENABLED == 'true'
    steps:
      - uses: actions/checkout@[=CHECKOUT_ACTION_VERSION]
      - name: setup git for bitbucket
        run: tools/bitbucket-mirror/setup-bitbucket.sh
        shell: bash
        env:
          BITBUCKET_SSH_PRIVATE_KEY: ${{ secrets.BITBUCKET_SSH_KEY }}
          BITBUCKET_HOST_FINGERPRINT: ${{ secrets.BITBUCKET_HOST_FINGERPRINT }}
      - name: clone origin as mirror and push to bitbucket
        run: tools/bitbucket-mirror/clone-and-push.sh
        shell: bash
        env:
          MIRROR_REPO_PATH: ${{ runner.temp }}/origin
      - name: cleanup config
        run: tools/bitbucket-mirror/cleanup.sh
        shell: bash
        if: ${{ always() }}
