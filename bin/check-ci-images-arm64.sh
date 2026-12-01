#!/bin/sh
set -eu

# ============================================================
# check-ci-images-arm64.sh
#
# Fails when an image pinned in .gitlab-ci.yml has no linux/arm64 variant. One of the project runners is an arm64 Mac:
# an image without that variant fails there with "no matching manifest for linux/arm64/v8". Renovate cannot filter by
# architecture, and it may pin the digest of a tag while its arm64 build is still missing, so this check keeps such an
# update unmergeable until the next Renovate run refreshes the digest.
#
# Usage: bin/check-ci-images-arm64.sh [file]     (default: .gitlab-ci.yml)
# AMD64_ONLY_IMAGES: space-separated image names (no tag) that are amd64 only on purpose and are skipped.
# Needs the docker CLI with buildx (no daemon) and access to the registries.
# ============================================================

FILE=${1:-.gitlab-ci.yml}
ALLOWED=" ${AMD64_ONLY_IMAGES:-} "
FAILED=0

# shortcut: only images pinned as name:tag@sha256:digest are checked (docker:pinDigests pins every image of the file);
# extend the pattern if an image is ever left without a digest or uses a registry with a port.
IMAGES=$(grep -oE '[a-z0-9][a-z0-9./-]*:[A-Za-z0-9._-]+@sha256:[a-f0-9]{64}' "$FILE" | sort -u)

for image in $IMAGES; do
  case "$ALLOWED" in
    *" ${image%%:*} "*) echo "skip    $image (amd64 only on purpose)"; continue ;;
  esac
  if ! PLATFORMS=$(docker buildx imagetools inspect "$image" 2>&1); then
    # A registry error fails the check: passing an image nobody could inspect would defeat it
    echo "ERROR   $image"
    printf '%s\n' "$PLATFORMS" | sed 's/^/          /'
    FAILED=1
  elif printf '%s\n' "$PLATFORMS" | grep -q 'Platform: *linux/arm64'; then
    echo "ok      $image"
  else
    echo "MISSING $image has no linux/arm64 variant"
    FAILED=1
  fi
done

if [ "$FAILED" -ne 0 ]; then
  echo
  echo "Some CI images cannot run on the arm64 runner. For a Renovate update, wait for the next run (it refreshes the"
  echo "digest once the arm64 build is published). For an image that is amd64 only on purpose, add its name to"
  echo "AMD64_ONLY_IMAGES in the job \"Lint · CI images arm64\" and keep its jobs off the arm64 runner."
  exit 1
fi
