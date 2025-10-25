package dev.intervinn.blockgrinder.mixin;

import dev.intervinn.blockgrinder.RecipeUtil;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.GrindstoneBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.class)
public class AbstractBlockMixin {
    @Inject(method = "onUseWithItem", at = @At("HEAD"), cancellable = true)
    private void onUseWithItem(
            ItemStack stack,
            BlockState state,
            World world,
            BlockPos pos,
            PlayerEntity player,
            Hand hand,
            BlockHitResult hit,
            CallbackInfoReturnable<ActionResult> cir) {


        if (!world.isClient() && state.getBlock() instanceof GrindstoneBlock block) {

            var recipes = world.getRecipeManager().getStonecutterRecipes();

            for (var entry : recipes.entries()) {
                for (var material : RecipeUtil.MATERIALS) {
                    if (entry.input().test(new ItemStack(material))) {
                        var recipe = entry.recipe().recipe();

                        if (recipe.isPresent()) {
                            var craft = recipe.get().value().craft(
                                new SingleStackRecipeInput(new ItemStack(material)),
                                world.getRegistryManager()
                            );
                            if (craft.getItem() == stack.getItem()) {
                                var craftRatio = craft.getCount(); // X blocks for 1
                                int toMake = stack.getCount() / craftRatio;
                                int newCount = stack.getCount() - (toMake*craftRatio);
                                stack.setCount(newCount);

                                var resultStack = new ItemStack(material, toMake);
                                if (!player.getInventory().insertStack(resultStack)) {
                                    player.dropItem(resultStack, false);
                                };
                                world.playSound(
                                        null,
                                        pos,
                                        SoundEvents.BLOCK_GRINDSTONE_USE,
                                        SoundCategory.BLOCKS,
                                        1f,
                                        0.3f);

                                cir.setReturnValue(ActionResult.SUCCESS);
                            }
                        }
                    }
                }
            }
        }
    }
}
