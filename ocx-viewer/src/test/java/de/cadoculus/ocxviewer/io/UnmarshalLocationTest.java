/*
 * Copyright 2026 Carsten Zerbst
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
import jakarta.xml.bind.Unmarshaller;
import org.junit.jupiter.api.Test;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The positions of the elements are taken from the XML stream reader when JAXB is about to unmarshal them. This
 * pins down where the reader then is: behind the '&gt;' of the start tag.
 */
class UnmarshalLocationTest {

    private static final String DOCUMENT = """
            <?xml version="1.0"?>
            <ocx:ocxXML xmlns:ocx="%s">
              <ocx:Header name="a"/>
              <ocx:Vessel id="v"
                          name="on the second line"
                          ></ocx:Vessel>
            </ocx:ocxXML>
            """.formatted(OCXParser.TARGET_NAMESPACE);

    @Test
    void locationInBeforeUnmarshalIsTheEndOfTheStartTag() throws Exception {
        var unmarshaller = JAXBContext.newInstance(oasis.unitsml.ObjectFactory.class,
                org.ocx_schema.v3x.ObjectFactory.class).createUnmarshaller();
        XMLStreamReader reader = XMLInputFactory.newFactory().createXMLStreamReader(new StringReader(DOCUMENT));
        var positions = new ArrayList<String>();
        unmarshaller.setListener(new Unmarshaller.Listener() {
            @Override
            public void beforeUnmarshal(Object target, Object parent) {
                if (target instanceof jakarta.xml.bind.JAXBElement<?>) {
                    return;
                }
                var location = reader.getLocation();
                positions.add(target.getClass().getSimpleName() + " " + location.getLineNumber() + ":"
                        + location.getColumnNumber());
            }
        });
        unmarshaller.unmarshal(reader);

        var lines = DOCUMENT.split("\n");
        assertEquals(List.of(
                "OcxXMLT 2:" + (lines[1].length() + 1),
                "Header 3:" + (lines[2].length() + 1),
                // the tag starting on line 4 ends on line 6, behind the '>' before the end tag
                "Vessel 6:" + (lines[5].indexOf('>') + 2)), positions);
    }
}
