#!/usr/bin/env bash
#
# Releases a new version of OCX Viewer:
#   set the version, move the [Unreleased] changelog entries under it, build,
#   commit, tag, push and create the GitHub release from the changelog.
#
# Usage:   tools/release.sh <version>          e.g. tools/release.sh 0.7.1
# Needs:   Maven with JDK 25 or newer, an authenticated GitHub CLI (gh).
#          Set MVN and JAVA_HOME if the defaults do not fit:
#          MVN=/path/to/mvn JAVA_HOME=/path/to/jdk tools/release.sh 0.7.1
#
# All changes in the working tree, including untracked files, go into the
# release commit. The list is shown and has to be confirmed first.

set -euo pipefail

die() { echo "release: $*" >&2; exit 1; }

#MVN=${MVN:-mvn}
MVN=/opt/apache-maven-3.9.6/bin/mvn
REPO_URL=https://github.com/OCXStandard/OCXViewer
BRANCH=main

[[ $# -eq 1 ]] || die "usage: tools/release.sh <version>"
VERSION=$1
[[ $VERSION =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "version must look like 1.2.3, got '$VERSION'"
TAG=v$VERSION

cd "$(dirname "$0")/.."

# Prints the changelog entries of one section, e.g. "Unreleased" or "0.7.1"
changelog_section() {
    awk -v v="$1" 'index($0, "## [" v "]") == 1 { f = 1; next }
                   /^## \[|^\[Unreleased\]:/    { f = 0 }
                   f' CHANGELOG.md
}

# --- checks, nothing is changed until all of them pass ---

command -v "$MVN" >/dev/null || die "Maven not found, set MVN=/path/to/mvn"
"$MVN" -v | grep -Eq '^Java version: (2[5-9]|[3-9][0-9])' || die "Maven must run on JDK 25 or newer, set JAVA_HOME"
command -v gh >/dev/null || die "GitHub CLI (gh) not found"
gh auth status >/dev/null 2>&1 || die "gh is not logged in, run: gh auth login"

[[ $(git branch --show-current) == "$BRANCH" ]] || die "not on branch $BRANCH"
git fetch --quiet --tags origin
git merge-base --is-ancestor "origin/$BRANCH" HEAD || die "origin/$BRANCH has commits you don't have, pull first"
git rev-parse -q --verify "refs/tags/$TAG" >/dev/null && die "tag $TAG exists already"
PREVIOUS=$(git describe --tags --abbrev=0 --match 'v*') || die "no previous version tag found"

# a section for this version exists if an earlier run stopped before the commit
if ! grep -q "^## \[$VERSION\]" CHANGELOG.md; then
    changelog_section Unreleased | grep -q '[^[:space:]]' || die "nothing listed under [Unreleased] in CHANGELOG.md"
fi

# --- version ---

"$MVN" -q versions:set -DnewVersion="$VERSION-SNAPSHOT" -DgenerateBackupPoms=false
sed -i "s|<jpackage.version>[^<]*<|<jpackage.version>$VERSION<|" pom.xml

# --- changelog ---

if ! grep -q "^## \[$VERSION\]" CHANGELOG.md; then
    sed -i \
        -e "s|^## \[Unreleased\]$|## [Unreleased]\n\n## [$VERSION] - $(date +%F)|" \
        -e "s|^\[Unreleased\]:.*|[Unreleased]: $REPO_URL/compare/$TAG...HEAD\n[$VERSION]: $REPO_URL/compare/$PREVIOUS...$TAG|" \
        CHANGELOG.md
fi

NOTES=$(mktemp)
changelog_section "$VERSION" >"$NOTES"
grep -q '[^[:space:]]' "$NOTES" || die "no release notes found for $VERSION in CHANGELOG.md"
printf '\n**Full diff:** %s/compare/%s...%s\n' "$REPO_URL" "$PREVIOUS" "$TAG" >>"$NOTES"

# --- build ---

"$MVN" clean verify

# --- commit, tag, publish ---

echo
git status --short
echo
echo "Release notes: $NOTES"
read -rp "Commit all of the above, tag $TAG, push to origin and publish the release? [y/N] " answer
[[ $answer == [yY] ]] || die "aborted; the version and changelog edits are left in the working tree"

git add -A
git commit -m "Release $VERSION"
git tag -a "$TAG" -m "OCX Viewer $VERSION"

RELEASE=(gh release create "$TAG" --verify-tag --title "OCX Viewer $VERSION" --notes-file "$NOTES")
git push --atomic origin "$BRANCH" "$TAG" ||
    die "push failed; after fixing run: git push --atomic origin $BRANCH $TAG && ${RELEASE[*]@Q}"
"${RELEASE[@]}" || die "the tag is pushed but the release failed, run: ${RELEASE[*]@Q}"
