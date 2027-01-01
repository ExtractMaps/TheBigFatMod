package com.extractmaps.bigfatmod.test;

import com.extractmaps.bigfatmod.registry.ModBlocks;
import com.extractmaps.bigfatmod.registry.ModItems;
import com.extractmaps.bigfatmod.tech.TapperBlock;
import com.extractmaps.bigfatmod.tech.TapperBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;

/** What the world gives: tin and sap. */
public class WorldTests {
	@GameTest(maxTicks = 700)
	public void tapperCollectsSapOnlyFromSpruce(GameTestHelper helper) {
		BlockPos log = new BlockPos(3, 2, 3);
		var tapper = ModBlocks.TAPPER.defaultBlockState().setValue(TapperBlock.FACING, Direction.EAST);
		helper.setBlock(log, Blocks.OAK_LOG);
		helper.assertFalse(tapper.canSurvive(helper.getLevel(), helper.absolutePos(log.east())), "a tapper fits on oak");
		helper.setBlock(log, Blocks.SPRUCE_LOG);
		helper.setBlock(log.east(), tapper);
		helper.runAtTickTime(TapperBlockEntity.TICKS_PER_SAP + 5, () -> {
			helper.assertTrue(helper.getBlockEntity(log.east(), TapperBlockEntity.class).getItem(0).is(ModItems.SAP), "no sap was collected");
			helper.assertBlockProperty(log.east(), TapperBlock.FILLING, 1);
			helper.setBlock(log, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, log.east());
			helper.assertItemEntityPresent(ModItems.SAP);
			helper.succeed();
		});
	}
	@GameTest
	public void tinOreGeneratesInTheOverworld(GameTestHelper helper) {
		var access = helper.getLevel().registryAccess();
		var features = access.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value().getGenerationSettings().features();
		boolean found = features.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal())
			.stream()
			.anyMatch(feature -> feature.unwrapKey().map(key -> key.identifier().toString().equals("bigfatmod:ore_tin")).orElse(false));
		helper.assertTrue(found, "plains has no tin ore");
		helper.succeed();
	}}
