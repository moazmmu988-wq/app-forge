package com.moaz.appforge;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** The library grid. */
public class AppAdapter extends RecyclerView.Adapter<AppAdapter.VH> {

    public interface Listener {
        void onOpen(Store.Item item);

        void onMenu(Store.Item item);
    }

    private final List<Store.Item> items = new ArrayList<>();
    private final Listener listener;

    public AppAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Store.Item> next) {
        items.clear();
        if (next != null) items.addAll(next);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull final VH h, int position) {
        final Store.Item it = items.get(position);
        h.emoji.setText(it.emoji == null || it.emoji.isEmpty() ? "\uD83D\uDCF1" : it.emoji);
        h.name.setText(it.name == null || it.name.isEmpty() ? "\u062A\u0637\u0628\u064A\u0642" : it.name);
        h.date.setText(when(it.created));
        h.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onOpen(it);
            }
        });
        h.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onMenu(it);
                return true;
            }
        });
        h.menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onMenu(it);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static String when(long ts) {
        if (ts <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(ts);
        boolean sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR);
        boolean sameDay = sameYear && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        if (sameDay) return "\u0627\u0644\u0646\u0647\u0627\u0631\u062F\u0629";
        now.add(Calendar.DAY_OF_YEAR, -1);
        boolean yesterday = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        if (yesterday) return "\u0627\u0645\u0628\u0627\u0631\u062D";
        String[] months = {"\u064A\u0646\u0627\u064A\u0631", "\u0641\u0628\u0631\u0627\u064A\u0631", "\u0645\u0627\u0631\u0633",
                "\u0623\u0628\u0631\u064A\u0644", "\u0645\u0627\u064A\u0648", "\u064A\u0648\u0646\u064A\u0648",
                "\u064A\u0648\u0644\u064A\u0648", "\u0623\u063A\u0633\u0637\u0633", "\u0633\u0628\u062A\u0645\u0628\u0631",
                "\u0623\u0643\u062A\u0648\u0628\u0631", "\u0646\u0648\u0641\u0645\u0628\u0631", "\u062F\u064A\u0633\u0645\u0628\u0631"};
        String m = months[then.get(Calendar.MONTH)];
        return then.get(Calendar.DAY_OF_MONTH) + " " + m;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView emoji;
        final TextView name;
        final TextView date;
        final ImageButton menu;

        VH(View v) {
            super(v);
            emoji = v.findViewById(R.id.emoji);
            name = v.findViewById(R.id.name);
            date = v.findViewById(R.id.date);
            menu = v.findViewById(R.id.menu);
        }
    }
}
