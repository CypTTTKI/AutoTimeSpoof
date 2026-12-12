package com.custom.autotimespoof;

import android.app.Application;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.provider.Settings;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class AutoTimeHook implements IXposedHookLoadPackage {

    private static volatile long offsetMs = 0L;

    private boolean isAutoTimeKey(String key) {
        return Settings.Global.AUTO_TIME.equals(key)
            || Settings.Global.AUTO_TIME_ZONE.equals(key);
    }

    private void loadOffset(Context ctx) {
        try (Cursor c = ctx.getContentResolver().query(
                TimeProvider.CONTENT_URI, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                offsetMs = c.getLong(0);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("com.custom.autotimespoof".equals(lpparam.packageName)) return;

        // 1. Keep auto_time and auto_time_zone spoofed to 1
        XC_MethodHook intHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isAutoTimeKey((String) param.args[1])) {
                    param.setResult(1);
                }
            }
        };

        XC_MethodHook stringHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (isAutoTimeKey((String) param.args[1])) {
                    param.setResult("1");
                }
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

        // 2. Read the saved offset from AutoTimeSpoof's TimeProvider on app launch
        XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class,
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        loadOffset((Context) param.args[0]);
                    }
                });

        // 3. Apply virtual clock shift
        XposedHelpers.findAndHookMethod(System.class, "currentTimeMillis",
                new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (offsetMs != 0L) {
                            param.setResult((long) param.getResult() + offsetMs);
                        }
                    }
                });
    }
}
