package ec.brooke.minting.items.components;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Identifies who engraved a die. Only the account id counts towards equality, the name is just for display. This way
 * items still stack and pass filters after their minter is renamed, and taking over an old name is no use to a forger.
 */
public record Signature(@NotNull UUID id, @NotNull String name) {
    public static final Codec<Signature> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Signature::id),
            Codec.STRING.fieldOf("name").forGetter(Signature::name)
    ).apply(instance, Signature::new));

    public static final StreamCodec<ByteBuf, Signature> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Signature::id,
            ByteBufCodecs.STRING_UTF8, Signature::name,
            Signature::new
    );

    public static Signature of(GameProfile profile) {
        return new Signature(profile.getId(), profile.getName());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Signature other && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
