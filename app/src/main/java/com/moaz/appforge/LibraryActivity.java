package com.moaz.appforge;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.List;

/** Home: everything he has made, and one clear way to make another. */
public class LibraryActivity extends AppCompatActivity implements AppAdapter.Listener {

    private Store store;
    private AppAdapter adapter;
    private RecyclerView grid;
    private View empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(R.layout.activity_library);

        store = Store.get(this);
        grid = findViewById(R.id.grid);
        empty = findViewById(R.id.empty);
        grid.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new AppAdapter(this);
        grid.setAdapter(adapter);

        findViewById(R.id.newApp).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LibraryActivity.this, GenerateActivity.class));
            }
        });
        findViewById(R.id.settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LibraryActivity.this, SettingsActivity.class));
            }
        });
        hookIdea(R.id.idea1, "\u0639\u0627\u064A\u0632 \u062A\u0637\u0628\u064A\u0642 \u0645\u0637\u0639\u0645 \u0628\u064A\u062A\u0632\u0627");
        hookIdea(R.id.idea2, "\u0639\u0627\u064A\u0632 \u062A\u0637\u0628\u064A\u0642 \u0645\u0642\u0627\u0633\u0627\u062A \u0627\u0644\u0648\u0631\u0642");
        hookIdea(R.id.idea3, "\u0639\u0627\u064A\u0632 \u0644\u0648\u062D\u0629 \u0631\u0633\u0645");
    }

    private void hookIdea(int id, final String prompt) {
        View v = findViewById(id);
        if (v == null) return;
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent i = new Intent(LibraryActivity.this, GenerateActivity.class);
                i.putExtra("prompt", prompt);
                startActivity(i);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Store.Item> items = store.all();
        adapter.setItems(items);
        boolean none = items.isEmpty();
        empty.setVisibility(none ? View.VISIBLE : View.GONE);
        grid.setVisibility(none ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onOpen(Store.Item item) {
        startActivity(ViewerActivity.intent(this, item.id));
    }

    @Override
    public void onMenu(final Store.Item item) {
        final BottomSheetDialog sheet = new BottomSheetDialog(this);
        View v = LayoutInflater.from(this).inflate(R.layout.sheet_app, null);
        ((TextView) v.findViewById(R.id.sheetTitle)).setText(item.emoji + "  " + item.name);
        v.findViewById(R.id.sheetRename).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sheet.dismiss();
                rename(item);
            }
        });
        v.findViewById(R.id.sheetShare).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sheet.dismiss();
                Exporter.share(LibraryActivity.this, item, store.html(item.id));
            }
        });
        v.findViewById(R.id.sheetDelete).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sheet.dismiss();
                confirmDelete(item);
            }
        });
        sheet.setContentView(v);
        sheet.show();
    }

    private void rename(final Store.Item item) {
        final EditText input = new EditText(this);
        input.setText(item.name);
        input.setSelection(input.getText().length());
        input.setSingleLine(true);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(pad, pad / 2, pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(this)
                .setTitle("\u0627\u0633\u0645 \u0627\u0644\u062A\u0637\u0628\u064A\u0642")
                .setView(wrap)
                .setPositiveButton("\u0627\u062D\u0641\u0638", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String name = input.getText().toString().trim();
                        if (!name.isEmpty()) {
                            store.rename(item.id, name);
                            refresh();
                        }
                    }
                })
                .setNegativeButton("\u0625\u0644\u063A\u0627\u0621", null)
                .show();
    }

    private void confirmDelete(final Store.Item item) {
        new AlertDialog.Builder(this)
                .setTitle("\u062A\u0645\u0633\u062D \u00AB" + item.name + "\u00BB\u061F")
                .setMessage("\u0627\u0644\u062A\u0637\u0628\u064A\u0642 \u0647\u064A\u062A\u0645\u0633\u062D \u0645\u0646 \u0627\u0644\u0641\u0648\u0646 \u062E\u0644\u0627\u0635\u060C \u0648\u0645\u0641\u064A\u0634 \u0631\u062C\u0648\u0639.")
                .setPositiveButton("\u0627\u0645\u0633\u062D", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        store.remove(item.id);
                        refresh();
                        Toast.makeText(LibraryActivity.this, "\u0627\u062A\u0645\u0633\u062D", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("\u0625\u0644\u063A\u0627\u0621", null)
                .show();
    }
}
