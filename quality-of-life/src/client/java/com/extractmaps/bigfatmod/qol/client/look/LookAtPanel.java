package com.extractmaps.bigfatmod.qol.client.look;

import com.extractmaps.bigfatmod.qol.QualityOfLife;
import com.extractmaps.bigfatmod.qol.client.Setting;
import com.extractmaps.bigfatmod.qol.client.camera.Freecam;
import com.extractmaps.bigfatmod.qol.client.hud.HudPart;
import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.LookRequest;
import com.extractmaps.bigfatmod.qol.mixin.client.MultiPlayerGameModeAccessor;
import com.extractmaps.bigfatmod.qol.tooltip.ItemTier;
import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/** Names the block or mob that the player looks at, at the top of the screen in the frame of our tooltips. */
public final class LookAtPanel implements HudPart.Content {
	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
	/** How far the corners of the frame stick out around the text. */
	private static final int FRAME = 12;
	private static final int ICON = 16;
	private static final int ICON_SPACE = 6;
	private static final int LINE = 10;
	private static final int BAR = 3;
	private static final int ASK_EVERY = 5;
	private static final int GRAY = 0xFFA8B0B8;
	private static final int MOD_NAME = 0xFF7C93B8;

	private static final int ITEM = 18;

	@Nullable
	private static LookReply reply;
	@Nullable
	private Target target;
	private int width;
	private int height;

	/**
	 * @param lines    text below the name
	 * @param items    drawn below the name
	 * @param health   drawn next to a heart, or null
	 * @param progress from 0 to 1, or less than 0 for no bar
	 */
	private record Target(
		ItemStack icon, Component name, List<Component> lines, List<LookReply.Content> items, @Nullable Component health, float progress, String modName
	) {
	}

