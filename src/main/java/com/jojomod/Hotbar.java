package com.jojomod;

import com.jojomod.data.JojoData;

/** Hotbar de habilidades do modo de combate (9 slots). */
public final class Hotbar {
    public static final int SIZE = 9;

    private Hotbar() {}

    private static void normalize(JojoData d) {
        while (d.hotbar.size() < SIZE) d.hotbar.add("");
    }

    /** Coloca a habilidade no primeiro slot livre (se ainda nao estiver na hotbar). */
    public static void add(JojoData d, String id) {
        normalize(d);
        if (d.hotbar.contains(id)) return;
        for (int i = 0; i < SIZE; i++) {
            if (d.hotbar.get(i).isEmpty()) {
                d.hotbar.set(i, id);
                return;
            }
        }
    }

    public static void set(JojoData d, int slot, String id) {
        normalize(d);
        if (slot < 0 || slot >= SIZE) return;
        if (!id.isEmpty()) {
            for (int i = 0; i < SIZE; i++) if (d.hotbar.get(i).equals(id)) d.hotbar.set(i, "");
        }
        d.hotbar.set(slot, id);
    }

    /** Remove da hotbar todas as habilidades de Stand. */
    public static void removeStand(JojoData d) {
        normalize(d);
        for (int i = 0; i < SIZE; i++) {
            String id = d.hotbar.get(i);
            if (!id.isEmpty() && !id.startsWith("hamon.") && !id.startsWith("vampire.")) d.hotbar.set(i, "");
        }
    }
}
