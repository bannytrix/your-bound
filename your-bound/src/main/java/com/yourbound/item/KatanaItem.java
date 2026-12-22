package com.yourbound.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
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
    public enum Kind { MUSASHI, OKITA, HARUTA, RENGOKU, GUTS }

    public final Kind kind;

    public KatanaItem(Kind kind, Item.Properties props) {
        super(Tiers.DIAMOND, damageModifier(kind), speedModifier(kind), props);
        this.kind = kind;
    }

    // dano total = 1 (base) + 3 (diamante) + modificador   |   velocidade total = 4 + modificador
    private static int damageModifier(Kind kind) {
        return switch (kind) {
            case MUSASHI -> 7;   // 11 de dano
            case OKITA -> 2;     // 6
            case HARUTA -> 3;    // 7
            case RENGOKU -> 4;   // 8
            case GUTS -> 17;     // 21
        };
    }

    private static float speedModifier(Kind kind) {
        return switch (kind) {
            case MUSASHI -> -3.3F;   // 0,7
            case OKITA -> -1.7F;     // 2,3
            case HARUTA -> -2.5F;    // 1,5
            case RENGOKU -> -2.9F;   // 1,1
            case GUTS -> -3.6F;      // 0,4
        };
    }

    /** Rengoku: cada golpe soma +2 segundos de chamas no alvo (maximo 30 s). */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean r = super.hurtEnemy(stack, target, attacker);
        if (this.kind == Kind.RENGOKU) {
            int secs = Math.min(30, target.getRemainingFireTicks() / 20 + 2);
            target.setSecondsOnFire(secs);
        }
        return r;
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
        if (this.kind == Kind.RENGOKU) {
            tooltip.add(Component.translatable("tooltip.your_bound.rengoku_fire").withStyle(ChatFormatting.RED));
        }
        if (this.kind == Kind.GUTS) {
            tooltip.add(Component.translatable("tooltip.your_bound.berserk").withStyle(ChatFormatting.DARK_RED));
        }
        tooltip.add(Component.translatable("tooltip.your_bound.keys").withStyle(ChatFormatting.BLUE));
    }
}
