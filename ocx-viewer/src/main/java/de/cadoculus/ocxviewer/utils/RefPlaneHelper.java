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

import org.ocx_schema.v3x.RefPlaneT;

/**
 * Version independent access to reference plane information.
 *
 * @author Carsten Zerbst
 */
public final class RefPlaneHelper {

    private RefPlaneHelper() {
    }

    /**
     * Whether the grid of the reference plane should be displayed.
     * The attribute displayGrid was added with 3.1.0 (required). Files of version 3.0.0 do not carry it, so the
     * generated getter returns null for them; in that case all planes are displayed.
     *
     * @param refPlane the reference plane
     * @return the displayGrid attribute, true if it is not given
     */
    public static boolean isDisplayGrid(RefPlaneT refPlane) {
        return refPlane.isDisplayGrid() == null || refPlane.isDisplayGrid();
    }
}
