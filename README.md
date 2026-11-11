# V20 电视盒子（自研 TV 桌面 + 系统固化）

把荣耀 V20 改成电视盒子用的一套**自己可控**的方案：一个自研的 Android TV 风格桌面 APK，加一套 ADB 固化脚本。不依赖任何第三方 TV 桌面，不刷机、不 root，全部改动可一键还原。

---

## 一、先说清楚边界

**做不到的**：刷成真正的 Android TV / Google TV 系统。荣耀 V20 自 2018 年起就没有官方 bootloader 解锁通道，Kirin 980 也没有可用的 ATV 第三方固件，强解（付费解锁 / 短接）代价是大概率变砖，收益几乎为零。

**做得到的**（本工程就是这套）：把现有 Magic UI 改造成"开机即电视盒子"的形态——

| 能力 | 实现方式 |
| --- | --- |
| TV 风格首页、遥控器焦点导航 | 自研 APK `com.v20.tvbox`，注册为 HOME |
| 识别已装的 TV 版（leanback）应用 | 同时扫描 `LEANBACK_LAUNCHER` 与 `LAUNCHER` |
| 16:9 满屏，消掉 19.5:9 的左右黑边 | `wm size 1920x1080` + `wm density 320` |
| 插上 HDMI 自动识别大屏 | `DisplayManager` 监听外接屏，状态显示在标题栏右侧 |
| 开机直达、返回键不退出 | 设为默认桌面 + 屏蔽返回键 |
| 常亮、屏蔽锁屏、关动画 | 系统设置项固化 |
| 收藏 / 隐藏 / 卸载应用 | 长按 OK 或菜单键 |
| 随时回手机模式 | 应用内「一键还原」或 `tvbox-restore` 脚本 |

**不联网**：APK 没有申请 `INTERNET` 权限，没有账号、没有统计，纯本地扫描应用列表。

---

## 二、编译出 APK

工程已配好 GitHub Actions，**不需要在本机装 Android SDK**。

### 方式 A：推到 GitHub 自动编译（推荐）

```bash
cd v20-tvbox
git init
git add .
git commit -m "V20 TV box launcher"
git branch -M main
git remote add origin https://github.com/<你的账号>/v20-tvbox.git
git push -u origin main
```

推送后在仓库的 **Actions → Build APK** 里等两分钟，页面底部的 **Artifacts** 下载 `V20TvBox-apk`，解压得到 `V20TvBox-debug.apk`。也可以手动触发（`workflow_dispatch`）。

### 方式 B：Android Studio

Android Studio 打开 `v20-tvbox` 目录 → 等 Gradle 同步 → `Build > Build Bundle(s)/APK(s) > Build APK(s)`。
要求：JDK 17、Android SDK Platform 34、Build-Tools 34.0.0。

命令行等价：

```bash
gradle assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

---

## 三、装到手机上并固化

### 1. 电脑准备

装 [platform-tools](https://developer.android.com/studio/releases/platform-tools)，手机「设置 › 关于手机」连点版本号 7 次开开发者选项 → 打开 **USB 调试** → 插线 → 手机上确认 RSA 授权。

```bash
adb devices   # 能看到设备序列号即可
```

### 2. 一键固化

把 APK 放到 `scripts/` 同级或直接传路径：

```bash
# Windows
scripts\tvbox-setup.bat V20TvBox-debug.apk

