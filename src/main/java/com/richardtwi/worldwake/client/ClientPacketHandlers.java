package com.richardtwi.worldwake.client;

import net.minecraft.client.Minecraft;

import java.util.List;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void openJournal(List<String> lines) {
        Minecraft.getInstance().setScreen(new JournalScreen(lines));
    }
}
