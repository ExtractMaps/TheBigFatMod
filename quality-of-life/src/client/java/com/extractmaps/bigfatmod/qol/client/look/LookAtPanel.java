package com.extractmaps.bigfatmod.qol.client.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.LookRequest;
import com.extractmaps.bigfatmod.qol.mixin.client.BossHealthOverlayAccessor;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Names the block or mob that the player looks at, at the top of the screen in the frame of our tooltips. */
public final class LookAtPanel implements HudElement {
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	/** How far the corners of the frame stick out around the text. */
	private static final int FRAME = 12;
	private static final int ICON = 16;
	private static final int ICON_SPACE = 6;
	private static final int LINE = 10;
	private static final int BAR = 3;
	private static final int BOSS_BAR = 19;
	private static final int ASK_EVERY = 5;
	private static final int GRAY = 0xFFA8B0B8;
	private static final int MOD_NAME = 0xFF7C93B8;

	@Nullable
	private static LookReply reply;

	/**
	 * @param lines    text below the name
	 * @param health   drawn next to a heart, or null
	 * @param progress from 0 to 1, or less than 0 for no bar
	 */
	private record Target(ItemStack icon, Component name, List<Component> lines, @Nullable Component health, float progress, String modName) {
	}

	public static void init() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.BOSS_BAR, QualityOfLife.id("look_at_panel"), new LookAtPanel());
		ClientPlayNetworking.registerGlobalReceiver(LookReply.TYPE, (newReply, context) -> reply = newReply);
		ClientTickEvents.END_CLIENT_TICK.register(LookAtPanel::ask);
	}

	/** Asks the server what a machine is doing, because only the server knows its load and its progress. */
	private static void ask(Minecraft client) {
		BlockPos pos = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
		if (client.level == null || pos == null || client.level.getBlockEntity(pos) == null) {
			reply = null;
			return;
		}
		if (reply != null && !reply.pos().equals(pos)) {
			reply = null;
		}
		if (Setting.LOOK_AT_PANEL.isOn()
			&& (reply == null || client.level.getGameTime() % ASK_EVERY == 0)
			&& ClientPlayNetworking.canSend(LookRequest.TYPE)) {
			ClientPlayNetworking.send(new LookRequest(pos));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();
		if (!Setting.LOOK_AT_PANEL.isOn() || Freecam.isOn() || client.level == null || client.gui.hud.getDebugOverlay().showDebugScreen()
			|| client.gui.screen() != null && !(client.gui.screen() instanceof ChatScreen)) {
			return;
		}
		Target target = target(client);
		if (target != null) {
			draw(graphics, client, target);
		}
	}

	@Nullable
	private static Target target(Minecraft client) {
		if (client.hitResult instanceof EntityHitResult hit) {
			return entity(client, hit.getEntity());
		}
		if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			return block(client, hit.getBlockPos());
		}
		return null;
	}

	@Nullable
	private static Target block(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (state.isAir()) {
			return null;
		}
		// Looking at a block may not give away that a silverfish is in it.
		if (state.getBlock() instanceof InfestedBlock infested) {
			state = infested.hostStateByInfested(state);
		}

		List<Component> lines = new ArrayList<>();
		float progress = -1;
		if (state.getBlock() instanceof CropBlock crop) {
			lines.add(
				crop.isMaxAge(state)
					? Component.translatable("look.bigfatmod.ripe").withColor(0x86E070)
					: Component.translatable("look.bigfatmod.growth", 100 * crop.getAge(state) / crop.getMaxAge())
			);
		}
		if (reply != null && reply.pos().equals(pos)) {
			reply.status().ifPresent(lines::add);
			progress = reply.progress();
		}
		String namespace = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
		return new Target(state.getCloneItemStack(client.level, pos, false), state.getBlock().getName(), lines, null, progress, modName(namespace));
	}

	@Nullable
	private static Target entity(Minecraft client, Entity entity) {
		if (entity.isInvisibleTo(client.player)) {
			return null;
		}
		Component health = null;
		if (entity instanceof LivingEntity living && !(entity instanceof Player)) {
			health = Component.literal(Mth.ceil(living.getHealth()) + " / " + Mth.ceil(living.getMaxHealth()));
		}
		ItemStack icon = Optional.ofNullable(entity.getPickResult()).orElse(ItemStack.EMPTY);
		String namespace = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace();
		return new Target(icon, entity.getDisplayName(), List.of(), health, -1, modName(namespace));
	}

	/** All parts of our mod use the same namespace, whichever jar they are in. */
	private static String modName(String namespace) {
		if (namespace.equals(QualityOfLife.NAMESPACE)) {
			return "The Big Fat Mod";
		}
		return FabricLoader.getInstance().getModContainer(namespace).map(mod -> mod.getMetadata().getName()).orElse(namespace);
	}

	private static void draw(GuiGraphicsExtractor graphics, Minecraft client, Target target) {
		Font font = client.font;
		int textWidth = Math.max(font.width(target.name), font.width(target.modName));
		for (Component line : target.lines) {
			textWidth = Math.max(textWidth, font.width(line));
		}
		if (target.health != null) {
			textWidth = Math.max(textWidth, LINE + font.width(target.health));
		}
		int rows = 2 + target.lines.size() + (target.health != null ? 1 : 0);
		int height = Math.max(ICON, rows * LINE - 2) + (target.progress >= 0 ? BAR + 3 : 0);
		int textLeft = target.icon.isEmpty() ? 0 : ICON + ICON_SPACE;
		int width = textLeft + textWidth;

		int bossBars = ((BossHealthOverlayAccessor)client.gui.hud.getBossOverlay()).bigfatmod$events().size();
		int x = (graphics.guiWidth() - width) / 2;
		int y = FRAME + 2 + Math.min(bossBars * BOSS_BAR, graphics.guiHeight() / 3);

		ItemTier tier = target.icon.isEmpty() ? ItemTier.COMMON : ItemTier.of(target.icon);
		TooltipRenderUtil.extractTooltipBackground(graphics, x, y, width, height, tier.style());
		if (!target.icon.isEmpty()) {
			graphics.fakeItem(target.icon, x, y + (Math.max(ICON, rows * LINE - 2) - ICON) / 2);
		}

		int left = x + textLeft;
		int top = y;
		graphics.text(font, target.name, left, top, 0xFF000000 | (tier == ItemTier.COMMON ? 0xFFFFFF : tier.color()));
		top += LINE;
		if (target.health != null) {
			graphics.blitSprite(GuiPipeline.TEXTURED, HEART, left, top - 1, 9, 9);
			graphics.text(font, target.health, left + LINE, top, GRAY);
			top += LINE;
		}
		for (Component line : target.lines) {
			graphics.text(font, line, left, top, GRAY);
			top += LINE;
		}
		graphics.text(font, target.modName, left, top, MOD_NAME);

		if (target.progress >= 0) {
			int barTop = y + height - BAR;
			graphics.fill(x, barTop, x + width, barTop + BAR, 0xFF4A5057);
			graphics.fill(x, barTop, x + Math.round(width * target.progress), barTop + BAR, 0xFFFFC74A);
		}
	}
}
