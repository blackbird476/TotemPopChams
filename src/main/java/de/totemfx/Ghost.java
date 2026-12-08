package de.totemfx;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;

/** Durchsichtiger Geist eines Spielers, die nur auf deinem Client existiert. */
public class Ghost extends RemotePlayer {
    private static int nextId = -100000;
    private final PlayerSkin skin;
    private final double rise;
    /** Alle Geister mit Ablaufzeit. */
    private static final List<Ghost> active = new ArrayList<>();
    private final long expires;
    /** 0 = keine Pose (Pop), 1-5 = Kill-Animation. */
    public int anim = 0;

    private Ghost(ClientLevel level, AbstractClientPlayer source, double rise, int life) {
        super(level, new GameProfile(UUID.randomUUID(), source.getName().getString()));
        this.skin = source.getSkin();
        this.rise = rise;
        this.expires = System.currentTimeMillis() + life * 50L;
        setId(nextId--);
        copyPosition(source);
        yBodyRot = yBodyRotO = source.yBodyRot;
        yHeadRot = yHeadRotO = source.yHeadRot;
        noPhysics = true;
        setNoGravity(true);
    }

    public static void spawn(ClientLevel level, AbstractClientPlayer source, double rise, int life, int anim) {
        Ghost ghost = new Ghost(level, source, rise, life);
        ghost.anim = anim;
        active.add(ghost);
        level.addEntity(ghost);
    }

    /**
     * Läuft unabhängig vom Tick des Geists: Manche Mods (z. B. Entity Culling)
     * ticken Figuren nicht, die man gerade nicht sieht.
     */
    static void removeExpired() {
        long now = System.currentTimeMillis();
        active.removeIf(ghost -> {
            if (now < ghost.expires) return false;
            ghost.discard();
            return true;
        });
    }

    @Override
    public void tick() {
        setPos(getX(), getY() + rise, getZ());
        yBodyRotO = yBodyRot;
        yHeadRotO = yHeadRot;
        if (anim == 3) { // Drehen
            yBodyRot += 15;
            yHeadRot += 15;
        }
    }

    @Override public PlayerSkin getSkin() { return skin; }
    // Unsichtbar, aber für dich sichtbar = durchsichtig gezeichnet
    @Override public boolean isInvisible() { return true; }
    @Override public boolean isInvisibleTo(Player viewer) { return false; }
    @Override public boolean isModelPartShown(PlayerModelPart part) { return true; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
}
