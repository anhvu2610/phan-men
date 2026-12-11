#!/bin/sh
set -eu
cd "$(dirname "$0")"
wrapper_jar=".mvn/wrapper/maven-wrapper.jar"
wrapper_url="https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"
if [ ! -f "$wrapper_jar" ]; then
  if ! command -v curl >/dev/null 2>&1; then
    echo "curl is required to bootstrap Maven Wrapper." >&2
    exit 1
  fi
  curl -fsSL "$wrapper_url" -o "$wrapper_jar.tmp"
  mv "$wrapper_jar.tmp" "$wrapper_jar"
fi
exec java -classpath "$wrapper_jar" org.apache.maven.wrapper.MavenWrapperMain "$@"
