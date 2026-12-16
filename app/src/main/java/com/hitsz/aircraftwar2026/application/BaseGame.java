package com.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import com.hitsz.aircraftwar2026.basic.AbstractFlyingObject;
import com.hitsz.aircraftwar2026.bullet.BaseBullet;
import com.hitsz.aircraftwar2026.factory.EnemySpawner;
import com.hitsz.aircraftwar2026.observer.Observer;
import com.hitsz.aircraftwar2026.props.AbstractProp;
import com.hitsz.aircraftwar2026.props.Bombbonus;
import com.hitsz.aircraftwar2026.props.Frozenbonus;

import java.util.LinkedList;
import java.util.List;

/**
 * 游戏主画面（由 Windows 版的 Game 重构而来）。
 * <p>
 * 继承 SurfaceView，实现 SurfaceHolder.Callback 与 Runnable：
 * 绘制与逻辑都放在子线程的 run() 里循环（lockCanvas -> 更新+绘制 -> unlockCanvasAndPost），
 * 不阻塞主线程；需要通知界面（游戏结束）时通过 Handler 把消息发回主线程。
 */
public abstract class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private static final String TAG = "BaseGame";

    /** 发给 GameActivity 的消息：游戏结束，arg1 = 得分，obj = 难度字符串 */
    public static final int MSG_GAME_OVER = 1;

    // ---------- 绘制线程相关 ----------
    private final SurfaceHolder surfaceHolder;
    private Thread gameThread;
    private volatile boolean running = false;
    private boolean initialized = false;
    private volatile boolean gameOver = false;
    private final Handler uiHandler;

    // ---------- 游戏对象 ----------
    private int backGroundTop = 0;
    //时间间隔(ms)，控制刷新频率
    private final int timeInterval = 40;

    private HeroAircraft heroAircraft;
    protected final List<AbstractAircraft> enemyAircrafts;
    private final List<BaseBullet> heroBullets;
    private final List<BaseBullet> enemyBullets;
    //道具
    private final List<AbstractProp> props;

    //屏幕中出现的敌机最大数量
    private final int enemyMaxNumber = 5;

    //敌机生成周期
    protected double enemySpawnCycle = 20;
    private int enemySpawnCounter = 0;

    //英雄机和敌机射击周期
    protected double shootCycle = 10;
    private int shootCounter = 0;
    private int heroShootCounter = 0;

    //当前玩家分数
    protected int score = 0;

    // ---------- 联机对战相关（单机模式下全部不起作用）----------
    /** 分数变化监听：在游戏线程里被调用，联机时用来把分数发给服务端 */
    public interface ScoreListener {
        void onScoreChanged(int score);
    }

    private volatile ScoreListener scoreListener;
    private int lastReportedScore = 0;
    private volatile boolean onlineMode = false;
    private volatile String opponentName = "对手";
    private volatile int opponentScore = 0;
    private volatile boolean opponentDead = false;
    private final Paint opponentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // 当前游戏难度
    private final String difficulty;
    // 根据难度选定的背景图片
    private final Bitmap bgImage;

    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect bgRect = new Rect();

    protected abstract void generateBoss();

    protected abstract void updateDifficulty();

    protected void enhanceEnemy(AbstractAircraft enemy) {
    }

    public BaseGame(Context context, Handler uiHandler, String difficulty) {
        super(context);
        this.uiHandler = uiHandler;
        this.difficulty = difficulty;

        // 图片只在这里一次性解码并缓存
        ImageManager.init(context);

        if ("NORMAL".equals(difficulty)) {
            this.bgImage = ImageManager.BACKGROUND_IMAGE2;
        } else if ("HARD".equals(difficulty)) {
            this.bgImage = ImageManager.BACKGROUND_IMAGE3;
        } else {
            this.bgImage = ImageManager.BACKGROUND_IMAGE;
        }

        enemyAircrafts = new LinkedList<>();
        heroBullets = new LinkedList<>();
        enemyBullets = new LinkedList<>();
        props = new LinkedList<>();

        textPaint.setColor(Color.RED);
        textPaint.setTextSize(22);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        opponentPaint.setColor(Color.YELLOW);
        opponentPaint.setTextSize(22);
        opponentPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);
        setFocusable(true);
    }

    public String getDifficulty() {
        return difficulty;
    }

    // ---------- 联机对战：由 GameActivity 在主线程设置，游戏线程读取（volatile 保证可见） ----------

    /** 设置分数监听；联机时每当己方分数变化就会回调 */
    public void setScoreListener(ScoreListener listener) {
        this.scoreListener = listener;
    }

    /** 开启联机模式：画面上显示对手分数 */
    public void setOnlineMode(String opponentName) {
        this.opponentName = opponentName;
        this.onlineMode = true;
    }

    public void setOpponentScore(int score) {
        this.opponentScore = score;
    }

    public void setOpponentDead(boolean dead) {
        this.opponentDead = dead;
    }

    /** 己方分数有变化时通知监听者（在游戏线程里调用） */
    private void reportScoreIfChanged() {
        int current = score;
        if (current != lastReportedScore) {
            lastReportedScore = current;
            ScoreListener l = scoreListener;
            if (l != null) {
                l.onScoreChanged(current);
            }
        }
    }

    public int getScore() {
        return score;
    }

    // =====================================================
    //                SurfaceHolder.Callback
    // =====================================================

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
            // 英雄机出生位置依赖屏幕高度，必须在尺寸确定后才创建
            HeroAircraft.resetInstance();
            heroAircraft = HeroAircraft.getInstance();
            AudioManager.getInstance().playNormalBGM();
        }
        startLoop();
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        Log.d(TAG, "surfaceDestroyed");
        stopLoop();
    }

    private synchronized void startLoop() {
        if (gameOver || (gameThread != null && gameThread.isAlive())) {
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

    // =====================================================
    //                      游戏循环
    // =====================================================

    @Override
    public void run() {
        long perfSumUpdate = 0, perfSumDraw = 0, perfMax = 0;
        int perfFrames = 0;
        while (running) {
            long start = SystemClock.uptimeMillis();

            updateGame();
            reportScoreIfChanged();
            long afterUpdate = SystemClock.uptimeMillis();
            drawFrame();
            long afterDraw = SystemClock.uptimeMillis();

            // 性能日志：每 50 帧输出一次逻辑/绘制平均耗时，便于排查卡顿（Logcat 搜 GamePerf）
            perfSumUpdate += afterUpdate - start;
            perfSumDraw += afterDraw - afterUpdate;
            perfMax = Math.max(perfMax, afterDraw - start);
            if (++perfFrames == 50) {
                Log.d("GamePerf", "avg update=" + perfSumUpdate / 50.0 + "ms draw=" + perfSumDraw / 50.0
                        + "ms maxFrame=" + perfMax + "ms heroBullets=" + heroBullets.size()
                        + " enemyBullets=" + enemyBullets.size() + " enemies=" + enemyAircrafts.size());
                perfSumUpdate = perfSumDraw = perfMax = 0;
                perfFrames = 0;
            }

            if (checkResultAction()) {
                break;
            }

            long cost = SystemClock.uptimeMillis() - start;
            long wait = timeInterval - cost;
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

    /** 每帧的逻辑更新 */
    private void updateGame() {
        updateDifficulty();

        enemySpawnCounter++;
        if (enemySpawnCounter >= enemySpawnCycle) {
            enemySpawnCounter = 0;
            generateBoss();
            // 产生普通敌机
            if (enemyAircrafts.size() < enemyMaxNumber) {
                AbstractAircraft newEnemy = EnemySpawner.generateRandomEnemy(score);
                enhanceEnemy(newEnemy);
                enemyAircrafts.add(newEnemy);
            }
        }

        // 飞机发射子弹
        shootAction();
        // 子弹移动
        bulletsMoveAction();
        // 飞机移动
        aircraftsMoveAction();
        // 撞击检测
        crashCheckAction();
        // 道具移动
        propsMoveAction();
        // 后处理
        postProcessAction();
    }

    // ---------------- Action 各部分 ----------------

    private void shootAction() {
        // 英雄机单独计时：基础射击模式射速为原来的 2 倍（周期减半），
        // 拾取火力道具后的散射/环射保持原射速
        heroShootCounter++;
        double heroCycle = heroAircraft.isBasicShootMode() ? shootCycle / 2 : shootCycle;
        if (heroShootCounter >= heroCycle) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }

        shootCounter++;
        if (shootCounter >= shootCycle) {
            shootCounter = 0;
            // 敌机射击
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                enemyBullets.addAll(enemyAircraft.shoot());
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }

    private void propsMoveAction() {
        for (AbstractProp prop : props) {
            prop.forward();
        }
    }

    /**
     * 碰撞检测：
     * 1. 敌机攻击英雄
     * 2. 英雄攻击/撞击敌机
     * 3. 英雄获得补给
     */
    private void crashCheckAction() {
        // 敌机子弹攻击英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (heroAircraft.crash(bullet)) {
                AudioManager.getInstance().bullethitSound();
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    // 已被其他子弹击毁的敌机，不再检测
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    // 敌机撞击到英雄机子弹，损失生命值
                    AudioManager.getInstance().bullethitSound();
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        // 获得分数，产生道具补给
                        score += 10;
                        props.addAll(enemyAircraft.dropProps());
                    }
                }
            }
        }

        // 英雄机 与 敌机 相撞，均损毁
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft.notValid()) {
                continue;
            }
            if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                enemyAircraft.vanish();
                heroAircraft.decreaseHp(Integer.MAX_VALUE);
            }
        }

        // 我方获得道具，道具生效
        for (AbstractProp prop : props) {
            if (prop.notValid()) {
                continue;
            }
            if (heroAircraft.crash(prop)) {
                if (prop instanceof Bombbonus) {
                    // 屏幕上的敌机、敌方子弹全部订阅炸弹
                    for (AbstractAircraft enemy : enemyAircrafts) {
                        ((Bombbonus) prop).addObserver(enemy);
                    }
                    for (BaseBullet bullet : enemyBullets) {
                        ((Bombbonus) prop).addObserver((Observer) bullet);
                    }
                }
                if (prop instanceof Frozenbonus) {
                    for (AbstractAircraft enemy : enemyAircrafts) {
                        ((Frozenbonus) prop).addObserver(enemy);
                    }
                    for (BaseBullet bullet : enemyBullets) {
                        ((Frozenbonus) prop).addObserver((Observer) bullet);
                    }
                }
                // 触发道具生效逻辑
                // 炸弹的爆炸音效在 Bombbonus.active 里播放，其余道具播放「获得补给」音效
                if (!(prop instanceof Bombbonus)) {
                    AudioManager.getInstance().playGetSupplySound();
                }
                prop.active(heroAircraft, enemyAircrafts);
                // 道具被吃掉，标记消失
                prop.vanish();
                score += 20;
            }
        }
    }

    /**
     * 后处理：删除无效的子弹、敌机、道具
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractProp::notValid);
    }

    /**
     * 检查游戏是否结束。结束时停止音乐、播放音效，
     * 并通过 Handler 通知主线程（子线程不能直接操作 UI）。
     *
     * @return true 表示游戏已结束，循环应退出
     */
    private boolean checkResultAction() {
        if (heroAircraft.getHp() > 0) {
            return false;
        }
        gameOver = true;
        running = false;
        Log.d(TAG, "Game Over, score=" + score);
        AudioManager.getInstance().stopAllBGM();
        AudioManager.getInstance().gameoverSound();

        if (uiHandler != null) {
            Message msg = uiHandler.obtainMessage(MSG_GAME_OVER, score, 0, difficulty);
            uiHandler.sendMessage(msg);
        }
        return true;
    }

    // =====================================================
    //                      绘制
    // =====================================================

    private void drawFrame() {
        Canvas canvas = null;
        try {
            // 硬件加速画布（API 26+）：缩放绘制全屏背景由 GPU 完成，比软件画布快得多
            canvas = surfaceHolder.lockHardwareCanvas();
            if (canvas == null) {
                return;
            }
            // 逻辑坐标 -> 真实像素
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

        // 先绘制子弹，后绘制飞机，这样子弹显示在飞机的下层
        paintImageWithPositionRevised(canvas, enemyBullets);
        paintImageWithPositionRevised(canvas, heroBullets);
        paintImageWithPositionRevised(canvas, enemyAircrafts);
        // 绘制道具
        paintImageWithPositionRevised(canvas, props);

        canvas.drawBitmap(ImageManager.HERO_IMAGE,
                heroAircraft.getLocationX() - ImageManager.HERO_IMAGE.getWidth() / 2f,
                heroAircraft.getLocationY() - ImageManager.HERO_IMAGE.getHeight() / 2f,
                bitmapPaint);

        // 绘制得分和生命值
        canvas.drawText("SCORE: " + score, 10, 30, textPaint);
        canvas.drawText("LIFE: " + heroAircraft.getHp(), 10, 55, textPaint);
        // 联机对战：显示对手的实时分数
        if (onlineMode) {
            canvas.drawText(opponentName + ": " + opponentScore + (opponentDead ? "（已阵亡）" : ""),
                    10, 80, opponentPaint);
        }
    }

    private void paintImageWithPositionRevised(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        // 遍历期间对象由同一个游戏线程增删，不会并发修改
        for (AbstractFlyingObject object : objects) {
            Bitmap image = object.getImage();
            if (image == null) {
                continue;
            }
            canvas.drawBitmap(image,
                    object.getLocationX() - image.getWidth() / 2f,
                    object.getLocationY() - image.getHeight() / 2f,
                    bitmapPaint);
        }
    }

    // =====================================================
    //                触屏控制英雄机（替代鼠标监听）
    // =====================================================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (heroAircraft == null || gameOver) {
            return true;
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            // 真实像素 -> 逻辑坐标
            float x = event.getX() / ScreenConfig.scale;
            float y = event.getY() / ScreenConfig.scale;
            if (x < 0 || x > ScreenConfig.WINDOW_WIDTH || y < 0 || y > ScreenConfig.WINDOW_HEIGHT) {
                // 防止超出边界
                return true;
            }
            heroAircraft.setLocation(x, y);
        } else if (action == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
