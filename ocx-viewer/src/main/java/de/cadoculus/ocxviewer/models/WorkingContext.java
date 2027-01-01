/*
 * Copyright 2025 Carsten Zerbst
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cadoculus.ocxviewer.models;

import de.cadoculus.ocxviewer.MainController;
import de.cadoculus.ocxviewer.OCXViewerApplication;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Scene;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.OcxXMLT;
import org.ocx_schema.v3x.Vessel;

import de.cadoculus.ocxviewer.io.FileStamp;
import de.cadoculus.ocxviewer.io.RawSource;
import java.io.File;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Singleton class to store the working context of the application.
 *
 * @author Carsten Zerbst
 */
public class WorkingContext {

    private static final Logger LOG = LogManager.getLogger(WorkingContext.class);

    /** Preference keys, shared so every read/write site uses the same spelling. */
    public static final String PREF_LAST_OPEN_DIR = "lastOpenDir";
    public static final String PREF_SCHEMATRON_FILE = "schematronFile";
    public static final String PREF_WINDOW_WIDTH = "windowWidth";
    public static final String PREF_WINDOW_HEIGHT = "windowHeight";
    public static final String PREF_DARK_MODE = "darkMode";
    /** Whether to ask before exiting while Claude or the MCP server are running. */
    public static final String PREF_CONFIRM_EXIT = "confirmExit";

    private static WorkingContext INSTANCE;
    private File ocxFile;
    private File schematronFile;
    private FileStamp loadedStamp;
    private RawSource rawSource;
    private final Preferences preferences;
    private OcxXMLT ocx;
    private Vessel vessel;
    private Scene mainScene;
    private String targetNamespace;
    private OCXSchemaVersion schemaVersion;
    private BooleanProperty darkMode = new SimpleBooleanProperty(false);
    private final RecentFiles recentFiles;
    private final NavigatorPreferences navigatorPreferences;
    private final ClaudePreferences claudePreferences;
    private final DrawingPreferences drawingPreferences;
    private MainController mainController;


