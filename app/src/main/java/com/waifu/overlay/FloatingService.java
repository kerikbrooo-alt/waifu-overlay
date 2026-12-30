package com.waifu.overlay;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class FloatingService extends Service {
    private static FloatingService instance;
    private WindowManager windowManager;
    private LinearLayout container;
    private TextView thoughtBubble;
    private ImageView waifuView;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private WindowManager.LayoutParams params;

    public static FloatingService getInstance() {
        return instance;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        startForegroundService();

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);

        thoughtBubble = new TextView(this);
        thoughtBubble.setText("Мяу! Я тут~ Погладь меня!");
        thoughtBubble.setTextColor(Color.parseColor("#1E1E1E"));
        thoughtBubble.setTextSize(13);
        thoughtBubble.setPadding(28, 16, 28, 16);
        thoughtBubble.setMaxWidth(480);

        GradientDrawable bubbleBg = new GradientDrawable();
        bubbleBg.setColor(Color.WHITE);
        bubbleBg.setCornerRadius(30);
        bubbleBg.setStroke(3, Color.parseColor("#FF80AB"));
        thoughtBubble.setBackground(bubbleBg);

        waifuView = new ImageView(this);
        int size = 320;
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(size, size);
        waifuView.setLayoutParams(imgParams);

        loadWaifuImage();

        container.addView(thoughtBubble);
        container.addView(waifuView);

        int layoutFlag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutFlag,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 100;
        params.y = 400;

        setupTouchEvents();
        windowManager.addView(container, params);
    }

    private void loadWaifuImage() {
        File file = new File(getFilesDir(), "custom_waifu.png");
        if (file.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
            waifuView.setImageBitmap(bmp);
        } else {
            Bitmap bmp = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            paint.setColor(Color.parseColor("#FF80AB"));
            canvas.drawCircle(160, 160, 120, paint);

            paint.setColor(Color.WHITE);
            canvas.drawCircle(120, 140, 25, paint);
            canvas.drawCircle(200, 140, 25, paint);

            paint.setColor(Color.BLACK);
            canvas.drawCircle(120, 140, 12, paint);
            canvas.drawCircle(200, 140, 12, paint);

            waifuView.setImageBitmap(bmp);
        }
    }

    private void setupTouchEvents() {
        container.setOnTouchListener(new View.OnTouchListener() {
            private int initialX, initialY;
            private float initialTouchX, initialTouchY;
            private long touchStartTime;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        touchStartTime = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX + (int) (event.getRawX() - initialTouchX);
                        params.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(container, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (System.currentTimeMillis() - touchStartTime < 220) {
                            askAi("Хозяин только что нажал на меня на экране. Отреагируй мило, с кошачьими повадками, кратко в 1 предложение на русском.");
                        }
                        return true;
                }
                return false;
            }
        });
    }

    public void say(String text) {
        mainHandler.post(() -> {
            thoughtBubble.setText(text);
            thoughtBubble.setVisibility(View.VISIBLE);
        });
    }

    public void askAi(String prompt) {
        say("Думаю... ✨");
        new Thread(() -> {
            try {
                String fullPrompt = "Ты живая аниме кошкодевочка-ассистент на экране смартфона. Отвечай кратко (максимум 2 предложения), игриво, по-русски, используя смайлики и мяу. Запрос: " + prompt;
                String encoded = URLEncoder.encode(fullPrompt, "UTF-8");
                URL url = new URL("https://text.pollinations.ai/" + encoded + "?model=deepseek");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                String res = sb.toString().trim();
                say(res);
            } catch (Exception e) {
                say("Мяу? Связь прервалась... Попробуй еще раз!");
            }
        }).start();
    }

    private void startForegroundService() {
        String channelId = "waifu_service";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel chan = new NotificationChannel(channelId, "Waifu", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.createNotificationChannel(chan);
        }
        Notification notif = new Notification.Builder(this, channelId)
                .setContentTitle("Вайфу на экране")
                .setContentText("Ассистентка активна")
                .setSmallIcon(android.R.drawable.sym_def_app_icon)
                .build();
        startForeground(1, notif);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (container != null && windowManager != null) {
            windowManager.removeView(container);
        }
    }
}
