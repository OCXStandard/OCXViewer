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

import java.io.Serial;
import java.io.Serializable;

/**
 * The base class of the generated model classes: where the element of the object is in the OCX file. The position is
 * the one behind the start tag, as reported by the XML reader while unmarshalling, hence "approximate": columns count
 * characters, and on the lines naming the namespace they are shifted by its replacement.
 * <p>
 * It is not part of the content of the element. The class is transient for JAXB, and the accessors are deliberately no
 * bean getters, so that nothing which reflects over properties picks them up.
 * </p>
 *
 * @author Carsten Zerbst
 */
@XmlTransient
public abstract class SourceLocated implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The line or column of an object which was not read from a file. */
    public static final int UNKNOWN = -1;

    // JAXB takes the fields of a transient class over into its sub classes, so they have to be transient themselves
    @XmlTransient
    private int line = UNKNOWN;
    @XmlTransient
    private int column = UNKNOWN;

    /** @return the line of the end of the start tag, counted from 1, {@link #UNKNOWN} if unknown */
    public int sourceLine() {
        return line;
    }

    /** @return the column behind the start tag, counted from 1, {@link #UNKNOWN} if unknown */
    public int sourceColumn() {
        return column;
    }

    void setSourcePosition(int sourceLine, int sourceColumn) {
        line = sourceLine;
        column = sourceColumn;
    }
}
