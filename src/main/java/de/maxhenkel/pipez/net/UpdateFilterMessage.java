package de.maxhenkel.pipez.net;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.IPipeContainer;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import io.netty.buffer.ByteBuf;

public class UpdateFilterMessage implements IMessage {

    private NBTTagCompound filterTag;
    private int index;

    public UpdateFilterMessage() {}

    public UpdateFilterMessage(Filter<?, ?> filter, int index) {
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

    public static class Handler implements IMessageHandler<UpdateFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(UpdateFilterMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (!(player.openContainer instanceof IPipeContainer)) {
                return null;
            }
            IPipeContainer pipeContainer = (IPipeContainer) player.openContainer;
            PipeType<?>[] types = pipeContainer.getPipe()
                .getPipeTypes();
            if (message.index < 0 || message.index >= types.length) {
                return null;
            }
            PipeType<?> pipeType = types[message.index];
            Filter<?, ?> filter = pipeType.createFilter();
            if (filter == null || message.filterTag == null) {
                return null;
            }
            filter.readFromNBT(message.filterTag);

            List<Filter<?, ?>> filters = pipeContainer.getPipe()
                .getFilters(pipeContainer.getSide(), pipeType);
            int existingIdx = -1;
            for (int i = 0; i < filters.size(); i++) {
                if (filter.getId()
                    .equals(
                        filters.get(i)
                            .getId())) {
                    existingIdx = i;
                    break;
                }
            }
            if (existingIdx >= 0) {
                filters.set(existingIdx, filter);
            } else {
                filters.add(filter);
            }
            pipeContainer.getPipe()
                .setFilters(pipeContainer.getSide(), pipeType, filters);

            PipezGuiHandler.openExtractGui(player, pipeContainer.getPipe(), pipeContainer.getSide(), message.index);
            return null;
        }
    }
}
