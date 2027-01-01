package dev.venom;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.SkinTextures;

/** A fake player that only exists on your screen. */
public class CloneEntity extends OtherClientPlayerEntity {
    private final boolean mySkin;

    public CloneEntity(ClientWorld world, GameProfile profile, boolean mySkin) {
        super(world, profile);
        this.mySkin = mySkin;
    }

    @Override
    public SkinTextures getSkin() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mySkin && mc.player != null ? mc.player.getSkin() : super.getSkin();
    }

    @Override
    public boolean isModelPartVisible(PlayerModelPart part) {
        return true;
    }
}
