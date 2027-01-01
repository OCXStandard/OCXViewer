OCXViewer — a viewer/validator for OCX (.3docx/.ocx) files.

Portable ZIP
  Unzip and run OCXViewer\OCXViewer.exe. No separate Java installation is
  required — a private Java runtime is bundled under OCXViewer\runtime.

MSI installer
  Run the installer, then launch OCXViewer from the Start menu.

Linux (x86_64)
  Unpack the tar.gz and run OCXViewer/bin/OCXViewer. No separate Java installation is
  required. It needs GTK 3 and an X11 or XWayland session.

  To add OCX Viewer with its icon to your application menu (no root rights needed), run
      OCXViewer/install-desktop-entry.sh
  Run it again if you move the folder. The path of the folder must not hold a % sign.
      OCXViewer/uninstall-desktop-entry.sh
  removes the menu entry and icon again.

Logging
  A default log configuration is built in. To override it, start the app from a
  command prompt:  OCXViewer.exe --log <path-to-your-log4j2.xml>
  on Linux:        bin/OCXViewer --log <path-to-your-log4j2.xml>
