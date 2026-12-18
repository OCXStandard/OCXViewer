package de.cadoculus.ocxviewer.utils;

import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.RefPlane;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefPlaneHelperTest {

    @Test
    void missingDisplayGridOfVersion300IsDisplayed() {
        var refPlane = new RefPlane();
        assertTrue(RefPlaneHelper.isDisplayGrid(refPlane));
    }

    @Test
    void displayGridIsUsedWhenGiven() {
        var refPlane = new RefPlane();
        refPlane.setDisplayGrid(Boolean.FALSE);
        assertFalse(RefPlaneHelper.isDisplayGrid(refPlane));
        refPlane.setDisplayGrid(Boolean.TRUE);
        assertTrue(RefPlaneHelper.isDisplayGrid(refPlane));
    }
}
