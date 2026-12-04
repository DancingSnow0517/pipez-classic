package de.maxhenkel.pipez;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import io.netty.buffer.ByteBuf;

public class DirectionalPosition {

    private final BlockPos pos;
    private final ForgeDirection direction;

    public DirectionalPosition(BlockPos pos, ForgeDirection direction) {
        this.pos = pos;
        this.direction = direction;
    }

    public DirectionalPosition(int x, int y, int z, ForgeDirection direction) {
        this(new BlockPos(x, y, z), direction);
    }

    public BlockPos getPos() {
        return pos;
    }

    public ForgeDirection getDirection() {
        return direction;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("X", pos.getX());
        tag.setInteger("Y", pos.getY());
        tag.setInteger("Z", pos.getZ());
        tag.setByte("Direction", (byte) direction.ordinal());
        return tag;
    }

    public static DirectionalPosition readFromNBT(NBTTagCompound tag) {
        BlockPos pos = new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z"));
        ForgeDirection dir = ForgeDirection.getOrientation(tag.getByte("Direction"));
        return new DirectionalPosition(pos, dir);
    }

    public void toBytes(ByteBuf buf) {
        buf.writeInt(pos.getX());
        buf.writeInt(pos.getY());
        buf.writeInt(pos.getZ());
        buf.writeByte(direction.ordinal());
    }

    public static DirectionalPosition fromBytes(ByteBuf buf) {
        BlockPos pos = new BlockPos(buf.readInt(), buf.readInt(), buf.readInt());
        ForgeDirection dir = ForgeDirection.getOrientation(buf.readByte());
        return new DirectionalPosition(pos, dir);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DirectionalPosition that)) {
            return false;
        }
        return pos.equals(that.pos) && direction == that.direction;
    }

    @Override
    public int hashCode() {
        int result = pos.hashCode();
        result = 31 * result + direction.hashCode();
        return result;
    }
}
