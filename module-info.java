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
module com.prostep.openpdm.ocxviewer {

    requires javafx.fxml;
    requires javafx.controls;

    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires commons.cli;

    requires org.apache.logging.log4j;
    requires org.apache.logging.log4j.core;

    requires java.desktop;
    requires java.sql;
    requires java.prefs;
    requires org.kordamp.ikonli.materialdesign2;
    requires jakarta.xml.bind;
    requires org.eclipse.persistence.core;
    requires org.eclipse.persistence.moxy;
    requires vecmath;



    opens de.cadoculus.ocxviewer to javafx.fxml;



    exports oasis.unitsml;
    exports org.ocx_schema.v310;

    opens  oasis.unitsml to org.eclipse.persistence.core;
    opens  org.ocx_schema.v310 to org.eclipse.persistence.core;
    opens  oasis.unitsml to org.eclipse.persistence.moxy;
    opens  org.ocx_schema.v310 to org.eclipse.persistence.moxy;



    exports de.cadoculus.ocxviewer;
    exports de.cadoculus.ocxviewer.views;
    opens de.cadoculus.ocxviewer.views to javafx.fxml;
    exports de.cadoculus.ocxviewer.logging;
    opens de.cadoculus.ocxviewer.logging to javafx.fxml;

    opens de.cadoculus.spiel to javafx.graphics;

}