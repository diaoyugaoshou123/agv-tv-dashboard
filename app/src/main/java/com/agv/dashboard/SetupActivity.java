package com.agv.dashboard;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import com.agv.dashboard.R;

/**
 * 首次启动选择区域。遥控器方向键移动焦点、确认键选中；选中后记住，以后直接进看板。
 */
public class SetupActivity extends Activity {

    private static final String[][] AREAS = {
        {"b3", "B区三楼", "27 / 28 / 29"},
        {"b4", "B区四楼", "27 / 28 / 29"},
        {"c3", "C区三楼", "24 / 25 / 26"},
        {"c4", "C区四楼", "24 / 25 / 26"},
        {"c5", "C区五楼", "23 / 24 / 25"}
    };

    private int[] btnIds = {R.id.btn_b3, R.id.btn_b4, R.id.btn_c3, R.id.btn_c4, R.id.btn_c5};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        for (int i = 0; i < AREAS.length; i++) {
            final int idx = i;
            Button btn = findViewById(btnIds[i]);
            btn.setText(AREAS[i][1] + "\n" + AREAS[i][2] + " 号码头");
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveAndGo(AREAS[idx][0], AREAS[idx][1]);
                }
            });
        }

        // 默认焦点给第一个按钮，方便遥控器直接按确认
        findViewById(R.id.btn_b3).requestFocus();
    }

    private void saveAndGo(String areaId, String areaName) {
        SharedPreferences prefs = getSharedPreferences(DashboardActivity.PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(DashboardActivity.KEY_AREA, areaId).apply();
        Toast.makeText(this, "已选择：" + areaName, Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
