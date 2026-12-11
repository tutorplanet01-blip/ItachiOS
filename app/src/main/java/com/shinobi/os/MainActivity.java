package com.shinobi.os;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.StatFs;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int VOICE_REQ = 101;
    private TextView tvSystemStatus, tvAiStatus, tvBigClock, tvBigDate;
    private View nightOverlay;
    private boolean isNightOn = false;

    private WifiManager wifiManager;
    private BluetoothAdapter btAdapter;
    private TextToSpeech tts;

    private WindowManager windowManager;
    private Button floatingOrb;
    private boolean isOrbShowing = false;

    private List<ApplicationInfo> installedApps = new ArrayList<ApplicationInfo>();
    private Handler clockHandler = new Handler();

@Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);

            tvSystemStatus = (TextView) findViewById(R.id.tvSystemStatus);
            tvAiStatus = (TextView) findViewById(R.id.tvAiStatus);
            tvBigClock = (TextView) findViewById(R.id.tvBigClock);
            tvBigDate = (TextView) findViewById(R.id.tvBigDate);
            nightOverlay = findViewById(R.id.nightOverlay);

            startLiveClock();

        try {
            wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            btAdapter = BluetoothAdapter.getDefaultAdapter();
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        } catch (Exception ignored) {}

        scanSystemMap();

        try {
            tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override
                public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS) {
                        try { tts.setLanguage(Locale.US); } catch (Exception ignored) {}
                    }
                }
            });
        } catch (Exception ignored) {}

        try {
            registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (Exception ignored) {}

        findViewById(R.id.btnEyeAi).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startVoiceAi(); }
        });
        findViewById(R.id.topAiBar).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startVoiceAi(); }
        });

        findViewById(R.id.btnPlayStore).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launchPackage("com.mediatek.filemanager", "Select Game APK"); }
        });
        findViewById(R.id.btnYouTube).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launchPackage("org.schabi.newpipelegacy", "NewPipe YouTube"); }
        });
        findViewById(R.id.btnCustomSettings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openCustomItachiSettings(); }
        });

        findViewById(R.id.btnDockWifi).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleWifi(); }
        });
        findViewById(R.id.btnDockBt).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleBluetooth(); }
        });
        findViewById(R.id.btnDockFloat).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleFloatingSharinganOrb(); }
        });
        findViewById(R.id.btnDockFiles).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { launchPackage("com.mediatek.filemanager", "File Browser"); }
        });
        findViewById(R.id.btnDockDimmer).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                isNightOn = !isNightOn;
                nightOverlay.setVisibility(isNightOn ? View.VISIBLE : View.GONE);
            }
        });
        } catch (Throwable t) {
            TextView errView = new TextView(this);
            errView.setBackgroundColor(Color.BLACK);
            errView.setTextColor(Color.RED);
            errView.setPadding(24, 24, 24, 24);
            errView.setText("SHARINGAN DEBUG LOG:\n" + t.toString());
            setContentView(errView);
        }
    }

    private void startLiveClock() {
        clockHandler.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Date now = new Date();
                    tvBigClock.setText(new SimpleDateFormat("HH:mm", Locale.US).format(now));
                    tvBigDate.setText(new SimpleDateFormat("EEE, d MMM", Locale.US).format(now).toUpperCase());
                } catch (Exception ignored) {}
                clockHandler.postDelayed(this, 10000);
            }
        });
    }

    private void scanSystemMap() {
        try {
            PackageManager pm = getPackageManager();
            installedApps = pm.getInstalledApplications(0);
            tvAiStatus.setText("SYSTEM MAPPED: " + installedApps.size() + " APPS INDEXED");
        } catch (Exception e) {
            tvAiStatus.setText("SHARINGAN READY");
        }
    }

    private void openCustomItachiSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 20, 30, 20);
        layout.setBackgroundColor(Color.parseColor("#12141C"));

        TextView sysInfo = new TextView(this);
        sysInfo.setTextColor(Color.parseColor("#FF3B1F"));
        sysInfo.setText("FREE RAM: " + getFreeRamMb() + " MB / 1024 MB\n" +
                        "FREE STORAGE: " + getFreeStorageMb() + " MB\n" +
                        "INDEXED APPS: " + installedApps.size() + "\n");
        layout.addView(sysInfo);

        TextView brightLabel = new TextView(this);
        brightLabel.setTextColor(Color.WHITE);
        brightLabel.setText("Amaterasu Screen Brightness:");
        layout.addView(brightLabel);

        SeekBar sb = new SeekBar(this);
        sb.setMax(255);
        sb.setProgress(150);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                if (p < 15) p = 15;
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.screenBrightness = p / 255f;
                getWindow().setAttributes(lp);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        layout.addView(sb);

        new AlertDialog.Builder(this)
                .setTitle("ITACHI SYSTEM CONTROL")
                .setView(layout)
                .setPositiveButton("CLOSE", null)
                .setNeutralButton("DEEP ANDROID SETTINGS", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        requestSharinganPermission("Open Core Android Settings", new Runnable() {
                            @Override public void run() { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                        });
                    }
                })
                .show();
    }

