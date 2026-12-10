package com.custom.autotimespoof;

import android.content.ContentResolver;
import android.provider.Settings;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class AutoTimeHook implements IXposedHookLoadPackage {

    private boolean isAutoTimeKey(String key) {
        return Settings.Global.AUTO_TIME.equals(key)
            || Settings.Global.AUTO_TIME_ZONE.equals(key);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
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

        // Hook Settings.Global (standard on modern Android)
        XposedHelpers.findAndHookMethod(Settings.Global.class, "getInt",
                ContentResolver.class, String.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.Global.class, "getInt",
                ContentResolver.class, String.class, int.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.Global.class, "getString",
                ContentResolver.class, String.class, stringHook);

        // Hook Settings.System (fallback for older apps)
        XposedHelpers.findAndHookMethod(Settings.System.class, "getInt",
                ContentResolver.class, String.class, intHook);
        XposedHelpers.findAndHookMethod(Settings.System.class, "getInt",
                ContentResolver.class, String.class, int.class, intHook);
    }
}
