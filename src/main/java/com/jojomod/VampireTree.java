package com.jojomod;

import com.jojomod.data.JojoData;
import com.jojomod.util.Combat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Arvore de habilidades do vampiro: XP proprio (ganho matando), desbloqueio por bitmask. */
public final class VampireTree {
    /** id da habilidade, custo em XP, pre-requisito (ou null), se ja vem desbloqueada ao virar vampiro. */
    public record Node(String id, int cost, String prereq, boolean start, boolean passive) {
        Node(String id, int cost, String prereq, boolean start) {
            this(id, cost, prereq, start, false);
        }
    }

    /** A ordem define o bit salvo no jogador: so acrescente no FIM, nunca reordene. */
    public static final List<Node> NODES = List.of(
            new Node("drain", 0, null, true),
            new Node("eyes", 0, null, true),
            new Node("freeze", 0, null, true),
            new Node("flesh_bud", 30, null, false),
            new Node("spray", 20, null, false),
            new Node("regen", 40, null, false),
            new Node("fingers", 60, null, false),
            new Node("survive", 100, null, false, true),
            new Node("mind", 80, "flesh_bud", false),
            new Node("mist", 60, null, false),
            new Node("blade", 80, null, false),
            new Node("zombify", 120, "flesh_bud", false));

    private VampireTree() {}

    /** Habilidades ativas (as passivas nao vao para a hotbar). */
    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Node n : NODES) if (!n.passive()) out.add(n.id());
        return out;
    }

    public static int bit(String id) {
        for (int i = 0; i < NODES.size(); i++) if (NODES.get(i).id().equals(id)) return i;
        return -1;
    }

    public static boolean unlocked(int mask, String id) {
        int b = bit(id);
        if (b < 0) return false;
        return NODES.get(b).start() || (mask & (1 << b)) != 0;
    }

    public static int allMask() {
        return (1 << NODES.size()) - 1;
    }

    /** XP ganho ao matar: jogador 15, chefe 50, mob forte 3, mob hostil comum 1, animais 0. */
    public static int xpFor(LivingEntity victim) {
        if (victim instanceof Player) return 15;
        if (!(victim instanceof Enemy)) return 0;
        float hp = victim.getMaxHealth();
        if (hp >= 100.0F) return 50;
        if (hp >= 20.0F) return 3;
        return 1;
    }

    public static void addXp(ServerPlayer p, int amount) {
        JojoData d = p.getData(ModAttachments.JOJO);
        if (!d.vampire || amount <= 0) return;
        d.vampXp += amount;
    }

    /** node = "v" + indice. */
    public static void buy(ServerPlayer p, String node) {
        JojoData d = p.getData(ModAttachments.JOJO);
        if (!d.vampire || node == null || node.length() < 2 || node.charAt(0) != 'v') return;
        int idx;
        try {
            idx = Integer.parseInt(node.substring(1));
        } catch (NumberFormatException e) {
            return;
        }
        if (idx < 0 || idx >= NODES.size()) return;
        Node n = NODES.get(idx);
        if (unlocked(d.vampUnlocks, n.id())) {
            Combat.msg(p, "already_unlocked");
            return;
        }
        if (n.prereq() != null && !unlocked(d.vampUnlocks, n.prereq())) {
            Combat.msg(p, "need_previous_vampire", Component.translatable("ability.jojomod.vampire." + n.prereq()));
            return;
        }
        if (d.vampXp < n.cost()) {
            Combat.msg(p, "not_enough_vxp", n.cost());
            return;
        }
        d.vampXp -= n.cost();
        d.vampUnlocks |= (1 << idx);
        if (!n.passive()) Hotbar.add(d, "vampire." + n.id());
        Combat.msg(p, "unlocked", Component.translatable("ability.jojomod.vampire." + n.id()));
    }
}
