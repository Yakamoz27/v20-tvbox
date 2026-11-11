package com.v20.tvbox;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 扫描本机可启动的应用，包含 Android TV（leanback）版本。 */
public final class AppRepository {

    private AppRepository() {
    }

    public static List<AppEntry> load(Context context, Prefs prefs) {
        PackageManager pm = context.getPackageManager();
        Map<String, AppEntry> found = new LinkedHashMap<>();

        scan(pm, context, found, Intent.CATEGORY_LAUNCHER, false);
        scan(pm, context, found, Intent.CATEGORY_LEANBACK_LAUNCHER, true);

        Set<String> hidden = prefs.hidden();
        List<AppEntry> apps = new ArrayList<>();
        for (AppEntry entry : found.values()) {
            if (hidden.contains(entry.pkg)) {
                continue;
            }
            entry.favorite = prefs.isFavorite(entry.pkg);
            apps.add(entry);
        }

        final Collator collator = Collator.getInstance(Locale.CHINA);
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                if (a.favorite != b.favorite) {
                    return a.favorite ? -1 : 1;
                }
                return collator.compare(a.label, b.label);
            }
        });
        return apps;
    }

    @SuppressWarnings("deprecation")
    private static void scan(PackageManager pm, Context context, Map<String, AppEntry> out,
                             String category, boolean tv) {
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(category);

        List<ResolveInfo> resolved;
        try {
            resolved = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            return;
        }
        if (resolved == null) {
            return;
        }

        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null) {
                continue;
            }
            String pkg = info.activityInfo.packageName;
            if (pkg == null || pkg.equals(context.getPackageName()) || out.containsKey(pkg)) {
                continue;
            }

            Intent launch = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (launch == null) {
                launch = pm.getLaunchIntentForPackage(pkg);
            }
            if (launch == null) {
                launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setClassName(pkg, info.activityInfo.name);
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }

            CharSequence raw = info.loadLabel(pm);
            String label = raw == null ? pkg : raw.toString().trim();
            if (label.length() == 0) {
                label = pkg;
            }
            out.put(pkg, new AppEntry(label, pkg, launch, info.loadIcon(pm), tv));
        }
    }
}
