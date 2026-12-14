package com.king.myacceleratorprojecttwo;

import java.util.Locale;

public final class ScientificCalculator {
    private ScientificCalculator() {
    }

    public static double evaluate(String expression, boolean degrees) {
        Parser parser = new Parser(expression, degrees);
        double value = parser.parseExpression();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) {
            throw new IllegalArgumentException("Unexpected input at position "
                    + (parser.position + 1));
        }
        return finite(value);
    }

    private static double finite(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("The result is outside the real number range.");
        }
        return value;
    }

    private static final class Parser {
        private final String input;
        private final boolean degrees;
        private int position;

        private Parser(String expression, boolean degrees) {
            if (expression == null || expression.trim().isEmpty()) {
                throw new IllegalArgumentException("Enter an expression.");
            }
            input = expression;
            this.degrees = degrees;
        }

        private double parseExpression() {
            double value = parseTerm();
            while (true) {
                skipWhitespace();
                if (consume('+')) {
                    value = finite(value + parseTerm());
                } else if (consume('-')) {
                    value = finite(value - parseTerm());
                } else {
                    return value;
                }
            }
        }

        private double parseTerm() {
            double value = parseUnary();
            while (true) {
                skipWhitespace();
                if (consume('*')) {
                    value = finite(value * parseUnary());
                } else if (consume('/')) {
                    double divisor = parseUnary();
                    if (divisor == 0d) {
                        throw new IllegalArgumentException("Division by zero is undefined.");
                    }
                    value = finite(value / divisor);
                } else if (consume('%')) {
                    double divisor = parseUnary();
                    if (divisor == 0d) {
                        throw new IllegalArgumentException("Remainder by zero is undefined.");
                    }
                    value = finite(value % divisor);
                } else {
                    return value;
                }
            }
        }

        private double parseUnary() {
            skipWhitespace();
            if (consume('+')) {
                return parseUnary();
            }
            if (consume('-')) {
                return finite(-parseUnary());
            }
            return parsePower();
        }

        private double parsePower() {
            double value = parsePostfix();
            skipWhitespace();
            if (consume('^')) {
                value = finite(Math.pow(value, parseUnary()));
            }
            return value;
        }

        private double parsePostfix() {
            double value = parsePrimary();
            while (true) {
                skipWhitespace();
                if (!consume('!')) {
                    return value;
                }
                if (value < 0d || value != Math.rint(value) || value > 170d) {
                    throw new IllegalArgumentException(
                            "Factorial requires a whole number from 0 to 170.");
                }
                double factorial = 1d;
                for (int i = 2; i <= (int) value; i++) {
                    factorial *= i;
                }
                value = factorial;
            }
        }

        private double parsePrimary() {
            skipWhitespace();
            if (consume('(')) {
                double value = parseExpression();
                skipWhitespace();
                require(')', "Missing closing parenthesis.");
                return value;
            }

            if (position < input.length()
                    && (Character.isDigit(input.charAt(position)) || input.charAt(position) == '.')) {
                return parseNumber();
            }

            String name = parseIdentifier();
            if (name.isEmpty()) {
                throw new IllegalArgumentException("Expected a number, constant, or function at position "
                        + (position + 1));
            }
            String identifier = name.toLowerCase(Locale.ROOT);
            skipWhitespace();
            if (identifier.equals("pi") || identifier.equals("π")) {
                return Math.PI;
            }
            if (identifier.equals("e")) {
                return Math.E;
            }
            require('(', "Function " + name + " requires parentheses.");
            double argument = parseExpression();
            skipWhitespace();
            require(')', "Missing closing parenthesis for " + name + ".");
            return applyFunction(identifier, argument);
        }

        private double applyFunction(String function, double argument) {
            switch (function) {
                case "sin":
                    return finite(Math.sin(toRadians(argument)));
                case "cos":
                    return finite(Math.cos(toRadians(argument)));
                case "tan": {
                    double radians = toRadians(argument);
                    if (Math.abs(Math.cos(radians)) < 1e-15) {
                        throw new IllegalArgumentException(
                                "Tangent is undefined at this angle.");
                    }
                    return finite(Math.tan(radians));
                }
                case "asin":
                    return inverseAngle(Math.asin(argument));
                case "acos":
                    return inverseAngle(Math.acos(argument));
                case "atan":
                    return inverseAngle(Math.atan(argument));
                case "sqrt":
                    if (argument < 0d) {
                        throw new IllegalArgumentException("Square root requires a non-negative value.");
                    }
                    return Math.sqrt(argument);
                case "abs":
                    return Math.abs(argument);
                case "ln":
                    if (argument <= 0d) {
                        throw new IllegalArgumentException("Natural logarithm requires a positive value.");
                    }
                    return Math.log(argument);
                case "log":
                    if (argument <= 0d) {
                        throw new IllegalArgumentException("Logarithm requires a positive value.");
                    }
                    return Math.log10(argument);
                case "exp":
                    return finite(Math.exp(argument));
                default:
                    throw new IllegalArgumentException("Unknown function: " + function);
            }
        }

        private double toRadians(double value) {
            return degrees ? Math.toRadians(value) : value;
        }

        private double inverseAngle(double radians) {
            return finite(degrees ? Math.toDegrees(radians) : radians);
        }

        private double parseNumber() {
            int start = position;
            boolean hasDigit = false;
            while (position < input.length() && Character.isDigit(input.charAt(position))) {
                hasDigit = true;
                position++;
            }
            if (position < input.length() && input.charAt(position) == '.') {
                position++;
                while (position < input.length() && Character.isDigit(input.charAt(position))) {
                    hasDigit = true;
                    position++;
                }
            }
            if (!hasDigit) {
                throw new IllegalArgumentException("Invalid number at position " + (start + 1));
            }
            if (position < input.length()
                    && (input.charAt(position) == 'e' || input.charAt(position) == 'E')) {
                int exponentPosition = position++;
                if (position < input.length()
                        && (input.charAt(position) == '+' || input.charAt(position) == '-')) {
                    position++;
                }
                int exponentStart = position;
                while (position < input.length() && Character.isDigit(input.charAt(position))) {
                    position++;
                }
                if (exponentStart == position) {
                    position = exponentPosition;
                }
            }
            try {
                return finite(Double.parseDouble(input.substring(start, position)));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid number at position " + (start + 1));
            }
        }

        private String parseIdentifier() {
            skipWhitespace();
            int start = position;
            while (position < input.length()
                    && Character.isLetter(input.charAt(position))) {
                position++;
            }
            return input.substring(start, position);
        }

        private void skipWhitespace() {
            while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
                position++;
            }
        }

        private boolean consume(char expected) {
            if (position < input.length() && input.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void require(char expected, String message) {
            if (!consume(expected)) {
                throw new IllegalArgumentException(message);
            }
        }

        private boolean isAtEnd() {
            return position >= input.length();
        }
    }
}
