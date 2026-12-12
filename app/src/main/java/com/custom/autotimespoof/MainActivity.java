package com.custom.autotimespoof;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private TextView statusText;
    private SharedPreferences prefs;
    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateStatus();
            ticker.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(TimeProvider.PREFS_NAME, MODE_PRIVATE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(64, 120, 64, 64);

        statusText = new TextView(this);
        statusText.setTextSize(18f);
        statusText.setPadding(0, 0, 0, 48);
        layout.addView(statusText);

        Button pickBtn = new Button(this);
        pickBtn.setText("Set Fake Date & Time");
        pickBtn.setOnClickListener(v -> openDateTimePicker());
        layout.addView(pickBtn);

        Button resetBtn = new Button(this);
        resetBtn.setText("Reset to Real Time");
        resetBtn.setOnClickListener(v -> {
            prefs.edit().putLong(TimeProvider.KEY_OFFSET_MS, 0L).apply();
            updateStatus();
            Toast.makeText(this, "Reset to real time. Force-stop Ubora.", Toast.LENGTH_SHORT).show();
        });
        layout.addView(resetBtn);

        setContentView(layout);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ticker.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tickRunnable);
    }

    private void openDateTimePicker() {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            new TimePickerDialog(this, (tView, hourOfDay, minute) -> {
                Calendar target = Calendar.getInstance();
                target.set(year, month, dayOfMonth, hourOfDay, minute, 0);
                target.set(Calendar.MILLISECOND, 0);

                long offsetMs = target.getTimeInMillis() - System.currentTimeMillis();
                prefs.edit().putLong(TimeProvider.KEY_OFFSET_MS, offsetMs).apply();
                updateStatus();
                Toast.makeText(this, "Saved. Force-stop and reopen Ubora.", Toast.LENGTH_SHORT).show();
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateStatus() {
        long offset = prefs.getLong(TimeProvider.KEY_OFFSET_MS, 0L);
        if (offset == 0L) {
            statusText.setText("Status: Real Time (No Spoof)");
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss a", Locale.US);
            String virtualNow = sdf.format(new Date(System.currentTimeMillis() + offset));
            statusText.setText("Status: Spoofed\nUbora sees: " + virtualNow);
        }
    }
}
