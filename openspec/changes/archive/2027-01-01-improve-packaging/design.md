# Design

## Context

- `ocx-viewer/pom.xml` packages with `jpackage` through antrun: stage input, app image, ZIP, MSI. The steps call `jpackage.exe` and pass `favicon.ico`.
- The parent profile `no-windows-delivery` sets `skip-jpackage` on every system but Windows.
- Tried on openSUSE Tumbleweed with JDK 25: `jpackage --type app-image` with the modules and arguments of the POM gives a working application (111 MB).
- The running window reports `WM_CLASS` `de.cadoculus.ocxviewer.OCXViewerApplication` for both instance and class (GNOME on Wayland, through XWayland).
- The largest icon in the sources is `android-chrome-192x192.png`; the window itself gets only the 16 and 32 pixel ones.

## Goals / Non-Goals

**Goals:** one `mvn package` per platform; no root and no extra packaging tools on Linux.

**Non-Goals:** see proposal.md - Impact and scope. A GraalVM native image is also not meant by "native executable": it is the native launcher of `jpackage`.

## Decisions

**Profiles choose the platform.** A Linux profile (family `unix`, name `linux`, arch `amd64`) keeps `skip-jpackage` false and sets the jpackage program, the icon and the archive step. The app image step is shared, so modules and JVM options cannot drift apart. The Windows only steps (ZIP, MSI, `attrib`) get their own skip property. Alternative: a second set of executions, rejected as duplication.

**Archive with the system `tar`.** It keeps executable bits; the Ant `zip` task used for Windows loses them, and Ant `tar` needs every mode listed by hand.

**Desktop entry written by the install script.** The script finds its own folder and writes `de.cadoculus.ocxviewer.desktop` to `${XDG_DATA_HOME:-~/.local/share}/applications` with a quoted absolute `Exec` and `Icon=ocxviewer`, and copies the icon to `icons/hicolor/192x192/apps/ocxviewer.png` there. A fixed file in the archive cannot know the path. Scripts: `install-desktop-entry.sh` and `uninstall-desktop-entry.sh`, POSIX `sh`, next to `readme.txt`.

**Match the window by `StartupWMClass=de.cadoculus.ocxviewer.OCXViewerApplication`.** Both desktops use it to join window and entry. Alternative: setting another class through the internal JavaFX `com.sun.glass.ui.Application`, rejected as unsupported API.

**Also give the window the 192 pixel icon.** X11 window managers and KDE's switcher may take the window's own icon; 16 and 32 pixels look blurred when scaled.

## Risks / Trade-offs

- A renamed application class breaks the match → a unit test compares `StartupWMClass` in the script with the class name.
- The build machine decides the oldest system the archive runs on (system libraries used by the JDK and JavaFX) → document x86_64, GTK 3 and X11 or XWayland, and the system it was built on.
- Only GNOME is installed on the development machine → the KDE scenarios need a check on a Plasma system.
- `jpackage` needs a JDK which `jlink` can link from (`jmods` or a linkable runtime) → already required for Windows.
