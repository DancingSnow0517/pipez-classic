package de.maxhenkel.pipez.net;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.ExtractContainer;
import io.netty.buffer.ByteBuf;

public class RemoveFilterMessage implements IMessage {

    private UUID filterId;
    private int index;

    public RemoveFilterMessage() {}

    public RemoveFilterMessage(UUID filterId, int index) {
        this.filterId = filterId;
        this.index = index;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.filterId = new UUID(buf.readLong(), buf.readLong());
        this.index = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(filterId.getMostSignificantBits());
        buf.writeLong(filterId.getLeastSignificantBits());
        buf.writeInt(index);
    }

    public static class Handler implements IMessageHandler<RemoveFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(RemoveFilterMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player.openContainer instanceof ExtractContainer) {
                ExtractContainer container = (ExtractContainer) player.openContainer;
                PipeType<?>[] types = container.getPipe()
                    .getPipeTypes();
                if (message.index >= 0 && message.index < types.length) {
                    PipeType<?> pipeType = types[message.index];
                    List<Filter<?, ?>> filters = container.getPipe()
                        .getFilters(container.getSide(), pipeType);
                    filters.removeIf(
                        f -> f.getId()
                            .equals(message.filterId));
                    container.getPipe()
                        .setFilters(container.getSide(), pipeType, filters);
                }
            }
            return null;
        }
    }
}
