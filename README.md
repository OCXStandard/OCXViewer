# OCX Viewer

This application is developed to help find issues in OCX files and to get a better understanding of the OCX format.
It is intended to be used by OCX file authors and consumers to validate and inspect OCX files, not as a generic 3D viewer or editor.

# Architecture

The OCXViewer is implemented as a JAVA rich-client application.

# Build System
The build system is based on Maven. The ``pom.xml`` file contains all dependencies and plugins required to build the application.

## Prerequisites
* A **JDK 25** or higher — the ``pom.xml`` compiles at release 25, so an older JDK will fail. When building from the command line, ensure Maven uses it as the default Java version.
* *Only* for the manual ``java --module-path`` launch shown below: download the JavaFX 21 SDK from https://openjfx.io/ and extract it locally to
    * ``${project.basedir}/binaries/linux/javafx-sdk-21.0.x/lib`` on Linux
    * ``${project.basedir}/binaries/windows/javafx-sdk-21.0.x/lib`` on Windows

  This is **not** required to build, run or package with Maven — ``mvn`` resolves JavaFX from Maven Central.

## Build and run
```
mvn clean install -Dmaven.test.skip=true   # in the project root: build all modules and install them into ~/.m2
cd ocx-viewer
mvn compile javafx:run                     # in ocx-viewer: run in development
```

The ``javafx`` plugin is only declared in the ``ocx-viewer`` module, so ``javafx:run`` must be started there, not in
the project root. ``ocx-viewer`` then takes the ``ocx-schema-version`` module from the local Maven repository:
repeat the ``install`` in the project root after changing ``ocx-schema-version`` or the project version,
otherwise the build fails with *Could not find artifact com.prostep.openpdm:ocx-schema-version*.

Start the packaged application without Maven, using the following command line arguments on Linux:

```
java --enable-native-access=javafx.graphics 
  --module-path binaries/linux/javafx-sdk-21.0.9/lib:target:target/lib 
  --add-modules javafx.controls,javafx.graphics,javafx.fxml,ocxviewer
  de.cadoculus.ocxviewer.Main --log data/log4j2.xml
```

and on Windows:

```
java --enable-native-access=javafx.graphics 
  --module-path binaries\windows\javafx-sdk-21.0.9\lib;target;target\lib 
  --add-modules javafx.controls,javafx.graphics,javafx.fxml,ocxviewer
  de.cadoculus.ocxviewer.Main --log data\log4j2.xml
```

The differences are only the module-path separator (``:`` on Linux, ``;`` on Windows) and the path separators (``/`` on Linux, ``\`` on Windows). The ``--log`` argument is optional: a default logging configuration is bundled inside the application, so ``--log <file>`` is only needed to point the app at your own ``log4j2.xml``.

## Tests
The unit tests run with ``mvn test``. They read their test files from ``data/`` in the repository root, the
Maven working directory of the tests is set accordingly.

The test should be run from the repository root, so the test data is found. If you run them from an IDE, ensure the working directory is set to the repository root.
E.g. in Idea go to Run -> Edit Configurations and set the JUNIT Template options

![JUnit Template](data/images/ideaJunitConfigTemplates.png)
![Add Run Options](data/images/ideaAddRunOptions.png)

If do not want to run the Testround[2-5] tests in IDEA, create a run configuration that filters by tag:

1. Run → Edit Configurations… → + → JUnit, and name it e.g. "All tests (without interop)".
2. Set Test kind to Tags and the Tag expression to !interop.
3. Set Search for tests to the ocx-viewer module, and the Working directory to $PROJECT_DIR$ (see the previous fix).
4. Optionally tick Store as project file. That saves the configuration in .idea/runConfigurations/, so it's versioned and shared.


### OCX Interoperability Forum tests (on request only)
The test classes in ``de.cadoculus.ocxviewer.io.interop`` use the files of the OCX Interoperability Forum test
rounds found below ``data/OCXInteroperabilityForum``. There is one test class per test round:

