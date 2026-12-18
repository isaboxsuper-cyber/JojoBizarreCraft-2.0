package com.jojomod;

import com.jojomod.network.SyncPayload;
import java.util.ArrayList;
import java.util.List;

/** Todas as habilidades que o jogador possui (Stand, Hamon, Vampiro). */
public final class AbilityList {
    public record Entry(String id, boolean unlocked, String kind) {}

    public static final String[] HAMON = {"overdrive", "zoom_punch", "turquoise", "sendo_kick", "water_walk"};
    public static final String[] VAMPIRE = VampireTree.ids().toArray(new String[0]);

    private AbilityList() {}

    public static boolean isStandAbility(String id) {
        return !id.startsWith("hamon.") && !id.startsWith("vampire.");
    }

    public static List<Entry> all(SyncPayload s) {
        List<Entry> out = new ArrayList<>();
        if (Stands.exists(s.stand())) {
            for (String slot : Stands.activeSlots(s.stand())) {
                out.add(new Entry(s.stand() + "." + slot, Stands.unlocked(s.stand(), slot, s.unlocks()),
                        slot.startsWith("c") ? "combat" : "qol"));
            }
        }
        if (s.vampire()) {
            for (String v : VAMPIRE) out.add(new Entry("vampire." + v, VampireTree.unlocked(s.vampUnlocks(), v), "vampire"));
        } else if (s.hamon()) {
            for (int i = 0; i < HAMON.length; i++) {
                out.add(new Entry("hamon." + HAMON[i], s.hamonStage() > i, "hamon"));
            }
        }
        return out;
    }

    public static Entry find(List<Entry> list, String id) {
        for (Entry e : list) if (e.id().equals(id)) return e;
        return null;
    }
}
