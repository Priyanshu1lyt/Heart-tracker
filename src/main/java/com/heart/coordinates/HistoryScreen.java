package com.heart.coordinates;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class HistoryScreen extends Screen {
    private static final int PER_PAGE = 8;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private List<CoordinateStore.Entry> rows = List.of();
    private int page;

    public HistoryScreen() {
        super(Component.literal("Heart Coordinate History"));
    }

    @Override
    protected void init() {
        rows = CoordinateStore.snapshot();
        int pages = Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));

        int cx = this.width / 2;
        int by = this.height - 28;

        Button prev = Button.builder(Component.literal("<"), b -> {
            page--;
            rebuildWidgets();
        }).bounds(cx - 87, by, 20, 20).build();
        prev.active = page > 0;
        addRenderableWidget(prev);

        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> {
            CoordinateStore.clear();
            page = 0;
            rebuildWidgets();
        }).bounds(cx - 62, by, 60, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(cx + 3, by, 60, 20).build());

        Button next = Button.builder(Component.literal(">"), b -> {
            page++;
            rebuildWidgets();
        }).bounds(cx + 68, by, 20, 20).build();
        next.active = page < pages - 1;
        addRenderableWidget(next);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int pages = Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);

        g.drawCenteredString(this.font, this.title, cx, 12, 0xFFFFFFFF);
        g.drawCenteredString(this.font,
                Component.literal("Kept for 5 hours  |  Page " + (page + 1) + "/" + pages), cx, 26, 0xFFAAAAAA);

        if (rows.isEmpty()) {
            g.drawCenteredString(this.font, Component.literal("No saved coordinates"), cx, 60, 0xFFFFFFFF);
            return;
        }

        long now = System.currentTimeMillis();
        int start = page * PER_PAGE;
        int end = Math.min(rows.size(), start + PER_PAGE);
        for (int i = start; i < end; i++) {
            CoordinateStore.Entry e = rows.get(i);
            long mins = Math.max(0L, (now - e.time) / 60_000L);
            String ago = mins < 60 ? mins + "m ago" : (mins / 60) + "h " + (mins % 60) + "m ago";
            String line = String.format(Locale.ROOT, "%.1f, %.1f, %.1f   %s (%s)",
                    e.x, e.y, e.z, TIME.format(Instant.ofEpochMilli(e.time)), ago);
            g.drawCenteredString(this.font, Component.literal(line), cx, 48 + (i - start) * 18, 0xFFFFFFFF);
        }
    }
}
