package com.jojomod.client;

import com.jojomod.Quests;
import com.jojomod.Stands;
import com.jojomod.VampireTree;
import com.jojomod.network.ActionPayload;
import com.jojomod.network.ClientState;
import com.jojomod.network.SyncPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela de status (J): aba Info + aba Arvore de habilidades do Stand. Layout espacado e grande. */
public class JojoStatusScreen extends Screen {
    private int tab = 0;
    private int left, top, W, H;

    private record Node(String id, String slot, String nameKey, String descKey, int x, int y, int w, int h) {}

    public JojoStatusScreen() {
        super(Component.translatable("gui.jojomod.title"));
    }

    @Override
    protected void init() {
        W = Math.min(width - 30, 580);
        H = Math.min(height - 60, 340);
        left = (width - W) / 2;
        top = (height - H) / 2 + 8;
        addRenderableWidget(Button.builder(Component.translatable("gui.jojomod.tab_info"), b -> tab = 0)
                .bounds(left, top - 26, 110, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.jojomod.tab_tree"), b -> tab = 1)
                .bounds(left + 116, top - 26, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.jojomod.tab_vampire"), b -> tab = 2)
                .bounds(left + 272, top - 26, 150, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (ClientModBus.STATUS.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF000000);
        g.fill(left, top, left + W, top + H, 0xF0121220);
        if (tab == 0) renderInfo(g);
        else if (tab == 1) renderTree(g, mx, my);
        else renderVampireTree(g, mx, my);
    }

    // ---------- util de texto ----------
    /** Escreve texto quebrando linha na largura dada; devolve o proximo y. */
    private int text(GuiGraphics g, Component c, int x, int y, int width, int color) {
        List<FormattedCharSequence> lines = font.split(c, width);
        for (FormattedCharSequence l : lines) {
            g.drawString(font, l, x, y, color, false);
            y += 12;
        }
        return y + 2;
    }

    private int header(GuiGraphics g, String key, int x, int y, int width) {
        g.drawString(font, Component.translatable(key), x, y, 0xFFD700, false);
        g.fill(x, y + 11, x + width, y + 12, 0x66FFD700);
        return y + 18;
    }

    // =================== ABA INFO ===================
    private void renderInfo(GuiGraphics g) {
        SyncPayload s = ClientState.sync;
        int pad = 18;
        int colW = (int) ((W - pad * 2) * 0.30);
        int x1 = left + pad;
        int x2 = x1 + colW + 18;
        int y;

        // ---- coluna 1: Stand ----
        y = top + 14;
        y = header(g, "gui.jojomod.section_stand", x1, y, colW);
        if (s.stand().isEmpty()) {
            y = text(g, Component.translatable("gui.jojomod.no_stand"), x1, y, colW, 0x999999);
        } else {
            int level = 1 + Integer.bitCount(s.unlocks());
            for (int v : s.stats()) level += v;
            y = text(g, Component.translatable("stand.jojomod." + s.stand()), x1, y, colW, 0xFFFFFF);
            y = text(g, Component.translatable("gui.jojomod.level", level), x1, y, colW, 0xCCCCCC);
            y = text(g, Component.translatable("gui.jojomod.xp", s.xp()), x1, y, colW, 0x55FF55);
            y = text(g, Component.translatable(s.standActive() ? "gui.jojomod.stand_out" : "gui.jojomod.stand_in"), x1, y, colW, 0xAAAAAA);
            y += 6;
            y = header(g, "gui.jojomod.passives", x1, y, colW);
            y = text(g, Component.translatable("ability.jojomod." + s.stand() + ".p1"), x1 + 4, y, colW - 4, 0xDDDDDD);
            if (Stands.unlocked(s.stand(), "p2", s.unlocks())) {
                y = text(g, Component.translatable("ability.jojomod." + s.stand() + ".p2"), x1 + 4, y, colW - 4, 0xDDDDDD);
            } else {
                y = text(g, Component.translatable("gui.jojomod.p2_locked"), x1 + 4, y, colW - 4, 0x777777);
            }
            y += 6;
            y = header(g, "gui.jojomod.stat_bonuses", x1, y, colW);
            y = text(g, Component.literal("+" + 8 * s.stats().get(0) + "% " + I18n.get("stat.jojomod.power")
                    + " | -" + 6 * s.stats().get(1) + "% CD"), x1 + 4, y, colW - 4, 0xDDDDDD);
            y = text(g, Component.literal("+" + (0.5 * s.stats().get(2)) + " " + I18n.get("stat.jojomod.range")
                    + " | -" + 2 * s.stats().get(3) + "% dmg"), x1 + 4, y, colW - 4, 0xDDDDDD);
        }

        // ---- coluna 2: Hamon + Vampiro ----
        y = top + 14;
        y = header(g, "gui.jojomod.section_hamon", x2, y, colW);
        if (!s.hamon()) {
            y = text(g, Component.translatable("gui.jojomod.hamon_none"), x2, y, colW, 0x999999);
        } else {
            y = text(g, Component.translatable("gui.jojomod.hamon_stage", Math.min(s.hamonStage(), Quests.QUESTS.length), Quests.QUESTS.length), x2, y, colW, 0xFFFFFF);
            y = text(g, Component.translatable("gui.jojomod.hamon_energy", s.energy()), x2, y, colW, 0xFFDD55);
            y = text(g, Component.translatable("gui.jojomod.hamon_buff"), x2, y, colW, 0xDDDDDD);
        }
        y += 8;
        y = header(g, "gui.jojomod.section_vampire", x2, y, colW);
        if (!s.vampire()) {
            y = text(g, Component.translatable(s.maskOn() ? "gui.jojomod.vampire_ready" : "gui.jojomod.vampire_none"), x2, y, colW, 0x999999);
        } else {
            y = text(g, Component.translatable("gui.jojomod.blood", s.blood()), x2, y, colW, 0xFF5555);
            y = text(g, Component.translatable("gui.jojomod.vampire_buff"), x2, y, colW, 0xDDDDDD);
            y = text(g, Component.translatable(s.aja() ? "gui.jojomod.aja_yes" : "gui.jojomod.aja_no"), x2, y, colW, s.aja() ? 0xFF8844 : 0xAAAAAA);
            if (s.sunscreenSec() > 0) y = text(g, Component.translatable("gui.jojomod.sunscreen", s.sunscreenSec()), x2, y, colW, 0xFFFF55);
        }
        y += 8;
        y = header(g, "gui.jojomod.section_combat_mode", x2, y, colW);
        text(g, Component.translatable("gui.jojomod.combat_help"), x2, y, colW, 0xAAAAAA);

        // ---- hexagono ----
        if (!s.stand().isEmpty()) {
            int r = Math.min(58, H / 6);
            drawHexagon(g, left + W - r - 70, top + H / 2, r, s);
        }
    }

    private void drawHexagon(GuiGraphics g, int cx, int cy, int radius, SyncPayload s) {
        double[] px = new double[6], py = new double[6], sx = new double[6], sy = new double[6];
        for (int i = 0; i < 6; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 3;
            px[i] = cx + Math.cos(a) * radius;
            py[i] = cy + Math.sin(a) * radius;
            double f = Math.max(0.08, s.stats().get(i) / (double) Stands.MAX_STAT);
            sx[i] = cx + Math.cos(a) * radius * f;
            sy[i] = cy + Math.sin(a) * radius * f;
        }
        for (int y = cy - radius; y <= cy + radius; y++) {
            List<Double> xs = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                int j = (i + 1) % 6;
                double y1 = sy[i], y2 = sy[j];
                if ((y1 <= y && y2 > y) || (y2 <= y && y1 > y)) xs.add(sx[i] + (y - y1) / (y2 - y1) * (sx[j] - sx[i]));
            }
            xs.sort(Double::compare);
            for (int k = 0; k + 1 < xs.size(); k += 2) {
                g.fill((int) Math.round(xs.get(k)), y, (int) Math.round(xs.get(k + 1)), y + 1, 0xAA8E44AD);
            }
        }
        for (int ring = 1; ring <= Stands.MAX_STAT; ring++) {
            double f = ring / (double) Stands.MAX_STAT;
            for (int i = 0; i < 6; i++) {
                int j = (i + 1) % 6;
                drawLine(g, cx + (px[i] - cx) * f, cy + (py[i] - cy) * f, cx + (px[j] - cx) * f, cy + (py[j] - cy) * f,
                        ring == Stands.MAX_STAT ? 0xFFFFFFFF : 0x44FFFFFF);
            }
        }
        for (int i = 0; i < 6; i++) {
            drawLine(g, cx, cy, px[i], py[i], 0x66FFFFFF);
            Component name = Component.translatable("stat.jojomod." + Stands.STAT_KEYS[i]);
            int tw = font.width(name);
            double lx = cx + (px[i] - cx) * 1.3;
            double ly = cy + (py[i] - cy) * 1.28;
            g.drawString(font, name, (int) lx - tw / 2, (int) ly - 8, 0xFFFFFF, false);
            String lv = "Lv " + s.stats().get(i);
            g.drawString(font, lv, (int) lx - font.width(lv) / 2, (int) ly + 2, 0xFFD700, false);
        }
    }

    private void drawLine(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps <= 0) return;
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x1 + (x2 - x1) * i / steps);
            int y = (int) Math.round(y1 + (y2 - y1) * i / steps);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    // =================== ABA ARVORE ===================
    private List<Node> buildNodes(SyncPayload s) {
        List<Node> nodes = new ArrayList<>();
        String st = s.stand();
        int gap = 8;
        int nw = Math.min(92, (W - 40 - 5 * gap) / 6);
        int nh = 54;
        int x0 = left + 20;
        int rowCombat = top + 44;
        int rowOther = top + 44 + nh + 36;
        int rowStats = top + 44 + 2 * (nh + 36);

        int c = 0, o = 0;
        for (String slot : Stands.slots(st)) {
            if (slot.startsWith("c")) {
                nodes.add(slotNode(st, slot, x0 + c * (nw + gap), rowCombat, nw, nh));
                c++;
            } else {
                nodes.add(slotNode(st, slot, x0 + o * (nw + gap), rowOther, nw, nh));
                o++;
            }
        }
        int sw = Math.min(80, (W - 40 - 5 * gap) / 6);
        for (int i = 0; i < 6; i++) {
            nodes.add(new Node("s" + i, "stat" + i, "stat.jojomod." + Stands.STAT_KEYS[i],
                    "stat.jojomod." + Stands.STAT_KEYS[i] + ".desc", x0 + i * (sw + gap), rowStats, sw, 46));
        }
        return nodes;
    }

    private Node slotNode(String stand, String slot, int x, int y, int w, int h) {
        int b = Stands.bit(stand, slot);
        String id = b < 0 ? "free" : "u" + b;
        return new Node(id, slot, "ability.jojomod." + stand + "." + slot, "ability.jojomod." + stand + "." + slot + ".desc", x, y, w, h);
    }

    private boolean isUnlocked(SyncPayload s, Node n) {
        if (n.slot().startsWith("stat")) return false;
        return Stands.unlocked(s.stand(), n.slot(), s.unlocks());
    }

    private int costOf(SyncPayload s, Node n) {
        if (n.slot().startsWith("stat")) {
            int lvl = s.stats().get(Integer.parseInt(n.slot().substring(4)));
            return lvl >= Stands.MAX_STAT ? -1 : Stands.statCost(lvl);
        }
        return Stands.unlockCost(s.stand(), n.slot());
    }

    private void renderTree(GuiGraphics g, int mx, int my) {
        SyncPayload s = ClientState.sync;
        if (s.stand().isEmpty()) {
            g.drawCenteredString(font, Component.translatable("gui.jojomod.no_stand"), left + W / 2, top + H / 2, 0x999999);
            return;
        }
        g.drawString(font, Component.translatable("gui.jojomod.xp", s.xp()), left + 20, top + 10, 0x55FF55, false);
        g.drawString(font, Component.translatable("gui.jojomod.tree_help"), left + 150, top + 10, 0x888888, false);
        g.drawString(font, Component.translatable("gui.jojomod.section_combat"), left + 20, top + 30, 0xFFAA00, false);
        g.drawString(font, Component.translatable("gui.jojomod.section_qol_passive"), left + 20, top + 44 + 54 + 20, 0xFFAA00, false);
        g.drawString(font, Component.translatable("gui.jojomod.section_stats"), left + 20, top + 44 + 2 * 90 - 16, 0xFFAA00, false);

        Node hover = null;
        for (Node n : buildNodes(s)) {
            boolean stat = n.slot().startsWith("stat");
            boolean unlocked = isUnlocked(s, n);
            boolean free = n.id().equals("free");
            int cost = costOf(s, n);
            boolean afford = cost >= 0 && s.xp() >= cost;
            int color;
            if (stat) color = cost < 0 ? 0xFF27AE60 : afford ? 0xFFF1C40F : 0xFF555555;
            else if (unlocked || free) color = 0xFF27AE60;
            else color = afford ? 0xFFF1C40F : 0xFF555555;

            g.fill(n.x() - 1, n.y() - 1, n.x() + n.w() + 1, n.y() + n.h() + 1, color);
            g.fill(n.x(), n.y(), n.x() + n.w(), n.y() + n.h(), 0xFF1B1B26);
            List<FormattedCharSequence> lines = font.split(Component.translatable(n.nameKey()), n.w() - 8);
            for (int i = 0; i < Math.min(2, lines.size()); i++) g.drawString(font, lines.get(i), n.x() + 4, n.y() + 4 + i * 11, 0xFFFFFF, false);
            String sub;
            if (stat) sub = cost < 0 ? "MAX" : "Lv" + s.stats().get(Integer.parseInt(n.slot().substring(4))) + " | " + cost;
            else if (unlocked || free) sub = "OK";
            else sub = cost + " XP";
            g.drawString(font, sub, n.x() + 4, n.y() + n.h() - 13, afford || unlocked || free ? 0xAAFFAA : 0xFF8888, false);
            if (mx >= n.x() && mx < n.x() + n.w() && my >= n.y() && my < n.y() + n.h()) hover = n;
        }
        if (hover != null) {
            g.fill(left + 10, top + H - 40, left + W - 10, top + H - 6, 0xFF0A0A12);
            g.drawString(font, Component.translatable(hover.nameKey()), left + 16, top + H - 36, 0xFFD700, false);
            int yy = top + H - 24;
            for (FormattedCharSequence l : font.split(Component.translatable(hover.descKey()), W - 32)) {
                g.drawString(font, l, left + 16, yy, 0xDDDDDD, false);
                yy += 10;
                if (yy > top + H - 8) break;
            }
        }
    }

    // =================== ABA ARVORE DO VAMPIRO ===================
    private static final int V_COLS = 4;

    private int[] vampBox(int i) {
        int gap = 10;
        int nw = (W - 40 - (V_COLS - 1) * gap) / V_COLS;
        int nh = 52;
        int col = i % V_COLS, row = i / V_COLS;
        return new int[] {left + 20 + col * (nw + gap), top + 40 + row * (nh + 14), nw, nh};
    }

    private void renderVampireTree(GuiGraphics g, int mx, int my) {
        SyncPayload s = ClientState.sync;
        if (!s.vampire()) {
            g.drawCenteredString(font, Component.translatable("gui.jojomod.vampire_tree_locked"), left + W / 2, top + H / 2, 0x999999);
            return;
        }
        g.drawString(font, Component.translatable("gui.jojomod.vxp", s.vampXp()), left + 20, top + 10, 0xFF5555, false);
        g.drawString(font, Component.translatable("gui.jojomod.tree_help"), left + 170, top + 10, 0x888888, false);

        int hover = -1;
        for (int i = 0; i < VampireTree.NODES.size(); i++) {
            VampireTree.Node n = VampireTree.NODES.get(i);
            int[] b = vampBox(i);
            boolean unlocked = VampireTree.unlocked(s.vampUnlocks(), n.id());
            boolean prereqOk = n.prereq() == null || VampireTree.unlocked(s.vampUnlocks(), n.prereq());
            boolean afford = prereqOk && s.vampXp() >= n.cost();
            int color = unlocked ? 0xFF27AE60 : afford ? 0xFFF1C40F : 0xFF555555;
            g.fill(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1] + b[3] + 1, color);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0xFF1B1B26);
            List<FormattedCharSequence> lines = font.split(Component.translatable("ability.jojomod.vampire." + n.id()), b[2] - 8);
            for (int k = 0; k < Math.min(2, lines.size()); k++) g.drawString(font, lines.get(k), b[0] + 4, b[1] + 4 + k * 11, 0xFFFFFF, false);
            String sub = unlocked ? (n.start() ? "INICIAL" : n.passive() ? "PASSIVA" : "OK") : n.cost() + " XP";
            g.drawString(font, sub, b[0] + 4, b[1] + b[3] - 13, afford || unlocked ? 0xAAFFAA : 0xFF8888, false);
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) hover = i;
        }
        if (hover >= 0) {
            VampireTree.Node n = VampireTree.NODES.get(hover);
            g.fill(left + 10, top + H - 40, left + W - 10, top + H - 6, 0xFF0A0A12);
            g.drawString(font, Component.translatable("ability.jojomod.vampire." + n.id()), left + 16, top + H - 36, 0xFFD700, false);
            int yy = top + H - 24;
            for (FormattedCharSequence l : font.split(Component.translatable("ability.jojomod.vampire." + n.id() + ".desc"), W - 32)) {
                g.drawString(font, l, left + 16, yy, 0xDDDDDD, false);
                yy += 10;
                if (yy > top + H - 8) break;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == 2 && button == 0 && ClientState.sync.vampire()) {
            for (int i = 0; i < VampireTree.NODES.size(); i++) {
                int[] b = vampBox(i);
                if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
                    PacketDistributor.sendToServer(new ActionPayload(6, "v" + i));
                    return true;
                }
            }
        }
        if (tab == 1 && button == 0 && !ClientState.sync.stand().isEmpty()) {
            for (Node n : buildNodes(ClientState.sync)) {
                if (mx >= n.x() && mx < n.x() + n.w() && my >= n.y() && my < n.y() + n.h()) {
                    if (!n.id().equals("free")) PacketDistributor.sendToServer(new ActionPayload(3, n.id()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
