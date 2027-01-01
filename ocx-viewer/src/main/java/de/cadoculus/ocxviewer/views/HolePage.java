/*
 * Copyright 2027 Carsten Zerbst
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

import org.ocx_schema.v3x.Hole2D;

/**
 * One shape of the hole catalogue, reached by a link. The drawing is the one of the {@link HoleShapePage}.
 *
 * @author Carsten Zerbst
 */
public class HolePage extends AbstractDataViewSubPage<Hole2D> {

    public HolePage(Hole2D shape, Page parent) {
        super(shape, parent, "Hole «" + shape.getId() + "»");
        createTitle(getBreadcrumbs(), getName(), "Information about a hole shape.");
        var drawing = new HoleShapePage();
        drawing.showOnly(shape);
        setCenter(drawing);
    }
}
