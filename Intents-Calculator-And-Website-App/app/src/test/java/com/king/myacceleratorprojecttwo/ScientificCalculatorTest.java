package com.king.myacceleratorprojecttwo;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ScientificCalculatorTest {
    @Test
    public void respectsOperatorPrecedenceAndRightAssociativeExponentiation() {
        assertEquals(14d, ScientificCalculator.evaluate("2 + 3 * 4", true), 1e-10);
        assertEquals(512d, ScientificCalculator.evaluate("2^3^2", true), 1e-10);
        assertEquals(-4d, ScientificCalculator.evaluate("-2^2", true), 1e-10);
    }

    @Test
    public void evaluatesScientificFunctionsAndAngleUnits() {
        assertEquals(0.5d, ScientificCalculator.evaluate("sin(30)", true), 1e-10);
        assertEquals(Math.PI / 2d, ScientificCalculator.evaluate("asin(1)", false), 1e-10);
        assertEquals(2d, ScientificCalculator.evaluate("log(100)", true), 1e-10);
        assertEquals(1d, ScientificCalculator.evaluate("ln(e)", true), 1e-10);
        assertEquals(120d, ScientificCalculator.evaluate("5!", true), 1e-10);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsDivisionByZero() {
        ScientificCalculator.evaluate("1/0", true);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsSquareRootOfNegativeNumber() {
        ScientificCalculator.evaluate("sqrt(-1)", true);
    }
}
