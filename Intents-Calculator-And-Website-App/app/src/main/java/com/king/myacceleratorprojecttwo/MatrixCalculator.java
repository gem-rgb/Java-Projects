package com.king.myacceleratorprojecttwo;

import java.math.BigDecimal;
import java.util.Locale;

public final class MatrixCalculator {
    private static final int MAX_DIMENSION = 8;
    private static final double EPSILON = 1e-12;

    public enum Operation {
        ADD, SUBTRACT, MULTIPLY, TRANSPOSE, DETERMINANT, INVERSE, RREF, RANK
    }

    private MatrixCalculator() {
    }

    public static double[][] parse(String input) {
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter a matrix, for example 1,2;3,4.");
        }
        String[] rows = input.trim().split(";", -1);
        if (rows.length > MAX_DIMENSION) {
            throw new IllegalArgumentException("Matrices are limited to 8 rows.");
        }
        String[][] tokens = new String[rows.length][];
        int columns = -1;
        for (int row = 0; row < rows.length; row++) {
            tokens[row] = rows[row].trim().split(",", -1);
            if (columns == -1) {
                columns = tokens[row].length;
            } else if (tokens[row].length != columns) {
                throw new IllegalArgumentException("Every matrix row must have the same number of columns.");
            }
            if (columns == 0 || columns > MAX_DIMENSION) {
                throw new IllegalArgumentException("Matrices are limited to 8 columns.");
            }
        }
        double[][] matrix = new double[rows.length][columns];
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < columns; column++) {
                String token = tokens[row][column].trim();
                if (token.isEmpty()) {
                    throw new IllegalArgumentException("Matrix entries cannot be empty.");
                }
                try {
                    matrix[row][column] = Double.parseDouble(token);
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException("Invalid matrix entry: " + token);
                }
                if (Double.isNaN(matrix[row][column]) || Double.isInfinite(matrix[row][column])) {
                    throw new IllegalArgumentException("Matrix entries must be finite numbers.");
                }
            }
        }
        return matrix;
    }

    public static double[][] calculate(double[][] first, double[][] second, Operation operation) {
        switch (operation) {
            case ADD:
            case SUBTRACT:
                requireSameShape(first, second);
                double[][] sum = new double[first.length][first[0].length];
                for (int row = 0; row < first.length; row++) {
                    for (int column = 0; column < first[row].length; column++) {
                        sum[row][column] = operation == Operation.ADD
                                ? first[row][column] + second[row][column]
                                : first[row][column] - second[row][column];
                    }
                }
                return sum;
            case MULTIPLY:
                if (first[0].length != second.length) {
                    throw new IllegalArgumentException(
                            "The first matrix's columns must match the second matrix's rows.");
                }
                double[][] product = new double[first.length][second[0].length];
                for (int row = 0; row < first.length; row++) {
                    for (int column = 0; column < second[0].length; column++) {
                        for (int index = 0; index < second.length; index++) {
                            product[row][column] += first[row][index] * second[index][column];
                        }
                    }
                }
                return product;
            case TRANSPOSE:
                double[][] transpose = new double[first[0].length][first.length];
                for (int row = 0; row < first.length; row++) {
                    for (int column = 0; column < first[row].length; column++) {
                        transpose[column][row] = first[row][column];
                    }
                }
                return transpose;
            case INVERSE:
                return inverse(first);
            case RREF:
                return reducedRowEchelonForm(first);
            case RANK:
                return new double[][]{{rank(first)}};
            case DETERMINANT:
                return new double[][]{{determinant(first)}};
            default:
                throw new IllegalArgumentException("Unsupported matrix operation.");
        }
    }

    public static double[][] solve(double[][] coefficients, double[][] constants) {
        if (constants.length != coefficients.length || constants[0].length != 1) {
            throw new IllegalArgumentException(
                    "The right-hand side must be one column with one value per equation.");
        }
        int rows = coefficients.length;
        int columns = coefficients[0].length;
        double[][] augmented = new double[rows][columns + 1];
        for (int row = 0; row < rows; row++) {
            System.arraycopy(coefficients[row], 0, augmented[row], 0, columns);
            augmented[row][columns] = constants[row][0];
        }
        double coefficientTolerance = pivotTolerance(coefficients);
        double constantTolerance = pivotTolerance(constants);
        int pivotRow = 0;
        for (int column = 0; column < columns && pivotRow < rows; column++) {
            int bestRow = pivotRow;
            for (int row = pivotRow + 1; row < rows; row++) {
                if (Math.abs(augmented[row][column]) > Math.abs(augmented[bestRow][column])) {
                    bestRow = row;
                }
            }
            if (Math.abs(augmented[bestRow][column]) <= coefficientTolerance) {
                continue;
            }
            swapRows(augmented, pivotRow, bestRow);
            normalizeSystemPivotRow(augmented, pivotRow, column, columns,
                    coefficientTolerance);
            eliminateSystemColumn(augmented, pivotRow, column, columns,
                    coefficientTolerance);
            pivotRow++;
        }
        for (int row = pivotRow; row < rows; row++) {
            boolean allZero = true;
            for (int column = 0; column < columns; column++) {
                allZero &= Math.abs(augmented[row][column]) <= coefficientTolerance;
            }
            if (allZero && Math.abs(augmented[row][columns]) > constantTolerance) {
                throw new IllegalArgumentException("This system is inconsistent; it has no solution.");
            }
        }
        if (pivotRow < columns) {
            throw new IllegalArgumentException(
                    "This system does not have a unique solution; its variables are dependent or underdetermined.");
        }
        double[][] solution = new double[columns][1];
        for (int row = 0; row < columns; row++) {
            solution[row][0] = augmented[row][columns];
        }
        return solution;
    }

    public static String format(double[][] matrix) {
        StringBuilder result = new StringBuilder();
        for (int row = 0; row < matrix.length; row++) {
            if (row > 0) {
                result.append('\n');
            }
            for (int column = 0; column < matrix[row].length; column++) {
                if (column > 0) {
                    result.append("    ");
                }
                result.append(formatNumber(matrix[row][column]));
            }
        }
        return result.toString();
    }

    private static String formatNumber(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("The result is outside the real number range.");
        }
        double nearestInteger = Math.rint(value);
        if (nearestInteger != 0d
                && Math.abs(value - nearestInteger) <= EPSILON * Math.max(1d, Math.abs(value))
                && Math.abs(nearestInteger) <= Long.MAX_VALUE) {
            return Long.toString((long) nearestInteger);
        }
        return new BigDecimal(String.format(Locale.US, "%.6g", value))
                .stripTrailingZeros().toPlainString();
    }

    private static void requireSameShape(double[][] first, double[][] second) {
        if (first.length != second.length || first[0].length != second[0].length) {
            throw new IllegalArgumentException("Both matrices must have the same dimensions.");
        }
    }

    private static double determinant(double[][] input) {
        requireSquare(input);
        double[][] matrix = copy(input);
        double pivotTolerance = pivotTolerance(matrix);
        double determinant = 1d;
        for (int pivot = 0; pivot < matrix.length; pivot++) {
            int pivotRow = pivot;
            for (int row = pivot + 1; row < matrix.length; row++) {
                if (Math.abs(matrix[row][pivot]) > Math.abs(matrix[pivotRow][pivot])) {
                    pivotRow = row;
                }
            }
            if (Math.abs(matrix[pivotRow][pivot]) <= pivotTolerance) {
                return 0d;
            }
            if (pivotRow != pivot) {
                swapRows(matrix, pivot, pivotRow);
                determinant = -determinant;
            }
            double pivotValue = matrix[pivot][pivot];
            determinant *= pivotValue;
            for (int row = pivot + 1; row < matrix.length; row++) {
                double factor = matrix[row][pivot] / pivotValue;
                for (int column = pivot + 1; column < matrix.length; column++) {
                    matrix[row][column] -= factor * matrix[pivot][column];
                }
            }
        }
        return determinant;
    }

    private static double[][] inverse(double[][] input) {
        requireSquare(input);
        int size = input.length;
        double[][] left = copy(input);
        double pivotTolerance = pivotTolerance(left);
        double[][] right = new double[size][size];
        for (int i = 0; i < size; i++) {
            right[i][i] = 1d;
        }
        for (int pivot = 0; pivot < size; pivot++) {
            int pivotRow = pivot;
            for (int row = pivot + 1; row < size; row++) {
                if (Math.abs(left[row][pivot]) > Math.abs(left[pivotRow][pivot])) {
                    pivotRow = row;
                }
            }
            if (Math.abs(left[pivotRow][pivot]) <= pivotTolerance) {
                throw new IllegalArgumentException("This matrix is singular and has no inverse.");
            }
            if (pivotRow != pivot) {
                swapRows(left, pivot, pivotRow);
                swapRows(right, pivot, pivotRow);
            }
            double divisor = left[pivot][pivot];
            for (int column = 0; column < size; column++) {
                left[pivot][column] /= divisor;
                right[pivot][column] /= divisor;
            }
            for (int row = 0; row < size; row++) {
                if (row == pivot) {
                    continue;
                }
                double factor = left[row][pivot];
                for (int column = 0; column < size; column++) {
                    left[row][column] -= factor * left[pivot][column];
                    right[row][column] -= factor * right[pivot][column];
                }
            }
        }
        return right;
    }

    private static double[][] reducedRowEchelonForm(double[][] input) {
        double[][] matrix = copy(input);
        eliminateColumnWise(matrix);
        return matrix;
    }

    private static int rank(double[][] input) {
        double[][] matrix = reducedRowEchelonForm(input);
        double tolerance = pivotTolerance(matrix);
        int rank = 0;
        for (double[] row : matrix) {
            for (double value : row) {
                if (Math.abs(value) > tolerance) {
                    rank++;
                    break;
                }
            }
        }
        return rank;
    }

    private static void eliminateColumnWise(double[][] matrix) {
        double tolerance = pivotTolerance(matrix);
        int pivotRow = 0;
        for (int column = 0; column < matrix[0].length && pivotRow < matrix.length; column++) {
            int bestRow = pivotRow;
            for (int row = pivotRow + 1; row < matrix.length; row++) {
                if (Math.abs(matrix[row][column]) > Math.abs(matrix[bestRow][column])) {
                    bestRow = row;
                }
            }
            if (Math.abs(matrix[bestRow][column]) <= tolerance) {
                continue;
            }
            swapRows(matrix, pivotRow, bestRow);
            normalizePivotRow(matrix, pivotRow, column, tolerance);
            eliminateColumn(matrix, pivotRow, column, tolerance);
            pivotRow++;
        }
    }

    private static void normalizePivotRow(double[][] matrix, int pivotRow, int pivotColumn,
                                          double tolerance) {
        double divisor = matrix[pivotRow][pivotColumn];
        for (int column = 0; column < matrix[pivotRow].length; column++) {
            matrix[pivotRow][column] /= divisor;
            if (Math.abs(matrix[pivotRow][column]) <= tolerance) {
                matrix[pivotRow][column] = 0d;
            }
        }
        matrix[pivotRow][pivotColumn] = 1d;
    }

    private static void normalizeSystemPivotRow(double[][] matrix, int pivotRow, int pivotColumn,
                                                int coefficientCount, double tolerance) {
        double divisor = matrix[pivotRow][pivotColumn];
        for (int column = 0; column < matrix[pivotRow].length; column++) {
            matrix[pivotRow][column] /= divisor;
            if (column < coefficientCount && Math.abs(matrix[pivotRow][column]) <= tolerance) {
                matrix[pivotRow][column] = 0d;
            }
        }
        matrix[pivotRow][pivotColumn] = 1d;
    }

    private static void eliminateSystemColumn(double[][] matrix, int pivotRow, int pivotColumn,
                                              int coefficientCount, double tolerance) {
        for (int row = 0; row < matrix.length; row++) {
            if (row == pivotRow) {
                continue;
            }
            double factor = matrix[row][pivotColumn];
            if (Math.abs(factor) <= tolerance) {
                matrix[row][pivotColumn] = 0d;
                continue;
            }
            for (int column = 0; column < matrix[row].length; column++) {
                matrix[row][column] -= factor * matrix[pivotRow][column];
                if (column < coefficientCount && Math.abs(matrix[row][column]) <= tolerance) {
                    matrix[row][column] = 0d;
                }
            }
        }
    }

    private static void eliminateColumn(double[][] matrix, int pivotRow, int pivotColumn,
                                        double tolerance) {
        for (int row = 0; row < matrix.length; row++) {
            if (row == pivotRow) {
                continue;
            }
            double factor = matrix[row][pivotColumn];
            if (Math.abs(factor) <= tolerance) {
                matrix[row][pivotColumn] = 0d;
                continue;
            }
            for (int column = 0; column < matrix[row].length; column++) {
                matrix[row][column] -= factor * matrix[pivotRow][column];
                if (Math.abs(matrix[row][column]) <= tolerance) {
                    matrix[row][column] = 0d;
                }
            }
        }
    }

    private static void requireSquare(double[][] matrix) {
        if (matrix.length != matrix[0].length) {
            throw new IllegalArgumentException("This operation requires a square matrix.");
        }
    }

    private static double pivotTolerance(double[][] matrix) {
        double scale = 0d;
        for (double[] row : matrix) {
            for (double value : row) {
                scale = Math.max(scale, Math.abs(value));
            }
        }
        return Math.ulp(scale) * matrix.length * 8d;
    }

    private static double[][] copy(double[][] source) {
        double[][] result = new double[source.length][];
        for (int row = 0; row < source.length; row++) {
            result[row] = source[row].clone();
        }
        return result;
    }

    private static void swapRows(double[][] matrix, int first, int second) {
        double[] row = matrix[first];
        matrix[first] = matrix[second];
        matrix[second] = row;
    }
}
