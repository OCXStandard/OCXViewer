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
package de.cadoculus.ocxviewer.actions;

/**
 * The abstract base class for actions.
 * All implementation must contain a static field for
 * the display name and keycode like
 * <pre>
 *     public final static KeyCodeCombination KEYS = new KeyCodeCombination(KeyCode.I, KeyCombination.CONTROL_DOWN);
 *     public final static  String NAME = "About";
 * </pre>
 *
 * @author Carsten Zerbst
 */
public abstract class AbstractAction {

    /**
     * The action code to runs
     */
    public abstract void run();
}
