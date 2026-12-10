package com.jojomod;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Sons dos Stands e habilidades (arquivos enviados pelo usuario). */
public final class StandSounds {
    private StandSounds() {}

    public static void play(ServerPlayer p, Supplier<SoundEvent> s, float vol) {
        p.level().playSound(null, p.blockPosition(), s.get(), SoundSource.PLAYERS, vol, 1.0F);
    }

    public static void summon(ServerPlayer p, String stand) {
        switch (stand) {
            case "star_platinum" -> play(p, ModSounds.STAR_PLATINUM_SUMMON, 1.2F);
            case "the_world" -> play(p, ModSounds.THE_WORLD_SUMMON, 1.2F);
            case "crazy_diamond" -> play(p, ModSounds.CRAZY_DIAMOND_SUMMON, 1.2F);
            case "killer_queen" -> play(p, ModSounds.KILLER_QUEEN_SUMMON, 1.2F);
            case "gold_experience" -> play(p, ModSounds.GOLD_EXPERIENCE_SUMMON, 1.2F);
            case "magicians_red" -> play(p, ModSounds.MAGICIANS_RED_SUMMON, 1.2F);
            default -> { }
        }
    }

    /** Chamado quando uma habilidade de Stand e ativada com sucesso. */
    public static void onAbility(ServerPlayer p, String key) {
        switch (key) {
            case "star_platinum.c1" -> play(p, ModSounds.STAR_PLATINUM_BARRAGE, 1.3F);
            case "star_platinum.c6" -> play(p, ModSounds.STAR_PLATINUM_TIME_STOP, 1.5F);
            case "the_world.c6" -> play(p, ModSounds.THE_WORLD_TIME_STOP, 1.5F);
            case "the_world.q2" -> play(p, ModSounds.TIME_SKIP, 1.2F);
            case "crazy_diamond.c1" -> play(p, ModSounds.CRAZY_DIAMOND_BARRAGE, 1.3F);
            case "killer_queen.c2" -> play(p, ModSounds.KILLER_QUEEN_BARRAGE, 1.3F);
            case "gold_experience.c1" -> play(p, ModSounds.GOLD_EXPERIENCE_BARRAGE, 1.3F);
            case "magicians_red.c1", "magicians_red.c3", "magicians_red.c4", "magicians_red.c5" ->
                    play(p, ModSounds.MAGICIANS_RED_ATTACK, 1.2F);
            default -> {
                if (key.startsWith("gold_experience.")) play(p, ModSounds.GOLD_EXPERIENCE_ABILITY, 1.0F);
            }
        }
    }

    public static void hamon(ServerPlayer p) {
        play(p, ModSounds.HAMON_ABILITY, 1.0F);
    }
}