private void toggleFloatingSharinganOrb() {
        if (isOrbShowing && floatingOrb != null) {
            try { windowManager.removeView(floatingOrb); } catch (Exception ignored) {}
            isOrbShowing = false;
            Toast.makeText(this, "Floating Orb Hidden", Toast.LENGTH_SHORT).show();
            return;
        }

        floatingOrb = new Button(this);
        floatingOrb.setText("∞");
        floatingOrb.setTextColor(Color.WHITE);
        floatingOrb.setTextSize(18f);
        floatingOrb.setBackgroundResource(R.drawable.bg_itachi_icon_housing);

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                96, 96,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = 20;
        params.y = 200;

        floatingOrb.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(floatingOrb, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        int dx = (int) Math.abs(event.getRawX() - initialTouchX);
                        int dy = (int) Math.abs(event.getRawY() - initialTouchY);
                        if (dx < 10 && dy < 10) startVoiceAi();
                        return true;
                }
                return false;
            }
        });

        try {
            windowManager.addView(floatingOrb, params);
            isOrbShowing = true;
            Toast.makeText(this, "Floating Sharingan Active! Drag or Tap mid-game.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Overlay error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void requestSharinganPermission(String actionName, final Runnable onAllow) {
        speak("Itachi AI requests permission to " + actionName);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("SHARINGAN PERMISSION GATE")
                .setMessage("Itachi AI wants to execute:\n\n>> " + actionName + "\n\nGrant chakra clearance?")
                .setPositiveButton("ALLOW", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        tvAiStatus.setText("ALLOWED: " + actionName);
                        onAllow.run();
                    }
                })
                .setNegativeButton("DENY", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        tvAiStatus.setText("DENIED BY USER");
                        speak("Blocked.");
                    }
                })
                .setCancelable(false)
                .create();
        try {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setType(WindowManager.LayoutParams.TYPE_PHONE);
            }
        } catch (Exception ignored) {}
        dialog.show();
    }

    private void startVoiceAi() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Command Itachi AI...");
        try {
            startActivityForResult(intent, VOICE_REQ);
        } catch (Exception e) {
            tvAiStatus.setText("VOICE ENGINE NOT AVAILABLE");
            Toast.makeText(this, "Voice engine unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VOICE_REQ && resultCode == RESULT_OK && data != null) {
            ArrayList<String> res = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res != null && !res.isEmpty()) {
                String cmd = res.get(0).toLowerCase();
                tvAiStatus.setText("CMD: " + cmd);
                executeCognitiveCommand(cmd);
            }
        }
    }

    private void executeCognitiveCommand(String cmd) {
        if (cmd.contains("ram") || cmd.contains("memory") || cmd.contains("status")) {
            String msg = "Free RAM is " + getFreeRamMb() + " megabytes, and free storage is " + getFreeStorageMb() + " megabytes.";
            tvAiStatus.setText(msg);
            speak(msg);
        } else if (cmd.contains("clean") || cmd.contains("delete")) {
            requestSharinganPermission("Delete old APK installers in Bluetooth folder", new Runnable() {
                @Override public void run() {
                    File btDir = new File(Environment.getExternalStorageDirectory(), "bluetooth");
                    int count = 0;
                    if (btDir.exists() && btDir.listFiles() != null) {
                        for (File f : btDir.listFiles()) {
                            if (f.getName().endsWith(".apk") && f.delete()) count++;
                        }
                    }
                    speak("Cleaned " + count + " APK files.");
                }
            });
        } else if (cmd.contains("settings")) {
            requestSharinganPermission("Open Core Android Settings", new Runnable() {
                @Override public void run() { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            });
        } else if (cmd.contains("wifi") || cmd.contains("wi-fi")) {
            requestSharinganPermission("Toggle Wi-Fi Radio", new Runnable() {
                @Override public void run() { toggleWifi(); }
            });
        } else if (cmd.startsWith("open ")) {
            launchAppBySpokenName(cmd.replace("open ", "").trim());
        } else {
            speak("Command heard: " + cmd);
        }
    }

    private void launchAppBySpokenName(String name) {
        PackageManager pm = getPackageManager();
        for (ApplicationInfo app : installedApps) {
            String label = pm.getApplicationLabel(app).toString().toLowerCase();
            if (label.contains(name)) {
                final Intent launch = pm.getLaunchIntentForPackage(app.packageName);
                if (launch != null) {
                    requestSharinganPermission("Launch " + pm.getApplicationLabel(app), new Runnable() {
                        @Override public void run() { startActivity(launch); }
                    });
                    return;
                }
            }
        }
        speak("Could not find app named " + name);
    }

    private long getFreeRamMb() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return mi.availMem / (1024 * 1024);
        } catch (Exception e) { return 0; }
    }

    @SuppressWarnings("deprecation")
    private long getFreeStorageMb() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long bytesAvailable = (long) stat.getBlockSize() * (long) stat.getAvailableBlocks();
            return bytesAvailable / (1024 * 1024);
        } catch (Exception e) { return 0; }
    }

    private void toggleWifi() {
        if (wifiManager != null) {
            wifiManager.setWifiEnabled(!wifiManager.isWifiEnabled());
            Toast.makeText(this, "Wi-Fi Toggled", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleBluetooth() {
        if (btAdapter != null) {
            if (btAdapter.isEnabled()) btAdapter.disable();
            else btAdapter.enable();
            Toast.makeText(this, "Bluetooth Toggled", Toast.LENGTH_SHORT).show();
        }
    }

    private void launchPackage(String pkg, String label) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) startActivity(i);
        else Toast.makeText(this, label + " not installed yet", Toast.LENGTH_SHORT).show();
    }

    private void speak(String text) {
        try {
            if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        } catch (Exception ignored) {}
    }

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int pct = (int) ((level / (float) scale) * 100);
            tvSystemStatus.setText("CHAKRA: " + pct + "%  |  FREE RAM: " + getFreeRamMb() + " MB");
        }
    };

    @Override public void onBackPressed() {}

    @Override
    protected void onDestroy() {
        clockHandler.removeCallbacksAndMessages(null);
        try { unregisterReceiver(batteryReceiver); } catch (Exception ignored) {}
        if (isOrbShowing && floatingOrb != null) {
            try { windowManager.removeView(floatingOrb); } catch (Exception ignored) {}
        }
        try { if (tts != null) { tts.stop(); tts.shutdown(); } } catch (Exception ignored) {}
        super.onDestroy();
    }
}
