package com.jojomod.item;

import com.jojomod.util.Combat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

/**
 * Faca Vampirica: ao matar um jogador ou mob ela fica ensanguentada.
 * Botao direito com a faca ensanguentada: enche o frasco (garrafa de vidro na mao esquerda)
 * ou, se a Mascara de Pedra estiver na cabeca, passa o sangue para a mascara.
 */
public class VampireKnifeItem extends SwordItem {
    public VampireKnifeItem(Properties props) {
        super(Tiers.IRON, props.attributes(SwordItem.createAttributes(Tiers.IRON, 2, -2.2F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (BloodItems.state(stack) != BloodItems.BLOOD) return InteractionResultHolder.pass(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.pass(stack);

        // 1) frasco vazio na mao esquerda
        if (hand == InteractionHand.MAIN_HAND && BloodItems.fillVial(sp)) {
            BloodItems.setState(stack, BloodItems.NORMAL);
            level.playSound(null, sp.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 0.8F);
            Combat.msg(sp, "vial_filled");
            return InteractionResultHolder.consume(stack);
        }
        // 2) mascara na cabeca
        ItemStack head = sp.getItemBySlot(EquipmentSlot.HEAD);
        if (BloodItems.isMask(head)) {
            int ms = BloodItems.state(head);
            if (ms == BloodItems.BLOOD) {
                Combat.msg(sp, "mask_already_bloody");
                return InteractionResultHolder.fail(stack);
            }
            BloodItems.setState(head, BloodItems.BLOOD);
            BloodItems.setState(stack, BloodItems.NORMAL);
            level.playSound(null, sp.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 1.0F, 0.6F);
            Combat.msg(sp, "mask_blooded");
            return InteractionResultHolder.consume(stack);
        }
        Combat.msg(sp, "knife_need_mask_or_vial");
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.jojomod.vampire_knife.tooltip").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("item.jojomod.vampire_knife.tooltip2").withStyle(ChatFormatting.GRAY));
        if (BloodItems.state(stack) == BloodItems.BLOOD) {
            tooltip.add(Component.translatable("item.jojomod.vampire_knife.bloody").withStyle(ChatFormatting.RED));
        }
    }
}
