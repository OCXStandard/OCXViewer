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
package de.cadoculus.ocxviewer.geom;

import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.*;

import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.*;

/**
 * The penetrations of stiffeners and pillars through a plate.
 *
 * @author Carsten Zerbst
 */
public final class PlatePenetrations {

    private static final Logger LOG = LogManager.getLogger(PlatePenetrations.class);

    private PlatePenetrations() {
    }

    /**
     * @param host    the penetrating Stiffener or PillarT
     * @param outline the edge of the slot in model coordinates, empty if it cannot be drawn
     */
    public record Found(Penetration penetration, Object host, List<Point3d> outline) {
    }

    /** Search all stiffeners and pillars of the vessel for penetrations referencing the plate. */
    public static List<Found> find(Vessel vessel, Plate plate) {
        var candidates = new ArrayList<Object>(vessel.getStiffeners());
        for (var panel : vessel.getPanels()) {
            if (panel.getStiffenedBy() != null) {
                candidates.addAll(panel.getStiffenedBy().getStiffenersAndEdgeReinforcements());
            }
            if (panel.getComposedOf() != null) {
                candidates.addAll(panel.getComposedOf().getPillars());
            }
        }
        // identity: generated classes compare by value
        var seen = Collections.newSetFromMap(new IdentityHashMap<>());
        var found = new ArrayList<Found>();
        for (var host : candidates) {
            if (!seen.add(host)) {
                continue;
            }
            var penetrations = host instanceof Stiffener stiffener ? stiffener.getPenetrations()
                    : host instanceof PillarT pillar ? pillar.getPenetrations() : List.<Penetration>of();
            for (var penetration : penetrations) {
                if (references(penetration.getPlateRef(), plate)) {
                    found.add(new Found(penetration, host, outline(host, penetration)));
                }
            }
        }
        return found;
    }

    private static boolean references(ReferenceBaseTImpl ref, Plate plate) {
        return ref != null && (ref.getLocalRef() == plate || ref.getReferenced() == plate);
    }

    private static List<Point3d> outline(Object host, Penetration penetration) {
        try {
            var stiffener = host instanceof Stiffener s ? s : null;
            var pillar = host instanceof PillarT p ? p : null;
            var sectionRef = stiffener != null ? stiffener.getSectionRef() : pillar.getSectionRef();
            if (sectionRef == null || !(sectionRef.getReferenced() instanceof BarSection section)
                    || penetration.getPoint3D() == null) {
                return List.of();
            }
            var profile = SectionOutline.of(section);
            var slot = profile.isEmpty() ? null : SlotOutline.check(penetration.getSlotParameters(), m -> {
            }, m -> {
            });
            if (slot == null) {
                return List.of();
            }
            var position = penetration.getPoint3D();
            Vector3d web = stiffener != null ? GeomHelper.getWebDirectionAt(stiffener, position)
                    : GeomHelper.getWebDirectionAt(pillar, position);
            Vector3d flange = stiffener != null ? GeomHelper.getFlangeDirectionAt(stiffener, position)
                    : GeomHelper.getFlangeDirectionAt(pillar, position);
            var footpoint = UnitHelper.toDefaultUnit(position);
            return SlotOutline.edge(slot, profile).stream().map(p -> {
                var point = new Point3d(footpoint);
                point.scaleAdd(p.x, flange, point);
                point.scaleAdd(p.y, web, point);
                return point;
            }).toList();
        } catch (Exception | LinkageError | StackOverflowError e) {
            LOG.warn("failed to build the slot of penetration {}", penetration.getId(), e);
            return List.of();
        }
    }
}
