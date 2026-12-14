package com.king.myacceleratorprojecttwo;

import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class CalculatorActivity extends AppCompatActivity {
    private enum Mode {
        BASIC, SCIENTIFIC, MATRIX, SETS, AUTOMATA, CLOCK
    }

    private static final String MODE_KEY = "selected_mode";
    private static final String DEGREES_KEY = "degrees";
    private static final String TWENTY_FOUR_HOUR_KEY = "twenty_four_hour";
    private static final String HISTORY_KEY = "calculation_history";
    private static final int MAX_HISTORY_ITEMS = 8;
    private static final int PURPLE = 0xFF5A43D6;
    private static final int INK = 0xFF241B49;
    private static final int MUTED = 0xFF747187;
    private static final int SURFACE = 0xFFFFFFFF;

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Map<Mode, MaterialButton> modeButtons = new HashMap<>();
    private FrameLayout content;
    private TextView liveTime;
    private LinearLayout historyItems;
    private Mode currentMode = Mode.BASIC;
    private boolean degrees = true;
    private boolean twentyFourHour;
    private String pendingExpression;

    private final Runnable clockTick = new Runnable() {
        @Override
        public void run() {
            updateLiveTime();
            clockHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calculator);

        content = findViewById(R.id.calculator_content);
        liveTime = findViewById(R.id.calculator_live_time);
        historyItems = findViewById(R.id.calculator_history);
        degrees = getPreferences(MODE_PRIVATE).getBoolean(DEGREES_KEY, true);
        twentyFourHour = getPreferences(MODE_PRIVATE).getBoolean(
                TWENTY_FOUR_HOUR_KEY, android.text.format.DateFormat.is24HourFormat(this));
        currentMode = readSelectedMode();

        createModeButtons();
        findViewById(R.id.clear_calculator_history).setOnClickListener(view -> clearHistory());
        refreshHistory();
        renderMode();
        updateLiveTime();
    }

    @Override
    protected void onResume() {
        super.onResume();
        clockHandler.removeCallbacks(clockTick);
        clockHandler.post(clockTick);
    }

    @Override
    protected void onPause() {
        clockHandler.removeCallbacks(clockTick);
        super.onPause();
    }

    private void createModeButtons() {
        LinearLayout modes = findViewById(R.id.calculator_modes);
        String[] labels = {
                getString(R.string.mode_basic),
                getString(R.string.mode_scientific),
                getString(R.string.mode_matrix),
                getString(R.string.mode_sets),
                getString(R.string.mode_automata),
                getString(R.string.mode_clock)
        };
        Mode[] values = Mode.values();
        for (int i = 0; i < values.length; i++) {
            Mode mode = values[i];
            MaterialButton button = new MaterialButton(this);
            button.setText(labels[i]);
            button.setAllCaps(false);
            button.setTextSize(13f);
            button.setMinHeight(dp(40));
            button.setMinimumHeight(dp(40));
            button.setCornerRadius(dp(18));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(40));
            params.rightMargin = dp(8);
            modes.addView(button, params);
            modeButtons.put(mode, button);
            button.setOnClickListener(view -> {
                currentMode = mode;
                getPreferences(MODE_PRIVATE).edit().putString(MODE_KEY, mode.name()).apply();
                updateModeButtons();
                renderMode();
            });
        }
        updateModeButtons();
    }

    private void updateModeButtons() {
        for (Map.Entry<Mode, MaterialButton> entry : modeButtons.entrySet()) {
            boolean selected = entry.getKey() == currentMode;
            entry.getValue().setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    selected ? PURPLE : SURFACE));
            entry.getValue().setTextColor(selected ? SURFACE : INK);
            entry.getValue().setStrokeWidth(dp(1));
            entry.getValue().setStrokeColor(android.content.res.ColorStateList.valueOf(
                    selected ? PURPLE : 0xFFE0DDED));
            entry.getValue().setContentDescription(getString(R.string.mode_accessibility,
                    entry.getValue().getText(), selected ? getString(R.string.selected) : ""));
        }
    }

    private Mode readSelectedMode() {
        String saved = getPreferences(MODE_PRIVATE).getString(MODE_KEY, Mode.BASIC.name());
        if (saved == null) {
            return Mode.BASIC;
        }
        try {
            return Mode.valueOf(saved);
        } catch (IllegalArgumentException exception) {
            return Mode.BASIC;
        }
    }

    private void renderMode() {
        content.removeAllViews();
        switch (currentMode) {
            case BASIC:
                renderBasic();
                break;
            case SCIENTIFIC:
                renderScientific();
                break;
            case MATRIX:
                renderMatrices();
                break;
            case SETS:
                renderSets();
                break;
            case AUTOMATA:
                renderAutomata();
                break;
            case CLOCK:
                renderClock();
                break;
            default:
                throw new IllegalStateException("Unsupported calculator mode: " + currentMode);
        }
    }

    private LinearLayout createPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(0, dp(8), 0, dp(20));
        content.addView(panel, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        return panel;
    }

    private void renderBasic() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.basic_description);
        EditText first = addInput(panel, R.string.first_number, false);
        EditText second = addInput(panel, R.string.second_number, false);
        int decimalInput = android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
                | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED;
        first.setInputType(decimalInput);
        second.setInputType(decimalInput);
        TextView result = addResult(panel);
        LinearLayout row = addButtonRow(panel);
        addActionButton(row, R.string.add, view -> calculateBasic(first, second, result, '+'));
        addActionButton(row, R.string.subtract, view -> calculateBasic(first, second, result, '-'));
        row = addButtonRow(panel);
        addActionButton(row, R.string.multiply, view -> calculateBasic(first, second, result, '*'));
        addActionButton(row, R.string.divide, view -> calculateBasic(first, second, result, '/'));
    }

    private void renderScientific() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.scientific_description);
        EditText expression = addInput(panel, R.string.expression_hint, true);
        expression.setSingleLine(true);
        if (pendingExpression != null) {
            expression.setText(pendingExpression);
            pendingExpression = null;
        }
        LinearLayout row = addButtonRow(panel);
        MaterialButton angleButton = addActionButton(row, degrees
                ? R.string.angle_degrees : R.string.angle_radians, view -> {
            degrees = !degrees;
            getPreferences(MODE_PRIVATE).edit().putBoolean(DEGREES_KEY, degrees).apply();
            angleButtonLabel((MaterialButton) view, degrees);
        });
        angleButton.setContentDescription(getString(R.string.angle_mode_accessibility));

        TextView result = addResult(panel);
        addActionButton(addButtonRow(panel), R.string.calculate,
                view -> evaluateExpression(expression, result));

        String[][] keys = {
                {"sin(", "cos(", "tan(", "asin(", "acos(", "atan("},
                {"ln(", "log(", "sqrt(", "abs(", "exp(", "!"},
                {"π", "e", "^", "(", ")", "⌫"}
        };
        for (String[] keyRow : keys) {
            LinearLayout buttons = addButtonRow(panel);
            for (String key : keyRow) {
                MaterialButton button = addActionButton(buttons, key, view -> {
                    if ("⌫".equals(key)) {
                        deleteBeforeCursor(expression);
                    } else {
                        insertAtCursor(expression, key);
                    }
                });
                button.setContentDescription(getString(R.string.insert_key_accessibility, key));
            }
        }
        addDescription(panel, R.string.scientific_help);
    }

    private void angleButtonLabel(MaterialButton button, boolean useDegrees) {
        button.setText(useDegrees ? R.string.angle_degrees : R.string.angle_radians);
    }

    private void evaluateExpression(EditText expression, TextView result) {
        try {
            double value = ScientificCalculator.evaluate(
                    expression.getText().toString(), degrees);
            String formatted = formatNumber(value);
            result.setText(formatted);
            addHistory(expression.getText().toString(), formatted);
        } catch (IllegalArgumentException exception) {
            result.setText(getString(R.string.calculation_error, exception.getMessage()));
        }
    }

    private void renderMatrices() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.matrix_description);
        EditText first = addInput(panel, R.string.matrix_a_hint, true);
        EditText second = addInput(panel, R.string.matrix_b_hint, true);
        second.setVisibility(View.GONE);
        TextView result = addResult(panel);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.ADD,
                R.string.matrix_add, true);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.SUBTRACT,
                R.string.matrix_subtract, true);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.MULTIPLY,
                R.string.matrix_multiply, true);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.TRANSPOSE,
                R.string.matrix_transpose, false);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.DETERMINANT,
                R.string.matrix_determinant, false);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.INVERSE,
                R.string.matrix_inverse, false);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.RREF,
                R.string.matrix_rref, false);
        addMatrixButtonRow(panel, first, second, result, MatrixCalculator.Operation.RANK,
                R.string.matrix_rank, false);
        addMatrixSolveButton(panel, first, second, result);
        addDescription(panel, R.string.matrix_help);
    }

    private void addMatrixSolveButton(LinearLayout panel, EditText coefficients, EditText constants,
                                     TextView result) {
        addActionButton(addButtonRow(panel), R.string.matrix_solve, view -> {
            constants.setVisibility(View.VISIBLE);
            constants.setHint(R.string.matrix_rhs_hint);
            try {
                double[][] solution = MatrixCalculator.solve(
                        MatrixCalculator.parse(coefficients.getText().toString()),
                        MatrixCalculator.parse(constants.getText().toString()));
                result.setText(MatrixCalculator.format(solution));
            } catch (IllegalArgumentException exception) {
                result.setText(getString(R.string.calculation_error, exception.getMessage()));
            }
        });
    }

    private void addMatrixButtonRow(LinearLayout panel, EditText first, EditText second,
                                    TextView result, MatrixCalculator.Operation operation,
                                    int label, boolean needsSecond) {
        addActionButton(addButtonRow(panel), label, view -> {
            second.setVisibility(needsSecond ? View.VISIBLE : View.GONE);
            if (needsSecond) {
                second.setHint(R.string.matrix_b_hint);
            }
            try {
                double[][] a = MatrixCalculator.parse(first.getText().toString());
                double[][] b = needsSecond
                        ? MatrixCalculator.parse(second.getText().toString()) : null;
                result.setText(MatrixCalculator.format(
                        MatrixCalculator.calculate(a, b, operation)));
            } catch (IllegalArgumentException exception) {
                result.setText(getString(R.string.calculation_error, exception.getMessage()));
            }
        });
    }

    private void renderSets() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.set_description);
        EditText first = addInput(panel, R.string.set_a_hint, true);
        EditText second = addInput(panel, R.string.set_b_hint, true);
        TextView result = addResult(panel);
        addSetButton(panel, first, second, result, R.string.set_union,
                SetCalculator.Operation.UNION);
        addSetButton(panel, first, second, result, R.string.set_intersection,
                SetCalculator.Operation.INTERSECTION);
        addSetButton(panel, first, second, result, R.string.set_difference,
                SetCalculator.Operation.DIFFERENCE);
        addSetButton(panel, first, second, result, R.string.set_symmetric_difference,
                SetCalculator.Operation.SYMMETRIC_DIFFERENCE);
        addSetButton(panel, first, second, result, R.string.set_subset,
                SetCalculator.Operation.SUBSET);
        addDescription(panel, R.string.set_help);
    }

    private void addSetButton(LinearLayout panel, EditText first, EditText second,
                              TextView result, int label, SetCalculator.Operation operation) {
        addActionButton(addButtonRow(panel), label, view -> {
            try {
                result.setText(SetCalculator.calculate(
                        SetCalculator.parse(first.getText().toString()),
                        SetCalculator.parse(second.getText().toString()), operation));
            } catch (IllegalArgumentException exception) {
                result.setText(getString(R.string.calculation_error, exception.getMessage()));
            }
        });
    }

    private void renderAutomata() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.automata_description);
        EditText states = addInput(panel, R.string.automata_states_hint, true);
        EditText alphabet = addInput(panel, R.string.automata_alphabet_hint, true);
        EditText start = addInput(panel, R.string.automata_start_hint, true);
        EditText accepting = addInput(panel, R.string.automata_accepting_hint, true);
        EditText transitions = addInput(panel, R.string.automata_transitions_hint, true);
        EditText input = addInput(panel, R.string.automata_input_hint, true);
        TextView result = addResult(panel);
        addActionButton(addButtonRow(panel), R.string.simulate,
                view -> simulateDfa(states, alphabet, start, accepting, transitions, input, result));
        addDescription(panel, R.string.automata_help);
    }

    private void simulateDfa(EditText states, EditText alphabet, EditText start,
                             EditText accepting, EditText transitions, EditText input,
                             TextView result) {
        try {
            AutomataSimulator.Result simulation = AutomataSimulator.simulate(
                    states.getText().toString(),
                    alphabet.getText().toString(),
                    start.getText().toString(),
                    accepting.getText().toString(),
                    transitions.getText().toString(),
                    input.getText().toString());
            result.setText(getString(simulation.isAccepted()
                    ? R.string.automata_accepted : R.string.automata_rejected,
                    simulation.getFinalState()));
        } catch (IllegalArgumentException exception) {
            result.setText(getString(R.string.calculation_error, exception.getMessage()));
        }
    }

    private void renderClock() {
        LinearLayout panel = createPanel();
        addDescription(panel, R.string.clock_description);
        TextView largeTime = new TextView(this);
        largeTime.setTag("large-clock-time");
        largeTime.setTextColor(INK);
        largeTime.setTextSize(40f);
        largeTime.setGravity(Gravity.CENTER);
        largeTime.setContentDescription(getString(R.string.clock_time_accessibility));
        panel.addView(largeTime, matchWrap());

        TextView date = new TextView(this);
        date.setTag("large-clock-date");
        date.setTextColor(MUTED);
        date.setTextSize(16f);
        date.setGravity(Gravity.CENTER);
        panel.addView(date, matchWrap());

        TextView zone = new TextView(this);
        zone.setTag("large-clock-zone");
        zone.setTextColor(MUTED);
        zone.setTextSize(14f);
        zone.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams zoneParams = matchWrap();
        zoneParams.topMargin = dp(8);
        panel.addView(zone, zoneParams);

        LinearLayout row = addButtonRow(panel);
        MaterialButton formatButton = addActionButton(row,
                twentyFourHour ? R.string.clock_use_12_hour : R.string.clock_use_24_hour, view -> {
                    twentyFourHour = !twentyFourHour;
                    getPreferences(MODE_PRIVATE).edit()
                            .putBoolean(TWENTY_FOUR_HOUR_KEY, twentyFourHour).apply();
                    updateClockViews(largeTime, date, zone, formatButtonLabel(view, twentyFourHour));
                });
        formatButton.setTag("clock-format");
        addDescription(panel, R.string.clock_timezone_help);
        updateClockViews(largeTime, date, zone, formatButton);
    }

    private MaterialButton formatButtonLabel(View view, boolean use24Hour) {
        MaterialButton button = (MaterialButton) view;
        button.setText(use24Hour ? R.string.clock_use_12_hour : R.string.clock_use_24_hour);
        return button;
    }

    private void updateClockViews(TextView time, TextView date, TextView zone,
                                  MaterialButton formatButton) {
        Date now = new Date();
        TimeZone timeZone = TimeZone.getDefault();
        String timePattern = twentyFourHour ? "HH:mm:ss" : "h:mm:ss a";
        time.setText(new SimpleDateFormat(timePattern, Locale.getDefault()).format(now));
        date.setText(new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now));
        zone.setText(getString(R.string.clock_timezone,
                timeZone.getDisplayName(timeZone.inDaylightTime(now), TimeZone.LONG, Locale.getDefault()),
                timeZone.getID()));
        formatButton.setContentDescription(getString(R.string.clock_format_accessibility,
                twentyFourHour ? getString(R.string.clock_24_hour)
                        : getString(R.string.clock_12_hour)));
    }

    private void updateLiveTime() {
        if (liveTime == null) {
            return;
        }
        Date now = new Date();
        String pattern = twentyFourHour ? "HH:mm:ss" : "h:mm:ss a";
        String time = new SimpleDateFormat(pattern, Locale.getDefault()).format(now);
        String date = new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now);
        liveTime.setText(getString(R.string.live_time, time, date));
        View clockTime = content == null ? null : content.findViewWithTag("large-clock-time");
        View clockDate = content == null ? null : content.findViewWithTag("large-clock-date");
        View clockZone = content == null ? null : content.findViewWithTag("large-clock-zone");
        View format = content == null ? null : content.findViewWithTag("clock-format");
        if (clockTime instanceof TextView && clockDate instanceof TextView
                && clockZone instanceof TextView && format instanceof MaterialButton) {
            updateClockViews((TextView) clockTime, (TextView) clockDate,
                    (TextView) clockZone, (MaterialButton) format);
        }
    }

    private void calculateBasic(EditText first, EditText second, TextView result, char operation) {
        double a;
        double b;
        try {
            a = parseFinite(first.getText().toString(), getString(R.string.first_number));
        } catch (IllegalArgumentException exception) {
            first.setError(exception.getMessage());
            return;
        }
        first.setError(null);
        try {
            b = parseFinite(second.getText().toString(), getString(R.string.second_number));
        } catch (IllegalArgumentException exception) {
            second.setError(exception.getMessage());
            return;
        }
        second.setError(null);
        if (operation == '/' && b == 0d) {
            second.setError(getString(R.string.divide_by_zero));
            return;
        }
        double answer;
        switch (operation) {
            case '+':
                answer = a + b;
                break;
            case '-':
                answer = a - b;
                break;
            case '*':
                answer = a * b;
                break;
            case '/':
                answer = a / b;
                break;
            default:
                throw new IllegalArgumentException("Unsupported arithmetic operation.");
        }
        if (Double.isNaN(answer) || Double.isInfinite(answer)) {
            result.setText(R.string.result_out_of_range);
        } else {
            String formatted = formatNumber(answer);
            result.setText(formatted);
            String expression = first.getText().toString().trim() + " "
                    + operation + " " + second.getText().toString().trim();
            addHistory(expression, formatted);
        }
    }

    private void addHistory(String expression, String result) {
        JSONArray history = readHistory();
        JSONArray updated = new JSONArray();
        JSONObject entry = new JSONObject();
        try {
            entry.put("expression", expression);
            entry.put("result", result);
            updated.put(entry);
            for (int i = 0; i < history.length() && updated.length() < MAX_HISTORY_ITEMS; i++) {
                JSONObject previous = history.optJSONObject(i);
                if (previous != null
                        && (!expression.equals(previous.optString("expression"))
                        || !result.equals(previous.optString("result")))) {
                    updated.put(previous);
                }
            }
            getPreferences(MODE_PRIVATE).edit().putString(HISTORY_KEY, updated.toString()).apply();
        } catch (JSONException exception) {
            throw new IllegalStateException("Could not save calculation history.", exception);
        }
        refreshHistory();
    }

    private JSONArray readHistory() {
        String saved = getPreferences(MODE_PRIVATE).getString(HISTORY_KEY, "[]");
        try {
            return new JSONArray(saved == null ? "[]" : saved);
        } catch (JSONException exception) {
            getPreferences(MODE_PRIVATE).edit().remove(HISTORY_KEY).apply();
            return new JSONArray();
        }
    }

    private void refreshHistory() {
        if (historyItems == null) {
            return;
        }
        historyItems.removeAllViews();
        JSONArray history = readHistory();
        for (int i = 0; i < history.length(); i++) {
            JSONObject item = history.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String expression = item.optString("expression");
            String result = item.optString("result");
            MaterialButton button = new MaterialButton(this);
            button.setText(expression + " = " + result);
            button.setAllCaps(false);
            button.setTextSize(11f);
            button.setMinHeight(dp(34));
            button.setMinimumHeight(dp(34));
            button.setCornerRadius(dp(14));
            button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
            button.setTextColor(INK);
            button.setStrokeColor(android.content.res.ColorStateList.valueOf(0xFFE0DDED));
            button.setStrokeWidth(dp(1));
            button.setContentDescription(getString(R.string.reuse_history_accessibility,
                    expression, result));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
            params.rightMargin = dp(6);
            historyItems.addView(button, params);
            button.setOnClickListener(view -> reuseHistory(expression));
        }
    }

    private void reuseHistory(String expression) {
        pendingExpression = expression;
        currentMode = Mode.SCIENTIFIC;
        getPreferences(MODE_PRIVATE).edit().putString(MODE_KEY, currentMode.name()).apply();
        updateModeButtons();
        renderMode();
    }

    private void clearHistory() {
        getPreferences(MODE_PRIVATE).edit().remove(HISTORY_KEY).apply();
        refreshHistory();
    }

    private double parseFinite(String value, String label) {
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException(getString(R.string.enter_value, label));
        }
        try {
            double number = Double.parseDouble(value.trim());
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                throw new IllegalArgumentException(getString(R.string.finite_number));
            }
            return number;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(getString(R.string.invalid_number, label));
        }
    }

    private TextView addResult(LinearLayout parent) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(SURFACE);
        card.setRadius(dp(18));
        card.setCardElevation(dp(2));
        LinearLayout.LayoutParams cardParams = matchWrap();
        cardParams.topMargin = dp(8);
        cardParams.bottomMargin = dp(12);
        parent.addView(card, cardParams);

        TextView result = new TextView(this);
        result.setText(R.string.result_placeholder);
        result.setTextColor(INK);
        result.setTextSize(20f);
        result.setGravity(Gravity.CENTER_VERTICAL);
        result.setMinHeight(dp(64));
        result.setPadding(dp(16), dp(12), dp(16), dp(12));
        setPoliteLiveRegion(result);
        card.addView(result, new MaterialCardView.LayoutParams(
                MaterialCardView.LayoutParams.MATCH_PARENT,
                MaterialCardView.LayoutParams.WRAP_CONTENT));
        return result;
    }

    private void addDescription(LinearLayout parent, int textResource) {
        TextView description = new TextView(this);
        description.setText(textResource);
        description.setTextColor(MUTED);
        description.setTextSize(14f);
        description.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(8);
        params.bottomMargin = dp(8);
        parent.addView(description, params);
    }

    private EditText addInput(LinearLayout parent, int hintResource, boolean multiline) {
        EditText input = new EditText(this);
        input.setHint(hintResource);
        input.setTextColor(INK);
        input.setHintTextColor(MUTED);
        input.setTextSize(15f);
        input.setSingleLine(!multiline);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | (multiline ? android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                : android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        input.setGravity(multiline ? Gravity.TOP | Gravity.START : Gravity.CENTER_VERTICAL);
        input.setMinHeight(dp(multiline ? 56 : 52));
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFCBC7D8));
        input.setSelectAllOnFocus(false);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(5);
        params.bottomMargin = dp(5);
        parent.addView(input, params);
        return input;
    }

    private LinearLayout addButtonRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(4);
        params.bottomMargin = dp(4);
        parent.addView(row, params);
        return row;
    }

    private MaterialButton addActionButton(LinearLayout row, int label,
                                           View.OnClickListener listener) {
        MaterialButton button = new MaterialButton(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13f);
        button.setMinHeight(dp(44));
        button.setMinimumHeight(dp(44));
        button.setCornerRadius(dp(12));
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
        button.setTextColor(INK);
        button.setStrokeColor(android.content.res.ColorStateList.valueOf(0xFFE0DDED));
        button.setStrokeWidth(dp(1));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, dp(48), 1f);
        params.leftMargin = dp(5);
        params.rightMargin = dp(5);
        row.addView(button, params);
        button.setOnClickListener(listener);
        return button;
    }

    private MaterialButton addActionButton(LinearLayout row, String label,
                                           View.OnClickListener listener) {
        MaterialButton button = addActionButton(row, R.string.calculate, listener);
        button.setText(label);
        button.setContentDescription(getString(R.string.insert_key_accessibility, label));
        return button;
    }

    private void insertAtCursor(EditText input, String text) {
        Editable editable = input.getText();
        int start = Math.max(input.getSelectionStart(), 0);
        int end = Math.max(input.getSelectionEnd(), 0);
        editable.replace(Math.min(start, end), Math.max(start, end), text);
        input.requestFocus();
    }

    private void deleteBeforeCursor(EditText input) {
        int start = input.getSelectionStart();
        int end = input.getSelectionEnd();
        if (start < 0 || end < 0) {
            return;
        }
        if (start != end) {
            input.getText().delete(Math.min(start, end), Math.max(start, end));
        } else if (start > 0) {
            input.getText().delete(start - 1, start);
        }
        input.requestFocus();
    }

    private String formatNumber(double value) {
        if (value == Math.rint(value) && Math.abs(value) <= Long.MAX_VALUE) {
            return Long.toString((long) value);
        }
        return new BigDecimal(String.format(Locale.US, "%.10g", value))
                .stripTrailingZeros().toPlainString();
    }

    private void setPoliteLiveRegion(View view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        }
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
