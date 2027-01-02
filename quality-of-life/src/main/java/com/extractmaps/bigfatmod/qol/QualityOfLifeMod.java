package com.extractmaps.bigfatmod.qol;

import com.extractmaps.bigfatmod.qol.backpack.BackpackItem;
import com.extractmaps.bigfatmod.qol.backpack.OpenRequest;
import com.extractmaps.bigfatmod.qol.grave.Graves;
import com.extractmaps.bigfatmod.qol.item.QolBlocks;
import com.extractmaps.bigfatmod.qol.item.QolItems;
import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.LookRequest;
import com.extractmaps.bigfatmod.qol.look.MachineInfo;
import com.extractmaps.bigfatmod.qol.map.MapMarks;
import com.extractmaps.bigfatmod.qol.map.MapSync;
import com.extractmaps.bigfatmod.qol.sort.DepositRequest;
import com.extractmaps.bigfatmod.qol.sort.SortRequest;
import com.extractmaps.bigfatmod.qol.sort.Sorting;
import com.extractmaps.bigfatmod.qol.trinket.Trinkets;
import com.extractmaps.bigfatmod.qol.trinket.UseRequest;
import com.extractmaps.bigfatmod.qol.trinket.WornUse;
import com.extractmaps.bigfatmod.qol.villager.VillagerNames;
import com.extractmaps.bigfatmod.qol.waystone.TravelRequest;
import com.extractmaps.bigfatmod.qol.waystone.WaystoneList;
import com.extractmaps.bigfatmod.qol.waystone.Waystones;
import com.extractmaps.bigfatmod.qol.world.EasyHarvest;
import com.extractmaps.bigfatmod.qol.world.VeinMode;
import com.extractmaps.bigfatmod.qol.world.VeinMining;
import com.extractmaps.bigfatmod.qol.world.WorldRules;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** The part that runs on the server: sorting, the numbers that only the server knows, and what happens in the world. */
public class QualityOfLifeMod implements ModInitializer {
	@Override
	public void onInitialize() {
		WorldRules.init();
		EasyHarvest.init();
		VeinMining.init();
		QolBlocks.init();
		QolItems.init();
		Trinkets.init();
		Graves.init();
		Waystones.init();
		VillagerNames.init();
		MapSync.init();

		PayloadTypeRegistry.serverboundPlay().register(LookRequest.TYPE, LookRequest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LookReply.TYPE, LookReply.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SortRequest.TYPE, SortRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DepositRequest.TYPE, DepositRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VeinMode.TYPE, VeinMode.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(OpenRequest.TYPE, OpenRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UseRequest.TYPE, UseRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TravelRequest.TYPE, TravelRequest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WaystoneList.TYPE, WaystoneList.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MapMarks.TYPE, MapMarks.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(LookRequest.TYPE, (request, context) -> {
			LookReply reply = MachineInfo.read(context.player(), request.pos());
			if (reply != null) {
				context.responseSender().sendPacket(reply);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SortRequest.TYPE, (request, context) -> Sorting.sort(context.player(), request.menu(), request.ownItems()));
		ServerPlayNetworking.registerGlobalReceiver(DepositRequest.TYPE, (request, context) -> Sorting.deposit(context.player(), request.menu()));
		ServerPlayNetworking.registerGlobalReceiver(VeinMode.TYPE, (mode, context) -> VeinMining.setOn(context.player(), mode.on()));
		ServerPlayNetworking.registerGlobalReceiver(OpenRequest.TYPE, (request, context) -> BackpackItem.openFirst(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(UseRequest.TYPE, (request, context) -> WornUse.useFirst(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(TravelRequest.TYPE, (request, context) -> Waystones.travel(context.player(), request));
	}
}
