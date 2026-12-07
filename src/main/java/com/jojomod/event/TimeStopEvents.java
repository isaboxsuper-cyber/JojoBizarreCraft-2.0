package com.jojomod.event;

import com.jojomod.JojoMod;
import com.jojomod.util.TimeStop;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Jogadores congelados no tempo parado nao podem bater, usar itens, quebrar ou interagir. */
@EventBusSubscriber(modid = JojoMod.MOD_ID)
public class TimeStopEvents {
    private static boolean frozen(Player p) {
        return p != null && TimeStop.isFrozen(p);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        if (frozen(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (frozen(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        if (frozen(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock e) {
        if (frozen(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract e) {
        if (frozen(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (frozen(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUseItem(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof Player p && frozen(p)) e.setCanceled(true);
    }
}
