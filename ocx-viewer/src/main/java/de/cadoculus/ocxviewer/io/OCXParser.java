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
package de.cadoculus.ocxviewer.io;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.annotation.XmlSchema;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.stage.Window;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.OcxXMLT;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.util.Optional;

/**
 * This class provides methods to parse OCX files and resolve the none-standard references
 * using GUIRefs instead of xsd:ID/xsd:IDREF
 *
 * @author Carsten Zerbst
 */
public class OCXParser {

    public static final String TARGET_NAMESPACE = "https://3docx.org/fileadmin//ocx_schema//merged//OCX_Schema.xsd";
    private static final double PARSE_PROG_SCALING = 0.9;
    private static final Logger LOG = LogManager.getLogger(OCXParser.class);
    private final File file;
    private final DoubleProperty progress = new SimpleDoubleProperty(0.0);
    private final StringProperty status = new SimpleStringProperty("");
    private boolean ran = false;
    private final boolean withoutUI = Window.getWindows().isEmpty();

    /**
     * Creates a new OCXParser for the given OCX file.
     *
     * @param ocxFile the OCX file to parse
     */
    public OCXParser(File ocxFile) {
        this.file = ocxFile;
    }

    /**
     * Check that the package of the generated classes still names its XML namespace. A broken build may drop the
     * annotation of the package-info, then JAXB reads an almost empty model without any error.
     *
     * @param generated a class of the generated package
     * @throws IllegalStateException if the package has no namespace
     */
    static void requireNamespace(Class<?> generated) {
        var schema = generated.getPackage().getAnnotation(XmlSchema.class);
        if (schema == null || schema.namespace().isEmpty()) {
            throw new IllegalStateException("The application is built incorrectly: the package " + generated.getPackageName()
                    + " has lost its XML namespace, no OCX file can be read. Rebuild the application "
                    + "(mvn clean package, or Build > Rebuild Project in the IDE) and restart it.");
        }
    }

