#!/usr/bin/env bash
set -euo pipefail

if [[ $# != 7 ]]; then
    printf 'Usage: %s <owner/homebrew-repo> <macos.dmg> <windows.msi> <ubuntu.deb> <apt-key-fingerprint> <winget-license> <output>\n' "$0" >&2
    exit 2
fi

release_repo=$1
dmg=$2
msi=$3
deb=$4
fingerprint=$5
license=$6
output_dir=$(cd -- "$(dirname -- "$7")" && pwd -P)
output="$output_dir/$(basename -- "$7")"
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
version=$(sed -n 's/^version=//p' "$script_dir/../src/main/resources/desktop.properties")

if [[ ! $release_repo =~ ^[[:alnum:]-]+/homebrew-[[:alnum:]._-]+$ ||
    ! $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ||
    ! $fingerprint =~ ^([[:xdigit:]]{40}|[[:xdigit:]]{64})$ ||
    -z $license || $dmg != *.dmg || $msi != *.msi || $deb != *.deb ||
    ! -s $dmg || ! -s $msi || ! -s $deb || -e $output || -L $output ]]; then
    printf 'Expected a Homebrew tap repository name, three existing installers, an APT key fingerprint, a license and a new output directory.\n' >&2
    exit 2
fi
if [[ $(dpkg-deb -f "$deb" Package) != islam-senegal ||
    $(dpkg-deb -f "$deb" Version) != "$version" ||
    $(dpkg-deb -f "$deb" Architecture) != amd64 ]]; then
    printf 'The Debian package must be islam-senegal %s for amd64.\n' "$version" >&2
    exit 2
fi

work=$(mktemp -d -- "$output_dir/.desktop-release.XXXXXXXX")
trap 'rm -rf -- "$work"' EXIT
base="islam-senegal-$version"
mac_asset="$base-macos-arm64.dmg"
win_asset="$base-windows-x64.msi"
deb_asset="islam-senegal_${version}_amd64.deb"
downloads="https://github.com/$release_repo/releases/download/desktop-v$version"
mkdir -p "$work"/{assets,Casks,winget,pages/apt/pool/main/i/islam-senegal,pages/apt/dists/noble/main/binary-amd64}
cp -- "$dmg" "$work/assets/$mac_asset"
cp -- "$msi" "$work/assets/$win_asset"
cp -- "$deb" "$work/assets/$deb_asset"

(
    cd -- "$work/assets"
    sha256sum -- "$mac_asset" "$win_asset" "$deb_asset" > SHA256SUMS
)
mac_sha=$(sha256sum -- "$work/assets/$mac_asset" | cut -d ' ' -f1)
win_sha=$(sha256sum -- "$work/assets/$win_asset" | cut -d ' ' -f1)
license_yaml=$(jq -cn --arg license "$license" '$license')

cat > "$work/Casks/islam-senegal.rb" <<CASK
cask "islam-senegal" do
  version "$version"
  sha256 "$mac_sha"

  url "$downloads/$mac_asset"
  name "Islam Sénégal"
  desc "Listen to Islamic audio and read fatawa from Islam Senegal"
  homepage "https://islamsenegal.com/"

  depends_on :macos
  depends_on arch: :arm64

  app "Islam Senegal.app"
end
CASK

cat > "$work/winget/IslamSenegal.IslamSenegal.yaml" <<MANIFEST
# yaml-language-server: \$schema=https://aka.ms/winget-manifest.singleton.1.6.0.schema.json
PackageIdentifier: IslamSenegal.IslamSenegal
PackageVersion: $version
PackageLocale: fr-FR
Publisher: Islam Senegal
PublisherUrl: https://islamsenegal.com/
PackageName: Islam Sénégal
PackageUrl: https://islamsenegal.com/
License: $license_yaml
ShortDescription: Écouter les enregistrements et lire les fatawa d’Islam Sénégal.
Installers:
  - Architecture: x64
    InstallerType: msi
    InstallerUrl: $downloads/$win_asset
    InstallerSha256: $win_sha
ManifestType: singleton
ManifestVersion: 1.6.0
MANIFEST

(
    cd -- "$work/pages/apt"
    cp --reflink=auto -- "$work/assets/$deb_asset" "pool/main/i/islam-senegal/$deb_asset"
    dist=dists/noble
    index=$dist/main/binary-amd64/Packages
    apt-ftparchive packages pool > "$index"
    gzip -n -k "$index"
    release=$(mktemp)
    trap 'rm -f -- "$release"' EXIT
    apt-ftparchive \
        -o APT::FTPArchive::Release::Origin="Islam Senegal" \
        -o APT::FTPArchive::Release::Label="Islam Senegal" \
        -o APT::FTPArchive::Release::Suite=noble \
        -o APT::FTPArchive::Release::Codename=noble \
        -o APT::FTPArchive::Release::Architectures=amd64 \
        -o APT::FTPArchive::Release::Components=main \
        release "$dist" > "$release"
    mv -- "$release" "$dist/Release"
    gpg --batch --local-user "$fingerprint" --output "$dist/InRelease" --clearsign "$dist/Release"
    gpg --batch --export-options export-minimal --export "$fingerprint" > islam-senegal-archive-keyring.gpg
    gpgv --keyring "$PWD/islam-senegal-archive-keyring.gpg" "$dist/InRelease"
)
touch "$work/pages/.nojekyll"
mv -T -- "$work" "$output"
printf 'Staged desktop %s in %s\n' "$version" "$output"
