package com.king.myacceleretorlocation;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

/**
 * MainActivity
 *
 * Part of Accelerator-Hardcoded-Location-Maps.
 * Provides core application logic, lifecycle management, and UI component coordination.
 */
public class MainActivity extends AppCompatActivity {
    Button mBtnHardcodedMaps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        mBtnHardcodedMaps = findViewById(R.id.btn_hardcoded_maps);
        mBtnHardcodedMaps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(getApplicationContext(),MapsActivity.class));
            }
        });
        View welcomeContent = findViewById(R.id.welcome_content);
        welcomeContent.setAlpha(0f);
        welcomeContent.setTranslationY(24f * getResources().getDisplayMetrics().density);
        welcomeContent.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(500)
                .start();
    }
}
