package net.bandit.oathboundrelics.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.bandit.oathboundrelics.events.FabricEventBridge;
import net.bandit.oathboundrelics.util.OathboundEnchantingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {

    @Shadow @Final
    private DataSlot enchantmentSeed;

    // method_17411 is the lambda in slotsChanged that rolls each enchanting table option.
    @ModifyExpressionValue(
            method = "method_17411",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentCost(Lnet/minecraft/util/RandomSource;IILnet/minecraft/world/item/ItemStack;)I"
            )
    )
    private int oathbound$applyEnchantingBlessing(
            int cost,
            @Local(argsOnly = true) Level level,
            @Local(argsOnly = true) BlockPos pos
    ) {
        return FabricEventBridge.fireEnchantmentLevelSet(level, pos, cost);
    }

    /**
     * Applies the Branded over-enchant roll at both getEnchantmentList call sites: the preview
     * (method_17411, the slotsChanged lambda) and the enchant itself (method_17410, the
     * clickMenuButton lambda). Some mods (e.g. MoreJS) cancel getEnchantmentList on click and return
     * the list cached during the preview, which skipped a RETURN injector, so the preview showed the
     * over-level but the item got the vanilla one. The roll is seeded, so preview and result agree.
     */
    @WrapOperation(
            method = {"method_17411", "method_17410"},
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
