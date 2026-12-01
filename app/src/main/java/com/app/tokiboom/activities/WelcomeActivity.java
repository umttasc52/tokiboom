package com.app.tokiboom.activities;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;

import com.app.tokiboom.R;
import com.app.tokiboom.util.Tools;

public class WelcomeActivity extends AppCompatActivity {

    Button loginBtn, signupBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_welcome);

        loginBtn = findViewById(R.id.loginBtn);
        signupBtn = findViewById(R.id.signupBtn);

        loginBtn.setOnClickListener(v->
        {
            Tools.goToActivity(this, LoginActivity.class);
        });

        signupBtn.setOnClickListener(v->
        {
            Tools.goToActivity(this, SignUpActivity.class);
        });
    }
}