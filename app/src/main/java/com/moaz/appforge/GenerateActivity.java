package com.moaz.appforge;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.chip.Chip;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One prompt in, one working app out. */
public class GenerateActivity extends AppCompatActivity {

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    private EditText prompt;
    private View progressBox;
    private TextView progressText;
    private View errorBox;
    private TextView errorText;
    private View keyBox;
    private View make;

    private final String[] hints = new String[]{
            "\u0628\u064A\u0643\u062A\u0628 \u0627\u0644\u062A\u0637\u0628\u064A\u0642\u2026",
            "\u0644\u0633\u0647 \u0634\u063A\u0627\u0644\u060C \u0628\u064A\u0628\u0646\u064A \u0627\u0644\u0634\u0627\u0634\u0627\u062A\u2026",
            "\u0628\u064A\u0636\u0628\u0637 \u0627\u0644\u0623\u0632\u0631\u0627\u0631 \u0648\u0627\u0644\u0623\u0644\u0648\u0627\u0646\u2026",
            "\u062E\u0644\u0627\u0635 \u0642\u0631\u0628\u060C \u0628\u064A\u062C\u0647\u0632 \u0627\u0644\u0645\u0644\u0641\u2026"
    };
    private int hintIndex;
    private final Runnable hintTick = new Runnable() {
        @Override
        public void run() {
            if (progressBox.getVisibility() != View.VISIBLE) return;
            hintIndex = (hintIndex + 1) % hints.length;
            progressText.setText(hints[hintIndex]);
            ui.postDelayed(this, 7000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_generate);

        prompt = findViewById(R.id.prompt);
        progressBox = findViewById(R.id.progressBox);
        progressText = findViewById(R.id.progressText);
        errorBox = findViewById(R.id.errorBox);
        errorText = findViewById(R.id.errorText);
        keyBox = findViewById(R.id.keyBox);
        make = findViewById(R.id.make);

        findViewById(R.id.back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        make.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start();
            }
        });
        findViewById(R.id.retry).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start();
            }
        });
        findViewById(R.id.openSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(GenerateActivity.this, SettingsActivity.class));
            }
        });

        String pre = getIntent().getStringExtra("prompt");
        String preB64 = getIntent().getStringExtra("prompt_b64");
        if (preB64 != null && !preB64.isEmpty()) {
            try {
                pre = new String(Base64.decode(preB64, Base64.DEFAULT), "UTF-8");
            } catch (Exception ignored) {
            }
        }
        if (pre != null && !pre.isEmpty()) prompt.setText(pre);

        int[] chips = {R.id.chip1, R.id.chip2, R.id.chip3, R.id.chip4, R.id.chip5, R.id.chip6};
        for (int id : chips) {
            View v = findViewById(id);
            if (v instanceof Chip) {
                final Chip chip = (Chip) v;
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        prompt.setText(chip.getText());
                        prompt.setSelection(prompt.getText().length());
                    }
                });
            }
        }

        if (BuildConfig.DEBUG && getIntent().getBooleanExtra("autostart", false)) {
            prompt.post(new Runnable() {
                @Override
                public void run() {
                    start();
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean hasKey = Prefs.key(this) != null && !Prefs.key(this).isEmpty();
        keyBox.setVisibility(hasKey ? View.GONE : View.VISIBLE);
        make.setEnabled(hasKey);
    }

    private void start() {
        String text = prompt.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "\u0627\u0643\u062A\u0628 \u0627\u0644\u0644\u064A \u0627\u0646\u062A \u0639\u0627\u064A\u0632\u0647 \u0627\u0644\u0623\u0648\u0644", Toast.LENGTH_SHORT).show();
            return;
        }
        final String key = Prefs.key(this);
        if (key == null || key.isEmpty()) {
            keyBox.setVisibility(View.VISIBLE);
            return;
        }
        final String model = Prefs.model(this);
        hideKeyboard();
        busy(true);
        final String userPrompt = text;
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final Generator.Out out = Generator.generate(model, key, userPrompt, GeminiClient.transport());
                    final Store.Item item = Store.get(GenerateActivity.this)
                            .save(out.name, out.emoji, userPrompt, out.html);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            busy(false);
                            startActivity(ViewerActivity.intent(GenerateActivity.this, item.id));
                            finish();
                        }
                    });
                } catch (final Generator.Fail f) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            busy(false);
                            showError(f.getMessage());
                        }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            busy(false);
                            showError("\u062D\u0635\u0644\u062A \u0645\u0634\u0643\u0644\u0629 \u0648\u0627\u0646\u062A \u0628\u062A\u0628\u0646\u064A \u0627\u0644\u062A\u0637\u0628\u064A\u0642. \u062C\u0631\u0651\u0628 \u062A\u0627\u0646\u064A.");
                        }
                    });
                }
            }
        });
    }

    private void busy(boolean on) {
        progressBox.setVisibility(on ? View.VISIBLE : View.GONE);
        errorBox.setVisibility(View.GONE);
        make.setEnabled(!on);
        prompt.setEnabled(!on);
        ui.removeCallbacks(hintTick);
        if (on) {
            hintIndex = 0;
            progressText.setText(hints[0]);
            ui.postDelayed(hintTick, 7000);
        }
    }

    private void showError(String message) {
        errorText.setText(message);
        errorBox.setVisibility(View.VISIBLE);
        make.setEnabled(true);
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus == null) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacks(hintTick);
        worker.shutdownNow();
    }
}
