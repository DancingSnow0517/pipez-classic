package de.maxhenkel.pipez.gui;

import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;

public interface IPipeContainer {

    PipeLogicTileEntity getPipe();

    ForgeDirection getSide();
}
