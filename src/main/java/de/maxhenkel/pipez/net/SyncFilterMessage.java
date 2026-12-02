package de.maxhenkel.pipez.net;

import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.PipezMod;
import io.netty.buffer.ByteBuf;

public class SyncFilterMessage implements IMessage {

    private NBTTagCompound filterTag;
    private int index;

    public SyncFilterMessage() {}

    public SyncFilterMessage(Filter<?, ?> filter, int index) {
        this.filterTag = filter.writeToNBT();
        this.index = index;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.filterTag = ByteBufUtils.readTag(buf);
        this.index = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeTag(buf, filterTag);
        buf.writeInt(index);
    }

    public static class Handler implements IMessageHandler<SyncFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(SyncFilterMessage message, MessageContext ctx) {
            PipezMod.proxy.handleSyncFilter(message.filterTag, message.index);
            return null;
        }
    }
}
