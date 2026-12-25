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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrincipalParticularsPageTest {

    @Test
    void attributesAreShownAsText() {
        assertEquals("", PrincipalParticularsPage.attributeText(null));
        assertEquals("yes", PrincipalParticularsPage.attributeText(Boolean.TRUE));
        assertEquals("no", PrincipalParticularsPage.attributeText(Boolean.FALSE));
        assertEquals("0", PrincipalParticularsPage.attributeText(0));
        assertEquals("B", PrincipalParticularsPage.attributeText("B"));
    }
}
