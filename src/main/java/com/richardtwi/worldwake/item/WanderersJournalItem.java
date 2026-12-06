package com.richardtwi.worldwake.item;

import com.richardtwi.worldwake.discovery.PlayerDiscoveryData;
import com.richardtwi.worldwake.network.OpenJournalPayload;
import com.richardtwi.worldwake.sound.WorldWakeSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class WanderersJournalItem extends Item {

    public WanderersJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            PlayerDiscoveryData data = PlayerDiscoveryData.get(serverPlayer.serverLevel());
            List<String> lines = new ArrayList<>();
            for (PlayerDiscoveryData.JournalEntry e : data.getJournal(serverPlayer.getUUID())) {
                lines.add(e.text());
            }
            PacketDistributor.sendToPlayer(serverPlayer, new OpenJournalPayload(lines));
            WorldWakeSounds.playJournalOpen(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.worldwake.wanderers_journal.desc").withColor(0x8A7A6A));
    }
}
