package com.king.myacceleratorprojecttwo;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class AutomataSimulator {
    public static final class Result {
        private final boolean accepted;
        private final String finalState;

        private Result(boolean accepted, String finalState) {
            this.accepted = accepted;
            this.finalState = finalState;
        }

        public boolean isAccepted() {
            return accepted;
        }

        public String getFinalState() {
            return finalState;
        }
    }

    private AutomataSimulator() {
    }

    public static Result simulate(String statesInput, String alphabetInput, String startState,
                                  String acceptingInput, String transitionsInput,
                                  String inputString) {
        Set<String> states = parseList(statesInput, "states", false);
        Set<String> alphabet = parseList(alphabetInput, "alphabet", false);
        Set<String> acceptingStates = parseList(acceptingInput, "accepting states", true);
        String normalizedStartState = startState == null ? "" : startState.trim();
        if (!states.contains(normalizedStartState)) {
            throw new IllegalArgumentException("The start state must be in the states list.");
        }
        if (!states.containsAll(acceptingStates)) {
            throw new IllegalArgumentException("Every accepting state must be declared.");
        }

        Map<String, String> transitions = parseTransitions(transitionsInput, states, alphabet);
        String currentState = normalizedStartState;
        for (String symbol : tokenizeInput(inputString, alphabet)) {
            if (!alphabet.contains(symbol)) {
                throw new IllegalArgumentException("Input symbol '" + symbol
                        + "' is not in the alphabet.");
            }
            String nextState = transitions.get(key(currentState, symbol));
            if (nextState == null) {
                return new Result(false, currentState);
            }
            currentState = nextState;
        }
        return new Result(acceptingStates.contains(currentState), currentState);
    }

    private static Map<String, String> parseTransitions(String input, Set<String> states,
                                                        Set<String> alphabet) {
        Map<String, String> transitions = new HashMap<>();
        if (input == null || input.trim().isEmpty()) {
            return transitions;
        }
        for (String entry : input.split(";", -1)) {
            String transition = entry.trim();
            if (transition.isEmpty()) {
                throw new IllegalArgumentException("Remove the empty transition entry.");
            }
            String[] sides = transition.split("->", -1);
            if (sides.length != 2) {
                throw new IllegalArgumentException(
                        "Use transition format state,symbol->nextState.");
            }
            String[] source = sides[0].split(",", -1);
            if (source.length != 2) {
                throw new IllegalArgumentException(
                        "Use transition format state,symbol->nextState.");
            }
            String state = source[0].trim();
            String symbol = source[1].trim();
            String nextState = sides[1].trim();
            if (!states.contains(state) || !states.contains(nextState)) {
                throw new IllegalArgumentException("Transitions may only use declared states.");
            }
            if (!alphabet.contains(symbol)) {
                throw new IllegalArgumentException("Transition symbol '" + symbol
                        + "' is not in the alphabet.");
            }
            if (transitions.put(key(state, symbol), nextState) != null) {
                throw new IllegalArgumentException(
                        "This is deterministic: each state/symbol pair can have only one transition.");
            }
        }
        return transitions;
    }

    private static Set<String> parseList(String input, String label, boolean allowEmpty) {
        if (input == null || input.trim().isEmpty()) {
            if (allowEmpty) {
                return new HashSet<>();
            }
            throw new IllegalArgumentException("Enter " + label + ".");
        }
        Set<String> values = new HashSet<>();
        for (String item : input.split(",", -1)) {
            String value = item.trim();
            if (value.isEmpty()) {
                throw new IllegalArgumentException("Remove the empty item from " + label + ".");
            }
            values.add(value);
        }
        return values;
    }

    private static String[] tokenizeInput(String input, Set<String> alphabet) {
        String value = input == null ? "" : input.trim();
        if (value.isEmpty()) {
            return new String[0];
        }
        if (value.contains(" ") || value.contains(",")) {
            return value.split("[\\s,]+");
        }
        boolean singleCharacterAlphabet = true;
        for (String symbol : alphabet) {
            if (symbol.length() != 1) {
                singleCharacterAlphabet = false;
                break;
            }
        }
        if (singleCharacterAlphabet) {
            String[] symbols = new String[value.length()];
            for (int i = 0; i < value.length(); i++) {
                symbols[i] = value.substring(i, i + 1);
            }
            return symbols;
        }
        return new String[]{value};
    }

    private static String key(String state, String symbol) {
        return state + '\u0000' + symbol;
    }
}
