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

import jakarta.xml.bind.annotation.XmlTransient;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.ReferenceBaseT;

/**
 * Implementation class for ReferenceBaseT to hold a reference to the actual object.
 *
 * @author Carsten Zerbst
 * @see OCXIO
 */
public class ReferenceBaseTImpl extends ReferenceBaseT {


    @XmlTransient
    private IdBaseT referenced;

    public IdBaseT getReferenced() {
        return referenced;
    }

    public void setReferenced(IdBaseT referenced) {
        this.referenced = referenced;
    }
}
