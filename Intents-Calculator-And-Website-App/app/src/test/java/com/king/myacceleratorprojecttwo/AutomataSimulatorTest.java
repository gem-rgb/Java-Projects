package com.king.myacceleratorprojecttwo;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AutomataSimulatorTest {
    private static final String STATES = "q0,q1";
    private static final String ALPHABET = "0,1";
    private static final String ACCEPTING = "q1";
    private static final String TRANSITIONS =
            "q0,0->q0;q0,1->q1;q1,0->q0;q1,1->q1";

    @Test
    public void acceptsStringsEndingInOne() {
        AutomataSimulator.Result accepted = run("101");
        assertTrue(accepted.isAccepted());
        assertEquals("q1", accepted.getFinalState());
        assertFalse(run("100").isAccepted());
    }

    @Test
    public void emptyInputLeavesMachineInStartState() {
        AutomataSimulator.Result result = run("");
        assertFalse(result.isAccepted());
        assertEquals("q0", result.getFinalState());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsSymbolsOutsideAlphabet() {
        run("102");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsNondeterministicTransitions() {
        AutomataSimulator.simulate(STATES, ALPHABET, "q0", ACCEPTING,
                TRANSITIONS + ";q0,1->q0", "1");
    }

    private AutomataSimulator.Result run(String input) {
        return AutomataSimulator.simulate(STATES, ALPHABET, "q0", ACCEPTING,
                TRANSITIONS, input);
    }
}
