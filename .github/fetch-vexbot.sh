#!/bin/sh
# downloads the exact VexBot 3.4.0 (mc 1.21.11) file from Modrinth, checked by its hash
set -e
hash=e05eab122ce230d3558ea99912559d75c45277d6
url=$(curl -sfA scriptedsmp-build "https://api.modrinth.com/v2/version_file/$hash?algorithm=sha1" | jq -r '.files[0].url')
mkdir -p libs
curl -sfLA scriptedsmp-build -o libs/vexbot.jar "$url"
echo "$hash  libs/vexbot.jar" | sha1sum -c -
