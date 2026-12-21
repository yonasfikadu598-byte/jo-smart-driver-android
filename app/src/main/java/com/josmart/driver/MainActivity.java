package com.josmart.driver;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;

public class MainActivity extends Activity {

    private int navy = Color.rgb(16, 36, 58);
    private int gold = Color.rgb(217, 154, 36);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(28, 30, 28, 30);
        root.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView brand = new TextView(this);
        brand.setText("JO SMART");
        brand.setTextSize(34);
        brand.setTypeface(null, Typeface.BOLD);
        brand.setTextColor(navy);
        brand.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("SMART TRANSPORT MANAGEMENT SYSTEM");
        subtitle.setTextSize(12);
        subtitle.setTextColor(gold);
        subtitle.setGravity(Gravity.CENTER);

        TextView version = new TextView(this);
        version.setText("VERSION 1.0");
        version.setTextSize(11);
        version.setTextColor(Color.GRAY);
        version.setGravity(Gravity.CENTER);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(22, 25, 22, 25);
        card.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("Welcome Back");
        title.setTextSize(23);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(navy);

        EditText username = new EditText(this);
        username.setHint("Username");
        username.setSingleLine(true);

        EditText password = new EditText(this);
        password.setHint("Password");
        password.setSingleLine(true);
        password.setInputType(129);

        Button login = new Button(this);
        login.setText("LOGIN");
        login.setTextColor(Color.WHITE);
        login.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(navy)
        );

        TextView message = new TextView(this);
        message.setText("Secure system access");
        message.setTextColor(Color.GRAY);
        message.setGravity(Gravity.CENTER);
        message.setTextSize(12);

        card.addView(title);
        card.addView(username);
        card.addView(password);
        card.addView(login);

        root.addView(brand);
        root.addView(subtitle);
        root.addView(version);

        LinearLayout.LayoutParams cardParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        cardParams.topMargin = 35;
        root.addView(card, cardParams);

        LinearLayout.LayoutParams messageParams =
            new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            );
        messageParams.topMargin = 18;
        root.addView(message, messageParams);

        login.setOnClickListener(v -> {
            if (username.getText().toString().trim().isEmpty()
                    || password.getText().toString().isEmpty()) {
                message.setText("Please enter username and password.");
            } else {
                message.setText("API connection is not configured yet.");
            }
        });

        setContentView(root);
    }
}
