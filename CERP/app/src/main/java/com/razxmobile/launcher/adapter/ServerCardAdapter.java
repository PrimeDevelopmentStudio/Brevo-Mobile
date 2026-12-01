package com.razxmobile.launcher.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.razxmobile.game.R;

import java.util.List;

/** Server cards for the server-selection screen. */
public class ServerCardAdapter extends RecyclerView.Adapter<ServerCardAdapter.Holder> {

    public static final class Item {
        public final String name, region, host;
        public final int port;
        public int online, maxOnline;
        public final boolean x2;
        /** BrevoMobile RP: shown locked with a "Coming soon" badge, cannot be joined. */
        public boolean comingSoon;
        /** -1 = not checked yet, 0 = offline, otherwise ping in ms (live SA-MP query). */
        public int ping = -1;

        public Item(String name, String region, String host, int port, int online, int maxOnline, boolean x2) {
            this.name = name == null ? "SERVER" : name;
            this.region = region == null ? "" : region;
            this.host = host == null ? "" : host;
            this.port = port;
            this.online = Math.max(0, online);
            this.maxOnline = Math.max(0, maxOnline);
            this.x2 = x2;
        }

        public Item soon() { comingSoon = true; return this; }
    }

    public interface Listener { void onServerClick(int position, Item item); }

    private final List<Item> items;
    private final Listener listener;
    private int selected = -1;

    public ServerCardAdapter(List<Item> items, int selected, Listener listener) {
        this.items = items;
        this.selected = selected;
        this.listener = listener;
    }

    public void setSelected(int pos) {
        int old = selected;
        selected = pos;
        if (old >= 0) notifyItemChanged(old);
        if (pos >= 0) notifyItemChanged(pos);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_server_card, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Item it = items.get(position);
        h.name.setText(it.name.toUpperCase());
        h.x2.setVisibility(it.x2 && !it.comingSoon ? View.VISIBLE : View.GONE);
        h.soon.setVisibility(it.comingSoon ? View.VISIBLE : View.GONE);
        h.card.setAlpha(it.comingSoon ? 0.82f : 1f);

        if (it.comingSoon) {
            h.region.setText((it.region.isEmpty() ? "" : it.region.toUpperCase() + "  ·  ") + "OPENING SOON");
            h.online.setText("—");
            h.ping.setText("");
            h.load.setProgress(0);
            h.signal.setImageTintList(ColorStateList.valueOf(0x59FFFFFF));
            h.join.setText("SOON");
            h.join.setTextColor(0xFFABA7BA);
            h.join.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.brevomobile_ic_lockbig, 0, 0, 0);
        } else {
            h.region.setText(it.region.isEmpty() ? it.host : it.region.toUpperCase());
            h.online.setText(it.maxOnline > 0 ? it.online + " / " + it.maxOnline : "—");
            int load = it.maxOnline > 0 ? Math.min(100, it.online * 100 / it.maxOnline) : 0;
            h.load.setProgress(load);
            int color;
            if (it.ping < 0) { h.ping.setText("checking..."); color = 0x99F4F2F7; }
            else if (it.ping == 0) { h.ping.setText("offline"); color = 0xFFFF4D6D; }
            else { h.ping.setText(it.ping + " ms"); color = it.ping < 80 ? 0xFF2EE59D : (it.ping < 160 ? 0xFFFFC94D : 0xFFFF4D6D); }
            h.ping.setTextColor(color);
            h.signal.setImageTintList(ColorStateList.valueOf(color));
            h.join.setText("JOIN  ›");
            h.join.setTextColor(0xFFFF2D55);
            h.join.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0);
        }

        h.card.setSelected(position == selected && !it.comingSoon);
        h.card.setOnClickListener(v -> {
            int pos = h.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION || listener == null) return;
            listener.onServerClick(pos, items.get(pos));
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final View card;
        final TextView name, region, online, x2, ping, soon, join;
        final ImageView signal;
        final ProgressBar load;

        Holder(View v) {
            super(v);
            card = v.findViewById(R.id.em_card);
            name = v.findViewById(R.id.em_card_name);
            region = v.findViewById(R.id.em_card_region);
            online = v.findViewById(R.id.em_card_online);
            x2 = v.findViewById(R.id.em_card_x2);
            signal = v.findViewById(R.id.em_card_signal);
            load = v.findViewById(R.id.em_card_load);
            ping = v.findViewById(R.id.em_card_ping);
            soon = v.findViewById(R.id.em_card_soon);
            join = v.findViewById(R.id.em_card_join);
        }
    }
}
