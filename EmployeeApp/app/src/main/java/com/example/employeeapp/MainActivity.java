package com.example.employeeapp;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    // Android emulator reaches the development computer at 10.0.2.2.
    private static final String BASE_URL = "http://10.0.2.2:8080/api/employee";
    private final ExecutorService worker = Executors.newFixedThreadPool(4);
    private LinearLayout content;

    @Override public void onCreate(Bundle state) { super.onCreate(state); showList(); }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }
    private void screen(String title) {
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20),dp(20),dp(20),dp(20));
        scroll.addView(content); setContentView(scroll);
        TextView heading = new TextView(this); heading.setText(title); heading.setTextSize(26); heading.setTextColor(0xff17345c); content.addView(heading);
    }
    private TextView text(String value, int size) { TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setPadding(0,dp(6),0,dp(6)); return t; }
    private void button(String label, Runnable action) { Button b = new Button(this); b.setText(label); b.setOnClickListener(v -> action.run()); content.addView(b); }
    private void error(Exception e) { runOnUiThread(() -> Toast.makeText(this, "Request failed: " + e.getMessage(), Toast.LENGTH_LONG).show()); }
    private String request(String method, String suffix, JSONObject body) throws Exception {
        HttpURLConnection c = (HttpURLConnection)new URL(BASE_URL + suffix).openConnection();
        try {
            c.setConnectTimeout(10000); c.setReadTimeout(10000); c.setRequestMethod(method);
            if (body != null) { c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json"); try (OutputStream out = c.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); } }
            int status = c.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("HTTP " + status);
            try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder result = new StringBuilder(); String line; while ((line = in.readLine()) != null) result.append(line); return result.toString();
            }
        } finally { c.disconnect(); }
    }
    private ImageView image(String url, int size) {
        ImageView view = new ImageView(this); view.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size))); view.setScaleType(ImageView.ScaleType.CENTER_CROP); view.setImageResource(android.R.drawable.ic_menu_gallery);
        if (url != null && (url.startsWith("https://") || url.startsWith("http://"))) worker.execute(() -> {
            HttpURLConnection connection = null;
            try { connection = (HttpURLConnection)new URL(url).openConnection(); connection.setConnectTimeout(8000); connection.setReadTimeout(8000); try (InputStream in = connection.getInputStream()) { Bitmap bmp = BitmapFactory.decodeStream(in); if (bmp != null) runOnUiThread(() -> view.setImageBitmap(bmp)); } }
            catch (Exception ignored) { } finally { if (connection != null) connection.disconnect(); }
        });
        return view;
    }
    private String value(JSONObject object, String key) { return object.isNull(key) ? "" : object.optString(key, ""); }
    private void showList() {
        screen("Employees"); button("+ Add employee", () -> showForm(null));
        TextView status = text("Loading employees…", 16); content.addView(status);
        LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); content.addView(list);
        worker.execute(() -> { try { JSONArray employees = new JSONArray(request("GET", "", null)); runOnUiThread(() -> {
            status.setText(employees.length() == 0 ? "No employees yet. Add one to get started." : "Tap an employee to view details");
            for (int i=0; i<employees.length(); i++) { JSONObject e = employees.optJSONObject(i); if (e == null) continue;
                LinearLayout row = new LinearLayout(this); row.setPadding(0,dp(12),0,dp(12)); row.addView(image(value(e, "imageUrl"),64));
                LinearLayout labels = new LinearLayout(this); labels.setOrientation(LinearLayout.VERTICAL); labels.setPadding(dp(16),0,0,0); labels.addView(text(value(e, "name"),20)); labels.addView(text(value(e, "position"),14)); row.addView(labels); row.setOnClickListener(v -> loadDetail(e.optInt("id"))); list.addView(row);
            }
        }); } catch(Exception e) { error(e); runOnUiThread(() -> status.setText("Could not load employees. Check the backend connection and reopen this screen.")); } });
    }
    private void loadDetail(int id) { worker.execute(() -> { try { JSONObject employee = new JSONObject(request("GET", "/" + id, null)); runOnUiThread(() -> showDetail(employee)); } catch(Exception e) { error(e); } }); }
    private void showDetail(JSONObject e) {
        screen("Employee details"); content.addView(image(value(e, "imageUrl"),160));
        content.addView(text(value(e, "name"),24));
        content.addView(text("Position: " + value(e, "position"),16));
        content.addView(text("Email: " + value(e, "email"),16));
        content.addView(text("Details: " + value(e, "description"),16));
        button("Edit", () -> showForm(e)); button("Back to employees", this::showList);
    }
    private EditText field(String hint, String value) { EditText f = new EditText(this); f.setHint(hint); f.setText(value); content.addView(f); return f; }
    private void showForm(JSONObject e) {
        boolean editing = e != null; screen(editing ? "Edit employee" : "New employee");
        EditText name = field("Name (required)", editing ? value(e, "name") : "");
        EditText position = field("Position", editing ? value(e, "position") : "");
        EditText email = field("Email", editing ? value(e, "email") : "");
        EditText description = field("Additional details", editing ? value(e, "description") : "");
        EditText imageUrl = field("Image URL (http or https)", editing ? value(e, "imageUrl") : "");
        button("Save", () -> {
            String n = name.getText().toString().trim(); if (n.isEmpty()) { name.setError("Name is required"); return; }
            JSONObject body = new JSONObject(); try { if (editing) body.put("id", e.optInt("id")); body.put("name",n); body.put("position",position.getText().toString().trim()); body.put("email",email.getText().toString().trim()); body.put("description",description.getText().toString().trim()); body.put("imageUrl",imageUrl.getText().toString().trim()); } catch(Exception ex) { error(ex); return; }
            worker.execute(() -> { try { request(editing ? "POST" : "PUT", "", body); runOnUiThread(this::showList); } catch(Exception ex) { error(ex); } });
        });
        button("Cancel", editing ? () -> showDetail(e) : this::showList);
    }
    @Override public void onBackPressed() { showList(); }
}
