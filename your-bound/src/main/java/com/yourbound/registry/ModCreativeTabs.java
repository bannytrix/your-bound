package com.yourbound.registry;

import com.yourbound.YourBound;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YourBound.MODID);

    public static final RegistryObject<CreativeModeTab> KATANAS = TABS.register("katanas",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.your_bound"))
                    .icon(() -> new ItemStack(ModItems.KATANA_MUSASHI.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.KATANA_MUSASHI.get());
                        output.accept(ModItems.KATANA_OKITA.get());
                        output.accept(ModItems.KATANA_HARUTA.get());
                        output.accept(ModItems.KATANA_RENGOKU.get());
                        output.accept(ModItems.KATANA_GUTS.get());
                    })
                    .build());
}
