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

import jakarta.xml.bind.JAXBElement;
import org.ocx_schema.v3x.AluminiumT;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.Material;
import org.ocx_schema.v3x.MaterialCatalogue;
import org.ocx_schema.v3x.MetallicMaterialT;
import org.ocx_schema.v3x.NamedEntityT;
import org.ocx_schema.v3x.SteelT;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Helper to deal with the two kinds of catalogue materials.
 * <ul>
 *     <li>{@link Material}, used until schema version 3.1.0</li>
 *     <li>{@link MetallicMaterialT} and its subtypes {@link SteelT} and {@link AluminiumT}, used from schema version 3.2.0</li>
 * </ul>
 * Both have no common super class except {@link NamedEntityT}, so this class provides the common access.
 *
 * @author Carsten Zerbst
 */
public final class MaterialHelper {

    private MaterialHelper() {
    }

    /**
     * Check whether the object is a catalogue material, either a {@link Material} or a {@link MetallicMaterialT}
     *
     * @param object the object to check, may be null
     * @return true if it is a material
     */
    public static boolean isMaterial(Object object) {
        return object instanceof Material || object instanceof MetallicMaterialT;
    }

    /**
     * Get the GUIDRef of a material
     *
     * @param material the material
     * @return the GUIDRef or null if the object is not a material or has no GUIDRef
     */
    public static String getGUIDRef(IdBaseT material) {
        return switch (material) {
            case Material m -> m.getGUIDRef();
            case MetallicMaterialT m -> m.getGUIDRef();
            case null, default -> null;
        };
    }

    /**
     * Get a human-readable name of the material type
     *
     * @param material the material
     * @return the type name, e.g. "Steel"
     */
    public static String getTypeName(IdBaseT material) {
        return switch (material) {
            case Material m -> "Material";
            case SteelT m -> "Steel";
            case AluminiumT m -> "Aluminium";
            case MetallicMaterialT m -> "MetallicMaterial";
            case null -> "";
            default -> material.getClass().getSimpleName();
        };
    }

    /**
     * Get the material grade (Material and Steel) or alloy designation (Aluminium)
     *
     * @param material the material
     * @return the grade or alloy, may be null
     */
    public static String getGradeOrAlloy(IdBaseT material) {
        return switch (material) {
            case Material m -> m.getGrade();
            case SteelT m -> m.getGrade();
            case AluminiumT m -> m.getAlloyDesignation();
            case null, default -> null;
        };
    }

    /**
     * Collect all materials of the catalogue, the old style {@link Material} and the newer {@link MetallicMaterialT}
     *
     * @param catalogue the material catalogue, may be null
     * @return the list of materials, never null
     */
    public static List<NamedEntityT> getAllMaterials(MaterialCatalogue catalogue) {
        var result = new ArrayList<NamedEntityT>();
        if (catalogue == null) {
            return result;
        }
        if (catalogue.getMaterials() != null) {
            result.addAll(catalogue.getMaterials());
        }
        if (catalogue.getMetallicMaterials() != null) {
            catalogue.getMetallicMaterials().stream()
                    .map(JAXBElement::getValue)
                    .filter(Objects::nonNull)
                    .forEach(result::add);
        }
        return result;
    }
}
