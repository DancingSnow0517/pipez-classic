package de.maxhenkel.pipez.tag;

import java.util.Collections;
import java.util.List;

import net.minecraftforge.fluids.Fluid;

public class SingleFluidTag implements ITag<Fluid> {

    private final String name;
    private final Fluid fluid;

    public SingleFluidTag(String name, Fluid fluid) {
        this.name = name;
        this.fluid = fluid;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    public Fluid getFluid() {
        return fluid;
    }

    @Override
    public boolean contains(Fluid element) {
        return element != null && element == fluid;
    }

    @Override
    public List<Fluid> getAll() {
        return Collections.singletonList(fluid);
    }
}
