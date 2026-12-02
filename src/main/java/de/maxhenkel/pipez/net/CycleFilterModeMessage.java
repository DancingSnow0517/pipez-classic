package de.maxhenkel.pipez.net;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.ExtractContainer;
import io.netty.buffer.ByteBuf;

public class CycleFilterModeMessage implements IMessage {

    private int index;

    public CycleFilterModeMessage() {}

    public CycleFilterModeMessage(int index) {
        this.index = index;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.index = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(index);
    }

    public static class Handler implements IMessageHandler<CycleFilterModeMessage, IMessage> {

        @Override
        public IMessage onMessage(CycleFilterModeMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player.openContainer instanceof ExtractContainer) {
                ExtractContainer container = (ExtractContainer) player.openContainer;
                PipeType<?>[] types = container.getPipe()
                    .getPipeTypes();
                if (message.index >= 0 && message.index < types.length) {
                    PipeType<?> pipeType = types[message.index];
                    container.getPipe()
                        .setFilterMode(
                            container.getSide(),
                            pipeType,
                            container.getPipe()
                                .getFilterMode(container.getSide(), pipeType)
                                .cycle());
                }
            }
            return null;
        }
    }
}
