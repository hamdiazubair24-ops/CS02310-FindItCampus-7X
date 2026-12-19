package com.ijma.finditcampus;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;


import com.google.firebase.auth.FirebaseAuth;

// Shows the app logo briefly, then opens Login or Home based on the saved session.
public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ImageView logo = findViewById(R.id.splashLogo);

        // Simple scale and fade animation keeps the splash screen beginner-friendly.
        logo.setAlpha(0f);
        logo.setScaleX(0.85f);
        logo.setScaleY(0.85f);
        logo.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(650)
                .start();

        // Wait a short moment so the user can see the app logo.
        logo.postDelayed(() -> {
            Class<?> nextScreen = FirebaseAuth.getInstance().getCurrentUser() == null
                    ? LoginActivity.class : HomeActivity.class;
            startActivity(new Intent(MainActivity.this, nextScreen));
            finish();
        }, 1000);
    }
}