> **Note:** the test data is not part of the git repository, ``data/OCXInteroperabilityForum`` is excluded in
> ``.gitignore``. Copy the test round folders (``Testround1`` ... ``Testround5``) of the OCX Interoperability
> Forum into ``data/OCXInteroperabilityForum`` before running these tests. A missing folder or a folder without
> ``.3docx`` files makes the test class fail.

| Test class        | Folder       | OCX schema version |
|-------------------|--------------|--------------------|
| `Testround1Test`  | `Testround1` | 3.0.0              |
| `Testround2Test`  | `Testround2` | 3.1.0              |
| `Testround3Test`  | `Testround3` | 3.1.0              |
| `Testround4Test`  | `Testround4` | 3.2.0              |
| `Testround5Test`  | `Testround5` | 3.2.0              |

For every ``.3docx`` file of a round (zip archives are ignored) two tests are created:

* **load**: the file is read with the ``OCXParser`` without error, a vessel is found and the round's schema
  version is detected.
* **validate**: the file is validated against the bundled XSD of the version its namespace declares (the same
  version the XML Schema Check preselects) without errors; warnings are ignored.

Each file is a test of its own, so a broken file does not hide the others. The common logic is in
``AbstractTestroundTest``; to add a test round, add a subclass naming the folder and the expected version.

The test data is large (~770 MB) and a complete run takes about 13 minutes, so these tests are tagged
``interop`` and excluded from the normal build. Run them on request with the Maven profile ``interop``:

```
mvn test -Pinterop                                   # all test rounds (only the interop tests)
mvn test -Pinterop -Dtest=Testround3Test             # a single test round
```

When building from the repository root, add ``-pl ocx-viewer -am``.

Not all files pass. The known failures are:

* **Pre-release files** (beta / release candidate namespaces such as ``V300rc7``, ``V310rc4`` or ``V320rc8``,
  all of round 4 and part of rounds 1 and 2) load as the release they precede, but fail the validation as their
  namespace differs from the one of the released schema and the pre-release schemas are not bundled.
* **Files invalid against the official schema**, e.g. NAPA ``M1`` - ``M9`` (round 1, misplaced
  ``PhysicalProperties``), the PROSTEP/AVEVA ``useCase`` files (round 1, empty ``Y/ZRefPlanes``) or the AVEVA
  ``TR02_TC0x_ae3d`` files (round 2, missing ``displayGrid``).
* ``TR02 Model Uploads/AVEVA/V3.1.0/TR02_TC09_ae3d.3docx`` cannot be loaded: it uses the namespace
  ``https://3docx.org/ocx_schema/V310/OCX_Schema.xsd`` without ``fileadmin``, which the parser rejects.

## Windows delivery (jpackage)

``mvn package`` produces the Windows delivery under ``target/``. It runs on Windows only: on other systems the Maven profile ``no-windows-delivery`` (parent ``pom.xml``) is activated automatically and skips the jpackage steps, so only the jars are built. A minimal Java runtime is generated by **jlink** at build time and embedded in the application, so **no JRE is checked into the repository** and end users need no separate Java installation. Two artifacts can be produced:

* **Portable ZIP** — ``target/OCXViewer-<version>.zip``: unzip and run ``OCXViewer/OCXViewer.exe``. Built by default.
* **MSI installer** — ``target/OCXViewer-<version>.msi``: a standard Windows installer (Start-menu entry, in-place upgrades). **Off by default**, because it requires the WiX Toolset (see below).

```
# portable ZIP only (default; no extra tools required)
mvn package -Dmaven.test.skip=true

# ZIP + MSI installer, without editing the pom (also what CI runs)
mvn package -Dmaven.test.skip=true -Dskip-msi=false

# skip native packaging entirely (fast build, produces only the jar)
mvn package -Dmaven.test.skip=true -Dskip-jpackage=true
```

### WiX Toolset (required only for the MSI)

