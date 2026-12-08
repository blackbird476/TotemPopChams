package de.totemfx;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;

/** Kleiner, durchsichtiger Geist eines Spielers, die nur auf deinem Client existiert. */
public class Ghost extends RemotePlayer {
    private static int nextId = -100000;
    private final PlayerSkin skin;
    private final double rise;
    private int life;

    private Ghost(ClientLevel level, AbstractClientPlayer source, double rise, int life) {
        super(level, new GameProfile(UUID.randomUUID(), source.getName().getString()));
        this.skin = source.getSkin();
        this.rise = rise;
        this.life = life;
        setId(nextId--);
        copyPosition(source);
        yBodyRot = yBodyRotO = source.yBodyRot;
        yHeadRot = yHeadRotO = source.yHeadRot;
        getAttribute(Attributes.SCALE).setBaseValue(0.6);
        noPhysics = true;
        setNoGravity(true);
    }

    public static void spawn(ClientLevel level, AbstractClientPlayer source, double rise, int life) {
        level.addEntity(new Ghost(level, source, rise, life));
    }

    @Override
    public void tick() {
        if (--life <= 0) { discard(); return; }
        setPos(getX(), getY() + rise, getZ());
    }

    @Override public PlayerSkin getSkin() { return skin; }
    // Unsichtbar, aber für dich sichtbar = durchsichtig gezeichnet
    @Override public boolean isInvisible() { return true; }
    @Override public boolean isInvisibleTo(Player viewer) { return false; }
    @Override public boolean isModelPartShown(PlayerModelPart part) { return true; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
}
