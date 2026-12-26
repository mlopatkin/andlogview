<#import "gradle.ftlh" as gradle>
<#import "releases.ftlh" as releases>
name: Run releasing action (snapshot or release)
on:
  push:
    branches:
      - master
      - release/*
    tags-ignore:
      - "*-snapshot"
    paths-ignore:
      - 'docs/site/**'

env:
  PYTHON_BINARY: python3
jobs:
  <@releases.releasePipeline "snapshot" "nightly">
    # Only build snapshots on master
    if: github.ref == 'refs/heads/master'
  </@releases.releasePipeline>

  <@releases.releasePipeline "tag" "${{ github.ref_name }}">
    # Only build releases out of tags
    if: github.ref_type == 'tag' && !endsWith(github.ref, 'nightly')
  </@releases.releasePipeline>
