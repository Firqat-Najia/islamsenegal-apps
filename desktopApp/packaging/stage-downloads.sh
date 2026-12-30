#!/usr/bin/env bash
# Stages a desktop release for distribution (docs: desktopApp/packaging/README.md):
#   <output>/site   assets for the downloads.islamsenegal.com Worker: page, SHA256SUMS, APT key,
#                   signed APT index for noble, _redirects to the GitHub release installers and _headers
#   <output>/Casks  the Homebrew cask for the homebrew-islam-senegal tap
# The installers themselves are not copied: they stay on the GitHub release.
set -euo pipefail

if [[ $# != 3 ]]; then
    printf 'Usage: APT_SIGNING_KEY_FINGERPRINT=<fpr> %s <macos.dmg> <ubuntu.deb> <output>\n' "$0" >&2
    exit 2
fi

dmg=$1
deb=$2
output=$3
fingerprint=${APT_SIGNING_KEY_FINGERPRINT:-}
release_repo=${RELEASE_REPO:-Firqat-Najia/islamsenegal-apps}
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
version=$(sed -n 's/^version=//p' "$script_dir/../src/main/resources/desktop.properties")

if [[ ! $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ||
    ! $fingerprint =~ ^([[:xdigit:]]{40}|[[:xdigit:]]{64})$ ||
    $dmg != *.dmg || $deb != *.deb || ! -s $dmg || ! -s $deb || -e $output ]]; then
    printf 'Expected the APT key fingerprint, an existing .dmg and .deb, and a new output directory.\n' >&2
    exit 2
fi
if [[ $(dpkg-deb -f "$deb" Package) != islam-senegal ||
    $(dpkg-deb -f "$deb" Version) != "$version" ||
    $(dpkg-deb -f "$deb" Architecture) != amd64 ]]; then
    printf 'The Debian package must be islam-senegal %s for amd64.\n' "$version" >&2
    exit 2
fi

tag=desktop-v$version
release_url="https://github.com/$release_repo/releases/download/$tag"
mac_asset="islam-senegal-$version-macos-arm64.dmg"
deb_asset="islam-senegal_${version}_amd64.deb"
pool=pool/main/i/islam-senegal
dist=dists/noble

work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
site=$work/site
mkdir -p "$site/apt/$dist/main/binary-amd64" "$work/pool/$pool" "$work/Casks"

# The release assets carry these names, so the checksums match what users download.
ln -s -- "$(realpath -- "$dmg")" "$work/$mac_asset"
ln -s -- "$(realpath -- "$deb")" "$work/pool/$pool/$deb_asset"
mac_sha=$(sha256sum -- "$dmg" | cut -d ' ' -f1)
deb_sha=$(sha256sum -- "$deb" | cut -d ' ' -f1)
printf '%s  %s\n%s  %s\n' "$mac_sha" "$mac_asset" "$deb_sha" "$deb_asset" > "$site/SHA256SUMS"

# APT index: only the current version, its Filename served by a redirect to the release asset.
(
    cd -- "$work/pool"
    apt-ftparchive packages pool > "$site/apt/$dist/main/binary-amd64/Packages"
)
gzip -n -k -- "$site/apt/$dist/main/binary-amd64/Packages"
apt-ftparchive \
    -o APT::FTPArchive::Release::Origin="Islam Senegal" \
    -o APT::FTPArchive::Release::Label="Islam Senegal" \
    -o APT::FTPArchive::Release::Suite=noble \
    -o APT::FTPArchive::Release::Codename=noble \
    -o APT::FTPArchive::Release::Architectures=amd64 \
    -o APT::FTPArchive::Release::Components=main \
    release "$site/apt/$dist" > "$work/Release"
mv -- "$work/Release" "$site/apt/$dist/Release"
gpg --batch --yes --local-user "$fingerprint" --output "$site/apt/$dist/InRelease" --clearsign "$site/apt/$dist/Release"
gpg --batch --export-options export-minimal --export "$fingerprint" > "$site/apt/islam-senegal-archive-keyring.gpg"
gpgv --keyring "$site/apt/islam-senegal-archive-keyring.gpg" "$site/apt/$dist/InRelease"
cp -- "$script_dir/downloads/apt/islam-senegal.sources" "$site/apt/"

cat > "$site/_redirects" <<REDIRECTS
/download/macos $release_url/$mac_asset 302
/download/ubuntu $release_url/$deb_asset 302
/apt/$pool/$deb_asset $release_url/$deb_asset 302
REDIRECTS

# A browser that has opened the site once uses HTTPS from then on, also for a typed host name.
cat > "$site/_headers" <<HEADERS
/*
  Strict-Transport-Security: max-age=31536000
HEADERS

cp -- "$script_dir/icons/islam-senegal.png" "$site/icon.png"
cp -R -- "$script_dir/downloads/fonts" "$site/"
checksums=$(sed 's/[&|\\]/\\&/g; $!s/$/\\/' "$site/SHA256SUMS")
sed -e "s|@VERSION@|$version|g" \
    -e "s|@NOTES_URL@|https://github.com/$release_repo/releases/tag/$tag|g" \
    -e "s|@FINGERPRINT@|$fingerprint|g" \
    -e "s|@CHECKSUMS@|$checksums|" \
    "$script_dir/downloads/index.html" > "$site/index.html"

cat > "$work/Casks/islam-senegal.rb" <<CASK
cask "islam-senegal" do
  version "$version"
  sha256 "$mac_sha"

  url "https://github.com/$release_repo/releases/download/desktop-v#{version}/islam-senegal-#{version}-macos-arm64.dmg"
  name "Islam Sénégal"
  desc "Listen to Islamic audio and read fatawa from Islam Senegal"
  homepage "https://downloads.islamsenegal.com/"

  depends_on arch: :arm64

  app "Islam Senegal.app"
end
CASK

mkdir -p -- "$output"
mv -- "$site" "$work/Casks" "$output/"
printf 'Staged desktop %s in %s\n' "$version" "$output"
