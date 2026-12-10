package com.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.HeroAircraft;

import java.util.LinkedList;
import java.util.List;

/**
 * 游戏主画面（由 Windows 版的 Game 重构而来）——步骤3：只搭好 SurfaceView + 子线程绘制循环。
 * 继承 SurfaceView，实现 SurfaceHolder.Callback 与 Runnable：
 *   surfaceChanged  获取真实宽高，换算逻辑坐标，创建英雄机，启动绘制线程
 *   surfaceDestroyed 标志位置 false 并等待线程真正结束
 *   run             循环 lockCanvas -> 绘制 -> unlockCanvasAndPost
 * 对象更新、碰撞判定、触屏在步骤4接回。
 */
public abstract class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";

    /** 发给界面的消息：游戏结束，arg1 = 得分，obj = 难度字符串（步骤4使用） */
    public static final int MSG_GAME_OVER = 1;

    private final SurfaceHolder surfaceHolder;
    private Thread gameThread;
    private volatile boolean running = false;
    private boolean initialized = false;
    protected final Handler uiHandler;

    private int backGroundTop = 0;
    private final int timeInterval = 40;

    private HeroAircraft heroAircraft;
    protected final List<AbstractAircraft> enemyAircrafts = new LinkedList<>();
    protected double enemySpawnCycle = 20;
    protected double shootCycle = 10;
    protected int score = 0;

    private final String difficulty;
    private final Bitmap bgImage;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Rect bgRect = new Rect();

    protected abstract void generateBoss();

    protected abstract void updateDifficulty();

    protected void enhanceEnemy(AbstractAircraft enemy) {
    }

    public BaseGame(Context context, Handler uiHandler, String difficulty) {
        super(context);
        this.uiHandler = uiHandler;
        this.difficulty = difficulty;

        // 图片只在这里一次性解码并缓存，循环里只做绘制
        ImageManager.init(context);
        if ("NORMAL".equals(difficulty)) {
            this.bgImage = ImageManager.BACKGROUND_IMAGE2;
        } else if ("HARD".equals(difficulty)) {
            this.bgImage = ImageManager.BACKGROUND_IMAGE3;
        } else {
            this.bgImage = ImageManager.BACKGROUND_IMAGE;
        }

        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);
        setFocusable(true);
    }

    public String getDifficulty() {
        return difficulty;
    }

    public int getScore() {
        return score;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        Log.d(TAG, "surfaceCreated");
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        Log.d(TAG, "surfaceChanged " + width + "x" + height);
        // 按真实宽高换算逻辑坐标系，不写死像素
        ScreenConfig.update(width, height);
        if (!initialized) {
            initialized = true;
            HeroAircraft.resetInstance();
            heroAircraft = HeroAircraft.getInstance();
        }
        startLoop();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        Log.d(TAG, "surfaceDestroyed");
        stopLoop();
    }

    private synchronized void startLoop() {
        if (gameThread != null && gameThread.isAlive()) {
            return;
        }
        running = true;
        gameThread = new Thread(this, "game-loop");
        gameThread.start();
    }

    /** 终止绘制线程并等待它真正结束 */
    public synchronized void stopLoop() {
        running = false;
        if (gameThread != null && gameThread != Thread.currentThread()) {
            try {
                gameThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        gameThread = null;
    }

    @Override
    public void run() {
        while (running) {
            long start = SystemClock.uptimeMillis();
            drawFrame();
            long wait = timeInterval - (SystemClock.uptimeMillis() - start);
            if (wait > 0) {
                try {
                    Thread.sleep(wait);
                } catch (InterruptedException e) {
                    break;
                }
            }
        }
        Log.d(TAG, "game loop exit");
    }

    private void drawFrame() {
        Canvas canvas = null;
        try {
            canvas = surfaceHolder.lockCanvas();
            if (canvas == null) {
                return;
            }
            canvas.save();
            canvas.scale(ScreenConfig.scale, ScreenConfig.scale);
            drawScene(canvas);
            canvas.restore();
        } catch (Exception e) {
            Log.e(TAG, "draw error", e);
        } finally {
            if (canvas != null) {
                try {
                    surfaceHolder.unlockCanvasAndPost(canvas);
                } catch (Exception e) {
                    Log.e(TAG, "unlock error", e);
                }
            }
        }
    }

    private void drawScene(Canvas canvas) {
        int width = ScreenConfig.WINDOW_WIDTH;
        int height = ScreenConfig.WINDOW_HEIGHT;

        // 绘制背景，图片滚动（背景图拉伸铺满逻辑高度）
        bgRect.set(0, backGroundTop - height, width, backGroundTop);
        canvas.drawBitmap(bgImage, null, bgRect, bitmapPaint);
        bgRect.set(0, backGroundTop, width, backGroundTop + height);
        canvas.drawBitmap(bgImage, null, bgRect, bitmapPaint);
        backGroundTop += 1;
        if (backGroundTop >= height) {
            backGroundTop = 0;
        }

        // 英雄机
        canvas.drawBitmap(ImageManager.HERO_IMAGE,
                heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2f,
                heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2f,
                bitmapPaint);
    }
}
