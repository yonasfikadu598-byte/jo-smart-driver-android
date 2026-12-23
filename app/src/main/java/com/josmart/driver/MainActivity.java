package com.josmart.driver;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private final int navy = Color.rgb(16, 36, 58);
    private final int gold = Color.rgb(217, 154, 36);

    // Replace with the real HTTPS backend address after hosting.
    private static final String API_BASE_URL =
            "https://YOUR-HTTPS-HOST";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private String authToken = null;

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
        title.setText("Driver Login");
        title.setTextSize(23);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(navy);

        EditText employeeId = new EditText(this);
        employeeId.setHint("Employee ID");
        employeeId.setSingleLine(true);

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
        message.setTextSize(13);

        card.addView(title);
        card.addView(employeeId);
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
            String id = employeeId.getText().toString().trim();
            String pass = password.getText().toString();

            if (id.isEmpty() || pass.isEmpty()) {
                message.setText("Please enter Employee ID and password.");
                return;
            }

            if (API_BASE_URL.contains("YOUR-HTTPS-HOST")) {
                message.setText("Backend HTTPS address is not configured.");
                return;
            }

            login.setEnabled(false);
            message.setText("Connecting to JO SMART...");

            executor.execute(() -> {
                try {
                    JSONObject body = new JSONObject();
                    body.put("employee_id", id);
                    body.put("password", pass);

                    URL url = new URL(
                        API_BASE_URL + "/api/driver/login"
                    );

                    HttpURLConnection connection =
                        (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);
                    connection.setDoOutput(true);
                    connection.setRequestProperty(
                        "Content-Type", "application/json; charset=UTF-8"
                    );
                    connection.setRequestProperty(
                        "Accept", "application/json"
                    );

                    byte[] payload =
                        body.toString().getBytes(StandardCharsets.UTF_8);

                    try (OutputStream output =
                            connection.getOutputStream()) {
                        output.write(payload);
                    }

                    int status = connection.getResponseCode();

                    InputStream input = status >= 200 && status < 400
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                    ByteArrayOutputStream buffer =
                        new ByteArrayOutputStream();

                    if (input != null) {
                        byte[] bytes = new byte[1024];
                        int count;
                        while ((count = input.read(bytes)) != -1) {
                            buffer.write(bytes, 0, count);
                        }
                        input.close();
                    }

                    connection.disconnect();

                    JSONObject response = new JSONObject(
                        buffer.toString("UTF-8")
                    );

                    if (status == 200 &&
                            response.optBoolean("success")) {

                        JSONObject driver =
                            response.getJSONObject("driver");

                        String name =
                            driver.optString("driver_name", "Driver");

                        String token =
                            response.getString("token");

                        mainHandler.post(() -> {
                            authToken = token;
                            message.setText("Welcome, " + name);
                            title.setText("Login Successful");
                            employeeId.setVisibility(android.view.View.GONE);
                            password.setVisibility(android.view.View.GONE);
                            login.setVisibility(android.view.View.GONE);
                        });

                    } else {
                        String error = response.optString(
                            "message", "Login failed."
                        );
                        mainHandler.post(() -> message.setText(error));
                    }

                } catch (Exception e) {
                    mainHandler.post(() ->
                        message.setText(
                            "Connection failed. Check backend address and Internet."
                        )
                    );
                } finally {
                    mainHandler.post(() -> login.setEnabled(true));
                }
            });
        });

        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
