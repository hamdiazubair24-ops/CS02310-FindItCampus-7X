package com.ijma.finditcampus;

import android.os.Build;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// Android 15+ draws apps behind the system bars. Without this padding the toolbar (back arrow
// and three-dot menu) sits under the status bar and cannot be tapped.
public abstract class BaseActivity extends AppCompatActivity {
    @Override
    public void setContentView(int layoutId) {
        super.setContentView(layoutId);
        if (Build.VERSION.SDK_INT < 35) return;
        View content = findViewById(android.R.id.content);
        content.setBackgroundColor(ContextCompat.getColor(this, R.color.campus_green_dark));
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
