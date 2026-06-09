#!/bin/bash
# Maven wrapper — 自动下载运行 Maven

MAVEN_VERSION="3.9.9"
MAVEN_HOME="$HOME/.m2/wrapper/maven-$MAVEN_VERSION"

if [ ! -f "$MAVEN_HOME/bin/mvn" ]; then
    echo "Downloading Maven $MAVEN_VERSION..."
    mkdir -p "$MAVEN_HOME"
    MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MAVEN_VERSION/apache-maven-$MAVEN_VERSION-bin.tar.gz"
    if command -v curl &>/dev/null; then
        curl -fsSL "$MAVEN_URL" | tar xz -C "$MAVEN_HOME" --strip-components=1
    elif command -v wget &>/dev/null; then
        wget -qO- "$MAVEN_URL" | tar xz -C "$MAVEN_HOME" --strip-components=1
    else
        echo "Need curl or wget"
        exit 1
    fi
fi
exec "$MAVEN_HOME/bin/mvn" "$@"
