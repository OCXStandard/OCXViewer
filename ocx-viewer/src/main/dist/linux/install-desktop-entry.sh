#!/bin/sh
# Adds OCX Viewer to the application menu of the current user, with its icon. Needs no root rights.
# Run it again after moving the folder. uninstall-desktop-entry.sh removes the entry.
set -eu

dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
data=${XDG_DATA_HOME:-$HOME/.local/share}
entry=$data/applications/de.cadoculus.ocxviewer.desktop
icon=$data/icons/hicolor/192x192/apps/ocxviewer.png

if [ ! -x "$dir/bin/OCXViewer" ]; then
    echo "$dir/bin/OCXViewer not found, run this script from the unpacked OCXViewer folder" >&2
    exit 1
fi

# GNOME does not find a program whose path holds a %
case $dir in
    *%*) echo "the path $dir holds a % sign, the menu cannot start programs there; move the folder" >&2; exit 1 ;;
esac

# quoting of the Exec key: first for the command line, then for the string value
program=$(printf '%s' "$dir/bin/OCXViewer" | sed -e 's/[\\"`$]/\\&/g' -e 's/\\/\\\\/g')

mkdir -p "$(dirname -- "$entry")" "$(dirname -- "$icon")"
cp "$dir/lib/OCXViewer.png" "$icon"
cat > "$entry" <<EOF
[Desktop Entry]
Type=Application
Name=OCX Viewer
Comment=Viewer and validator for OCX files
Exec="$program"
Icon=ocxviewer
Terminal=false
Categories=Science;Engineering;
StartupWMClass=de.cadoculus.ocxviewer.OCXViewerApplication
EOF

# desktops notice a new icon by the changed time of the theme folder
touch "$data/icons/hicolor"
echo "OCX Viewer added to the application menu ($entry)"
