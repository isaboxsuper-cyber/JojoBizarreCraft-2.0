package com.jojomod;

import com.jojomod.data.JojoData;
import com.jojomod.network.Sync;
import com.jojomod.util.Awards;
import com.jojomod.util.Combat;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Recebe as acoes do cliente (0 stand, 1 usar habilidade, 2 vampiro, 3 arvore, 4 hotbar, 5 modo de combate, 6 arvore do vampiro). */
public final class AbilityHandler {
    private AbilityHandler() {}

    public static void handle(ServerPlayer p, int type, String arg) {
        switch (type) {
            case 0 -> toggleStand(p);
            case 1 -> useAbility(p, arg);
            case 2 -> toggleVampire(p);
            case 3 -> Stands.buy(p, arg);
            case 4 -> setHotbar(p, arg);
            case 5 -> toggleCombat(p);
            case 6 -> VampireTree.buy(p, arg);
            default -> { }
        }
    }

    private static void toggleStand(ServerPlayer p) {
        JojoData d = p.getData(ModAttachments.JOJO);
        if (d.stand.isEmpty() || !Stands.exists(d.stand)) {
            Combat.msg(p, "no_stand");
            return;
        }
        d.standActive = !d.standActive;
        if (d.standActive) {
            StandSounds.summon(p, d.stand);
        } else {
            ((ServerLevel) p.level()).playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.PLAYERS, 0.6F, 1.5F);
            if (!(d.vampire || d.hamon)) d.combat = false;
        }
        Combat.msg(p, d.standActive ? "stand_on" : "stand_off", Component.translatable("stand.jojomod." + d.stand));
    }

    private static void toggleCombat(ServerPlayer p) {
        JojoData d = p.getData(ModAttachments.JOJO);
        boolean any = d.standActive || d.vampire || d.hamon;
        if (!any) {
            Combat.msg(p, "combat_none");
            return;
        }
        d.combat = !d.combat;
        Combat.msg(p, d.combat ? "combat_on" : "combat_off");
    }

    private static void setHotbar(ServerPlayer p, String arg) {
        int bar = arg.indexOf('|');
        if (bar < 0) return;
        int slot;
        try {
            slot = Integer.parseInt(arg.substring(0, bar));
        } catch (NumberFormatException e) {
            return;
        }
        String id = arg.substring(bar + 1);
        JojoData d = p.getData(ModAttachments.JOJO);
        if (!id.isEmpty()) {
            AbilityList.Entry e = AbilityList.find(AbilityList.all(Sync.snapshot(p)), id);
            if (e == null || !e.unlocked()) return;
        }
        Hotbar.set(d, slot, id);
    }

    private static void toggleVampire(ServerPlayer p) {
        JojoData d = p.getData(ModAttachments.JOJO);
        if (d.vampire) {
            d.vampire = false;
            Combat.msg(p, "vampire_off");
            return;
        }
        if (!p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.STONE_MASK.get())) {
            Combat.msg(p, "need_mask");
            return;
        }
        ItemStack maskStack = p.getItemBySlot(EquipmentSlot.HEAD);
        if (!p.isCreative() && com.jojomod.item.BloodItems.state(maskStack) != com.jojomod.item.BloodItems.BLOOD) {
            Combat.msg(p, "need_blood_mask");
            return;
        }
        // o sangue da mascara e consumido na transformacao (a mascara volta ao normal, ou Aja se ja tiver a pedra)
        com.jojomod.item.BloodItems.setState(maskStack, d.aja ? com.jojomod.item.BloodItems.AJA : com.jojomod.item.BloodItems.NORMAL);
        if (p.getHealth() > 5.0F) p.hurt(p.damageSources().generic(), 4.0F);
        d.vampire = true;
        d.blood = 20;
        for (VampireTree.Node n : VampireTree.NODES) if (n.start()) Hotbar.add(d, "vampire." + n.id());
        ServerLevel lvl = (ServerLevel) p.level();
        lvl.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
        lvl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1.5, p.getZ(), 15, 0.3, 0.3, 0.3, 0.1);
        lvl.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.8F, 0.6F);
        Combat.chat(p, "vampire_on");
        Awards.grant(p, "phantom_blood");
    }

    private static void useAbility(ServerPlayer p, String id) {
        JojoData d = p.getData(ModAttachments.JOJO);
        List<AbilityList.Entry> list = AbilityList.all(Sync.snapshot(p));
        AbilityList.Entry entry = AbilityList.find(list, id);
        if (entry == null) {
            Combat.msg(p, "ability_unavailable");
            return;
        }
        if (!entry.unlocked()) {
            Combat.msg(p, "ability_locked");
            return;
        }
        if (id.startsWith("hamon.")) {
            HamonAbilities.run(p, id.substring(6));
        } else if (id.startsWith("vampire.")) {
            VampireAbilities.run(p, id.substring(8));
        } else {
            if (!d.standActive) {
                Combat.msg(p, "stand_not_summoned");
                return;
            }
            int dot = id.indexOf('.');
            StandAbilities.run(p, id.substring(0, dot), id.substring(dot + 1));
        }
    }
}
