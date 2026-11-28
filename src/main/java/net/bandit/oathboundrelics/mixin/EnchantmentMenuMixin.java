package net.bandit.oathboundrelics.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.bandit.oathboundrelics.util.OathboundEnchantingUtil;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Applies the Branded over-enchant roll to the enchanting table.
 * <p>
 * The roll wraps the two call sites of {@code getEnchantmentList} (the preview in
 * {@code slotsChanged} and the actual enchant in {@code clickMenuButton}) rather than injecting
 * at its RETURN. Other mods (e.g. MoreJS) cancel {@code getEnchantmentList} on click and return a
 * list cached during the preview, which skipped a RETURN injector and made the item get the vanilla
 * level while the preview showed the over-level. Wrapping the call sites rolls on whatever list comes
 * back, and the roll is seeded, so preview and result always agree.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {

    @Shadow @Final
    private DataSlot enchantmentSeed;

    @WrapOperation(
            method = {"lambda$slotsChanged$0", "lambda$clickMenuButton$1"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/inventory/EnchantmentMenu;getEnchantmentList(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;"
            ),
            require = 2
    )
    private List<EnchantmentInstance> oathbound$applySingleOvercapRoll(
            EnchantmentMenu menu,
            RegistryAccess registryAccess,
            ItemStack stack,
            int slot,
            int cost,
            Operation<List<EnchantmentInstance>> original
    ) {
        List<EnchantmentInstance> list = original.call(menu, registryAccess, stack, slot, cost);
        if (list == null || list.isEmpty()) {
            return list;
        }

        return OathboundEnchantingUtil.applySingleOvercapRoll(list, slot, cost, this.enchantmentSeed.get());
    }
}
