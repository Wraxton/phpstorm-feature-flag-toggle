#!/usr/bin/env bash
# Tests, builds and publishes a GitHub release with the plugin zip and updatePlugins.xml,
# the feed PhpStorm checks for updates. Bump `version` in gradle.properties and commit first.
set -euo pipefail
cd "$(dirname "$0")"

git diff --quiet HEAD || { echo "Commit your changes first." >&2; exit 1; }
export JAVA_HOME="${JAVA_HOME:-/Applications/PhpStorm.app/Contents/jbr/Contents/Home}"
./gradlew clean test buildPlugin verifyPlugin

xml() { xmllint --xpath "$1" build/tmp/patchPluginXml/plugin.xml; }
version=$(xml 'string(//version)')
zip=$(basename build/distributions/*.zip)
repo=$(gh repo view --json nameWithOwner -q .nameWithOwner)

cat > build/updatePlugins.xml <<EOF
<plugins>
<plugin id="$(xml 'string(//id)')" version="$version" url="https://github.com/$repo/releases/download/v$version/$zip">
$(xml '/idea-plugin/name | /idea-plugin/vendor | /idea-plugin/description | /idea-plugin/idea-version')
</plugin>
</plugins>
EOF

git push
gh release create "v$version" "build/distributions/$zip" build/updatePlugins.xml \
    --target "$(git rev-parse HEAD)" --title "$version" --generate-notes
