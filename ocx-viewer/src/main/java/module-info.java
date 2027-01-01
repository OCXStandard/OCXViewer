/*
Copyright 2025 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
module ocxviewer {

    requires org.apache.commons.cli;
    requires ocxschemaversion;
    requires hisrc.basicjaxb.runtime;
    requires jakarta.xml.bind;
    requires java.prefs;
    requires javafx.fxml;
    requires javafx.swing;
    requires org.apache.commons.lang3;
    requires org.apache.logging.log4j.core;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;
    requires vecmath;
    requires java.desktop;
    requires atlantafx.base;
    requires javafx.graphics;
    requires org.apache.logging.log4j;
    requires javafx.controls;
    requires javafx.base;
    requires java.logging;
    requires poly2tri;
    requires org.locationtech.jts;
    requires org.kordamp.ikonli.core;
    // ph-schematron 11 ships plain jars, so these are the automatic module names derived from the jar names
    requires ph.schematron.api;
    requires ph.schematron.schxslt2;
    requires org.slf4j;
    // embedded Claude: terminal emulation and pseudo terminal
    requires com.techsenger.jeditermfx.core;
    requires com.techsenger.jeditermfx.ui;
    requires pty4j;
    requires org.jetbrains.annotations;
    // embedded MCP server
    requires io.modelcontextprotocol.sdk.mcp.core;
    requires io.modelcontextprotocol.sdk.mcp.json.jackson3;
    requires jakarta.servlet;
    requires org.eclipse.jetty.ee10.servlet;
    requires org.eclipse.jetty.server;
    requires org.eclipse.jetty.util;
    // used by the automatic modules of the MCP SDK, they have to be resolved on the module path
    requires tools.jackson.databind;
    requires com.fasterxml.jackson.annotation;


    exports de.cadoculus.ocxviewer;
    opens de.cadoculus.ocxviewer;
    opens oasis.unitsml;
    opens org.ocx_schema.v3x;
    opens de.cadoculus.ocxviewer.io;

    exports de.cadoculus.ocxviewer.logging to org.apache.logging.log4j.core;
    exports de.cadoculus.ocxviewer.views to javafx.fxml;
    exports de.cadoculus.ocxviewer.models to javafx.fxml;
    exports de.cadoculus.ocxviewer.geom to javafx.fxml;
    exports de.cadoculus.ocxviewer.utils to javafx.fxml;
    exports de.cadoculus.ocxviewer.io to javafx.fxml, org.glassfish.jaxb.runtime;
    exports de.cadoculus.ocxviewer.views.threed to javafx.fxml;
    // FXML injects the @FXML fields of the dialogs
    opens de.cadoculus.ocxviewer.ui to javafx.fxml;


}