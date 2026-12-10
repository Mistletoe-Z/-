package com.hitsz.aircraftwar2026;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.hitsz.aircraftwar2026.application.ImageManager;

/**
 * 实验二 步骤2：资源与图片加载。
 * 图片放在 res/drawable（文件名全小写），用 BitmapFactory.decodeResource 加载并缓存，
 * 验证点：英雄机、敌机、道具等图片能从资源正确加载并显示。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ImageManager.init(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(0xFF14213D);

        TextView title = new TextView(this);
        title.setText("图片资源加载成功");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        root.addView(imageView(ImageManager.HERO_IMAGE));
        root.addView(imageView(ImageManager.ELITE_ENEMY_IMAGE));
        root.addView(imageView(ImageManager.MOB_ENEMY_IMAGE));
        root.addView(imageView(ImageManager.PROP_BLOOD_IMAGE));
        root.addView(imageView(ImageManager.HERO_BULLET_IMAGE));

        setContentView(root);
    }

    private ImageView imageView(android.graphics.Bitmap bitmap) {
        ImageView view = new ImageView(this);
        view.setImageBitmap(bitmap);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 24;
        view.setLayoutParams(lp);
        return view;
    }
}
