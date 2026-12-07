package com.jojomod;

import com.jojomod.data.JojoData;
import com.jojomod.entity.StandEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Cria, mantem e remove o corpo visivel do Stand de cada jogador. */
public final class StandManager {
    private static final Map<UUID, StandEntity> ACTIVE = new HashMap<>();
    /** Stands que ja possuem modelo 3D (os outros continuam so com particulas). */
    public static final Set<String> HAS_MODEL = Set.of("star_platinum");

    private StandManager() {}

    public static void tick(ServerPlayer p, JojoData d) {
        StandEntity e = ACTIVE.get(p.getUUID());
        if (e != null && (e.isRemoved() || e.level() != p.level())) {
            if (!e.isRemoved()) e.discard();
            ACTIVE.remove(p.getUUID());
            e = null;
        }

        boolean want = d.standActive && Stands.exists(d.stand) && HAS_MODEL.contains(d.stand)
                && p.isAlive() && !p.isSpectator();

        if (want) {
            if (e != null && !e.standId().equals(d.stand)) {
                e.discard();
                ACTIVE.remove(p.getUUID());
                e = null;
            }
            if (e == null) {
                StandEntity ne = ModEntities.STAND.get().create((ServerLevel) p.level());
                if (ne == null) return;
                ne.setOwner(p.getUUID());
                ne.setStandId(d.stand);
                ne.setPos(p.getX(), p.getY(), p.getZ());
                ne.setPhase(StandEntity.PHASE_APPEAR);
                p.level().addFreshEntity(ne);
                ACTIVE.put(p.getUUID(), ne);
            } else if (e.phase() == StandEntity.PHASE_DISAPPEAR) {
                e.setPhase(StandEntity.PHASE_APPEAR);
            }
        } else if (e != null && e.phase() != StandEntity.PHASE_DISAPPEAR) {
            e.setPhase(StandEntity.PHASE_DISAPPEAR);
        }
    }

    public static void play(ServerPlayer p, int action, int ticks) {
        StandEntity e = ACTIVE.get(p.getUUID());
        if (e != null && !e.isRemoved() && e.phase() != StandEntity.PHASE_DISAPPEAR) e.play(action, ticks);
    }

    /** Escolhe a animacao conforme o slot da habilidade (c1..c5, q1, q2). */
    public static void playForAbility(ServerPlayer p, String abilityKey) {
        String slot = abilityKey.substring(abilityKey.indexOf('.') + 1);
        switch (slot) {
            case "c1" -> play(p, StandEntity.ACT_BARRAGE, 34);
            case "c2" -> play(p, StandEntity.ACT_THRUST, 14);
            case "c3" -> play(p, StandEntity.ACT_SPREAD, 20);
            case "c4" -> play(p, StandEntity.ACT_POSE, 34);
            case "c5" -> play(p, StandEntity.ACT_BARRAGE, 72);
            case "q1" -> play(p, StandEntity.ACT_POSE, 16);
            case "q2" -> play(p, StandEntity.ACT_GRAB, 14);
            default -> { }
        }
    }

    public static void remove(ServerPlayer p) {
        StandEntity e = ACTIVE.remove(p.getUUID());
        if (e != null && !e.isRemoved()) e.discard();
    }

    public static void clear() {
        for (StandEntity e : ACTIVE.values()) if (!e.isRemoved()) e.discard();
        ACTIVE.clear();
    }
}
