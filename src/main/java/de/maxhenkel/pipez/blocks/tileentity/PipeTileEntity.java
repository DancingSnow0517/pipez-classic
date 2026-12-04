package de.maxhenkel.pipez.blocks.tileentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;
import com.gtnewhorizon.gtnhlib.capability.Capabilities;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSink;

import de.maxhenkel.pipez.DirectionalPosition;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.utils.GregTechUtils;
import de.maxhenkel.pipez.utils.InventoryUtils;
import de.maxhenkel.pipez.utils.RfUtils;

public abstract class PipeTileEntity extends TileEntity {

    @Nullable
    protected List<Connection> connectionCache;
    @Nullable
    protected List<Connection> connectionCacheFurthest;
    @Nullable
    protected Connection[] extractingConnectionCache;
    protected boolean[] extractingSides;
    protected boolean[] disconnectedSides;

    private boolean needsPostLoadInvalidate;
    private long postLoadInvalidateTick = -1L;

    public PipeTileEntity() {
        extractingSides = new boolean[6];
        disconnectedSides = new boolean[6];
    }

    public BlockPos getPos() {
        return new BlockPos(xCoord, yCoord, zCoord);
    }

    protected void invalidateConnectionCache() {
        connectionCache = null;
        connectionCacheFurthest = null;
    }

    private void checkPostLoadInvalidation() {
        if (!needsPostLoadInvalidate || worldObj == null || worldObj.isRemote) {
            return;
        }
        long now = worldObj.getTotalWorldTime();
        if (postLoadInvalidateTick < 0L) {
            postLoadInvalidateTick = now + 10L;
        } else if (now >= postLoadInvalidateTick) {
            needsPostLoadInvalidate = false;
            postLoadInvalidateTick = -1L;
            invalidateConnectionCache();
            extractingConnectionCache = null;
        }
    }

    public List<Connection> getConnections() {
        if (worldObj == null || worldObj.isRemote) {
            return Collections.emptyList();
        }
        checkPostLoadInvalidation();
        if (connectionCache == null) {
            updateConnectionCache();
            if (connectionCache == null) {
                return Collections.emptyList();
            }
        }
        return connectionCache;
    }

    public List<Connection> getFurthestConnections() {
        List<Connection> nearest = getConnections();
        if (nearest.isEmpty()) {
            return Collections.emptyList();
        }
        if (connectionCacheFurthest == null) {
            List<Connection> furthest = new ArrayList<>(nearest);
            furthest.sort((o1, o2) -> Integer.compare(o2.getDistance(), o1.getDistance()));
            connectionCacheFurthest = furthest;
        }
        return connectionCacheFurthest;
    }

    @Nullable
    public Connection getExtractingConnection(ForgeDirection side) {
        if (worldObj == null || worldObj.isRemote || side == ForgeDirection.UNKNOWN) {
            return null;
        }
        checkPostLoadInvalidation();
        if (extractingConnectionCache == null) {
            updateExtractingConnectionCache();
            if (extractingConnectionCache == null) {
                return null;
            }
        }
        return extractingConnectionCache[side.ordinal()];
    }

    public static void markPipesDirty(World world, int x, int y, int z) {
        if (world == null || world.isRemote) {
            return;
        }
        Block block = world.getBlock(x, y, z);
        if (!(block instanceof PipeBlock pipeBlock)) {
            markPipesDirtyAround(world, x, y, z);
            return;
        }
        PipeTileEntity pipeTe = pipeBlock.getTileEntity(world, x, y, z);
        if (pipeTe != null) {
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (pipeTe.isExtracting(side)) {
                    if (!pipeBlock.canConnectTo(world, x, y, z, side)) {
                        pipeTe.setExtracting(side, false);
                        if (!pipeTe.hasReasonToStay()) {
                            pipeBlock.setHasData(world, x, y, z, false);
                        } else {
                            pipeTe.syncData();
                        }
                    }
                }
            }
        }

