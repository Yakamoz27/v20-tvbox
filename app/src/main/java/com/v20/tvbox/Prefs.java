package com.v20.tvbox;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 收藏与隐藏的本地记录，不联网、不上传。 */
public class Prefs {

    private static final String FILE = "v20tvbox";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_FAV = "favorites";

    private final SharedPreferences sp;

    public Prefs(Context context) {
        sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public Set<String> hidden() {
        return new LinkedHashSet<>(sp.getStringSet(KEY_HIDDEN, new LinkedHashSet<String>()));
    }

    public void hide(String pkg) {
        Set<String> set = hidden();
        set.add(pkg);
        sp.edit().putStringSet(KEY_HIDDEN, set).apply();
    }

    public void unhideAll() {
        sp.edit().remove(KEY_HIDDEN).apply();
    }

    public boolean isFavorite(String pkg) {
        return sp.getString(KEY_FAV, "").contains("|" + pkg + "|");
    }

    public void toggleFavorite(String pkg) {
        String raw = sp.getString(KEY_FAV, "");
        String token = "|" + pkg + "|";
        if (raw.contains(token)) {
            raw = raw.replace(token, "|");
        } else {
            raw = raw + pkg + "|";
        }
        sp.edit().putString(KEY_FAV, raw).apply();
    }

    public List<String> favorites() {
        List<String> out = new ArrayList<>();
        String raw = sp.getString(KEY_FAV, "");
        for (String part : raw.split("\\|")) {
            if (part != null && part.length() > 0) {
                out.add(part);
            }
        }
        return out;
    }
}
