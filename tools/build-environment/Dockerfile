# When changing the version here, update the JDK version in .github/versions.properties.
# This is the version to bundle with Linux distribution, and it is good to have it consistent across platforms.
FROM eclipse-temurin:25.0.5.1_2-jdk@sha256:eb239215d8ac266fa3bee3a79b24274dcfb53ce7e762d24d2147685435b1aaec

ENV JDK25=/opt/java/openjdk
ENV JDK17=/opt/java/openjdk17

# Ensure reproducible DEB builds, 1980-01-31T23:00:00Z, something close to what Gradle uses as a default timestamp
ENV SOURCE_DATE_EPOCH=318207600

COPY --from=eclipse-temurin:17.0.21.1_2-jdk@sha256:0a05b81b23c4695bbf6bfcd057feb642db27709891e77b97eedfd564800b4ffe /opt/java/openjdk $JDK17

LABEL org.opencontainers.image.authors="Mikhail Lopatkin <me@mlopatkin.name>"
LABEL org.opencontainers.image.source="https://github.com/mlopatkin/andlogview"

# Install required tooling:
# - fakeroot - to build DEB packages
# - git - to update nightly tag and mirror to bitbucket
# - python3 - to run lint checks
# - rpm - to build RPM packages
# - wget - to install GH (removed afterwards)
# - gh (from GitHub repo) - to manage releases
# - unzip - for Gradle GH action
# The safe.directory is to prevent Git warnings when running in the github action environment.
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
      fakeroot \
      git \
      python3 \
      rpm \
      wget \
    && \
    mkdir -p -m 755 /etc/apt/keyrings && \
    wget -nv -O/etc/apt/keyrings/githubcli-archive-keyring.gpg https://cli.github.com/packages/githubcli-archive-keyring.gpg && \
    chmod go+r /etc/apt/keyrings/githubcli-archive-keyring.gpg && \
    echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/githubcli-archive-keyring.gpg] https://cli.github.com/packages stable main" > /etc/apt/sources.list.d/github-cli.list && \
    apt-get update -o Dir::Etc::sourcelist=/etc/apt/sources.list.d/github-cli.list && \
    apt-get install gh -y && \
    apt-get purge -y --auto-remove wget && \
    rm -rf /var/lib/apt/lists/* && \
    git config --system --add safe.directory /__w/andlogview/andlogview
