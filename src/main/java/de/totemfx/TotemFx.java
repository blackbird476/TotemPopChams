package de.totemfx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

public class TotemFx implements ClientModInitializer {
    private static final String[][] SOUNDS = {
        {"Aus", ""},
        {"Rakete", "entity.firework_rocket.launch"},
        {"Feuerwerk", "entity.firework_rocket.large_blast"},
        {"Donner", "entity.lightning_bolt.thunder"},
        {"Explosion", "entity.generic.explode"},
        {"Amboss", "block.anvil.land"},
        {"Level-Up", "entity.player.levelup"},
        {"Erfolg", "ui.toast.challenge_complete"},
        {"XP-Pling", "entity.experience_orb.pickup"},
        {"Treffer-Ding", "entity.arrow.hit_player"},
        {"Noten-Pling", "block.note_block.pling"},
        {"Amethyst", "block.amethyst_block.chime"},
        {"Glocke", "block.bell.use"},
        {"Beacon aus", "block.beacon.deactivate"},
        {"Wither", "entity.wither.spawn"},
        {"Drache", "entity.ender_dragon.growl"},
        {"Warden-Schrei", "entity.warden.sonic_boom"},
        {"Ghast", "entity.ghast.scream"},
        {"Wächter-Fluch", "entity.elder_guardian.curse"},
        {"Dorfbewohner", "entity.villager.no"},
        {"Schrei-Ziege", "entity.goat.screaming.ambient"},
        {"Katze", "entity.cat.ambient"},
        {"Mace-Schlag", "item.mace.smash_ground_heavy"},
        {"Dreizack-Blitz", "item.trident.thunder"},
        {"Windstoß", "entity.breeze.wind_burst"},
        {"Enderman-TP", "entity.enderman.teleport"},
        {"Glasbruch", "block.glass.break"},
        {"End-Portal", "block.end_portal.spawn"},
        {"Heilung", "entity.zombie_villager.cure"},
        {"Magie", "entity.evoker.prepare_summon"},
        {"Ding hoch", "entity.arrow.hit_player", "1.8"},
        {"Pling hoch", "block.note_block.pling", "2.0"},
        {"Amboss tief", "block.anvil.land", "0.6"},
        {"Schwein", "entity.pig.death"},
    };
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("totemfx.txt");
    /** Gegner, die du kürzlich getroffen hast -> Zeitpunkt. */
    private static final Map<UUID, Long> targets = new HashMap<>();
    /** 0 = Pop, 1 = Kill, 2 = eigener Tod. Wert = Eintrag in SOUNDS. */
    static final int[] chosen = {1, 3, 14};
    static boolean allSounds = true;
    static boolean chams = true;
    static boolean killFx = true;
    private static boolean wasDead = false;

    static String soundName(int slot) { return SOUNDS[chosen[slot]][0]; }
    static void test(int slot) { play(SOUNDS[chosen[slot]]); }

    static void reset() {
        chosen[0] = 1;
        chosen[1] = 3;
        chosen[2] = 14;
        allSounds = chams = killFx = true;
        save();
    }

    /** Wahr, wenn die Mod bei diesem Pop ihren eigenen Sound spielt. */
    public static boolean replacesTotemSound(ClientboundEntityEventPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (!allSounds || chosen[0] == 0 || mc.level == null) return false;
        return packet.getEntity(mc.level) instanceof AbstractClientPlayer p
            && p != mc.player && targets.containsKey(p.getUUID());
    }
    static void change(int slot, int step) {
        chosen[slot] = Math.floorMod(chosen[slot] + step, SOUNDS.length);
        save();
        test(slot);
    }

    @Override
    public void onInitializeClient() {
        load();
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                long now = System.currentTimeMillis();
                if (entity instanceof Player) {
                    targets.put(entity.getUUID(), now);
                } else if (entity.getClass().getSimpleName().equals("EndCrystal")) {
                    for (Player p : level.players()) {
                        if (p != player && p.distanceTo(entity) < 10) targets.put(p.getUUID(), now);
                    }
                }
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null) { targets.clear(); return; }
            boolean dead = mc.player != null && mc.player.isDeadOrDying();
            if (dead && !wasDead) test(2);
            wasDead = dead;
            targets.values().removeIf(t -> System.currentTimeMillis() - t > 8000);
            for (AbstractClientPlayer p : java.util.List.copyOf(mc.level.players())) {
                if (p.isDeadOrDying()) kill(p);
            }
        });

    }

    public static void onEntityEvent(ClientboundEntityEventPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(packet.getEntity(mc.level) instanceof AbstractClientPlayer p) || p == mc.player) return;
        if (packet.getEventId() == 35 && targets.containsKey(p.getUUID())) {
            targets.put(p.getUUID(), System.currentTimeMillis());
            test(0);
            if (chams) Ghost.spawn(mc.level, p, 0.04, 40);
        } else if (packet.getEventId() == 3) {
            kill(p);
        }
    }

    private static void kill(AbstractClientPlayer p) {
        if (targets.remove(p.getUUID()) == null) return;
        if (killFx) Ghost.spawn(Minecraft.getInstance().level, p, 0.25, 60);
        test(1);
    }

    private static void play(String[] entry) {
        String id = entry[1];
        float pitch = entry.length > 2 ? Float.parseFloat(entry[2]) : 1.0f;
        if (!allSounds || id.isEmpty()) return;
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0f));
    }

    private static void load() {
        try {
            String[] v = Files.readString(CONFIG).trim().split(",");
            if (v.length != 6) return;
            for (int i = 0; i < 3; i++) chosen[i] = Math.clamp(Integer.parseInt(v[i]), 0, SOUNDS.length - 1);
            allSounds = Boolean.parseBoolean(v[3]);
            chams = Boolean.parseBoolean(v[4]);
            killFx = Boolean.parseBoolean(v[5]);
        } catch (IOException | NumberFormatException ignored) { }
    }

    static void save() {
        try {
            Files.writeString(CONFIG, chosen[0] + "," + chosen[1] + "," + chosen[2] + "," + allSounds + "," + chams + "," + killFx);
        } catch (IOException ignored) { }
    }
}
