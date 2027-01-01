#!/bin/sh
# Removes the application menu entry and icon which install-desktop-entry.sh created for the current user.
set -eu

data=${XDG_DATA_HOME:-$HOME/.local/share}
rm -f "$data/applications/de.cadoculus.ocxviewer.desktop" "$data/icons/hicolor/192x192/apps/ocxviewer.png"
if [ -d "$data/icons/hicolor" ]; then
    touch "$data/icons/hicolor"
fi
echo "OCX Viewer removed from the application menu"
