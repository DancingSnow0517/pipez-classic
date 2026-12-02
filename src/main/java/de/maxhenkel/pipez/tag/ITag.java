package de.maxhenkel.pipez.tag;

import java.util.List;

public interface ITag<T> {

    String getName();

    boolean isSingle();

    boolean contains(T element);

    List<T> getAll();
}
