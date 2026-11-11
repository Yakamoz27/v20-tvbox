package com.v20.tvbox;

import android.content.Intent;
import android.graphics.drawable.Drawable;

/** 一个可启动的应用条目。 */
public class AppEntry {

    public final String label;
    public final String pkg;
    public final Intent intent;
    public final Drawable icon;
    public final boolean tvApp;
    public boolean favorite;

    public AppEntry(String label, String pkg, Intent intent, Drawable icon, boolean tvApp) {
        this.label = label;
        this.pkg = pkg;
        this.intent = intent;
        this.icon = icon;
        this.tvApp = tvApp;
    }

    @Override
    public String toString() {
        return label + " (" + pkg + ")";
    }
}
