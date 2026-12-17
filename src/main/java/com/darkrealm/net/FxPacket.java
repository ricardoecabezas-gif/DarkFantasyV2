package com.darkrealm.net;

import com.darkrealm.client.ClientFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Efectos de pantalla estilo anime: temblor, destello, golpe de FOV y el dragón del cielo. */
public class FxPacket {
    public static final int SHAKE = 0;
    public static final int FLASH = 1;
    public static final int FOV_PUNCH = 2;
    public static final int SKY_DRAGON = 3;

    public final int type;
    public final float a;
    public final float b;
    public final int c;

    public FxPacket(int type, float a, float b, int c) {
        this.type = type;
        this.a = a;
        this.b = b;
        this.c = c;
    }

    public static void encode(FxPacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.type);
        buf.writeFloat(p.a);
        buf.writeFloat(p.b);
        buf.writeInt(p.c);
    }

    public static FxPacket decode(FriendlyByteBuf buf) {
        return new FxPacket(buf.readByte(), buf.readFloat(), buf.readFloat(), buf.readInt());
    }

    public static void handle(FxPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.handle(p.type, p.a, p.b, p.c)));
        ctx.get().setPacketHandled(true);
    }
}
