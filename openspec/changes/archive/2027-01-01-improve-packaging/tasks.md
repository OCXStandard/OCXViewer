# Tasks

## 1. Build

- [x] 1.1 Replace `no-windows-delivery` by platform profiles and make jpackage program, icon and Windows only steps depend on them. Verify with `mvn help:active-profiles` and `help:effective-pom` on Linux that the Windows values are unchanged when the Windows profile is forced, and that `-Dskip-jpackage=true` builds jars only.
- [x] 1.2 Add the `tar.gz` step. Verify `mvn clean package` on Linux creates `OCXViewer-<version>-linux-x86_64.tar.gz`, and that after unpacking to a folder with spaces `OCXViewer/bin/OCXViewer` starts from another working directory without errors in the log.

## 2. Desktop integration

- [x] 2.1 Add the install and removal scripts to the image, executable, with a test that `StartupWMClass` matches the application class. Verify with a temporary `XDG_DATA_HOME`: install, install again after moving the folder, remove; `desktop-file-validate` reports nothing.
- [x] 2.2 Add the 192 pixel icon to the window. Verify the icon in `xprop _NET_WM_ICON` of the running window is the one scaled from it (JavaFX sends a single 128 pixel icon on Linux).
- [x] 2.3 Check under GNOME on Wayland: menu entry, dash icon and name, window switcher, grouping with a pinned entry.
- [x] 2.4 Check the same under KDE Plasma, including pinning the task (needs a Plasma system).

## 3. Documentation

- [x] 3.1 Describe the Linux delivery, its requirements and the two scripts in `readme.txt`, `README.md` and `CHANGELOG.md`. Verify each command named there works in the unpacked archive.
