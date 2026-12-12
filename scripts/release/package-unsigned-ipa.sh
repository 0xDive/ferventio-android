#!/bin/bash
# Run from the repository root with the Release-iphoneos app path.
set -euo pipefail
app=${1:?Expected path to Ferventio.app}
version=$(cat VERSION)
plist="$app/Info.plist"
read_info() { /usr/libexec/PlistBuddy -c "Print :$1" "$plist"; }

test "$(read_info CFBundleIdentifier)" = io.ferventio.app
test "$(read_info CFBundleShortVersionString)" = "$version"
test "$(read_info DTPlatformName)" = iphoneos
test "$(read_info FerventioPrivacyOperatorName)" = Dive
test "$(read_info FerventioPrivacyContact)" = contact@godive.dev
test "$(read_info FerventioPrivacyPolicyURL)" = https://ferventio.godive.dev/privacy
test "$(read_info FerventioServerURL)" = https://ferventio.godive.dev
test ! -e "$app/embedded.mobileprovision"
test ! -d "$app/_CodeSignature"
if codesign -d "$app" 2>/dev/null; then
    echo "Expected unsigned iOS binary" >&2
    exit 1
fi
xcrun lipo -verify_arch arm64 "$app/Ferventio"
test -s "$app/Assets.car"
test -s "$app/PrivacyInfo.xcprivacy"
for locale in values values-ru; do
    test -s "$app/compose-resources/composeResources/io.ferventio.shared.generated.resources/$locale/strings.commonMain.cvr"
done

stage=$(mktemp -d)
trap 'rm -rf "$stage"' EXIT
mkdir -p "$stage/Payload" build/mobile-preview
ditto --norsrc "$app" "$stage/Payload/Ferventio.app"
archive="$PWD/build/mobile-preview/ferventio-$version-ios-unsigned.ipa"
(cd "$stage" && zip -qry -X app.ipa Payload)
unzip -tq "$stage/app.ipa"
mv "$stage/app.ipa" "$archive"
