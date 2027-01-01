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

import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ActionDispatcherTest {

    /** The list of actions is maintained by hand, this finds an action which was forgotten. */
    @Test
    void everyActionIsListed() throws Exception {
        var directory = Path.of(AbstractAction.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .resolve(AbstractAction.class.getPackageName().replace('.', '/'));
        try (var files = Files.list(directory)) {
            Set<Class<?>> actions = files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".class"))
                    .map(ActionDispatcherTest::load)
                    .filter(AbstractAction.class::isAssignableFrom)
                    .filter(clazz -> !Modifier.isAbstract(clazz.getModifiers()))
                    .collect(Collectors.toSet());
            assertEquals(actions, Set.copyOf(ActionDispatcher.ACTIONS));
        }
    }

    private static Class<?> load(String fileName) {
        try {
            return Class.forName(AbstractAction.class.getPackageName() + "."
                    + fileName.substring(0, fileName.length() - ".class".length()));
        } catch (ClassNotFoundException exp) {
            throw new AssertionError(exp);
        }
    }
}
