package com.example.chronopro;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvTimer, tvMilliseconds;
    private TextView tvStatus, tvLapCount, tvEmptyLap;

    private Button btnStart, btnPause, btnReset, btnLap;

    private LinearLayout lapContainer;
    private ScrollView lapScroll;

    private Handler handler;

    private boolean isRunning = false;

    // Total completed elapsed time
    private long elapsedBeforeStart = 0;

    // Timestamp when current running session started
    private long startTimestamp = 0;

    private long currentElapsed = 0;
    private long lastLapTime = 0;

    private final ArrayList<Long> lapTimes = new ArrayList<>();

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {

            if (!isRunning) return;

            currentElapsed = elapsedBeforeStart
                    + SystemClock.elapsedRealtime()
                    - startTimestamp;

            updateTimerDisplay();

            handler.postDelayed(this, 30);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        handler = new Handler(Looper.getMainLooper());

        initializeViews();

        if (savedInstanceState != null) {

            elapsedBeforeStart =
                    savedInstanceState.getLong("elapsed", 0);

            currentElapsed = elapsedBeforeStart;

            isRunning = savedInstanceState.getBoolean("running", false);

            if (isRunning) {
                startTimestamp = SystemClock.elapsedRealtime();
            }

            ArrayList<Long> savedLaps =
                    savedInstanceState.getSerializable("laps") instanceof ArrayList
                            ? (ArrayList<Long>) savedInstanceState.getSerializable("laps")
                            : new ArrayList<>();

            lapTimes.addAll(savedLaps);

            if (!lapTimes.isEmpty()) {
                lastLapTime = lapTimes.get(lapTimes.size() - 1);
            }

            restoreLapViews();

        } else {

            updateTimerDisplay();
        }

        setupListeners();
        updateButtonStates();
        updateStatus();

    }

    private void initializeViews() {

        tvTimer = findViewById(R.id.tvTimer);
        tvMilliseconds = findViewById(R.id.tvMilliseconds);

        tvStatus = findViewById(R.id.tvStatus);
        tvLapCount = findViewById(R.id.tvLapCount);
        tvEmptyLap = findViewById(R.id.tvEmptyLap);

        btnStart = findViewById(R.id.btnStart);
        btnPause = findViewById(R.id.btnPause);
        btnReset = findViewById(R.id.btnReset);
        btnLap = findViewById(R.id.btnLap);

        lapContainer = findViewById(R.id.lapContainer);
        lapScroll = findViewById(R.id.lapScroll);
    }

    private void setupListeners() {

        btnStart.setOnClickListener(v -> startStopwatch());

        btnPause.setOnClickListener(v -> pauseStopwatch());

        btnReset.setOnClickListener(v -> resetStopwatch());

        btnLap.setOnClickListener(v -> recordLap());
    }

    // START / RESUME
    private void startStopwatch() {

        if (isRunning) return;

        startTimestamp = SystemClock.elapsedRealtime();

        isRunning = true;

        updateButtonStates();
        updateStatus();

        handler.removeCallbacks(timerRunnable);
        handler.post(timerRunnable);
    }

    // PAUSE
    private void pauseStopwatch() {

        if (!isRunning) return;

        currentElapsed = elapsedBeforeStart
                + SystemClock.elapsedRealtime()
                - startTimestamp;

        elapsedBeforeStart = currentElapsed;

        isRunning = false;

        handler.removeCallbacks(timerRunnable);

        updateTimerDisplay();
        updateButtonStates();
        updateStatus();
    }

    // RESET
    private void resetStopwatch() {

        isRunning = false;

        handler.removeCallbacks(timerRunnable);

        elapsedBeforeStart = 0;
        currentElapsed = 0;
        startTimestamp = 0;
        lastLapTime = 0;

        lapTimes.clear();

        lapContainer.removeAllViews();
        lapContainer.addView(tvEmptyLap);

        tvEmptyLap.setVisibility(View.VISIBLE);

        updateTimerDisplay();
        updateButtonStates();
        updateStatus();
        updateLapCount();
    }

    // LAP RECORD
    private void recordLap() {

        if (!isRunning) return;

        currentElapsed = elapsedBeforeStart
                + SystemClock.elapsedRealtime()
                - startTimestamp;

        long lapDuration = currentElapsed - lastLapTime;

        lastLapTime = currentElapsed;

        lapTimes.add(currentElapsed);

        tvEmptyLap.setVisibility(View.GONE);

        addLapView(
                lapTimes.size(),
                currentElapsed,
                lapDuration
        );

        updateLapCount();

        lapScroll.post(() ->
                lapScroll.fullScroll(View.FOCUS_DOWN)
        );
    }

    // CREATE LAP ROW
    private void addLapView(
            int lapNumber,
            long totalTime,
            long lapDuration) {

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        row.setPadding(dp(12), dp(14), dp(12), dp(14));

        GradientDrawable background = new GradientDrawable();

        background.setColor(Color.parseColor("#263449"));
        background.setCornerRadius(dp(12));

        row.setBackground(background);

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        rowParams.setMargins(0, dp(5), 0, dp(5));

        row.setLayoutParams(rowParams);

        TextView lapLabel = new TextView(this);

        lapLabel.setText(String.format(
                Locale.getDefault(),
                "LAP %02d",
                lapNumber
        ));

        lapLabel.setTextColor(Color.parseColor("#A78BFA"));
        lapLabel.setTextSize(13);
        lapLabel.setTypeface(null, Typeface.BOLD);

        TextView totalLabel = new TextView(this);

        totalLabel.setText(formatTime(totalTime));
        totalLabel.setTextColor(Color.WHITE);
        totalLabel.setTextSize(14);
        totalLabel.setGravity(Gravity.CENTER);

        TextView durationLabel = new TextView(this);

        durationLabel.setText(formatTime(lapDuration));
        durationLabel.setTextColor(Color.parseColor("#4ADE80"));
        durationLabel.setTextSize(13);
        durationLabel.setGravity(Gravity.END);

        LinearLayout.LayoutParams firstParams =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1);

        LinearLayout.LayoutParams secondParams =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f);

        LinearLayout.LayoutParams thirdParams =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f);

        row.addView(lapLabel, firstParams);
        row.addView(totalLabel, secondParams);
        row.addView(durationLabel, thirdParams);

        lapContainer.addView(row);
    }

    // RESTORE LAP ROWS
    private void restoreLapViews() {

        lapContainer.removeAllViews();

        if (lapTimes.isEmpty()) {

            lapContainer.addView(tvEmptyLap);
            tvEmptyLap.setVisibility(View.VISIBLE);

        } else {

            tvEmptyLap.setVisibility(View.GONE);

            long previous = 0;

            for (int i = 0; i < lapTimes.size(); i++) {

                long total = lapTimes.get(i);

                addLapView(
                        i + 1,
                        total,
                        total - previous
                );

                previous = total;
            }
        }

        updateLapCount();
    }

    // TIMER DISPLAY
    private void updateTimerDisplay() {

        long totalMilliseconds = currentElapsed;

        long totalSeconds = totalMilliseconds / 1000;

        long hours = totalSeconds / 3600;

        long minutes = (totalSeconds % 3600) / 60;

        long seconds = totalSeconds % 60;

        long centiseconds = (totalMilliseconds % 1000) / 10;

        tvTimer.setText(String.format(
                Locale.getDefault(),
                "%02d:%02d:%02d",
                hours,
                minutes,
                seconds
        ));

        tvMilliseconds.setText(String.format(
                Locale.getDefault(),
                ".%02d",
                centiseconds
        ));
    }

    // FORMAT LAP TIME
    private String formatTime(long milliseconds) {

        long totalSeconds = milliseconds / 1000;

        long hours = totalSeconds / 3600;

        long minutes = (totalSeconds % 3600) / 60;

        long seconds = totalSeconds % 60;

        long centiseconds = (milliseconds % 1000) / 10;

        return String.format(
                Locale.getDefault(),
                "%02d:%02d:%02d.%02d",
                hours,
                minutes,
                seconds,
                centiseconds
        );
    }

    // BUTTON STATES
    private void updateButtonStates() {

        btnStart.setEnabled(!isRunning);
        btnPause.setEnabled(isRunning);
        btnLap.setEnabled(isRunning);

        boolean hasElapsed = currentElapsed > 0;

        btnReset.setEnabled(isRunning || hasElapsed || !lapTimes.isEmpty());

        btnStart.setAlpha(isRunning ? 0.45f : 1f);
        btnPause.setAlpha(isRunning ? 1f : 0.45f);
        btnLap.setAlpha(isRunning ? 1f : 0.45f);
        btnReset.setAlpha(btnReset.isEnabled() ? 1f : 0.45f);

        btnStart.setText(isRunning ? "Running" :
                (currentElapsed > 0 ? "▶ Resume" : "▶ Start"));
    }

    private void updateStatus() {

        if (isRunning) {

            tvStatus.setText("RUNNING");
            tvStatus.setTextColor(Color.parseColor("#4ADE80"));

        } else if (currentElapsed > 0) {

            tvStatus.setText("PAUSED");
            tvStatus.setTextColor(Color.parseColor("#FBBF24"));

        } else {

            tvStatus.setText("READY");
            tvStatus.setTextColor(Color.parseColor("#4ADE80"));
        }
    }

    private void updateLapCount() {

        tvLapCount.setText(
                lapTimes.size() + " LAPS"
        );
    }

    private int dp(int value) {

        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    // SAVE STATE ON ACTIVITY RECREATION
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        if (isRunning) {

            currentElapsed = elapsedBeforeStart
                    + SystemClock.elapsedRealtime()
                    - startTimestamp;
        }

        outState.putLong("elapsed", currentElapsed);
        outState.putBoolean("running", isRunning);
        outState.putSerializable("laps", new ArrayList<>(lapTimes));

        super.onSaveInstanceState(outState);
    }

    // ACTIVITY LIFECYCLE
    @Override
    protected void onPause() {
        super.onPause();

        // Stop UI updates while backgrounded.
        // Stopwatch itself continues using elapsedRealtime().
        handler.removeCallbacks(timerRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (isRunning) {

            currentElapsed = elapsedBeforeStart
                    + SystemClock.elapsedRealtime()
                    - startTimestamp;

            updateTimerDisplay();

            handler.removeCallbacks(timerRunnable);
            handler.post(timerRunnable);
        }
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacks(timerRunnable);

        super.onDestroy();
    }
}
