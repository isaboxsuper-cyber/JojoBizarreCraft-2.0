package com.jojomod.item;

import com.jojomod.ModAttachments;
import com.jojomod.data.JojoData;
import com.jojomod.util.Combat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Frasco de Sangue: o vampiro bebe e recupera 10 de sangue; o frasco volta como garrafa vazia. */
public class BloodVialItem extends Item {
    public static final int BLOOD_AMOUNT = 10;

    public BloodVialItem(Properties props) {
        super(props);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) {
            // cliente: so inicia a animacao se o estado local permitir; o servidor decide de verdade
            return InteractionResultHolder.pass(stack);
        }
        JojoData d = sp.getData(ModAttachments.JOJO);
        if (!d.vampire) {
            Combat.msg(sp, "vial_not_vampire");
            return InteractionResultHolder.fail(stack);
        }
        if (d.blood >= 20) {
            Combat.msg(sp, "blood_full");
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            JojoData d = sp.getData(ModAttachments.JOJO);
            if (d.vampire) {
                Combat.addBlood(sp, BLOOD_AMOUNT);
                level.playSound(null, sp.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 0.7F);
                Combat.msg(sp, "blood_gain", BLOOD_AMOUNT);
            }
            if (!sp.isCreative()) {
                stack.shrink(1);
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (stack.isEmpty()) return bottle;
                if (!sp.getInventory().add(bottle)) sp.drop(bottle, false);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.jojomod.blood_vial.tooltip").withStyle(ChatFormatting.RED));
    }
}
