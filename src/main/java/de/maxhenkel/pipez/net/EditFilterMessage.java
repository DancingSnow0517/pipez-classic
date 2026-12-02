package de.maxhenkel.pipez.net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.ExtractContainer;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import io.netty.buffer.ByteBuf;

public class EditFilterMessage implements IMessage {

    private NBTTagCompound filterTag;
    private int index;

    public EditFilterMessage() {}

    public EditFilterMessage(Filter<?, ?> filter, int index) {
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

    public static class Handler implements IMessageHandler<EditFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(EditFilterMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (!(player.openContainer instanceof ExtractContainer)) {
                return null;
            }
            ExtractContainer container = (ExtractContainer) player.openContainer;
            PipeType<?>[] types = container.getPipe()
                .getPipeTypes();
            if (message.index < 0 || message.index >= types.length) {
                return null;
            }
            Filter<?, ?> filter = types[message.index].createFilter();
            if (filter == null || message.filterTag == null) {
                return null;
            }
            filter.readFromNBT(message.filterTag);
            PipezGuiHandler.openFilterGui(player, container.getPipe(), container.getSide(), message.index, filter);
            return null;
        }
    }
}
