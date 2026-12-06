package com.mahghuuuls.materialalchemy.network;

import com.mahghuuuls.materialalchemy.MaterialAlchemyMod;
import com.mahghuuuls.materialalchemy.container.ItemsContainer;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public final class BrewChannel {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("materialalchemy");
    private BrewChannel() {}
    public static void register() {
        CHANNEL.registerMessage((Request msg, MessageContext ctx) -> {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof ItemsContainer) ((ItemsContainer)player.openContainer).request(player,msg);
            });
            return null;
        }, Request.class, 0, Side.SERVER);
        CHANNEL.registerMessage((Preview msg, MessageContext ctx) -> {
            MaterialAlchemyMod.screens.receive(msg);
            return null;
        }, Preview.class, 1, Side.CLIENT);
    }

    public static final class Request implements IMessage {
        public int window, action;
        public long ticket;
        public String id;
        public Request() {}
        public Request(int window, long ticket, String id, int action) {
            this.window=window; this.ticket=ticket; this.id=id; this.action=action;
        }
        public void toBytes(ByteBuf buf) {
            buf.writeInt(window); buf.writeLong(ticket); buf.writeByte(action); ByteBufUtils.writeUTF8String(buf,id);
        }
        public void fromBytes(ByteBuf buf) {
            if (buf.readableBytes() < 14 || buf.readableBytes() > 520) throw new IllegalArgumentException("Invalid brew request size");
            window=buf.readInt(); ticket=buf.readLong(); action=buf.readByte(); int length = ByteBufUtils.readVarInt(buf, 2);
            if (length != buf.readableBytes()) throw new IllegalArgumentException("Invalid brew identifier length");
            id = buf.toString(buf.readerIndex(), length, java.nio.charset.StandardCharsets.UTF_8);
            buf.skipBytes(length);
        }
    }

    public static final class Preview implements IMessage {
        public int window;
        public NBTTagCompound data;
        public Preview() {}
        public Preview(int window,NBTTagCompound data) { this.window=window; this.data=data; }
        public void toBytes(ByteBuf buf) { buf.writeInt(window); ByteBufUtils.writeTag(buf,data); }
        public void fromBytes(ByteBuf buf) { window=buf.readInt(); data=ByteBufUtils.readTag(buf); }
    }
}