Building the MSI uses ``jpackage``, which on Windows delegates to the **WiX Toolset** to author the installer. WiX is a separate tool: it is **not** provided by Maven or the ``pom.xml``, so it must be installed on every machine that builds the MSI, including any CI node. ``jpackage`` (part of the JDK) auto-detects WiX and supports v3, v4 and v5. This project uses **WiX v4**, installed as a .NET tool:

```
dotnet tool install --global wix --version 4.0.6
wix extension add -g WixToolset.UI.wixext/4.0.6
wix extension add -g WixToolset.Util.wixext/4.0.6
```

Or run the bundled helper, which does the above and verifies the result:

```
tools\install-wix.bat                    (online, from nuget.org)
tools\install-wix.bat C:\path\to\nupkgs  (offline, from a folder of WiX *.nupkg files)
```

* ``wix.exe`` must be on ``PATH`` — the .NET global-tools directory (``%USERPROFILE%\.dotnet\tools``) usually is. WiX 4.0.6 requires a .NET 6 runtime.
* The two extensions are the ones ``jpackage`` passes to ``wix build`` (for the install-directory dialog). They are registered **per user**, so on CI add them as the account the build agent runs as.
* Offline install (e.g. a locked-down CI node): download the WiX ``*.nupkg`` files into a folder, register it as a NuGet source with ``dotnet nuget add source <folder> --name wix-local``, and add ``--add-source <folder>`` to the ``dotnet tool install`` command; the extension commands then resolve from that source too.
* WiX v3/v4/v5 are free for commercial use; avoid v6 and later (maintenance fee).
* The default ``mvn package`` (portable ZIP) needs no WiX at all.

# UI
The UI is implemented in JavaFX. The main components are:
* A menu bar on the top of the window
* A navigation tree on the left side of the window
* A detail view on the right side of the window showing details of the selected element in the navigation tree. In some cases, this detail view allow a drill down to children elements, e.g. follow the panels->panel->stiffener hierachy. 

