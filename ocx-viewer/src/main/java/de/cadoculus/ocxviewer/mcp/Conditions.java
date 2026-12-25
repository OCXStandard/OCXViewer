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
package de.cadoculus.ocxviewer.mcp;

import java.util.*;

/**
 * Conditions on the values of nodes, as given by a client in JSON: a property name mapped to a value, meaning equals,
 * or to an object of operators. All of them have to hold.
 *
 * @author Carsten Zerbst
 */
final class Conditions {

    private static final double TOLERANCE = 1e-9;

    private enum Operator {
        EQ("eq"), NE("ne"), IN("in"), CONTAINS("contains"), STARTS_WITH("startsWith"), GT("gt"), GTE("gte"),
        LT("lt"), LTE("lte"), EXISTS("exists");

        private final String key;

        Operator(String key) {
            this.key = key;
        }
    }

    private record Condition(String property, Operator operator, Object wanted) {
    }

    private final List<Condition> conditions;

    private Conditions(List<Condition> conditions) {
        this.conditions = conditions;
    }

    /**
     * @param given the conditions of a client, may be null
     * @throws IllegalArgumentException for an unknown operator or a value which does not suit its operator
     */
    static Conditions parse(Map<String, ?> given) {
        var result = new ArrayList<Condition>();
        if (given != null) {
            given.forEach((property, wanted) -> {
                if (wanted instanceof Map<?, ?> operators) {
                    if (operators.isEmpty()) {
                        throw new IllegalArgumentException("no operator given for '" + property + "'");
                    }
                    operators.forEach((key, value) -> result.add(condition(property, operator(key), value)));
                } else {
                    result.add(condition(property, Operator.EQ, wanted));
                }
            });
        }
        return new Conditions(result);
    }

    private static Operator operator(Object key) {
        return Arrays.stream(Operator.values()).filter(o -> o.key.equals(key)).findFirst().orElseThrow(
                () -> new IllegalArgumentException("unknown operator '" + key + "', known are "
                        + String.join(", ", Arrays.stream(Operator.values()).map(o -> o.key).toList())));
    }

    private static Condition condition(String property, Operator operator, Object wanted) {
        boolean suits = switch (operator) {
            case EQ, NE -> isScalar(wanted);
            case IN -> wanted instanceof Collection<?> list && list.stream().allMatch(Conditions::isScalar);
            case CONTAINS, STARTS_WITH -> wanted instanceof String;
            case GT, GTE, LT, LTE -> wanted instanceof Number;
            case EXISTS -> wanted instanceof Boolean;
        };
        if (!suits) {
            throw new IllegalArgumentException(
                    "the value " + wanted + " does not suit the operator '" + operator.key + "' of '" + property + "'");
        }
        return new Condition(property, operator, wanted);
    }

    private static boolean isScalar(Object value) {
        return value instanceof String || value instanceof Number || value instanceof Boolean;
    }

    List<String> properties() {
        return conditions.stream().map(Condition::property).distinct().toList();
    }

    /**
     * @param node      the node to test
     * @param converted the numbers in default units, by the identity of the quantity in the properties
     * @return true if all conditions hold
     */
    boolean matches(ModelGraph.Node node, Map<Object, Double> converted) {
        for (var condition : conditions) {
            if (!matches(condition, values(node, condition.property(), converted))) {
                return false;
            }
        }
        return true;
    }

    /** Several values, e.g. of a repeated element, match if one of them does, for "ne" if none is equal. */
    private static boolean matches(Condition condition, List<Object> values) {
        var wanted = condition.wanted();
        if (condition.operator() == Operator.EXISTS) {
            return values.isEmpty() != (Boolean) wanted;
        }
        if (values.isEmpty()) {
            return false;
        }
        return switch (condition.operator()) {
            case EQ -> values.stream().anyMatch(v -> same(v, wanted));
            case NE -> values.stream().noneMatch(v -> same(v, wanted));
            case IN -> values.stream().anyMatch(v -> ((Collection<?>) wanted).stream().anyMatch(w -> same(v, w)));
            case CONTAINS -> values.stream().anyMatch(v -> text(v).contains(text(wanted)));
            case STARTS_WITH -> values.stream().anyMatch(v -> text(v).startsWith(text(wanted)));
            case GT, GTE, LT, LTE -> values.stream().map(Conditions::number).filter(Objects::nonNull)
                    .anyMatch(v -> compare(condition.operator(), v, ((Number) wanted).doubleValue()));
            case EXISTS -> throw new IllegalStateException();
        };
    }

    private static boolean compare(Operator operator, double value, double wanted) {
        return switch (operator) {
            case GT -> value > wanted && !close(value, wanted);
            case GTE -> value > wanted || close(value, wanted);
            case LT -> value < wanted && !close(value, wanted);
            default -> value < wanted || close(value, wanted);
        };
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) <= TOLERANCE * Math.max(1, Math.max(Math.abs(a), Math.abs(b)));
    }

    private static boolean same(Object value, Object wanted) {
        var number = number(value);
        var other = number(wanted);
        if (number != null && other != null && (value instanceof Number || wanted instanceof Number)) {
            return close(number, other);
        }
        return text(value).equals(text(wanted));
    }

    private static Double number(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value instanceof String text) {
            try {
                return Double.valueOf(text.trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static String text(Object value) {
        return String.valueOf(value).toLowerCase(Locale.ROOT);
    }

    /**
     * The values of a property of a node. The name may lead into grouped values, separated by dots.
     *
     * @return the values, empty if the node has none; quantities are given as their number
     */
    static List<Object> values(ModelGraph.Node node, String property, Map<Object, Double> converted) {
        var result = new ArrayList<>();
        if (property.equals("name") || property.equals("id")) {
            var value = property.equals("name") ? node.name() : node.id();
            if (value != null) {
                result.add(value);
            }
            return result;
        }
        // the whole name is a key, or a part before a dot is, e.g. a custom property may contain dots
        for (int end = property.length(); end > 0 && result.isEmpty(); end = property.lastIndexOf('.', end - 1)) {
            var value = node.properties().get(property.substring(0, end));
            if (value != null) {
                var rest = end == property.length() ? List.<String>of()
                        : List.of(property.substring(end + 1).split("\\."));
                collect(value, rest, converted, result);
            }
        }
        return result;
    }

    private static void collect(Object value, List<String> path, Map<Object, Double> converted, List<Object> result) {
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> collect(item, path, converted, result));
        } else if (!path.isEmpty()) {
            if (value instanceof Map<?, ?> map && map.get(path.getFirst()) != null) {
                collect(map.get(path.getFirst()), path.subList(1, path.size()), converted, result);
            }
        } else if (value instanceof Map<?, ?> map && map.containsKey("value")) {
            var number = converted.get(value);
            result.add(number != null ? number : map.get("value"));
        } else if (value != null) {
            result.add(value);
        }
    }
}
