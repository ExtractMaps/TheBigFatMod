package com.extractmaps.bigfatmod.qol;

import com.extractmaps.bigfatmod.qol.look.LookReply;
import com.extractmaps.bigfatmod.qol.look.LookRequest;
import com.extractmaps.bigfatmod.qol.look.MachineInfo;
import com.extractmaps.bigfatmod.qol.sort.DepositRequest;
import com.extractmaps.bigfatmod.qol.sort.SortRequest;
import com.extractmaps.bigfatmod.qol.sort.Sorting;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/** The part that runs on the server: sorting and the numbers that only the server knows. */
public class QualityOfLifeMod implements ModInitializer {
	@Override
	public void onInitialize() {
		PayloadTypeRegistry.serverboundPlay().register(LookRequest.TYPE, LookRequest.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(LookReply.TYPE, LookReply.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SortRequest.TYPE, SortRequest.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DepositRequest.TYPE, DepositRequest.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(LookRequest.TYPE, (request, context) -> {
			LookReply reply = MachineInfo.read(context.player(), request.pos());
			if (reply != null) {
				context.responseSender().sendPacket(reply);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SortRequest.TYPE, (request, context) -> Sorting.sort(context.player(), request.menu(), request.ownItems()));
		ServerPlayNetworking.registerGlobalReceiver(DepositRequest.TYPE, (request, context) -> Sorting.deposit(context.player(), request.menu()));
	}
}