## Event Handling
Event handling is based on a simple event bus found in the ``de.cadoculus.ocxviewer.event`` package.
This is a copy from the AtlantaFX sample application (https://mkpaz.github.io/atlantafx/).
The following event types are found on the bus
* HotkeyEvent: contains any kind of key events
* OpenEvent: an event fired when a new OCX file is opened
* NavigationEvent: an event fired from the navigation tree
* SelectionEvent: an event fired when an element is selected in the detail view. TODO: merge with NavigationEvent?
* WindowEvent: an event fired when the main window is shown or closed
* ThemeEvent: an event fired when the theme is changed


## Actions
All actions must derive from the ``AbstractAction`` class. The ``de.cadoculus.ocxviewer.actions.ActionDispatcher`` dispatches key events to actions.
This requires the action to contain a static field with the desired key code like 
```
public static final KeyCodeCombination KEYS = new KeyCodeCombination(KeyCode.O, KeyCombination.CONTROL_DOWN);
```
The code to dispatch the action is found in the ``handleHotkeyEvent(HotkeyEvent event)`` method of the ActionDispatcher class.

### About Action
Shows the about dialog containing the building information like version, git commit id and build date.

### Exit Action
Exits the application.
### Help Action
Shows the help dialog.
### Open Action
Opens a file chooser dialog to select an OCX file to open.
### XML Schema Check
Validates an OCX file against the official XSD schema of the selected version (Ctrl+T or the
Actions menu). Runs inside the main window; the file's declared version is auto-detected. See
the bundled schemas under `src/main/resources/xsds/`.
### Schematron
Runs a Schematron rules file (`.sch`) against the raw XML of an OCX file and lists the
violations (F5 or the Actions menu). Runs inside the main window: pick the OCX file (the
currently open one is preselected) and a rules file, then click Validate. No rules file ships
with the application — supply your own `.sch` (the last one you picked is remembered).

Because the OCX namespace is version-specific, a
rules file only matches files of the version it targets; if no rule fires, the viewer says so
rather than reporting a false "valid".

## UI Ressources

The AtlantaFX theme collection (https://mkpaz.github.io/atlantafx/) is used for styling the user interface. 
The ikonli icon collection (https://github.com/kordamp/ikonli) with the material design is used for icons.
The flags displayed with the I18N portion of UnitsML are 
taken from
https://github.com/yammadev/flag-icons?tab=readme-ov-file

The title images are taken from 
> Vérany, Jean Baptiste. (1851). Mollusques méditeranéens [!]; observés, décrits, figurés, et chromolithographiés d’après le vivant ... Impr, des sourds-muets. https://www.biodiversitylibrary.org/item/104831

# XML Reading
The data model is automatically generated from the OCX XSD Schema using the hisrc-basicjaxb-tools MVN plugin.
The OCXIO class is the main entry point to read and write OCX files. It enforces all files are read and written using the OCX version 3.1.0 binding.


# License

This project is licensed under the Apache License - see the [LICENSE](LICENSE) file for details.


# Use in Your Own Project 
## Allow native access (required)

The library uses the FFM API, so the JVM must allow native access. Without it you get warnings now, and future JDKs will block the calls. Use one of these:

- Command line:
  - Classpath: java --enable-native-access=ALL-UNNAMED -cp ... your.Main
  - Module path: java --enable-native-access=occt.java -p ... -m your.module/your.Main
- Executable jar: put Enable-Native-Access: ALL-UNNAMED in the jar's manifest. With the maven-jar-plugin:
  <archive>
  <manifestEntries>
  <Enable-Native-Access>ALL-UNNAMED</Enable-Native-Access>
  </manifestEntries>
  </archive>
  Only ALL-UNNAMED is allowed in the manifest, and only in the jar you start with java -jar.
- jpackage / jlink launchers: pass it via --java-options "--enable-native-access=ALL-UNNAMED", or the module name if you use the module path.
- Your own tests: surefire needs the flag too:
  <plugin>
  <artifactId>maven-surefire-plugin</artifactId>
  <configuration><argLine>--enable-native-access=ALL-UNNAMED</argLine></configuration>
  </plugin>

## Use Java 25

The jars are compiled with release 25, so the app must build and run on JDK 25 or newer.

## Check the Target Machine

- Linux x86_64: libGL and libX11 must be installed. They are on any desktop system. On a minimal server or Docker image, install libgl1 and libx11-6 (Debian/Ubuntu) or mesa-libGL and libX11 (RHEL/SUSE). The OCCT and occjfx libraries come from the jar.
- Windows x64: nothing extra. The MSVC runtime DLLs come from the JDK's bin folder. If you ship a jlink image, check that it still contains vcruntime140.dll and msvcp140.dll; normally it does.
- Cache directory: the first start writes about 85 MB to ~/.cache/occjfx/natives (%LOCALAPPDATA%\occjfx\natives on Windows). If the home directory is read-only, or noexec as in some containers or locked-down machines, set -Doccjfx.natives.cache=/some/writable/exec/dir. Old versions stay in the cache after upgrades, so you can delete stale <hash> folders.

## Getting the artifacts (for now)

Nothing is deployed to a repository yet, so 0.1.0-SNAPSHOT exists only in the local ~/.m2 of the machine where you ran mvn install. Others need it installed or deployed to a shared repository (e.g. Nexus or GitHub Packages) first.

Packaging your application

- Fat jar (shade/assembly): works. The natives are plain resources under META-INF/native/occjfx/... and are copied over. Just don't filter META-INF/native/** out.
- jpackage / jlink: works with both jars on the classpath or the module path.
- Both platforms in one app: add both natives jars. The loader picks the right one at runtime, and the other just adds size.

## Using the API

- Memory: objects are freed by a Cleaner. For heavy loops, call close() or use try-with-resources so native memory doesn't pile up while waiting for the GC.
- Errors: OCCT exceptions arrive as the unchecked OcctException.
- Debugging loading problems: Native.librarySource() tells you which library was actually loaded: the cache, occjfx.library.path, or the system path.

The minimal setup is the two dependencies, JDK 25 and --enable-native-access. On Linux servers, also make sure libGL/libX11 are installed.