	public static void init() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.BOSS_BAR, QualityOfLife.id("look_at_panel"), HudPart.LOOK_AT_PANEL::extract);
		HudPart.LOOK_AT_PANEL.setContent(new LookAtPanel());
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
	public int[] measure(Minecraft client, boolean example) {
		this.target = Freecam.isOn() ? null : target(client);
		if (this.target == null && example) {
			this.target = new Target(new ItemStack(Items.GRASS_BLOCK), Blocks.GRASS_BLOCK.getName(), List.of(), List.of(), null, -1, modName("minecraft"));
		}
		if (this.target == null) {
			return null;
		}
		Font font = client.font;
		int text = Math.max(font.width(this.target.name), font.width(this.target.modName));
		for (Component line : this.target.lines) {
			text = Math.max(text, font.width(line));
		}
		if (this.target.health != null) {
			text = Math.max(text, LINE + font.width(this.target.health));
		}
		text = Math.max(text, this.target.items.size() * ITEM);
		this.width = (this.target.icon.isEmpty() ? 0 : ICON + ICON_SPACE) + text;
		this.height = this.textHeight() + (this.target.progress >= 0 ? BAR + 3 : 0);
		return new int[] {this.width + 2 * FRAME, this.height + 2 * FRAME};
	}

	private int textHeight() {
		int rows = 2 + this.target.lines.size() + (this.target.health != null ? 1 : 0);
		return Math.max(ICON, rows * LINE - 2 + (this.target.items.isEmpty() ? 0 : ITEM + 1));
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
		List<LookReply.Content> items = List.of();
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
			items = reply.items();
			if (reply.more() > 0) {
				lines.add(Component.translatable(reply.more() == 1 ? "look.bigfatmod.more_kind" : "look.bigfatmod.more_kinds", reply.more()));
			}
		}
		if (state.hasProperty(BeehiveBlock.HONEY_LEVEL)) {
			lines.addFirst(Component.translatable("look.bigfatmod.honey", state.getValue(BeehiveBlock.HONEY_LEVEL), BeehiveBlock.MAX_HONEY_LEVELS));
		}
		if (state.hasProperty(BlockStateProperties.POWER)) {
			lines.add(Component.translatable("look.bigfatmod.signal", state.getValue(BlockStateProperties.POWER)));
		}
		Component tool = NeededTool.of(client.player, state);
		if (tool != null) {
			lines.add(tool);
		}
		MultiPlayerGameModeAccessor mining = (MultiPlayerGameModeAccessor)client.gameMode;
		if (client.gameMode.isDestroying() && pos.equals(mining.bigfatmod$pos())) {
			progress = Math.clamp(mining.bigfatmod$progress(), 0, 1);
		}
		String namespace = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
		return new Target(state.getCloneItemStack(client.level, pos, false), state.getBlock().getName(), lines, items, null, progress, modName(namespace));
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
		Component name = entity.getDisplayName();
		List<Component> lines = new ArrayList<>();
		if (entity instanceof AbstractHorse horse) {
			horse(horse, lines);
		}
		String villagerName = VillagerNames.of(entity);
		if (villagerName != null) {
			lines.add(name);
			name = Component.literal(villagerName);
		}
		if (entity instanceof Villager villager) {
			VillagerData data = villager.getVillagerData();
			Component job = data.profession().value().name();
			boolean works = !data.profession().is(VillagerProfession.NONE) && !data.profession().is(VillagerProfession.NITWIT);
			lines.clear();
			lines.add(works ? Component.translatable("look.bigfatmod.job", job, data.level()) : job);
		}
		return new Target(icon, name, lines, List.of(), health, -1, modName(namespace));
	}

	/** What makes one horse better than another. The numbers of the game say little, so these are in blocks. */
	private static void horse(AbstractHorse horse, List<Component> lines) {
		lines.add(Component.translatable("look.bigfatmod.speed", oneDigit(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * 42.16)));
		if (horse instanceof Llama llama) {
			lines.add(Component.translatable("look.bigfatmod.carries", llama.getStrength() * 3));
		} else if (horse.getAttributes().hasAttribute(Attributes.JUMP_STRENGTH)) {
			double jump = horse.getAttributeValue(Attributes.JUMP_STRENGTH);
			double height = -0.1817584952 * jump * jump * jump + 3.689713992 * jump * jump + 2.128599134 * jump - 0.343930367;
			lines.add(Component.translatable("look.bigfatmod.jump", oneDigit(Math.max(height, 0))));
		}
	}

	private static String oneDigit(double number) {
		return String.format(Locale.ROOT, "%.1f", number);
	}

	/** All parts of our mod use the same namespace, whichever jar they are in. */
	private static String modName(String namespace) {
		if (namespace.equals(QualityOfLife.NAMESPACE)) {
			return "The Big Fat Mod";
		}
		return FabricLoader.getInstance().getModContainer(namespace).map(mod -> mod.getMetadata().getName()).orElse(namespace);
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics, Minecraft client) {
		Target target = this.target;
		Font font = client.font;
		int x = FRAME;
		int y = FRAME;
		ItemTier tier = target.icon.isEmpty() ? ItemTier.COMMON : ItemTier.of(target.icon);
		TooltipRenderUtil.extractTooltipBackground(graphics, x, y, this.width, this.height, tier.style());
		if (!target.icon.isEmpty()) {
			graphics.fakeItem(target.icon, x, y + (this.textHeight() - ICON) / 2);
		}

		int left = x + (target.icon.isEmpty() ? 0 : ICON + ICON_SPACE);
		int top = y;
		graphics.text(font, target.name, left, top, 0xFF000000 | (tier == ItemTier.COMMON ? 0xFFFFFF : tier.color()));
		top += LINE;
		if (!target.items.isEmpty()) {
			for (int i = 0; i < target.items.size(); i++) {
				LookReply.Content content = target.items.get(i);
				graphics.fakeItem(content.stack(), left + i * ITEM, top);
				graphics.itemDecorations(font, content.stack(), left + i * ITEM, top, content.count() == 1 ? null : shortened(content.count()));
			}
			top += ITEM + 1;
		}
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
			int barTop = y + this.height - BAR;
			graphics.fill(x, barTop, x + this.width, barTop + BAR, 0xFF4A5057);
			graphics.fill(x, barTop, x + Math.round(this.width * target.progress), barTop + BAR, 0xFFFFC74A);
		}
	}

	/** More than three digits do not fit in a slot. */
	private static String shortened(int count) {
		return count < 1000 ? Integer.toString(count) : count / 1000 + "k";
	}
}
