package com.yourbound.net;

import com.yourbound.item.KatanaPowers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: 0 = soltar poder, 1 = trocar de poder. */
public class ActionPacket {
    private final int action;

    public ActionPacket(int action) {
        this.action = action;
    }

    public static void encode(ActionPacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.action);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readByte());
    }

    public static void handle(ActionPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer player = c.getSender();
            if (player != null) {
                KatanaPowers.handle(player, p.action);
            }
        });
        c.setPacketHandled(true);
    }
}
