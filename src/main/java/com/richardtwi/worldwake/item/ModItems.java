package com.richardtwi.worldwake.item;

import com.richardtwi.worldwake.WORLDWAKE;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WORLDWAKE.MODID);

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WORLDWAKE.MODID);

    public static final DeferredHolder<Item, WanderersJournalItem> WANDERERS_JOURNAL =
            ITEMS.register("wanderers_journal",
                    () -> new WanderersJournalItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.worldwake"))
                    .icon(() -> new ItemStack(WANDERERS_JOURNAL.get()))
                    .displayItems((params, output) -> {
                        output.accept(WANDERERS_JOURNAL.get());
                    })
                    .build());

    private ModItems() {}
}
