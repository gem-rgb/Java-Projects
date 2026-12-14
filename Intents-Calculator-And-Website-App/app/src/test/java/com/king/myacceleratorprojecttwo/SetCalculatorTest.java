package com.king.myacceleratorprojecttwo;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SetCalculatorTest {
    @Test
    public void computesFiniteSetOperations() {
        java.util.Set<String> first = SetCalculator.parse("{a,b,c}");
        java.util.Set<String> second = SetCalculator.parse("{b,c,d}");

        assertEquals("{a, b, c, d}", SetCalculator.calculate(
                first, second, SetCalculator.Operation.UNION));
        assertEquals("{b, c}", SetCalculator.calculate(
                first, second, SetCalculator.Operation.INTERSECTION));
        assertEquals("{a}", SetCalculator.calculate(
                first, second, SetCalculator.Operation.DIFFERENCE));
        assertEquals("{a, d}", SetCalculator.calculate(
                first, second, SetCalculator.Operation.SYMMETRIC_DIFFERENCE));
        assertEquals("false", SetCalculator.calculate(
                first, second, SetCalculator.Operation.SUBSET));
        assertEquals("true", SetCalculator.calculate(SetCalculator.parse("{a,b,c}"),
                SetCalculator.parse("{b,c}"), SetCalculator.Operation.SUBSET));
    }

    @Test
    public void removesDuplicateElements() {
        assertEquals("{1, 2}", SetCalculator.calculate(SetCalculator.parse("1,1,2"),
                SetCalculator.parse("{}"), SetCalculator.Operation.UNION));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsEmptySetElement() {
        SetCalculator.parse("{a,,b}");
    }
}
