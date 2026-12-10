package com.miseru.callisto.item;

import com.miseru.callisto.combat.CallistoCombat;
import com.miseru.callisto.entity.CallistoEntity;
import com.miseru.callisto.item.client.TibiaItemRenderer;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;

public class TibiaItem extends Item implements GeoItem, FabricItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.tibia.idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // FabricItem also declares a nested Settings interface, so qualify the item settings explicitly.
    public TibiaItem(Item.Settings settings) {
        super(settings);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    /** Keep the exact Tibia stack when it is used to craft the artwork block. */
    @Override
    public ItemStack getRecipeRemainder(ItemStack stack) {
        return stack.copy();
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (hand != Hand.MAIN_HAND || user.isSpectator()) return TypedActionResult.pass(stack);
        // Sneak + use on empty air must never fall back to the leap slam.
        if (user.isSneaking() || user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        if (world.isClient) return TypedActionResult.success(stack, true);
        if (!CallistoCombat.startJumpSlam(user)) return TypedActionResult.fail(stack);
        user.getItemCooldownManager().set(this, 70);
        return TypedActionResult.success(stack, false);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        // Title, then one bulleted line per input. All wording lives in the language files so
        // zh_cn and en_us each get a properly laid out description.
        tooltip.add(Text.translatable("tooltip.callisto.tibia.title")
                .formatted(Formatting.GOLD, Formatting.BOLD));
        addBullet(tooltip, "tooltip.callisto.tibia.attack");
        addBullet(tooltip, "tooltip.callisto.tibia.jump");
        addBullet(tooltip, "tooltip.callisto.tibia.human_theatre");
        addBullet(tooltip, "tooltip.callisto.tibia.apparatus");
        addBullet(tooltip, "tooltip.callisto.tibia.spotlight");
    }

    private static void addBullet(List<Text> tooltip, String key) {
        tooltip.add(Text.literal("▪ ").formatted(Formatting.DARK_RED)
                .append(Text.translatable(key).formatted(Formatting.GRAY)));
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (hand != Hand.MAIN_HAND || user.isSpectator()) return ActionResult.PASS;
        if (user.isSneaking()) {
            // The dedicated client callback sends HumanTheatrePayload. If that
            // callback is unavailable, PASS lets vanilla send the entity-interact
            // packet so the server can execute this authoritative fallback.
            if (user.getWorld().isClient) return ActionResult.PASS;
            return CallistoCombat.tryHumanTheatre(user, entity)
                    ? ActionResult.SUCCESS : ActionResult.FAIL;
        }
        // Normal right-click uses the same leap as right-click in air.
        return use(user.getWorld(), user, hand).getResult();
    }

    public void trigger(LivingEntity entity, ItemStack stack, String animation) {
        if (entity.getWorld() instanceof ServerWorld serverWorld) {
            long id = GeoItem.getOrAssignId(stack, serverWorld);
            String selectedAnimation = animation;
            if (entity instanceof CallistoEntity) {
                selectedAnimation = switch (animation) {
                    case "combo_grow" -> "grow";
                    case "combo_throw" -> "combo_throw_fast";
                    default -> animation;
                };
            }
            this.triggerAnim(entity, id, "TibiaController", selectedAnimation);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "TibiaController", 0,
                state -> state.setAndContinue(com.miseru.callisto.client.TibiaRenderContext.heldAnimation(IDLE)))
                .triggerableAnim("slash", RawAnimation.begin().thenPlay("animation.tibia.slash"))
                .triggerableAnim("thrust", RawAnimation.begin().thenPlay("animation.tibia.thrust"))
                .triggerableAnim("slash_expand", RawAnimation.begin().thenPlay("animation.tibia.slash_expand"))
                .triggerableAnim("thrust_expand", RawAnimation.begin().thenPlay("animation.tibia.thrust_expand"))
                .triggerableAnim("grow", RawAnimation.begin().thenPlayAndHold("animation.tibia.grow"))
                .triggerableAnim("grown", RawAnimation.begin().thenLoop("animation.tibia.grown"))
                .triggerableAnim("shrink", RawAnimation.begin().thenPlay("animation.tibia.shrink"))
                .triggerableAnim("tear_start", RawAnimation.begin().thenPlay("animation.tibia.tear_start"))
                .triggerableAnim("tear_hold", RawAnimation.begin().thenPlay("animation.tibia.tear_hold"))
                .triggerableAnim("tear_release", RawAnimation.begin().thenPlay("animation.tibia.tear_release"))
                .triggerableAnim("human_theatre", RawAnimation.begin().thenPlay("animation.tibia.human_theatre"))
                .triggerableAnim("combo_left_slash", RawAnimation.begin().thenPlay("animation.tibia.combo_left_slash"))
                .triggerableAnim("combo_right_slash", RawAnimation.begin().thenPlay("animation.tibia.combo_right_slash"))
                .triggerableAnim("combo_down", RawAnimation.begin().thenPlay("animation.tibia.combo_down"))
                .triggerableAnim("combo_impale", RawAnimation.begin().thenPlay("animation.tibia.combo_impale"))
                .triggerableAnim("combo_grow", RawAnimation.begin().thenPlay("animation.tibia.combo_grow"))
                .triggerableAnim("combo_grow_fast", RawAnimation.begin().thenPlay("animation.tibia.combo_grow_fast"))
                .triggerableAnim("combo_throw", RawAnimation.begin().thenPlay("animation.tibia.combo_throw"))
                .triggerableAnim("combo_throw_fast", RawAnimation.begin().thenPlay("animation.tibia.combo_throw_fast"))
                .triggerableAnim("combo_hold", RawAnimation.begin().thenLoop("animation.tibia.combo_hold"))
                .triggerableAnim("combo_hold_grown", RawAnimation.begin().thenLoop("animation.tibia.combo_hold_grown"))
                .triggerableAnim("combo_reset", RawAnimation.begin().thenPlay("animation.tibia.combo_reset")));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return this.cache; }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private TibiaItemRenderer renderer;
            @Override
            public BuiltinModelItemRenderer getGeoItemRenderer() {
                if (this.renderer == null) this.renderer = new TibiaItemRenderer();
                return this.renderer;
            }
        });
    }
}
