package com.jojomod.util;

import com.jojomod.ModAttachments;
import com.jojomod.StandManager;
import com.jojomod.Stands;
import com.jojomod.data.JojoData;
import com.jojomod.entity.StandEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Batalha de Stands + dano compartilhado: o Stand de quem apanha intercepta o golpe. */
public final class StandClash {
    private StandClash() {}

    /** Retorna o dano que realmente chega ao jogador defensor. */
    public static float filter(ServerPlayer att, ServerPlayer def, float dmg) {
        JojoData ad = att.getData(ModAttachments.JOJO);
        JojoData dd = def.getData(ModAttachments.JOJO);
        if (!ad.standActive || !dd.standActive || !Stands.exists(dd.stand)) return dmg;
        ServerLevel lvl = (ServerLevel) def.level();
        Vec3 mid = att.position().add(def.position()).scale(0.5).add(0, 1.2, 0);

        // os dois Stands estao socando: os golpes se anulam
        if (StandManager.isAttacking(def)) {
            lvl.sendParticles(ParticleTypes.FLASH, mid.x, mid.y, mid.z, 1, 0, 0, 0, 0);
            lvl.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 10, 0.4, 0.4, 0.4, 0.3);
            lvl.playSound(null, def.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4F, 1.6F);
            return 0.0F;
        }
        // em modo de combate: o Stand defende e o usuario sente so parte do dano
        if (dd.combat && lvl.random.nextFloat() < 0.55F + 0.04F * dd.stat(3)) {
            StandManager.play(def, StandEntity.ACT_BLOCK, 8);
            lvl.sendParticles(ParticleTypes.CRIT, mid.x, mid.y, mid.z, 12, 0.3, 0.3, 0.3, 0.2);
            lvl.playSound(null, def.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 1.2F);
            return dmg * 0.35F;
        }
        return dmg * 0.8F; // dano compartilhado
    }
}