        Set<BlockPos> visited = new HashSet<>();
        LinkedList<BlockPos> queue = new LinkedList<>();
        BlockPos start = new BlockPos(x, y, z);
        visited.add(start);
        addToDirtyList(world, start, pipeBlock, visited, queue);

        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            Block curBlock = world.getBlock(current.getX(), current.getY(), current.getZ());
            if (curBlock instanceof PipeBlock curPipeBlock) {
                addToDirtyList(world, current, curPipeBlock, visited, queue);
            }
        }

        for (BlockPos p : visited) {
            TileEntity te = world.getTileEntity(p.getX(), p.getY(), p.getZ());
            if (te instanceof PipeTileEntity pipe) {
                pipe.invalidateConnectionCache();
                pipe.extractingConnectionCache = null;
            }
        }
    }

    public static void markPipesDirtyAround(World world, int x, int y, int z) {
        if (world == null || world.isRemote) {
            return;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            int nx = x + dir.offsetX;
            int ny = y + dir.offsetY;
            int nz = z + dir.offsetZ;
            if (world.getBlock(nx, ny, nz) instanceof PipeBlock) {
                markPipesDirty(world, nx, ny, nz);
            }
        }
    }

    private static void addToDirtyList(World world, BlockPos pos, PipeBlock pipeBlock, Set<BlockPos> visited,
        LinkedList<BlockPos> queue) {
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (pipeBlock.isConnected(world, pos.getX(), pos.getY(), pos.getZ(), direction)) {
                BlockPos p = pos.offset(direction);
                if (visited.add(p)) {
                    queue.add(p);
                }
            }
        }
    }

    private void updateConnectionCache() {
        if (worldObj == null || worldObj.isRemote) {
            invalidateConnectionCache();
            return;
        }
        Block block = worldObj.getBlock(xCoord, yCoord, zCoord);
        if (!(block instanceof PipeBlock)) {
            invalidateConnectionCache();
            return;
        }
        if (!isExtracting()) {
            invalidateConnectionCache();
            return;
        }

        Map<DirectionalPosition, Connection> connections = new HashMap<>();
        LinkedList<BlockPos> queue = new LinkedList<>();
        Map<BlockPos, Integer> distances = new HashMap<>();
        Set<BlockPos> visited = new HashSet<>();

        BlockPos start = getPos();
        visited.add(start);
        distances.put(start, 0);
        queue.add(start);

        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            int distance = distances.get(current) + 1;
            addToQueue(worldObj, current, queue, distances, visited, connections, distance);
        }

        List<Connection> sorted = new ArrayList<>(connections.values());
        sorted.sort(Comparator.comparingInt(Connection::getDistance));
        connectionCache = sorted;
        connectionCacheFurthest = null;
    }

    private void updateExtractingConnectionCache() {
        if (worldObj == null || worldObj.isRemote) {
            extractingConnectionCache = null;
            return;
        }
        Block block = worldObj.getBlock(xCoord, yCoord, zCoord);
        if (!(block instanceof PipeBlock)) {
            extractingConnectionCache = null;
            return;
        }

        extractingConnectionCache = new Connection[6];
        BlockPos selfPos = getPos();
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (!isExtracting(direction)) {
                extractingConnectionCache[direction.ordinal()] = null;
                continue;
            }
            extractingConnectionCache[direction
                .ordinal()] = new Connection(worldObj, selfPos.offset(direction), direction.getOpposite(), 1);
        }
    }

    private void addToQueue(World world, BlockPos position, LinkedList<BlockPos> queue,
        Map<BlockPos, Integer> distances, Set<BlockPos> visited, Map<DirectionalPosition, Connection> insertPositions,
        int distance) {
        Block block = world.getBlock(position.getX(), position.getY(), position.getZ());
        if (!(block instanceof PipeBlock pipeBlock)) {
            return;
        }
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (!pipeBlock.isConnected(world, position.getX(), position.getY(), position.getZ(), direction)) {
                continue;
            }
            BlockPos p = position.offset(direction);
            DirectionalPosition dp = new DirectionalPosition(p, direction.getOpposite());
            Connection connection = new Connection(world, dp.getPos(), dp.getDirection(), distance);
            if (!isExtracting(world, position, direction) && canInsert(world, connection)) {
                Connection existing = insertPositions.get(dp);
                if (existing == null || existing.getDistance() > distance) {
                    insertPositions.put(dp, connection);
                }
            } else if (pipeBlock.isPipe(world, position.getX(), position.getY(), position.getZ(), direction)) {
                if (visited.add(p)) {
                    distances.put(p, distance);
                    queue.add(p);
                }
            }
        }
    }

    private boolean isExtracting(World world, BlockPos pos, ForgeDirection direction) {
        TileEntity te = world.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
        if (te instanceof PipeTileEntity pipeTe) {
            return pipeTe.isExtracting(direction);
        }
        return false;
    }

    public abstract boolean canInsert(World world, Connection connection);

    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        if (oldBlock != newBlock) {
            return true;
        }
        if (PipeBlock.getVariant(oldMeta) != PipeBlock.getVariant(newMeta)) {
            return true;
        }
        return !PipeBlock.hasDataTileEntity(newMeta);
    }

    @Override
    public void updateEntity() {
        checkPostLoadInvalidation();
    }

    public boolean isExtracting(ForgeDirection side) {
        if (side == ForgeDirection.UNKNOWN) {
            return false;
        }
        return extractingSides[side.ordinal()];
    }

    public boolean isExtracting() {
        for (boolean extract : extractingSides) {
            if (extract) {
                return true;
            }
        }
        return false;
    }

    public boolean hasReasonToStay() {
        if (isExtracting()) {
            return true;
        }
        for (boolean disconnected : disconnectedSides) {
            if (disconnected) {
                return true;
            }
        }
        return false;
    }

    public void setExtracting(ForgeDirection side, boolean extracting) {
        if (side == ForgeDirection.UNKNOWN) {
            return;
        }
        extractingSides[side.ordinal()] = extracting;
        extractingConnectionCache = null;
        invalidateConnectionCache();
        markDirty();
        syncData();
    }

    public boolean isDisconnected(ForgeDirection side) {
        if (side == ForgeDirection.UNKNOWN) {
            return false;
        }
        return disconnectedSides[side.ordinal()];
    }

    public void setDisconnected(ForgeDirection side, boolean disconnected) {
        if (side == ForgeDirection.UNKNOWN) {
            return;
        }
        disconnectedSides[side.ordinal()] = disconnected;
        invalidateConnectionCache();
        markDirty();
        syncData();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        extractingSides = new boolean[6];
        byte[] extBytes = tag.getByteArray("ExtractingSides");
        for (int i = 0; i < Math.min(extBytes.length, 6); i++) {
            extractingSides[i] = extBytes[i] != 0;
        }

        disconnectedSides = new boolean[6];
        byte[] discBytes = tag.getByteArray("DisconnectedSides");
        for (int i = 0; i < Math.min(discBytes.length, 6); i++) {
            disconnectedSides[i] = discBytes[i] != 0;
        }
        needsPostLoadInvalidate = true;
        postLoadInvalidateTick = -1L;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        byte[] extBytes = new byte[6];
        for (int i = 0; i < 6; i++) {
            extBytes[i] = (byte) (extractingSides[i] ? 1 : 0);
        }
        tag.setByteArray("ExtractingSides", extBytes);

        byte[] discBytes = new byte[6];
        for (int i = 0; i < 6; i++) {
            discBytes[i] = (byte) (disconnectedSides[i] ? 1 : 0);
        }
        tag.setByteArray("DisconnectedSides", discBytes);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public void syncData() {
        if (worldObj != null && !worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public static class Connection {

        private final World world;
        private final BlockPos pos;
        private final ForgeDirection direction;
        private final int distance;

        public Connection(World world, BlockPos pos, ForgeDirection direction, int distance) {
            this.world = world;
            this.pos = pos;
            this.direction = direction;
            this.distance = distance;
        }

        public BlockPos getPos() {
            return pos;
        }

        public ForgeDirection getDirection() {
            return direction;
        }

        public int getDistance() {
            return distance;
        }

        @Nullable
        public TileEntity getTileEntity() {
            if (!world.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
                return null;
            }
            return world.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
        }

        @Nullable
        public IInventory getItemInventory() {
            TileEntity te = getTileEntity();
            if (te == null || !PipeBlock.canConnectItem(te, direction)) {
                return null;
            }
            return InventoryUtils.fromTileEntity(te);
        }

        @Nullable
        public ItemSink getItemSink() {
            TileEntity te = getTileEntity();
            if (te == null || !PipeBlock.canConnectItem(te, direction)) {
                return null;
            }
            return Capabilities.getCapability(te, ItemSink.class, direction);
        }

        @Nullable
        public IFluidHandler getFluidHandler() {
            TileEntity te = getTileEntity();
            if (te != null && PipeBlock.canConnectFluid(te, direction)) {
                return (IFluidHandler) te;
            }
            return null;
        }

        public boolean isEnergyReceiver() {
            TileEntity te = getTileEntity();
            if (te == null || te instanceof PipeTileEntity) {
                return false;
            }
            return RfUtils.isEnergyReceiver(te, direction);
        }

        public boolean isEuReceiver() {
            TileEntity te = getTileEntity();
            if (te == null || te instanceof PipeTileEntity) {
                return false;
            }
            return GregTechUtils.isEuReceiver(te, direction);
        }

        @Override
        public String toString() {
            return "Connection{pos=" + pos + ", direction=" + direction + ", distance=" + distance + '}';
        }
    }
}