    /**
     * Get the singleton instance of the working context.
     *
     * @return the singleton instance of the working context.
     */
    public synchronized static WorkingContext getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new WorkingContext();
        }
        return INSTANCE;
    }

    private WorkingContext() {
        preferences = Preferences.userRoot().node(OCXViewerApplication.class.getName());

        recentFiles = new RecentFiles(preferences);
        navigatorPreferences = new NavigatorPreferences(preferences);
        claudePreferences = new ClaudePreferences(preferences);
        drawingPreferences = new DrawingPreferences(preferences);

        // restore the last used UI mode and persist every change of it
        darkMode.set(preferences.getBoolean(PREF_DARK_MODE, false));
        darkMode.addListener((obs, oldValue, newValue) -> {
            preferences.putBoolean(PREF_DARK_MODE, newValue);
            try {
                preferences.flush();
            } catch (BackingStoreException e) {
                LOG.warn("failed to flush preferences", e);
            }
        });
    }

    /**
     * The application-scoped preferences node. Shared so window geometry and file
     * paths are stored together here instead of the unscoped user root.
     *
     * @return the preferences node
     */
    public Preferences getPreferences() {
        return preferences;
    }

    /**
     * The settings of the view navigator in the 3D views, shared by all views.
     *
     * @return the navigator preferences
     */
    public NavigatorPreferences getNavigatorPreferences() {
        return navigatorPreferences;
    }

    /** @return the settings of the embedded Claude */
    public ClaudePreferences getClaudePreferences() {
        return claudePreferences;
    }

    /** @return the settings of the 2D sketches */
    public DrawingPreferences getDrawingPreferences() {
        return drawingPreferences;
    }

    /**
     * Get the OCX file that is currently open.
     *
     * @return the OCX file that is currently open.
     */
    public File getOCXFile() {
        return ocxFile;
    }

    /**
     * Set the OCX file that is currently open. As a side effect, the last open directory is stored in the preferences.
     *
     * @param ocxFile the OCX file that is currently open.
     */
    public void setOCXFile(File ocxFile) {
        this.ocxFile = ocxFile;
        this.loadedStamp = null;
        this.rawSource = null;
        rememberLastOpenDir(ocxFile);
    }

    /**
     * Remember the directory of the given file as the last open directory in the
     * preferences, so the next file chooser starts there.
     * @param file the file the user just chose.
     */
    public void rememberLastOpenDir(File file) {
        var previous = file.getParent() != null ?
                file.getParentFile().getAbsolutePath() :
                new File(".").getAbsolutePath();

        preferences.put(PREF_LAST_OPEN_DIR, previous);
    }

    /**
     * Get the Schematron rules file to preselect in the Schematron check. This is the
     * last file the user chose (remembered in the preferences).
     *
     * @return the rules file to preselect, or null if none is available.
     */
    public File getSchematronFile() {
        if (schematronFile == null) {
            var stored = preferences.get(PREF_SCHEMATRON_FILE, null);
            if (stored != null) {
                var candidate = new File(stored);
                if (candidate.isFile()) {
                    schematronFile = candidate;
                }
            }
        }
        return schematronFile;
    }

    /**
     * Set the Schematron rules file and remember it in the preferences so it is
     * preselected the next time the Schematron check is opened.
     *
     * @param schematronFile the rules file the user chose.
     */
    public void setSchematronFile(File schematronFile) {
        this.schematronFile = schematronFile;
        preferences.put(PREF_SCHEMATRON_FILE, schematronFile.getAbsolutePath());
    }

    /**
     * Get the last open directory.
     *
     * @return the last open directory.
     */
    public String getLastOpenDir() {
        var previous = preferences.get(PREF_LAST_OPEN_DIR, System.getProperty("user.home"));

        if (!new File(previous).isDirectory()) {
            previous = System.getProperty("user.home");
        }

        return previous;
    }

    /** @return the state of the open file when it was parsed, null if unknown */
    public FileStamp getLoadedStamp() {
        return loadedStamp;
    }

    public void setLoadedStamp(FileStamp loadedStamp) {
        this.loadedStamp = loadedStamp;
    }

    /**
     * @return the text of the open file, with its index and cache, which are dropped when another file is opened.
     * Null without a file.
     */
    public synchronized RawSource getRawSource() {
        if (rawSource == null && ocxFile != null) {
            rawSource = new RawSource(ocxFile.toPath());
        }
        return rawSource;
    }

    /**
     * Get the OCX object that is currently open.
     *
     * @return the OCX object that is currently open.
     */
    public OcxXMLT getOcx() {
        return ocx;
    }

    /**
     * Set the OCX object that is currently open.
     *
     * @param ocx the OCX object that is currently open.
     */
    public void setOcx(OcxXMLT ocx) {
        this.ocx = ocx;

        if (ocx.getForm().getValue() instanceof Vessel) {
            vessel = (Vessel) ocx.getForm().getValue();
        }
    }

    public Vessel getVessel() {
        return vessel;
    }

    /**
     * The most recently opened OCX files, persisted in the preferences.
     *
     * @return the recent files
     */
    public RecentFiles getRecentFiles() {
        return recentFiles;
    }

    public BooleanProperty darkModeProperty() {
        return darkMode;
    }

    public Scene getMainScene() {
        return mainScene;
    }

    public void setMainScene(Scene mainScene) {
        this.mainScene = mainScene;
    }

    public void setTargetNamespace(String s) {
        this.targetNamespace = s;
    }

    /**
     * Set the schema version of the loaded OCX file, as detected by the parser.
     *
     * @param schemaVersion the schema version of the loaded file
     */
    public void setSchemaVersion(OCXSchemaVersion schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    /**
     * Get the schema version of the loaded OCX file, as detected by the parser.
     * If no file is loaded, the latest version is assumed, so all available information is shown.
     *
     * @return the schema version of the loaded file, never null
     */
    public OCXSchemaVersion getSchemaVersion() {
        return schemaVersion != null ? schemaVersion : OCXSchemaVersion.latest();
    }

    public String getTargetNamespace() {
        return targetNamespace;
    }


    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }

    public MainController getMainController() {
        return mainController;
    }
}
