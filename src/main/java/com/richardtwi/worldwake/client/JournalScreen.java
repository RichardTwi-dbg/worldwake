package com.richardtwi.worldwake.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Простой UI дневника — список заметок.
 */
public class JournalScreen extends Screen {

    private final List<String> lines;
    private int scroll;

    public JournalScreen(List<String> lines) {
        super(Component.translatable("worldwake.journal.title"));
        this.lines = lines;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose())
                .bounds(cx + 110, 18, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("▲"), b -> scroll = Math.max(0, scroll - 1))
                .bounds(cx + 110, 50, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("▼"), b -> scroll++)
                .bounds(cx + 110, 74, 20, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);

        int cx = this.width / 2;
        int left = cx - 120;
        int top = 20;
        int w = 240;
        int h = this.height - 40;

        g.fill(left, top, left + w, top + h, 0xF0101018);
        g.fill(left + 1, top + 1, left + w - 1, top + h - 1, 0xF0E8DCC8);

        g.drawCenteredString(this.font, this.title, cx, top + 8, 0x3A2A1A);

        if (lines == null || lines.isEmpty()) {
            g.drawWordWrap(this.font, Component.translatable("worldwake.journal.empty"),
                    left + 16, top + 40, w - 32, 0x5A4A3A);
            return;
        }

        int y = top + 28;
        int maxVisible = Math.max(1, (h - 40) / 36);
        int start = Math.min(scroll, Math.max(0, lines.size() - 1));
        int end = Math.min(lines.size(), start + maxVisible);

        for (int i = start; i < end; i++) {
            String raw = lines.get(i);
            // strip section signs for wrap simplicity
            String plain = raw.replaceAll("§.", "");
            g.drawString(this.font, "•", left + 12, y, 0x6B4E2E, false);
            g.drawWordWrap(this.font, Component.literal(plain), left + 24, y, w - 48, 0x2A2018);
            y += 36;
        }

        g.drawString(this.font, (start + 1) + "/" + lines.size(), left + 12, top + h - 14, 0x6B4E2E, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
