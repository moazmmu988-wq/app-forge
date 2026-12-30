package com.moaz.appforge;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The key, the model, and nothing else. */
public class SettingsActivity extends AppCompatActivity {

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private EditText keyField;
    private EditText customModel;
    private MaterialAutoCompleteTextView modelPicker;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_settings);

        keyField = findViewById(R.id.apiKey);
        customModel = findViewById(R.id.customModel);
        modelPicker = findViewById(R.id.model);
        status = findViewById(R.id.keyStatus);

        modelPicker.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, Prefs.MODELS));
        String current = Prefs.model(this);
        modelPicker.setText(current, false);

        String existing = Prefs.key(this);
        if (existing != null) keyField.setText(existing);

        findViewById(R.id.back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.saveKey).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveKey(true);
            }
        });
        findViewById(R.id.testKey).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testKey();
            }
        });
        findViewById(R.id.saveModel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveModel();
            }
        });

        if (BuildConfig.DEBUG && getIntent().hasExtra("test_key")) {
            keyField.setText(getIntent().getStringExtra("test_key"));
            saveKey(false);
        }
    }

    private boolean saveKey(boolean loud) {
        String k = keyField.getText().toString().trim();
        if (k.isEmpty()) {
            if (loud) toastStatus("\u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0641\u0627\u0636\u064A", false);
            return false;
        }
        Prefs.setKey(this, k);
        if (loud) toastStatus("\u0627\u062A\u062D\u0641\u0638 \u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0639\u0644\u0649 \u0627\u0644\u0641\u0648\u0646", true);
        return true;
    }

    private void saveModel() {
        String custom = customModel.getText().toString().trim();
        String picked = modelPicker.getText().toString().trim();
        String model = custom.isEmpty() ? picked : custom;
        if (model.isEmpty()) model = Prefs.DEFAULT_MODEL;
        Prefs.setModel(this, model);
        customModel.setText("");
        modelPicker.setText(model, false);
        toastStatus("\u0627\u062A\u062D\u0641\u0638: " + model, true);
    }

    private void testKey() {
        final String k = keyField.getText().toString().trim();
        if (k.isEmpty()) {
            toastStatus("\u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0641\u0627\u0636\u064A", false);
            return;
        }
        Prefs.setKey(this, k);
        final String model = currentModel();
        toastStatus("\u0628\u064A\u062A\u0623\u0643\u062F \u0645\u0646 \u0627\u0644\u0645\u0641\u062A\u0627\u062D\u2026", true);
        worker.execute(new Runnable() {
            @Override
            public void run() {
                String message;
                boolean ok;
                try {
                    GeminiClient.ping(model, k);
                    ok = true;
                    message = "\u0627\u0644\u0645\u0641\u062A\u0627\u062D \u0634\u063A\u0627\u0644 \u0648\u0627\u0644\u0645\u0648\u062F\u064A\u0644 \u0645\u062A\u0627\u062D";
                } catch (GeminiClient.ApiException e) {
                    ok = false;
                    message = GeminiClient.arabicError(e);
                } catch (Exception e) {
                    ok = false;
                    message = GeminiClient.NETWORK_ERROR;
                }
                final String m = message;
                final boolean good = ok;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        toastStatus(m, good);
                    }
                });
            }
        });
    }

    private String currentModel() {
        String custom = customModel.getText().toString().trim();
        if (!custom.isEmpty()) return custom;
        String picked = modelPicker.getText().toString().trim();
        return picked.isEmpty() ? Prefs.DEFAULT_MODEL : picked;
    }

    private void toastStatus(String message, boolean good) {
        status.setText(message);
        status.setTextColor(good ? getResources().getColor(R.color.ok) : getResources().getColor(R.color.danger));
        status.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        worker.shutdownNow();
    }
}
