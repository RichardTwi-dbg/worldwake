package com.richardtwi.worldwake;

import com.mojang.logging.LogUtils;
import com.richardtwi.worldwake.debug.DebugCommands;
import com.richardtwi.worldwake.item.ModItems;
import com.richardtwi.worldwake.sound.WorldWakeSounds;
import com.richardtwi.worldwake.text.MessagePool;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(WORLDWAKE.MODID)
public class WORLDWAKE {
    public static final String MODID = "worldwake";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WORLDWAKE(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        // Регистрация предметов и звуков
        WorldWakeSounds.SOUNDS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModItems.TABS.register(modEventBus);

        // Игровые события (команды, server starting)
        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("WORLDWAKE initializing");
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("WORLDWAKE common setup");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        DebugCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        MessagePool.load(event.getServer());
        LOGGER.info("WORLDWAKE server starting");
    }
}