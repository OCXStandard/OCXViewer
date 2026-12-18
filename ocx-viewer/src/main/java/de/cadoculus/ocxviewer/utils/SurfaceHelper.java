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

import org.ocx_schema.v3x.Plane3DT;
import org.ocx_schema.v3x.Point3DT;

/**
 * Access surface properties independent of the schema version.
 *
 * @author Carsten Zerbst
 */
public final class SurfaceHelper {

    private SurfaceHelper() {
    }

    /**
     * Get the root point of a plane. Until 3.1.0 this is the Origin of the Plane3D, from 3.2.0 on
     * the Origin was removed and the PointOnSurface inherited from Surface_T is used.
     *
     * @param plane the plane
     * @return the root point of the plane, null if none is given
     */
    public static Point3DT getPlaneOrigin(Plane3DT plane) {
        return plane.getOrigin() != null ? plane.getOrigin() : plane.getPointOnSurface();
    }
}
