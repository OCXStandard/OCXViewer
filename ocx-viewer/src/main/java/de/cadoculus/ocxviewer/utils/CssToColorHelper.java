/*
Copyright 2025 Carsten Zerbst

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
package de.cadoculus.ocxviewer.utils;

import javafx.beans.property.ObjectProperty;
import javafx.beans.value.WritableValue;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleableProperty;
import javafx.css.converter.ColorConverter;
import javafx.scene.Parent;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * See <a href="https://stackoverflow.com/questions/32625212/convert-color-from-css-to-javafx-color-object">https://stackoverflow.com/questions/32625212/convert-color-from-css-to-javafx-color-object</a>
 *
 * @author <a href="https://stackoverflow.com/users/4866516/zydar">https://stackoverflow.com/users/4866516/zydar</a>
 */
public class CssToColorHelper extends Parent {
    public static final Color DEFAULT_NAMED_COLOR = null;

    private ObjectProperty<Color> namedColor;

    public ObjectProperty<Color> namedColorProperty() {
        if (namedColor == null) {
            namedColor = new StyleableObjectProperty<>(DEFAULT_NAMED_COLOR) {

                @Override
                protected void invalidated() {
                    super.invalidated();
                }

                @Override
                public CssMetaData<? extends Styleable, Color> getCssMetaData() {
                    return StyleableProperties.NAMED_COLOR;
                }

                @Override
                public Object getBean() {
                    return CssToColorHelper.this;
                }

                @Override
                public String getName() {
                    return "namedColor";
                }
            };
        }
        return namedColor;
    }

    public Color getNamedColor() {
        return namedColorProperty().get();
    }

    public CssToColorHelper() {
        setFocusTraversable(false);
        getStyleClass().add("css-to-color-helper");
    }

    private static class StyleableProperties {
        private static final CssMetaData<CssToColorHelper, Color> NAMED_COLOR =
                new CssMetaData<>("-named-color", ColorConverter.getInstance(),
                        DEFAULT_NAMED_COLOR) {

                    @Override
                    public boolean isSettable(CssToColorHelper n) {
                        return n.namedColor == null || !n.namedColor.isBound();
                    }

                    @Override
                    public StyleableProperty<Color> getStyleableProperty(CssToColorHelper n) {
                        return (StyleableProperty<Color>) (WritableValue<Color>) n.namedColorProperty();
                    }

                };

        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        static {
            final List<CssMetaData<? extends Styleable, ?>> styleables =
                    new ArrayList<>(Parent.getClassCssMetaData());
            styleables.add(NAMED_COLOR);
            STYLEABLES = Collections.unmodifiableList(styleables);
        }
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return StyleableProperties.STYLEABLES;
    }
}