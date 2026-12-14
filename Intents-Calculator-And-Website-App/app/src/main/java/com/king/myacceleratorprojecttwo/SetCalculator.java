package com.king.myacceleratorprojecttwo;

import java.util.LinkedHashSet;
import java.util.Set;

public final class SetCalculator {
    public enum Operation {
        UNION, INTERSECTION, DIFFERENCE, SYMMETRIC_DIFFERENCE, SUBSET
    }

    private SetCalculator() {
    }

    public static Set<String> parse(String input) {
        if (input == null) {
            throw new IllegalArgumentException("Enter a set, for example {a,b,c}.");
        }
        String value = input.trim();
        if (value.startsWith("{") && value.endsWith("}")) {
            value = value.substring(1, value.length() - 1).trim();
        } else if (value.startsWith("{") || value.endsWith("}")) {
            throw new IllegalArgumentException("Use matching braces around a set.");
        }
        LinkedHashSet<String> set = new LinkedHashSet<>();
        if (value.isEmpty()) {
            return set;
        }
        for (String element : value.split(",", -1)) {
            String normalized = element.trim();
            if (normalized.isEmpty()) {
                throw new IllegalArgumentException("Set elements cannot be empty.");
            }
            set.add(normalized);
        }
        return set;
    }

    public static String calculate(Set<String> first, Set<String> second, Operation operation) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        switch (operation) {
            case UNION:
                result.addAll(first);
                result.addAll(second);
                return format(result);
            case INTERSECTION:
                for (String element : first) {
                    if (second.contains(element)) {
                        result.add(element);
                    }
                }
                return format(result);
            case DIFFERENCE:
                for (String element : first) {
                    if (!second.contains(element)) {
                        result.add(element);
                    }
                }
                return format(result);
            case SYMMETRIC_DIFFERENCE:
                for (String element : first) {
                    if (!second.contains(element)) {
                        result.add(element);
                    }
                }
                for (String element : second) {
                    if (!first.contains(element)) {
                        result.add(element);
                    }
                }
                return format(result);
            case SUBSET:
                return first.containsAll(second) ? "true" : "false";
            default:
                throw new IllegalArgumentException("Unsupported set operation.");
        }
    }

    private static String format(Set<String> elements) {
        return "{" + String.join(", ", elements) + "}";
    }
}
