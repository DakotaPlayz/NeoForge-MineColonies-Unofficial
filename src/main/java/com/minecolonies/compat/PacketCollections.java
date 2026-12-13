package com.minecolonies.compat;
import java.util.*;
import java.util.function.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import io.netty.handler.codec.DecoderException;

/** Retains the previous VarInt-sized packet layout during the 26.3 migration. */
public final class PacketCollections {
    private PacketCollections() {}
    private static int count(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > 1048576) throw new DecoderException("Invalid collection size: " + n);
        return n;
    }
    public static <T> List<T> readList(RegistryFriendlyByteBuf buf, Function<RegistryFriendlyByteBuf,T> reader) {
        int n = count(buf);
        List<T> result = new ArrayList<>(Math.min(n, 1024));
        for (int i = 0; i < n; i++) result.add(reader.apply(buf));
        return result;
    }
    public static <T> void writeCollection(RegistryFriendlyByteBuf buf, Collection<T> values, BiConsumer<RegistryFriendlyByteBuf,T> writer) {
        buf.writeVarInt(values.size());
        for (T value : values) writer.accept(buf, value);
    }
    public static <K,V> Map<K,V> readMap(RegistryFriendlyByteBuf buf, Function<RegistryFriendlyByteBuf,K> keys, Function<RegistryFriendlyByteBuf,V> values) {
        int n = count(buf);
        Map<K,V> result = new HashMap<>();
        for (int i = 0; i < n; i++) result.put(keys.apply(buf), values.apply(buf));
        return result;
    }
    public static <K,V> void writeMap(RegistryFriendlyByteBuf buf, Map<K,V> map, BiConsumer<RegistryFriendlyByteBuf,K> keys, BiConsumer<RegistryFriendlyByteBuf,V> values) {
        buf.writeVarInt(map.size());
        map.forEach((key,value) -> { keys.accept(buf,key); values.accept(buf,value); });
    }
}
