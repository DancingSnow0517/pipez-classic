package de.maxhenkel.pipez.net;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import de.maxhenkel.pipez.gui.FilterContainer;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import io.netty.buffer.ByteBuf;

public class OpenExtractMessage implements IMessage {

    private int index;

    public OpenExtractMessage() {}

    public OpenExtractMessage(int index) {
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

    public static class Handler implements IMessageHandler<OpenExtractMessage, IMessage> {

        @Override
        public IMessage onMessage(OpenExtractMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player.openContainer instanceof FilterContainer) {
                FilterContainer container = (FilterContainer) player.openContainer;
                PipezGuiHandler.openExtractGui(player, container.getPipe(), container.getSide(), message.index);
            }
            return null;
        }
    }
}
