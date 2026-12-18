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
package de.cadoculus.ocxviewer.utils;

import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import org.ocx_schema.v3x.UnboundedGeometry;

import java.util.ArrayList;
import java.util.List;

/**
 * Access the references of an {@link UnboundedGeometry} independent of the schema version.
 * <ul>
 *     <li>until 3.1.0 the unbounded geometry references a grid with <code>GridRef</code> and a surface with
 *     <code>SurfaceRef</code> (both bounded references)</li>
 *     <li>from 3.2.0 on it uses <code>UnboundedGridRef</code> and <code>UnboundedSurfaceRef</code>, the latter may
 *     reference a <code>SurfaceCollection</code> from 3.3.0 on</li>
 * </ul>
 *
 * @author Carsten Zerbst
 */
public final class UnboundedGeometryHelper {

    private UnboundedGeometryHelper() {
    }

    /**
     * Get the grid references of the unbounded geometry, either GridRef (until 3.1.0) or UnboundedGridRef (from 3.2.0)
     *
     * @param geometry the unbounded geometry, may be null
     * @return the grid references, never null
     */
    public static List<ReferenceBaseTImpl> getGridRefs(UnboundedGeometry geometry) {
        var refs = new ArrayList<ReferenceBaseTImpl>();
        if (geometry != null) {
            refs.addAll(geometry.getGridReves());
            refs.addAll(geometry.getUnboundedGridReves());
        }
        return refs;
    }

    /**
     * Get the surface references of the unbounded geometry, either SurfaceRef (until 3.1.0) or UnboundedSurfaceRef
     * (from 3.2.0)
     *
     * @param geometry the unbounded geometry, may be null
     * @return the surface references, never null
     */
    public static List<ReferenceBaseTImpl> getSurfaceRefs(UnboundedGeometry geometry) {
        var refs = new ArrayList<ReferenceBaseTImpl>();
        if (geometry != null) {
            refs.addAll(geometry.getSurfaceReves());
            refs.addAll(geometry.getUnboundedSurfaceReves());
        }
        return refs;
    }
}
