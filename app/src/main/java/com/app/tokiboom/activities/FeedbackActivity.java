package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_FEEDBACK;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.Constants;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Objects;

import javax.net.ssl.HttpsURLConnection;

public class FeedbackActivity extends AppCompatActivity {

    Button sendFeedbackBtn;
    private static String email, password, title, message;
    private SharedPreferences prefs;
    private EditText titleEditText, msgEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        DisplayMetrics dm = new DisplayMetrics();
        this.getWindowManager().getDefaultDisplay().getMetrics(dm);
        Constants.SCREEN_WIDTH = dm.widthPixels;
        Constants.SCREEN_HEIGHT = dm.heightPixels;
        setContentView(R.layout.activity_feedback);

        sendFeedbackBtn = findViewById(R.id.sendFeedback_Btn);
        titleEditText = findViewById(R.id.title_EditText);
        msgEditText = findViewById(R.id.msg_EditText);


        setToolbar();

        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        email = credentials.email;
        password = credentials.password;


        sendFeedbackBtn.setOnClickListener(view -> {
            if (Objects.requireNonNull(titleEditText.getText()).toString().equals(""))
            {
                Toast.makeText(getApplicationContext(), "Title is empty !", Toast.LENGTH_LONG).show();
            }
            else if (Objects.requireNonNull(msgEditText.getText()).toString().equals(""))
            {
                Toast.makeText(getApplicationContext(), "Message is empty !", Toast.LENGTH_LONG).show();
            }
            else {

                title = titleEditText.getText().toString().trim();
                message = msgEditText.getText().toString().trim();

                if (title.isEmpty() || title.length() > 100) {
                    titleEditText.setError("Başlık 1-100 karakter olmalı");
                    return;
                }
                if (message.isEmpty() || message.getBytes(StandardCharsets.UTF_8).length > 500) {
                    msgEditText.setError("Mesaj 1-500 UTF-8 bayt olmalı");
                    return;
                }

                sendFeedbackBtn.setEnabled(false);
                new SendRequest().execute();
            }
        });
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        TextView toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarTitle.setText(R.string.toolbar_feedback);
        ActionBar actionBar = getSupportActionBar();
        actionBar.setDisplayHomeAsUpEnabled(true);
        actionBar.setHomeButtonEnabled(false);
        actionBar.setDisplayShowTitleEnabled(false);
    }


    public class SendRequest extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){}

        protected String doInBackground(String... arg0) {

            try{

                URL url = new URL(USER_FEEDBACK);

                JSONObject postDataParams = new JSONObject();

                postDataParams.put("user", email);
                postDataParams.put("password", password);
                postDataParams.put("title", title);
                postDataParams.put("message", message);

                // Do not log account credentials or user feedback.

                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setReadTimeout(15000);
                conn.setConnectTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Accept", "text/plain");
                conn.setRequestProperty("User-Agent", "TokıBoom-Android");
                conn.setDoInput(true);
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(os, "UTF-8"));
                writer.write(getPostDataString(postDataParams));

                writer.flush();
                writer.close();
                os.close();

                int responseCode = conn.getResponseCode();
                java.io.InputStream stream = responseCode >= 200 && responseCode < 400
                        ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder body = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) body.append(line);
                    }
                }
                if (responseCode == HttpsURLConnection.HTTP_OK) return body.toString();
                return "HTTP_ERROR|" + responseCode + "|" + body;
            }
            catch(Exception e){
                return new String("Exception: " + e.getMessage());
            }
        }

        @Override
        protected void onPostExecute(String result) {
            sendFeedbackBtn.setEnabled(true);

            if (result != null && result.contains("Feedback Send"))
            {
                Toast.makeText(getApplicationContext(), "Your feedback was sent successfully!", Toast.LENGTH_LONG).show();

                Intent intent = new Intent(FeedbackActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
            else
            {
                Toast.makeText(FeedbackActivity.this,
                        "Geri bildirim gönderilemedi: " + (result == null ? "Bağlantı hatası" : result),
                        Toast.LENGTH_LONG).show();
            }
            //closeProgressBar();
        }
    }

    public String getPostDataString(JSONObject params) throws Exception {

        StringBuilder result = new StringBuilder();
        boolean first = true;

        Iterator<String> itr = params.keys();

        while(itr.hasNext()){

            String key= itr.next();
            Object value = params.get(key);

            if (first)
                first = false;
            else
                result.append("&");

            result.append(URLEncoder.encode(key, "UTF-8"));
            result.append("=");
            result.append(URLEncoder.encode(value.toString(), "UTF-8"));

        }
        return result.toString();
    }


}