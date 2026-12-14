package com.king.myacceleratorprojecttwo;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MatrixCalculatorTest {
    @Test
    public void parsesAndMultipliesMatrices() {
        double[][] result = MatrixCalculator.calculate(
                MatrixCalculator.parse("1,2;3,4"),
                MatrixCalculator.parse("5,6;7,8"),
                MatrixCalculator.Operation.MULTIPLY);

        assertEquals("19    22\n43    50", MatrixCalculator.format(result));
    }

    @Test
    public void calculatesDeterminantAndInverse() {
        double[][] matrix = MatrixCalculator.parse("1,2;3,4");
        assertEquals("-2", MatrixCalculator.format(MatrixCalculator.calculate(
                matrix, null, MatrixCalculator.Operation.DETERMINANT)));
        assertEquals("-2    1\n1.5    -0.5", MatrixCalculator.format(
                MatrixCalculator.calculate(matrix, null, MatrixCalculator.Operation.INVERSE)));
    }

    @Test
    public void handlesSmallButInvertibleMatrices() {
        double[][] matrix = MatrixCalculator.parse("0.000000000001,0;0,0.000000000001");
        assertEquals("0.000000000000000000000001", MatrixCalculator.format(MatrixCalculator.calculate(
                matrix, null, MatrixCalculator.Operation.DETERMINANT)));
        assertEquals("1000000000000    0\n0    1000000000000",
                MatrixCalculator.format(MatrixCalculator.calculate(
                        matrix, null, MatrixCalculator.Operation.INVERSE)));
    }

    @Test
    public void calculatesRankAndReducedRowEchelonForm() {
        double[][] matrix = MatrixCalculator.parse("1,2,3;2,4,6");
        assertEquals("1    2    3\n0    0    0", MatrixCalculator.format(
                MatrixCalculator.calculate(matrix, null, MatrixCalculator.Operation.RREF)));
        assertEquals("1", MatrixCalculator.format(
                MatrixCalculator.calculate(matrix, null, MatrixCalculator.Operation.RANK)));
    }

    @Test
    public void solvesUniqueLinearSystem() {
        double[][] solution = MatrixCalculator.solve(
                MatrixCalculator.parse("2,1;1,-1"),
                MatrixCalculator.parse("5;1"));
        assertEquals("2\n1", MatrixCalculator.format(solution));
    }

    @Test
    public void solvesSystemsWithVeryDifferentCoefficientAndConstantScales() {
        double[][] solution = MatrixCalculator.solve(
                MatrixCalculator.parse("0.001,0;0,2"),
                MatrixCalculator.parse("1000000000000;4"));
        assertEquals("1000000000000000\n2", MatrixCalculator.format(solution));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInconsistentLinearSystem() {
        MatrixCalculator.solve(MatrixCalculator.parse("1,1;2,2"),
                MatrixCalculator.parse("2;5"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnderdeterminedLinearSystem() {
        MatrixCalculator.solve(MatrixCalculator.parse("1,1"),
                MatrixCalculator.parse("2"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsRaggedMatrix() {
        MatrixCalculator.parse("1,2;3");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsSingularInverse() {
        MatrixCalculator.calculate(MatrixCalculator.parse("1,2;2,4"), null,
                MatrixCalculator.Operation.INVERSE);
    }
}
