package com.hitsz.aircraftwar2026.application;

/**
 * 逻辑坐标系配置（替代 Windows 版 Main 中写死的窗口大小）。
 * <p>
 * 游戏逻辑统一使用「宽 512 的逻辑坐标」：宽度固定为 {@link #WINDOW_WIDTH}，
 * 高度按真实屏幕宽高比换算，绘制时由 Canvas 统一缩放到真实像素，
 * 因此飞机、子弹的速度/碰撞等逻辑不用关心手机分辨率。
 */
public class ScreenConfig {

    /** 逻辑宽度，固定 */
    public static final int WINDOW_WIDTH = 512;

    /** 逻辑高度，由 surfaceChanged 时的真实屏幕比例算出 */
    public static int WINDOW_HEIGHT = 768;

    /** 逻辑坐标 -> 真实像素 的缩放比 */
    public static float scale = 1f;

    /**
     * 根据真实 Surface 尺寸更新逻辑坐标系
     */
    public static void update(int surfaceWidth, int surfaceHeight) {
        scale = surfaceWidth / (float) WINDOW_WIDTH;
        WINDOW_HEIGHT = Math.round(surfaceHeight / scale);
    }
}
