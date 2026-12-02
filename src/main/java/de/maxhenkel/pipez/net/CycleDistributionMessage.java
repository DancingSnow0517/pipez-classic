package de.maxhenkel.pipez.net;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.ExtractContainer;
import io.netty.buffer.ByteBuf;

public class CycleDistributionMessage implements IMessage {

    private int index;

    public CycleDistributionMessage() {}

    public CycleDistributionMessage(int index) {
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

    public static class Handler implements IMessageHandler<CycleDistributionMessage, IMessage> {

        @Override
        public IMessage onMessage(CycleDistributionMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player.openContainer instanceof ExtractContainer) {
                ExtractContainer container = (ExtractContainer) player.openContainer;
                PipeType<?>[] types = container.getPipe()
                    .getPipeTypes();
                if (message.index >= 0 && message.index < types.length) {
                    PipeType<?> pipeType = types[message.index];
                    container.getPipe()
                        .setDistribution(
                            container.getSide(),
                            pipeType,
                            container.getPipe()
                                .getDistribution(container.getSide(), pipeType)
                                .cycle());
                }
            }
            return null;
        }
    }
}
