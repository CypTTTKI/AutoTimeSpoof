package com.custom.autotimespoof;

import android.os.SystemClock;
import android.app.Application;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AutoTimeHook implements IXposedHookLoadPackage {

    private static volatile long offsetMs = 0L;
    private static volatile String debugStatus = "Not loaded";

    private boolean isAutoTimeKey(String key) {
        return Settings.Global.AUTO_TIME.equals(key)
            || Settings.Global.AUTO_TIME_ZONE.equals(key);
    }

    private void loadOffset(Context ctx) {
        // 1. Try TimeProvider first
        try (Cursor c = ctx.getContentResolver().query(
                TimeProvider.CONTENT_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                offsetMs = c.getLong(0);
                debugStatus = "Provider OK: " + (offsetMs / 60000L) + " min";
                return;
            } else {
                debugStatus = "Provider returned null (blocked by Android 11+)";
            }
        } catch (Throwable t) {
            debugStatus = "Provider err: " + t.getClass().getSimpleName();
        }

        // 2. Fallback: read /sdcard/Android/data/<pkg>/files/faketime.txt
        try {
            File dir = ctx.getExternalFilesDir(null);
            if (dir != null) {
                File file = new File(dir, "faketime.txt");
                if (file.exists()) {
                    try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                        String line = br.readLine();
                        if (line != null && !line.trim().isEmpty() && !line.trim().equalsIgnoreCase("real")) {
                            line = line.trim();
                            long now = System.currentTimeMillis();
                            Date target;
                            if (line.length() <= 5 && line.contains(":")) {
                                String[] p = line.split(":");
                                Calendar cal = Calendar.getInstance();
                                cal.setTimeInMillis(now);
                                cal.set(Calendar.HOUR_OF_DAY, Integer.parseInt(p[0].trim()));
                                cal.set(Calendar.MINUTE, Integer.parseInt(p[1].trim()));
                                cal.set(Calendar.SECOND, 0);
                                cal.set(Calendar.MILLISECOND, 0);
                                target = cal.getTime();
                            } else {
                                target = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(line);
                            }
                            if (target != null) {
                                offsetMs = target.getTime() - now;
                                debugStatus = "File OK: " + (offsetMs / 60000L) + " min";
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("com.custom.autotimespoof".equals(lpparam.packageName)) return;

        XC_MethodHook intHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isAutoTimeKey((String) param.args[1])) param.setResult(1);
            }
        };
        XC_MethodHook stringHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isAutoTimeKey((String) param.args[1])) param.setResult("1");
            }
        };

        XposedHelpers.findAndHookMethod(Settings.Global.class, "getInt",
                ContentResolver.class, String.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.Global.class, "getInt",
                ContentResolver.class, String.class, int.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.Global.class, "getString",
                ContentResolver.class, String.class, stringHook);
        XposedHelpers.findAndHookMethod(Settings.System.class, "getInt",
                ContentResolver.class, String.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.System.class, "getInt",
                ContentResolver.class, String.class, int.class, intHook);

        XposedHelpers.findAndHookMethod(Application.class, "onCreate",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        final Context ctx = (Context) param.thisObject;
                        loadOffset(ctx);
                        new Handler(Looper.getMainLooper()).post(() ->
                            Toast.makeText(ctx, "AutoTimeSpoof: " + debugStatus, Toast.LENGTH_LONG).show()
                        );
                    }
                });

        XposedHelpers.findAndHookMethod(System.class, "currentTimeMillis",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (offsetMs != 0L) {
                            param.setResult((long) param.getResult() + offsetMs);
                        }
                    }
                });
        XposedHelpers.findAndHookMethod(SystemClock.class, "elapsedRealtime",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (offsetMs != 0L) {
                            param.setResult((long) param.getResult() + offsetMs);
                        }
                    }
                });

        XposedHelpers.findAndHookMethod(SystemClock.class, "elapsedRealtimeNanos",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (offsetMs != 0L) {
                            param.setResult((long) param.getResult() + (offsetMs * 1_000_000L));
                        }
                    }
                });
        
    }
}
