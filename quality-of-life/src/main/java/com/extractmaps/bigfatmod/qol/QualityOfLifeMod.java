package com.extractmaps.bigfatmod.qol;

import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.LookRequest;
import com.extractmaps.bigfatmod.qol.look.MachineInfo;
import com.extractmaps.bigfatmod.qol.sort.DepositRequest;
import com.extractmaps.bigfatmod.qol.sort.SortRequest;
import com.extractmaps.bigfatmod.qol.sort.Sorting;
import com.extractmaps.bigfatmod.qol.world.EasyHarvest;
import com.extractmaps.bigfatmod.qol.world.VeinKey;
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

		PayloadTypeRegistry.serverboundPlay().register(LookRequest.TYPE, LookRequest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LookReply.TYPE, LookReply.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SortRequest.TYPE, SortRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DepositRequest.TYPE, DepositRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(VeinKey.TYPE, VeinKey.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(LookRequest.TYPE, (request, context) -> {
			LookReply reply = MachineInfo.read(context.player(), request.pos());
			if (reply != null) {
				context.responseSender().sendPacket(reply);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SortRequest.TYPE, (request, context) -> Sorting.sort(context.player(), request.menu(), request.ownItems()));
		ServerPlayNetworking.registerGlobalReceiver(DepositRequest.TYPE, (request, context) -> Sorting.deposit(context.player(), request.menu()));
		ServerPlayNetworking.registerGlobalReceiver(VeinKey.TYPE, (key, context) -> VeinMining.setHolding(context.player(), key.down()));
	}
}
