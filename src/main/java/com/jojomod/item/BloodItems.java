package com.jojomod.item;

import com.jojomod.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;

/** Estados de sangue da Faca Vampirica e da Mascara de Pedra (guardados em custom_model_data: 0 normal, 1 sangue, 2 Aja na mascara). */
public final class BloodItems {
    public static final int NORMAL = 0;
    public static final int BLOOD = 1;
    public static final int AJA = 2;

    private BloodItems() {}

    public static int state(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.DEFAULT).value();
    }

    public static void setState(ItemStack s, int v) {
        if (v == NORMAL) s.remove(DataComponents.CUSTOM_MODEL_DATA);
        else s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(v));
    }

    public static boolean isMask(ItemStack s) {
        return s.is(ModItems.STONE_MASK.get());
    }

    /** O frasco vazio e a garrafa de vidro vanilla na mao esquerda. */
    public static boolean hasEmptyVial(ServerPlayer p) {
        return p.getOffhandItem().is(Items.GLASS_BOTTLE);
    }

    /** Troca 1 garrafa vazia da mao esquerda por um Frasco de Sangue. */
    public static boolean fillVial(ServerPlayer p) {
        if (!hasEmptyVial(p)) return false;
        ItemStack off = p.getOffhandItem();
        off.shrink(1);
        ItemStack full = new ItemStack(ModItems.BLOOD_VIAL.get());
        if (off.isEmpty()) p.setItemInHand(InteractionHand.OFF_HAND, full);
        else if (!p.getInventory().add(full)) p.drop(full, false);
        return true;
    }
}
