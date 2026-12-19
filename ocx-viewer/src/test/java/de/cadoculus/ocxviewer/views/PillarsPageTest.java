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
package de.cadoculus.ocxviewer.views;

import jakarta.xml.bind.JAXBElement;
import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.ObjectFactory;

import javax.xml.namespace.QName;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PillarsPageTest {

    @Test
    void onlyPillarsArePickedFromTheMembersInDocumentOrder() {
        var factory = new ObjectFactory();
        var first = factory.createPillarT();
        first.setId("P1");
        var second = factory.createPillarT();
        second.setId("P2");

        // something else in the member list, which must not show up as a pillar
        var other = new JAXBElement<>(new QName("urn:test", "Other"), String.class, "not a pillar");

        List<JAXBElement<?>> members = List.of(factory.createPillar(first), other, factory.createPillar(second));

        var pillars = PillarsPage.collectPillars(members);
        assertEquals(List.of(first, second), pillars);
    }

    @Test
    void noMembersYieldNoPillars() {
        assertTrue(PillarsPage.collectPillars(null).isEmpty());
    }
}
