package com.heart.coordinates;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class CoordinateScreen extends Screen {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter
                    .ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
                    .withZone(ZoneId.systemDefault());

    public CoordinateScreen() {
        super(Text.literal("Heart Coordinate Tracker"));
    }

    @Override
    public void render(
            DrawContext context,
            int mouseX,
            int mouseY,
            float delta
    ) {
        renderBackground(context, mouseX, mouseY, delta);

        int center = this.width / 2;

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Heart Coordinate Tracker"),
                center,
                18,
                0xFFFFFF
        );

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("Saved positions - Auto delete after 5 hours"),
                center,
                34,
                0xAAAAAA
        );

        List<CoordinateEntry> entries =
                CoordinateStore.getEntries();

        if (entries.isEmpty()) {

            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("No coordinates recorded yet."),
                    center,
                    65,
                    0xCCCCCC
            );

        } else {

            int y = 58;

            int max = Math.min(
                    entries.size(),
                    Math.max(1, (this.height - 90) / 24)
            );

            for (int i = 0; i < max; i++) {

                CoordinateEntry entry = entries.get(i);

                String coords = String.format(
                        "X: %.2f   Y: %.2f   Z: %.2f",
                        entry.x,
                        entry.y,
                        entry.z
                );

                String time = FORMAT.format(
                        Instant.ofEpochMilli(entry.timestamp)
                );

                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.literal(coords),
                        24,
                        y,
                        0x55FFAA
                );

                context.drawTextWithShadow(
                        this.textRenderer,
                        Text.literal(time),
                        24,
                        y + 11,
                        0xAAAAAA
                );

                y += 24;
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
