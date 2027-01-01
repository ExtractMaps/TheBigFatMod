package com.extractmaps.bigfatmod.qol.client.trinket;

import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the backpack that a player wears. */
public class BackpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final RenderStateDataKey<ItemStackRenderState> BACKPACK = RenderStateDataKey.create(() -> "bigfatmod:backpack");
	private static final float SIZE = 0.8F;

	private BackpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	public static void init() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> players) {
				helper.register(new BackpackLayer(players));
			}
		});
	}

	public static void prepare(Avatar avatar, AvatarRenderState state) {
		ItemStack stack = avatar instanceof Player ? avatar.getAttachedOrElse(Trinkets.WORN_BACKPACK, ItemStack.EMPTY) : ItemStack.EMPTY;
		if (stack.isEmpty()) {
			state.setData(BACKPACK, null);
			return;
		}
		ItemStackRenderState backpack = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(backpack, stack, ItemDisplayContext.NONE, avatar);
		state.setData(BACKPACK, backpack);
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		ItemStackRenderState backpack = state.getData(BACKPACK);
		if (backpack == null || state.isInvisible) {
			return;
		}
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);
		// Models of entities are upside down. The front of the backpack points away from the back.
		pose.translate(0, 0.34F, 0.31F);
		pose.rotateDegrees(Axis.XP, 180);
		pose.scale(SIZE, SIZE, SIZE);
		backpack.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		pose.popPose();
	}
}
