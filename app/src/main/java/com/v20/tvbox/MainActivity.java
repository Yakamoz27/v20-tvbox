package com.v20.tvbox;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Display;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 电视盒子桌面：注册为 HOME，遥控器方向键在磁贴之间移动焦点。
 */
public class MainActivity extends Activity implements TileGrid.OnAppActionListener {

    private TileGrid grid;
    private TextView clockView;
    private TextView statusView;
    private TextView emptyView;
    private Prefs prefs;

    private DisplayManager displayManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.CHINA);
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("M月d日 EEEE", Locale.CHINA);

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 20000L);
        }
    };

    private final DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayAdded(int displayId) {
            updateStatus();
        }

        @Override
        public void onDisplayRemoved(int displayId) {
            updateStatus();
        }

        @Override
        public void onDisplayChanged(int displayId) {
            updateStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new Prefs(this);
        grid = (TileGrid) findViewById(R.id.grid);
        clockView = (TextView) findViewById(R.id.clock);
        statusView = (TextView) findViewById(R.id.status);
        emptyView = (TextView) findViewById(R.id.empty);

        grid.setActionListener(this);

        View settingsButton = findViewById(R.id.btn_settings);
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });

        displayManager = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
        applyWindowFlags();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyWindowFlags();
        if (displayManager != null) {
            displayManager.registerDisplayListener(displayListener, null);
        }
        reload();
        updateClock();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        if (displayManager != null) {
            displayManager.unregisterDisplayListener(displayListener);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyWindowFlags();
        }
    }

    @Override
    public void onBackPressed() {
        // 桌面不响应返回键，避免遥控器误触关掉桌面
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            AppEntry entry = grid.getFocusedEntry();
            if (entry != null) {
                showAppMenu(entry);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onOpen(AppEntry entry) {
        try {
            startActivity(entry.intent);
        } catch (Exception e) {
            toast("无法启动「" + entry.label + "」");
        }
    }

    @Override
    public void onMenu(final AppEntry entry, View tile) {
        showAppMenu(entry);
    }

    private void applyWindowFlags() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private void reload() {
        List<AppEntry> apps = AppRepository.load(this, prefs);
        grid.setData(apps);
        emptyView.setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
        if (apps.isEmpty()) {
            return;
        }
        grid.post(new Runnable() {
            @Override
            public void run() {
                View focused = getCurrentFocus();
                if (focused == null || focused == grid) {
                    grid.focusFirst();
                }
            }
        });
    }

    private void updateClock() {
        clockView.setText(timeFormat.format(new Date()));
        updateStatus();
    }

    private void updateStatus() {
        boolean bigScreen = hasExternalDisplay();
        String state = bigScreen ? "已连接大屏" : "未检测到大屏";
        statusView.setText(dateFormat.format(new Date()) + " · " + state);
        statusView.setTextColor(getColor(bigScreen ? R.color.accent : R.color.text_dim));
    }

    private boolean hasExternalDisplay() {
        if (displayManager == null) {
            return false;
        }
        Display[] presentations =
                displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION);
        if (presentations != null && presentations.length > 0) {
            return true;
        }
        Display[] all = displayManager.getDisplays();
        return all != null && all.length > 1;
    }

    private void showAppMenu(final AppEntry entry) {
        final boolean favorite = prefs.isFavorite(entry.pkg);
        String[] items = new String[]{
                favorite ? "取消收藏" : "收藏到最前",
                "在列表中隐藏",
                "应用信息",
                "卸载"
        };
        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                prefs.toggleFavorite(entry.pkg);
                                reload();
                                toast(favorite ? "已取消收藏" : "已收藏");
                                break;
                            case 1:
                                prefs.hide(entry.pkg);
                                reload();
                                toast("已隐藏，可在「设置」里恢复");
                                break;
                            case 2:
                                startActivity(new Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:" + entry.pkg)));
                                break;
                            case 3:
                                startActivity(new Intent(
                                        Intent.ACTION_DELETE,
                                        Uri.parse("package:" + entry.pkg)));
                                break;
                            default:
                                break;
                        }
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void showSettings() {
        final List<Runnable> actions = new ArrayList<>();
        final List<String> labels = new ArrayList<>();

        labels.add("画面：1920×1080（推荐，16:9 满屏）");
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.applySize(MainActivity.this, 1920, 1080, 320));
                scheduleRecreate();
            }
        });

        labels.add("画面：1280×720（更省电）");
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.applySize(MainActivity.this, 1280, 720, 213));
                scheduleRecreate();
            }
        });

        labels.add("画面：恢复手机原始分辨率");
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.resetSize(MainActivity.this));
                scheduleRecreate();
            }
        });

        final boolean awake = TvOps.isKeepAwake(this);
        labels.add("屏幕常亮：" + (awake ? "已开启，点击关闭" : "未开启，点击开启"));
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.setKeepAwake(MainActivity.this, !awake));
            }
        });

        final boolean lockOff = TvOps.isLockscreenDisabled(this);
        labels.add("锁屏：" + (lockOff ? "已屏蔽，点击恢复" : "未屏蔽，点击屏蔽"));
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.setLockscreenDisabled(MainActivity.this, !lockOff));
            }
        });

        final boolean animOff = TvOps.isAnimationsOff(this);
        labels.add("系统动画：" + (animOff ? "已关闭，点击恢复" : "未关闭，点击关闭"));
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.setAnimations(MainActivity.this, !animOff));
            }
        });

        labels.add("恢复已隐藏的应用");
        actions.add(new Runnable() {
            @Override
            public void run() {
                prefs.unhideAll();
                reload();
                toast("已恢复全部隐藏应用");
            }
        });

        labels.add("一键还原全部改动（回手机模式）");
        actions.add(new Runnable() {
            @Override
            public void run() {
                toast(TvOps.restoreAll(MainActivity.this));
                reload();
            }
        });

        labels.add("查看 ADB 授权命令");
        actions.add(new Runnable() {
            @Override
            public void run() {
                showGrantCommand();
            }
        });

        new AlertDialog.Builder(this)
                .setTitle("电视盒子设置")
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        actions.get(which).run();
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void showGrantCommand() {
        final String command = TvOps.grantCommand(this);
        new AlertDialog.Builder(this)
                .setTitle("ADB 授权命令")
                .setMessage("电脑装好 adb、手机开启 USB 调试并连接后执行：\n\n" + command
                        + "\n\n授权后本机就能自己改分辨率、常亮、屏蔽锁屏，不用每次插线。")
                .setPositiveButton("复制命令", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ClipboardManager cm =
                                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("adb", command));
                            toast("命令已复制");
                        }
                    }
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void scheduleRecreate() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                recreate();
            }
        }, 800L);
    }

    private void toast(String message) {
        if (message == null || message.length() == 0) {
            return;
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
