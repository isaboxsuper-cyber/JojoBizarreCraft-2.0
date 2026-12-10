package com.jojomod.client;

import com.jojomod.AbilityList;
import com.jojomod.network.ActionPayload;
import com.jojomod.network.ClientState;
import com.jojomod.network.SyncPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Em modo de combate, J abre esta tela: arraste as habilidades para a hotbar (teclas 1-9). */
public class AbilityLoadoutScreen extends Screen {
    private int left, top, W, H;
    private String dragId = null;
    private int dragFrom = -1;

    private record Card(String id, boolean unlocked, String kind, int x, int y, int w, int h) {}

    public AbilityLoadoutScreen() {
        super(Component.translatable("gui.jojomod.loadout_title"));
    }

    @Override
    protected void init() {
        W = Math.min(width - 30, 540);
        H = Math.min(height - 30, 330);
        left = (width - W) / 2;
        top = (height - H) / 2;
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

    private int slotW() { return Math.min(46, (W - 40 - 8 * 6) / 9); }
    private int slotX(int i) { return left + (W - (9 * slotW() + 8 * 6)) / 2 + i * (slotW() + 6); }
    private int slotY() { return top + H - slotW() - 40; }

    private List<Card> cards(SyncPayload s) {
        List<Card> out = new ArrayList<>();
        int cw = 118, ch = 26, gap = 6;
        int cols = Math.max(1, (W - 32) / (cw + gap));
        int i = 0;
        for (AbilityList.Entry e : AbilityList.all(s)) {
            int cx = left + 16 + (i % cols) * (cw + gap);
            int cy = top + 56 + (i / cols) * (ch + gap);
            out.add(new Card(e.id(), e.unlocked(), e.kind(), cx, cy, cw, ch));
            i++;
        }
        return out;
    }

    private int kindColor(String kind) {
        return switch (kind) {
            case "combat" -> 0xFF8E44AD;
            case "qol" -> 0xFF27AE60;
            case "hamon" -> 0xFFF1C40F;
            default -> 0xFFC0392B;
        };
    }

    private int slotAt(double mx, double my) {
        int sw = slotW();
        for (int i = 0; i < 9; i++) {
            if (mx >= slotX(i) && mx < slotX(i) + sw && my >= slotY() && my < slotY() + sw) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        SyncPayload s = ClientState.sync;
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, 0xFF000000);
        g.fill(left, top, left + W, top + H, 0xF0121220);
        g.drawCenteredString(font, Component.translatable("gui.jojomod.loadout_title"), left + W / 2, top + 10, 0xFFD700);
        g.drawCenteredString(font, Component.translatable("gui.jojomod.loadout_help"), left + W / 2, top + 24, 0x999999);
        g.drawString(font, Component.translatable("gui.jojomod.all_abilities"), left + 16, top + 42, 0xFFAA00, false);

        List<Card> cs = cards(s);
        if (cs.isEmpty()) {
            g.drawString(font, Component.translatable("gui.jojomod.wheel_empty"), left + 16, top + 60, 0x888888, false);
        }
        for (Card c : cs) {
            int border = c.unlocked() ? kindColor(c.kind()) : 0xFF444444;
            g.fill(c.x() - 1, c.y() - 1, c.x() + c.w() + 1, c.y() + c.h() + 1, border);
            g.fill(c.x(), c.y(), c.x() + c.w(), c.y() + c.h(), 0xFF1B1B26);
            String name = I18n.get("ability.jojomod." + c.id());
            g.drawString(font, font.plainSubstrByWidth(name, c.w() - 8), c.x() + 4, c.y() + 9, c.unlocked() ? 0xFFFFFF : 0x666666, false);
        }

        // hotbar
        g.drawString(font, Component.translatable("gui.jojomod.hotbar"), slotX(0), slotY() - 12, 0xFFAA00, false);
        int sw = slotW();
        List<AbilityList.Entry> all = AbilityList.all(s);
        for (int i = 0; i < 9; i++) {
            int x = slotX(i), y = slotY();
            String id = i < s.hotbar().size() ? s.hotbar().get(i) : "";
            AbilityList.Entry e = id.isEmpty() ? null : AbilityList.find(all, id);
            boolean hover = slotAt(mx, my) == i;
            g.fill(x - 1, y - 1, x + sw + 1, y + sw + 1, hover ? 0xFFFFFFFF : e == null ? 0xFF3A3A3A : kindColor(e.kind()));
            g.fill(x, y, x + sw, y + sw, 0xFF15151F);
            g.drawString(font, String.valueOf(i + 1), x + 3, y + 3, 0xFFFFFF, false);
            if (e != null && !(dragFrom == i && dragId != null)) {
                List<FormattedCharSequence> lines = font.split(Component.translatable("ability.jojomod." + id), sw - 4);
                for (int k = 0; k < Math.min(3, lines.size()); k++) {
                    g.pose().pushPose();
                    g.pose().translate(x + 2, y + 13 + k * 8, 0);
                    g.pose().scale(0.7F, 0.7F, 1F);
                    g.drawString(font, lines.get(k), 0, 0, 0xDDDDDD, false);
                    g.pose().popPose();
                }
            }
        }

        if (dragId != null) {
            String name = I18n.get("ability.jojomod." + dragId);
            int w = font.width(name) + 10;
            g.fill(mx - w / 2, my - 8, mx + w / 2, my + 10, 0xDD000000);
            g.drawCenteredString(font, name, mx, my - 3, 0xFFD700);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        SyncPayload s = ClientState.sync;
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            String id = slot < s.hotbar().size() ? s.hotbar().get(slot) : "";
            if (button == 1) {
                PacketDistributor.sendToServer(new ActionPayload(4, slot + "|"));
                return true;
            }
            if (button == 0 && !id.isEmpty()) {
                dragId = id;
                dragFrom = slot;
                return true;
            }
        }
        if (button == 0) {
            for (Card c : cards(s)) {
                if (c.unlocked() && mx >= c.x() && mx < c.x() + c.w() && my >= c.y() && my < c.y() + c.h()) {
                    dragId = c.id();
                    dragFrom = -1;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragId != null && button == 0) {
            SyncPayload s = ClientState.sync;
            int target = slotAt(mx, my);
            if (target >= 0) {
                String prev = target < s.hotbar().size() ? s.hotbar().get(target) : "";
                PacketDistributor.sendToServer(new ActionPayload(4, target + "|" + dragId));
                if (dragFrom >= 0 && dragFrom != target) {
                    PacketDistributor.sendToServer(new ActionPayload(4, dragFrom + "|" + prev));
                }
            } else if (dragFrom >= 0) {
                PacketDistributor.sendToServer(new ActionPayload(4, dragFrom + "|")); // solta fora = remove
            }
            dragId = null;
            dragFrom = -1;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }
}