# macOS / Linux
chmod +x scripts/tvbox-setup.sh
scripts/tvbox-setup.sh V20TvBox-debug.apk
```

脚本会依次做：安装 → 授予 `WRITE_SECURE_SETTINGS` → 设为默认桌面 → 锁 1080p/320dpi → 常亮 → 屏蔽锁屏与动画 → 启动桌面。

### 3. 手动版（不想跑脚本）

```bash
adb install -r V20TvBox-debug.apk
adb shell pm grant com.v20.tvbox android.permission.WRITE_SECURE_SETTINGS
adb shell cmd package set-home-activity com.v20.tvbox/.MainActivity
adb shell wm size 1920x1080
adb shell wm density 320
adb shell settings put system screen_off_timeout 2147483647
adb shell settings put secure lockscreen_disabled 1
adb shell settings put global animator_duration_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global window_animation_scale 0
```

`WRITE_SECURE_SETTINGS` 是关键：给了它，桌面里的「设置」面板才能自己改分辨率/常亮/锁屏，之后不用再插电脑。

---

## 四、日常怎么用

| 操作 | 按键 |
| --- | --- |
| 移动焦点 | 方向键 / 空鼠移动 |
| 打开应用 | OK / 单击 |
| 管理应用（收藏、隐藏、卸载） | 长按 OK，或遥控器菜单键 |
| 进设置（画面、常亮、锁屏、还原） | 右上角「设置」 |
| 回到桌面 | Home |

收藏的应用会带「收藏」角标并排在最前。隐藏的应用不会出现在列表里，在「设置 › 恢复已隐藏的应用」找回。

接电视后如果标题栏显示「已连接大屏」，说明系统识别到了外接显示。

---

## 五、还原成手机

应用内：「设置 › 一键还原全部改动」，然后按 Home 选回原桌面。

或者用脚本：

```bash
scripts/tvbox-restore.bat        # Windows
scripts/tvbox-restore.sh         # macOS / Linux
```

脚本会把分辨率、DPI、超时、锁屏、动画全部复位，并列出本机的桌面候选。如果 Home 还是进电视桌面，去「设置 › 应用 › 默认应用 › 桌面」改回原桌面，或直接 `adb uninstall com.v20.tvbox`。

---

## 六、在荣耀 V20 上可能遇到的坑

1. **必须用 DP Alt Mode 转接器。** V20 是 USB 3.0 + DP 1.2，用「USB-C 转 HDMI」支持 DP 协议的那种；纯充电/数据转接头不出图。接上后下拉通知栏可切「手机模式 / 电脑模式」，电视盒子场景建议用**手机模式**（配合本工程的 1080p 锁定），电脑模式是 EMUI Desktop，桌面逻辑不是为遥控器设计的。
2. **`wm size` 可能被 Magic UI 重写。** 个别版本重启后会恢复，重跑一次脚本即可。这也是应用内「设置」存在的意义——不用插线就能补。
3. **国行无 GMS。** Netflix / Disney+ / YouTube 的 TV 版基本装不上或跑不起来。实际可用的是国内 App 的 TV/HD 版、Kodi、VLC、当贝播放器等本地播放方案。
4. **长期插电的电池。** V20 是 4000mAh + LCD，没有严格的 85% 限充。建议打开「智能充电」，别把手机塞进密闭空间，夏天注意背面散热。
5. **APK 是 debug 签名。** 侧载够用；要长期分发就自己生成 keystore 并在 `app/build.gradle` 里配 `signingConfig`。
6. **`lockscreen_disabled` 在部分 ROM 上会被忽略。** 应用内会提示是否写入成功；无效时改用系统的「智能解锁 / 无密码」设置。

---

## 七、目录结构

```
v20-tvbox/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml          # HOME + LEANBACK_LAUNCHER 双注册
│       ├── java/com/v20/tvbox/
│       │   ├── MainActivity.java        # 桌面：焦点、时钟、HDMI 状态、设置面板
│       │   ├── TileGrid.java            # 真焦点网格：自适应列数、焦点放大、长按菜单
│       │   ├── AppRepository.java       # 扫描 LAUNCHER / LEANBACK 应用
│       │   ├── AppEntry.java
│       │   ├── Prefs.java               # 收藏 / 隐藏
│       │   └── TvOps.java               # 分辨率、常亮、锁屏、动画（可逆）
│       └── res/                         # 深色电视皮肤、磁贴焦点态
├── scripts/
│   ├── tvbox-setup.bat / .sh            # 一键固化
│   └── tvbox-restore.bat / .sh          # 一键还原
├── .github/workflows/build.yml          # 云端编译并上传 APK
└── README.md
```

## 八、可以继续加的东西

- 应用分类（影音 / 游戏 / 工具）与自定义排序
- 局域网媒体库（SMB/DLNA）入口，替代联网片库
- 通过 `adb shell input` 把手机当遥控器控制另一台设备
- 开机自动拉起指定应用（`BOOT_COMPLETED` + 白名单）
