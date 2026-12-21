package com.yourbound.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** Katana de um dos chefes. Tem 2 poderes: R troca o poder, o botao de poder (padrao: botao direito) solta. */
public class KatanaItem extends SwordItem {
    public enum Kind { MUSASHI, OKITA, HARUTA, RENGOKU }

    public final Kind kind;

    public KatanaItem(Kind kind, Item.Properties props) {
        super(Tiers.DIAMOND, 3, -2.2F, props);
        this.kind = kind;
    }

    public String id() {
        return this.kind.name().toLowerCase(Locale.ROOT);
    }

    public static int getPower(ItemStack stack) {
        return stack.hasTag() ? (stack.getTag().getInt("Power") & 1) : 0;
    }

    public static void setPower(ItemStack stack, int power) {
        stack.getOrCreateTag().putInt("Power", power & 1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        int sel = getPower(stack);
        for (int i = 0; i < 2; i++) {
            String key = "power.your_bound." + id() + "." + (i + 1);
            boolean on = i == sel;
            tooltip.add(Component.literal(on ? "> " : "  ").append(Component.translatable(key))
                    .withStyle(on ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            tooltip.add(Component.literal("    ").append(Component.translatable(key + ".desc"))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.your_bound.keys").withStyle(ChatFormatting.BLUE));
    }
}
