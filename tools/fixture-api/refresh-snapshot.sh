#!/usr/bin/env bash
# Public production reads only. Requires curl, jq and ffmpeg.
set -euo pipefail
cd "$(dirname "$0")"
base=https://app.islamsenegal.com/api
ids='[589,588,585,591,605,22,62,586,150]'
scratch=$(mktemp -d)
trap 'rm -rf "$scratch"' EXIT
mkdir -p "$scratch/covers"
get() { curl --fail --silent --show-error --retry 2 --max-time 60 "$1"; }
for id in $(jq -r '.[]' <<< "$ids"); do
  get "$base/playlist/$id/tracks" | jq --arg id "$id" '{($id):.}' > "$scratch/playlist-$id.json"
done
jq -s add "$scratch/playlist-"*.json > "$scratch/details.json"
get "$base/track/latest?page=1" | jq '.[0:8]' > "$scratch/latest.json"
get "$base/track/15767" > "$scratch/player.json"
jq -n --argjson ids "$ids" --slurpfile latest "$scratch/latest.json" \
  --slurpfile details "$scratch/details.json" --slurpfile player "$scratch/player.json" \
  '{source_api:"https://app.islamsenegal.com/api/", fetched_at:(now|todateiso8601),
    details:$details[0],
    promoted_ids:[589,605,588,585,591], quran_ids:[605,150], latest:$latest[0], player:$player[0]}
    | .details as $details
    | .playlists = ($ids | map(. as $id | $details[$id|tostring] | {id:$id,title,cover_url,track_count,duration_ms}))' > "$scratch/source.json"
jq -r '.. | objects | to_entries[] | select(.key == "cover_url" or .key == "image_url" or .key == "photo_url") | .value | select(type == "string" and startswith("https://"))' \
  "$scratch/source.json" | sort -u > "$scratch/urls"
printf '{}\n' > "$scratch/images.json"
while IFS= read -r url; do
  name=$(printf '%s' "$url" | sha256sum | cut -c1-16).jpg
  get "${url// /%20}" > "$scratch/original"
  ffmpeg -nostdin -hide_banner -loglevel error -y -i "$scratch/original" \
    -vf "scale=w='min(512,iw)':h='min(512,ih)':force_original_aspect_ratio=decrease" \
    -frames:v 1 -q:v 6 "$scratch/covers/$name"
  jq --arg url "$url" --arg local "/media/$name" '. + {($url):$local}' "$scratch/images.json" > "$scratch/next.json"
  mv "$scratch/next.json" "$scratch/images.json"
done < "$scratch/urls"
jq --slurpfile images "$scratch/images.json" \
  'walk(if type == "string" then ($images[0][.] // .) else . end) | . + {image_sources:$images[0]}' \
  "$scratch/source.json" > "$scratch/snapshot.json"
# Replace only after every request and conversion succeeds.
mkdir -p covers
rm -f covers/*.jpg
cp "$scratch/covers/"*.jpg covers/
cp "$scratch/snapshot.json" snapshot.json
du -sh covers
