package dev.venom;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerModelPart;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;

/** A fake player that only exists on your screen. */
public class CloneEntity extends OtherClientPlayerEntity {
    private final boolean mySkin;

    public CloneEntity(ClientWorld world, GameProfile profile, boolean mySkin) {
        super(world, profile);
        this.mySkin = mySkin;
    }

    @Override
    public Identifier getSkinTexture() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mySkin && mc.player != null ? mc.player.getSkinTexture() : super.getSkinTexture();
    }

    @Override
    public String getModel() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mySkin && mc.player != null ? mc.player.getModel() : super.getModel();
    }

    @Override
    public boolean isPartVisible(PlayerModelPart part) {
        return true;
    }
}
