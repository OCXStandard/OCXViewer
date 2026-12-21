/*
Copyright 2026 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.views.navigator;

import javafx.geometry.Bounds;

/**
 * What the view navigator needs from the 3D view it sits in.
 */
public interface NavigatorHost extends CameraAnimator.Target {

    /** @return the world bounds of the selected element, or null when nothing is selected */
    Bounds selectionBounds();

    /** @return the world bounds of all geometry without the ship grid, or null when there is none */
    Bounds geometryBounds();

    /** @return the tangent of half the camera's vertical field of view */
    double tanHalfFovV();

    /** @return the width of the 3D area divided by its height */
    double aspect();
}