    /**
     * Parses the OCX file and returns the OCXReadResult.
     *
     * @return the OCXReadResult
     * @throws IOException              when io failed
     * @throws IllegalArgumentException if the given file does not exist
     * @throws IllegalStateException    if the parser was already used
     */
    public OCXReadResult parse() throws IOException, IllegalArgumentException {
        if (ran) {
            throw new IllegalStateException("parser was already used");
        }
        ran = true;

        if (!file.exists()) {
            throw new IllegalArgumentException("File does not exist: " + file.getAbsolutePath());
        }

        PropertyChangeListener pcl = new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                // The ProgressInputStream reports progress in the range 0 ... 100 as int
                int parsePercent = (int) evt.getNewValue();
                double scaledProgress = parsePercent / 100.0 * PARSE_PROG_SCALING;
                // The parser is run on any thread, but the progress property must be updated in the display event thread
                updateProgress(progress, scaledProgress);
            }
        };

        //
        // first we need to check the namespace used in the file
        //
        updateProgress(status, "Detecting OCX namespace...");
        updateProgress(progress, 0.0);

        // hardened scan (no DOCTYPE / external entities), handles prefixed and default namespaces
        String usedNamespace = SchemaValidator.detectNamespace(file);

        if (usedNamespace == null) {
            throw new IllegalArgumentException("Given file declares no OCX namespace on its root element, or its root element could not be read (see log)");
        }

        try {

            URI usedNamespaceURL = URI.create(usedNamespace.replaceAll("(?<=[^:\\s])(\\/+\\/)", "/"));
            LOG.info("file {} uses namespace {}, formatted {}", file.getName(), usedNamespace, usedNamespaceURL.toURL());

            if (!usedNamespaceURL.toURL().toExternalForm().startsWith("https://3docx.org/fileadmin/ocx_schema/V3")) {
                throw new IllegalArgumentException("Given file uses namesspace '" + usedNamespaceURL.toURL().toExternalForm() + "', expect the namespace to start with 'https://3docx.org/fileadmin/ocx_schema/V3'");
            }

        } catch (MalformedURLException e) {
            LOG.warn("used namespace {} is not a valid URL", usedNamespace);
            throw new IllegalArgumentException("Given file uses an invalid namesspace '" + usedNamespace + "', ist not a valid URL.");
        }

        // fail loudly, without the namespaces every element would be skipped silently
        requireNamespace(oasis.unitsml.ObjectFactory.class);
        requireNamespace(org.ocx_schema.v3x.ObjectFactory.class);

        OcxXMLT ocxXMLT = null;
        // to tell later whether the file is still the one which was read
        final var stamp = FileStamp.of(file.toPath());

        //
        // The perform the parsing. The listener is used to collect references preventing us from collecting them again later
        //
        final var jaxListener = new OCXIOUnmarshallerListener();

        try (var fis = new ProgressInputStream(file); var rep = new ReplacingInputStream(fis, usedNamespace, TARGET_NAMESPACE)) {
            updateProgress(status, "Parsing ...");
            fis.addPropertyChangeListener(pcl);

            // This uses a hardcoded target namespace for V310
            // newer and older versions are replaced in t ReplacingInputStream
            var jaxbContext = JAXBContext.newInstance(new Class[]{
                    oasis.unitsml.ObjectFactory.class,
                    org.ocx_schema.v3x.ObjectFactory.class
            });
            var jaxUnmarshaller = jaxbContext.createUnmarshaller();
            jaxUnmarshaller.setListener(jaxListener);

            var reader = createReader(rep);
            jaxListener.setReader(reader);
            final Object unmarshal;
            try {
                unmarshal = jaxUnmarshaller.unmarshal(reader);
            } finally {
                reader.close();
                jaxListener.setReader(null);
            }
            LOG.debug("toplevel element {} from {}", unmarshal, file.getAbsolutePath());

            if (!(unmarshal instanceof JAXBElement jaxbElement && jaxbElement.getValue() instanceof OcxXMLT ocxXMLTp)) {

                LOG.error("failed to loaded OCX file, got unexpected type {}", unmarshal.getClass());
                throw new IOException("unexpected type " + unmarshal.getClass());
            }
            LOG.debug("toplevel element <{}> {} ", jaxbElement.getName(), ocxXMLT);
            ocxXMLT = ocxXMLTp;

        } catch (Exception e) {
            LOG.error("failed to read OCX from {}", file.getAbsolutePath(), e);
            throw new IOException(e);
        }

        //
        // finally resolve the references which are not defined using xsd:ID/xsd:IDREF
        //
        LOG.info("collected #{} references to resolve from #{} objects", jaxListener.getReferences().size(), jaxListener.getIdBaseTs().size());


        final OCXIOReferenceResolver referenceResolver = new OCXIOReferenceResolver(ocxXMLT, jaxListener);
        referenceResolver.addPropertyChangeListener(new PropertyChangeListener() {

            @Override
            public void propertyChange(PropertyChangeEvent event) {
                // The ReferenceResolver reports progress in the range 0 ... 100 as int
                int rawProgress = (int) event.getNewValue();
                double scaledProgress = PARSE_PROG_SCALING + (rawProgress * 0.01 * (1 - PARSE_PROG_SCALING));
                updateProgress(progress, scaledProgress);
            }
        });
        updateProgress(status, "Resolving References ...");
        referenceResolver.resolve();

        updateProgress(progress, 1.0);
        updateProgress(status, "Done");

        var schemaVersion = detectSchemaVersion(usedNamespace, ocxXMLT.getSchemaVersion());
        return new OCXReadResult(schemaVersion.orElse(OCXSchemaVersion.latest()), schemaVersion.isPresent(),
                usedNamespace, ocxXMLT, stamp);

    }


    /**
     * A reader which knows the positions of the elements. It neither loads a DTD nor external entities.
     */
    private static XMLStreamReader createReader(InputStream stream) throws XMLStreamException {
        var factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return factory.createXMLStreamReader(stream);
    }

    /**
     * Determine the schema version of a file. The namespace is decisive, the schemaVersion attribute of the
     * ocxXML element is used as fallback. Unknown versions and a mismatch between both are logged.
     *
     * @param namespace          the OCX namespace used in the file
     * @param schemaVersionAttribute the schemaVersion attribute of the ocxXML element, may be null
     * @return the detected version or empty, if neither namespace nor attribute denote a supported version
     */
    static Optional<OCXSchemaVersion> detectSchemaVersion(String namespace, String schemaVersionAttribute) {
        var fromNamespace = OCXSchemaVersion.fromNamespace(namespace);
        var fromAttribute = OCXSchemaVersion.fromDisplayName(schemaVersionAttribute);

        if (fromNamespace.isPresent() && fromAttribute.isPresent() && fromNamespace.get() != fromAttribute.get()) {
            LOG.warn("the namespace '{}' denotes OCX version {}, but the schemaVersion attribute is '{}', use {}",
                    namespace, fromNamespace.get(), schemaVersionAttribute, fromNamespace.get());
        } else if (fromNamespace.isEmpty() && fromAttribute.isPresent()) {
            LOG.warn("the namespace '{}' denotes no supported OCX version, use the schemaVersion attribute {}",
                    namespace, fromAttribute.get());
        } else if (fromNamespace.isEmpty()) {
            LOG.warn("neither the namespace '{}' nor the schemaVersion attribute '{}' denote a supported OCX version "
                            + "(supported are {}), assume the latest version {}", namespace, schemaVersionAttribute,
                    java.util.Arrays.toString(OCXSchemaVersion.values()), OCXSchemaVersion.latest());
        }
        return fromNamespace.or(() -> fromAttribute);
    }

    /**
     * The progress property indicates the parsing and link resolution progress of the OCX file.
     * It ranges from 0.0 to 1.0.
     *
     * @return the progress property
     */
    public DoubleProperty progressProperty() {
        return progress;
    }


    /**
     * The status property indicates the parsing state
     *
     * @return the status property
     */
    public StringProperty statusProperty() {
        return status;
    }

    /**
     * Update a given double property in the JavaFX application thread, no matter which thread calls this method.
     *
     * @param progress the progress property to update
     * @param newValue the new value to set
     */
    void updateProgress(DoubleProperty progress, double newValue) {

        if (withoutUI) {
            //LOG.info("update progress to {}", newValue);
            progress.set(newValue);
        } else {
            //LOG.info("update UI progress to {}", newValue);
            Platform.runLater(new Runnable() {

                @Override
                public void run() {
                    progress.set(newValue);
                }
            });
        }
    }

    /**
     * Update a given double property in the JavaFX application thread, no matter which thread calls this method.
     *
     * @param progress the progress property to update
     * @param newValue the new value to set
     */
    void updateProgress(StringProperty progress, String newValue) {

        if (withoutUI) {
            progress.set(newValue);
        } else {
            Platform.runLater(new Runnable() {
                @Override
                public void run() {
                    progress.set(newValue);
                }
            });
        }
    }
}
