package com.v20.tvbox;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

/** 把系统往「电视盒子」上掰的几项设置，全部可逆。 */
public final class TvOps {

    private static final String KEY_SIZE = "display_size_forced";
    private static final String KEY_DENSITY = "display_density_forced";
    private static final String KEY_LOCKSCREEN = "lockscreen_disabled";

    private static final String[] ANIM_KEYS = {
            "animator_duration_scale",
            "transition_animation_scale",
            "window_animation_scale"
    };

    private TvOps() {
    }

    public static boolean hasSecureWrite(Context context) {
        return context.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    public static String grantCommand(Context context) {
        return "adb shell pm grant " + context.getPackageName()
                + " android.permission.WRITE_SECURE_SETTINGS";
    }

    public static String noPermissionTip(Context context) {
        return "缺少系统设置权限，请在「设置 › 查看 ADB 授权命令」里按提示授权后再试";
    }

    // ---------- 画面比例 ----------

    public static String applySize(Context context, int width, int height, int dpi) {
        if (!hasSecureWrite(context)) {
            return noPermissionTip(context);
        }
        ContentResolver cr = context.getContentResolver();
        try {
            boolean sizeOk = Settings.Global.putString(cr, KEY_SIZE, width + "," + height);
            boolean dpiOk = Settings.Global.putInt(cr, KEY_DENSITY, dpi);
            if (sizeOk && dpiOk) {
                return "已切换到 " + width + "×" + height + " · " + dpi + "dpi";
            }
            return "写入被系统拒绝，请改用电脑端脚本（wm size / wm density）";
        } catch (Exception e) {
            return "写入失败：" + e.getClass().getSimpleName();
        }
    }

    public static String resetSize(Context context) {
        if (!hasSecureWrite(context)) {
            return noPermissionTip(context);
        }
        try {
            ContentResolver cr = context.getContentResolver();
            Settings.Global.putString(cr, KEY_SIZE, null);
            Settings.Global.putString(cr, KEY_DENSITY, null);
            return "已恢复手机原始分辨率";
        } catch (Exception e) {
            return "还原失败：" + e.getClass().getSimpleName();
        }
    }

    public static boolean isSizeForced(Context context) {
        try {
            String value = Settings.Global.getString(context.getContentResolver(), KEY_SIZE);
            return value != null && value.length() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- 常亮 ----------

    public static boolean isKeepAwake(Context context) {
        try {
            int value = Settings.System.getInt(context.getContentResolver(),
                    Settings.System.SCREEN_OFF_TIMEOUT);
            return value >= 2000000000;
        } catch (Exception e) {
            return false;
        }
    }

    public static String setKeepAwake(Context context, boolean on) {
        try {
            boolean ok = Settings.System.putInt(context.getContentResolver(),
                    Settings.System.SCREEN_OFF_TIMEOUT, on ? Integer.MAX_VALUE : 600000);
            return ok ? (on ? "屏幕已设为常亮" : "已恢复 10 分钟自动息屏")
                    : "修改失败，请用电脑端脚本执行 settings put system screen_off_timeout";
        } catch (Exception e) {
            return "修改失败：" + e.getClass().getSimpleName();
        }
    }

    // ---------- 锁屏 ----------

    public static boolean isLockscreenDisabled(Context context) {
        try {
            return Settings.Secure.getInt(context.getContentResolver(), KEY_LOCKSCREEN, 0) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static String setLockscreenDisabled(Context context, boolean disabled) {
        if (!hasSecureWrite(context)) {
            return noPermissionTip(context);
        }
        try {
            boolean ok = Settings.Secure.putInt(context.getContentResolver(), KEY_LOCKSCREEN,
                    disabled ? 1 : 0);
            if (!ok) {
                return "写入被拒绝，请用电脑端脚本执行";
            }
            return disabled ? "已请求屏蔽锁屏" : "已恢复锁屏";
        } catch (Exception e) {
            return "失败：" + e.getClass().getSimpleName();
        }
    }

    // ---------- 动画 ----------

    public static boolean isAnimationsOff(Context context) {
        try {
            float value = Settings.Global.getFloat(context.getContentResolver(),
                    ANIM_KEYS[0], 1f);
            return value == 0f;
        } catch (Exception e) {
            return false;
        }
    }

    public static String setAnimations(Context context, boolean off) {
        if (!hasSecureWrite(context)) {
            return noPermissionTip(context);
        }
        try {
            ContentResolver cr = context.getContentResolver();
            float value = off ? 0f : 1f;
            for (String key : ANIM_KEYS) {
                Settings.Global.putFloat(cr, key, value);
            }
            return off ? "系统动画已关闭，切换更利落" : "系统动画已恢复";
        } catch (Exception e) {
            return "失败：" + e.getClass().getSimpleName();
        }
    }

    // ---------- 一键还原 ----------

    public static String restoreAll(Context context) {
        if (!hasSecureWrite(context)) {
            return noPermissionTip(context);
        }
        try {
            ContentResolver cr = context.getContentResolver();
            Settings.Global.putString(cr, KEY_SIZE, null);
            Settings.Global.putString(cr, KEY_DENSITY, null);
            for (String key : ANIM_KEYS) {
                Settings.Global.putFloat(cr, key, 1f);
            }
            Settings.Secure.putInt(cr, KEY_LOCKSCREEN, 0);
            Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 600000);
            return "已还原全部改动，按 Home 键可切回原桌面";
        } catch (Exception e) {
            return "还原失败：" + e.getClass().getSimpleName();
        }
    }
}
