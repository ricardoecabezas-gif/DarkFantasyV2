package com.darkrealm.net;

import com.darkrealm.client.BloodMoonClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class BloodMoonPacket {
    public final boolean active;

    public BloodMoonPacket(boolean active) {
        this.active = active;
    }

    public static void encode(BloodMoonPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.active);
    }

    public static BloodMoonPacket decode(FriendlyByteBuf buf) {
        return new BloodMoonPacket(buf.readBoolean());
    }

    public static void handle(BloodMoonPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BloodMoonClient.setActive(p.active)));
        ctx.get().setPacketHandled(true);
    }
}
