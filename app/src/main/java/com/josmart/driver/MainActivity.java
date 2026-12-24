package com.josmart.driver;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.text.InputType;
import android.content.res.ColorStateList;

import org.json.JSONArray;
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
    private final int background = Color.rgb(245, 247, 250);

    // Configure the real HTTPS address after backend hosting.
    private static final String API_BASE_URL = "https://YOUR-HTTPS-HOST";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private String authToken = null;

    private LinearLayout root;
    private LinearLayout content;
    private TextView message;

    private EditText employeeId;
    private EditText password;

    private EditText origin;
    private EditText destination;
    private EditText startKm;

    private EditText foNumber;

    private EditText endKm;
    private EditText loadedKm;
    private EditText emptyKm;

    private EditText fuelDate;
    private EditText fuelLiters;
    private EditText fuelPrice;
    private EditText fuelOdometer;
    private EditText fuelStation;
    private EditText fuelReference;
    private EditText fuelNotes;
    private Spinner fuelType;

    private Button loginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showLogin();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }
        return t;
    }

    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setTextSize(16);
        return e;
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackgroundTintList(ColorStateList.valueOf(navy));
        return b;
    }

    private void setupPage(String pageTitle) {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(25), dp(22), dp(30));
        root.setBackgroundColor(background);

        TextView brand = text("JO SMART", 32, navy, true);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand);

        TextView subtitle = text(
                "SMART TRANSPORT MANAGEMENT SYSTEM",
                12, gold, true
        );
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        TextView heading = text(pageTitle, 23, navy, true);
        heading.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        hp.topMargin = dp(28);
        hp.bottomMargin = dp(15);
        root.addView(heading, hp);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(18), dp(18), dp(18));
        content.setBackgroundColor(Color.WHITE);
        root.addView(content);

        message = text("", 14, Color.DKGRAY, false);
        message.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mp.topMargin = dp(16);
        root.addView(message, mp);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void showLogin() {
        setupPage("Driver Login");

        employeeId = field("Employee ID", InputType.TYPE_CLASS_TEXT);
        password = field(
                "Password",
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        loginButton = button("LOGIN");

        content.addView(employeeId);
        content.addView(password);
        content.addView(loginButton);

        loginButton.setOnClickListener(v -> doLogin());
        message.setText("Secure driver access");
    }

    private void doLogin() {
        String id = employeeId.getText().toString().trim();
        String pass = password.getText().toString();

        if (id.isEmpty() || pass.isEmpty()) {
            message.setText("Please enter Employee ID and password.");
            return;
        }

        if (API_BASE_URL.contains("YOUR-HTTPS-HOST")) {
            message.setText(
                    "Backend HTTPS address is not configured yet."
            );
            return;
        }

        loginButton.setEnabled(false);
        message.setText("Connecting to JO SMART...");

        JSONObject body = new JSONObject();
        try {
            body.put("employee_id", id);
            body.put("password", pass);
        } catch (Exception e) {
            loginButton.setEnabled(true);
            message.setText("Could not prepare login request.");
            return;
        }

        runApi("POST", "/api/driver/login", body, null, response -> {
            loginButton.setEnabled(true);

            if (response.optBoolean("success")) {
                authToken = response.optString("token", null);

                if (authToken == null || authToken.isEmpty()) {
                    message.setText("Login response did not contain a token.");
                    return;
                }

                loadDashboard();
            } else {
                message.setText(
                        response.optString("message", "Login failed.")
                );
            }
        });
    }

    private void loadDashboard() {
        message.setText("Loading driver dashboard...");

        runApi("GET", "/api/driver/dashboard", null, authToken, response -> {
            if (!response.optBoolean("success")) {
                message.setText(
                        response.optString(
                                "message",
                                "Could not load dashboard."
                        )
                );

                if (response.optInt("_http_status") == 401) {
                    authToken = null;
                    showLogin();
                }
                return;
            }

            JSONObject driver = response.optJSONObject("driver");
            String name = driver == null
                    ? "Driver"
                    : driver.optString("driver_name", "Driver");
            String id = driver == null
                    ? ""
                    : driver.optString("employee_id", "");

            showDashboard(name, id);
        });
    }

    private void showDashboard(String driverName, String id) {
        setupPage("Driver Dashboard");

        TextView welcome = text("Welcome, " + driverName, 20, navy, true);
        content.addView(welcome);

        TextView employee = text("Employee ID: " + id, 14, Color.DKGRAY, false);
        content.addView(employee);

        addDivider();

        TextView dispatchTitle = text("MY ASSIGNED DISPATCHES", 18, navy, true);
        content.addView(dispatchTitle);

        TextView dispatchInfo = text(
                "Operations assigns your FO Number and trip details. Select an assigned dispatch to start.",
                13, Color.DKGRAY, false
        );
        content.addView(dispatchInfo);

        loadDispatches();

        addDivider();

        TextView endTitle = text("END TRIP", 18, navy, true);
        content.addView(endTitle);

        endKm = field(
                "Ending Odometer KM",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        loadedKm = field(
                "Loaded KM",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        emptyKm = field(
                "Empty KM",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        Button endButton = button("COMPLETE TRIP");
        content.addView(endKm);
        content.addView(loadedKm);
        content.addView(emptyKm);
        content.addView(endButton);

        endButton.setOnClickListener(v -> endTrip(endButton));

        addDivider();

        TextView fuelTitle = text("REGISTER FUEL", 18, navy, true);
        content.addView(fuelTitle);

        TextView fuelInfo = text(
                "Register fuel for your currently assigned ACTIVE vehicle.",
                13, Color.DKGRAY, false
        );
        content.addView(fuelInfo);

        fuelDate = field("Fuel Date (YYYY-MM-DD)", InputType.TYPE_CLASS_DATETIME);
        fuelType = new Spinner(this);
        ArrayAdapter<String> fuelAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                new String[]{"Diesel", "Petrol"}
        );
        fuelAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        fuelType.setAdapter(fuelAdapter);

        fuelLiters = field(
                "Liters",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        fuelPrice = field(
                "Price per Liter",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        fuelOdometer = field(
                "Fuel Odometer KM",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
        );
        fuelStation = field("Fuel Station", InputType.TYPE_CLASS_TEXT);
        fuelReference = field("Reference Number", InputType.TYPE_CLASS_TEXT);
        fuelNotes = field("Notes", InputType.TYPE_CLASS_TEXT);

        Button fuelButton = button("SAVE FUEL RECORD");

        content.addView(fuelDate);
        content.addView(fuelType);
        content.addView(fuelLiters);
        content.addView(fuelPrice);
        content.addView(fuelOdometer);
        content.addView(fuelStation);
        content.addView(fuelReference);
        content.addView(fuelNotes);
        content.addView(fuelButton);

        fuelButton.setOnClickListener(v -> registerFuel(fuelButton));

        addDivider();

        Button refreshButton = button("REFRESH DASHBOARD");
        Button logoutButton = button("LOGOUT");

        content.addView(refreshButton);
        content.addView(logoutButton);

        refreshButton.setOnClickListener(v -> loadDashboard());
        logoutButton.setOnClickListener(v -> doLogout(logoutButton));

        message.setText("Signed in securely. Dispatches are controlled by Operations.");
    }

    private void addDivider() {
        View line = new View(this);
        line.setBackgroundColor(Color.LTGRAY);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        p.topMargin = dp(18);
        p.bottomMargin = dp(18);
        content.addView(line, p);
    }

    private void loadDispatches() {
        runApi("GET", "/api/driver/dispatches", null, authToken, response -> {
            if (!response.optBoolean("success")) {
                message.setText(response.optString(
                        "message", "Could not load assigned dispatches."
                ));
                return;
            }

            JSONArray dispatches = response.optJSONArray("dispatches");

            if (dispatches == null || dispatches.length() == 0) {
                TextView empty = text(
                        "No assigned dispatches available.",
                        14, Color.DKGRAY, false
                );
                content.addView(empty);
                return;
            }

            for (int i = 0; i < dispatches.length(); i++) {
                JSONObject dispatch = dispatches.optJSONObject(i);
                if (dispatch == null) {
                    continue;
                }

                int dispatchId = dispatch.optInt("id", 0);
                String status = dispatch.optString("status", "").toUpperCase();

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(12), dp(12), dp(12), dp(12));
                card.setBackgroundColor(Color.rgb(245, 247, 250));

                String details =
                        "FO Number: " + dispatch.optString("fo_number", "-") +
                        "\nFrom: " + dispatch.optString("origin", "-") +
                        "\nTo: " + dispatch.optString("destination", "-") +
                        "\nDistance: " + dispatch.optString("distance_km", "-") + " KM" +
                        "\nTrip Type: " + dispatch.optString("trip_type", "-") +
                        "\nEstimated Fuel: " + dispatch.optString("estimated_fuel_liters", "-") + " L" +
                        "\nTruck: " + dispatch.optString("truck_number", "-") +
                        "\nCustomer: " + dispatch.optString("customer_name", "-") +
                        "\nStatus: " + status;

                TextView detailText = text(details, 14, navy, false);
                card.addView(detailText);

                if ("ASSIGNED".equals(status) && dispatchId > 0) {
                    EditText dispatchStartKm = field(
                            "Starting Odometer KM",
                            InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                    );
                    Button startButton = button("START THIS DISPATCH");

                    card.addView(dispatchStartKm);
                    card.addView(startButton);

                    startButton.setOnClickListener(v ->
                            startDispatch(dispatchId, dispatchStartKm, startButton)
                    );
                } else if ("IN_PROGRESS".equals(status)) {
                    TextView active = text(
                            "This dispatch is already in progress.",
                            13, Color.rgb(30, 120, 65), true
                    );
                    card.addView(active);
                }

                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                cardParams.bottomMargin = dp(12);
                content.addView(card, cardParams);
            }
        });
    }

    private void startDispatch(int dispatchId, EditText kmField, Button b) {
        String km = kmField.getText().toString().trim();

        if (km.isEmpty()) {
            message.setText("Enter the starting odometer KM.");
            return;
        }

        double value;
        try {
            value = Double.parseDouble(km);
            if (!Double.isFinite(value) || value < 0) {
                throw new NumberFormatException();
            }
        } catch (Exception e) {
            message.setText("Enter a valid starting odometer KM.");
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("start_km", value);
        } catch (Exception e) {
            message.setText("Could not prepare dispatch start request.");
            return;
        }

        b.setEnabled(false);
        message.setText("Starting assigned dispatch...");

        runApi(
                "POST",
                "/api/driver/dispatches/" + dispatchId + "/start",
                body,
                authToken,
                response -> {
                    b.setEnabled(true);
                    message.setText(response.optString(
                            "message",
                            response.optBoolean("success")
                                    ? "Dispatch started."
                                    : "Could not start dispatch."
                    ));

                    if (response.optBoolean("success")) {
                        loadDashboard();
                    }
                }
        );
    }

    private void endTrip(Button b) {
        String end = endKm.getText().toString().trim();
        String loaded = loadedKm.getText().toString().trim();
        String empty = emptyKm.getText().toString().trim();

        if (end.isEmpty() || loaded.isEmpty() || empty.isEmpty()) {
            message.setText("Enter ending KM, loaded KM and empty KM.");
            return;
        }

        double endValue;
        double loadedValue;
        double emptyValue;

        try {
            endValue = Double.parseDouble(end);
            loadedValue = Double.parseDouble(loaded);
            emptyValue = Double.parseDouble(empty);

            if (!Double.isFinite(endValue) ||
                    !Double.isFinite(loadedValue) ||
                    !Double.isFinite(emptyValue) ||
                    endValue < 0 || loadedValue < 0 || emptyValue < 0) {
                throw new NumberFormatException();
            }
        } catch (Exception e) {
            message.setText("Enter valid numeric KM values.");
            return;
        }

        JSONObject body = new JSONObject();
        try {
            body.put("end_km", endValue);
            body.put("loaded_km", loadedValue);
            body.put("empty_km", emptyValue);
        } catch (Exception e) {
            message.setText("Could not prepare trip completion request.");
            return;
        }

        b.setEnabled(false);
        message.setText("Completing trip...");

        runApi("POST", "/api/driver/trip/end", body, authToken, response -> {
            b.setEnabled(true);
            message.setText(
                    response.optString(
                            "message",
                            response.optBoolean("success")
                                    ? "Trip completed."
                                    : "Could not complete trip."
                    )
            );

            if (response.optBoolean("success")) {
                loadDashboard();
            }
        });
    }

    private void registerFuel(Button b) {
        String date = fuelDate.getText().toString().trim();
        String litersText = fuelLiters.getText().toString().trim();
        String priceText = fuelPrice.getText().toString().trim();
        String odometerText = fuelOdometer.getText().toString().trim();

        if (date.isEmpty() || litersText.isEmpty()
                || priceText.isEmpty() || odometerText.isEmpty()) {
            message.setText("Enter date, liters, price and odometer.");
            return;
        }

        double liters;
        double price;
        double odometer;

        try {
            liters = Double.parseDouble(litersText);
            price = Double.parseDouble(priceText);
            odometer = Double.parseDouble(odometerText);

            if (!Double.isFinite(liters) || !Double.isFinite(price)
                    || !Double.isFinite(odometer)
                    || liters <= 0 || price < 0 || odometer < 0) {
                throw new NumberFormatException();
            }
        } catch (Exception e) {
            message.setText("Enter valid fuel numbers.");
            return;
        }

        JSONObject body = new JSONObject();

        try {
            body.put("fuel_date", date);
            body.put("fuel_type", fuelType.getSelectedItem().toString());
            body.put("liters", liters);
            body.put("price_per_liter", price);
            body.put("odometer", odometer);
            body.put("station", fuelStation.getText().toString().trim());
            body.put("reference", fuelReference.getText().toString().trim());
            body.put("notes", fuelNotes.getText().toString().trim());
        } catch (Exception e) {
            message.setText("Could not prepare fuel request.");
            return;
        }

        b.setEnabled(false);
        message.setText("Saving fuel record...");

        runApi("POST", "/api/driver/fuel", body, authToken, response -> {
            b.setEnabled(true);

            message.setText(response.optString(
                    "message",
                    response.optBoolean("success")
                            ? "Fuel saved."
                            : "Could not save fuel."
            ));

            if (response.optBoolean("success")) {
                fuelLiters.setText("");
                fuelPrice.setText("");
                fuelOdometer.setText("");
                fuelStation.setText("");
                fuelReference.setText("");
                fuelNotes.setText("");

                JSONObject fuel = response.optJSONObject("fuel");
                if (fuel != null) {
                    message.setText(
                            response.optString("message")
                            + " Total: "
                            + fuel.optDouble("total_cost")
                            + " Birr."
                    );
                }
            }
        });
    }

    private void doLogout(Button b) {
        b.setEnabled(false);
        message.setText("Logging out...");

        runApi("POST", "/api/driver/logout", new JSONObject(),
                authToken, response -> {
                    authToken = null;
                    showLogin();
                    message.setText(
                            response.optString("message", "Logged out.")
                    );
                });
    }

    private JSONObject request(
            String method,
            String path,
            JSONObject body,
            String token
    ) throws Exception {

        URL url = new URL(API_BASE_URL + path);
        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/json");

            if (token != null && !token.isEmpty()) {
                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );
            }

            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                byte[] payload =
                        body.toString().getBytes(StandardCharsets.UTF_8);

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(payload);
                }
            }

            int status = connection.getResponseCode();
            InputStream input = (status >= 200 && status < 400)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();

            if (input != null) {
                byte[] bytes = new byte[1024];
                int count;

                while ((count = input.read(bytes)) != -1) {
                    buffer.write(bytes, 0, count);
                }
                input.close();
            }

            String result = buffer.toString("UTF-8");
            JSONObject response = result.isEmpty()
                    ? new JSONObject()
                    : new JSONObject(result);

            response.put("_http_status", status);
            return response;

        } finally {
            connection.disconnect();
        }
    }

    private interface ApiCallback {
        void onResult(JSONObject response);
    }

    private void runApi(
            String method,
            String path,
            JSONObject body,
            String token,
            ApiCallback callback
    ) {
        executor.execute(() -> {
            JSONObject result;

            try {
                result = request(method, path, body, token);
            } catch (Exception e) {
                result = new JSONObject();
                try {
                    result.put("success", false);
                    result.put(
                            "message",
                            "Connection failed. Check Internet and HTTPS server."
                    );
                } catch (Exception ignored) {
                }
            }

            final JSONObject finalResult = result;
            mainHandler.post(() -> callback.onResult(finalResult));
        });
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
