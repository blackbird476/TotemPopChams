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
        {"Ding hoch", "entity.arrow.hit_player", "1.8"},
        {"Treffer-Ding", "entity.arrow.hit_player"},
        {"XP-Pling", "entity.experience_orb.pickup"},
        {"Pling hoch", "block.note_block.pling", "2.0"},
        {"Level-Up", "entity.player.levelup"},
        {"Erfolg", "ui.toast.challenge_complete"},
        {"Kritischer Treffer", "entity.player.attack.crit"},
        {"Schild bricht", "item.shield.break"},
        {"Glasbruch", "block.glass.break"},
        {"Amboss", "block.anvil.land"},
        {"Mace-Schlag", "item.mace.smash_ground_heavy"},
        {"Rakete", "entity.firework_rocket.launch"},
        {"Feuerwerk", "entity.firework_rocket.large_blast"},
        {"Funkeln", "entity.firework_rocket.twinkle"},
        {"Explosion", "entity.generic.explode"},
        {"Donner", "entity.lightning_bolt.thunder"},
        {"Dreizack-Blitz", "item.trident.thunder"},
        {"Windstoß", "entity.breeze.wind_burst"},
        {"Enderman-TP", "entity.enderman.teleport"},
        {"Amethyst", "block.amethyst_block.chime"},
        {"Glocke", "block.bell.use"},
        {"Anker leer", "block.respawn_anchor.deplete"},
        {"Warden-Schrei", "entity.warden.sonic_boom"},
        {"Wither", "entity.wither.spawn"},
        {"Pump-Shotgun", "totemfx:shotgun"},
        {"Headshot-Ding", "totemfx:headshot"},
        {"8-Bit-Kill", "totemfx:retro"},
        {"Bass-Boom", "totemfx:bassboom"},
        {"Laser", "totemfx:laser"},
        {"Eigener Sound 1", "totemfx:eigen1"},
        {"Eigener Sound 2", "totemfx:eigen2"},
        {"Totem (Resourcepack)", "item.totem.use"},
        {"Stelifox-Shotgun", "totemfx:stelifox"},
    };
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("totemfx-v2.txt");
    /** Gegner, die du kürzlich getroffen hast -> Zeitpunkt. */
    private static final Map<UUID, Long> targets = new HashMap<>();
    /** 0 = Pop, 1 = Kill, 2 = eigener Tod. Wert = Eintrag in SOUNDS. */
    static final int[] chosen = {1, 16, 24};
    static boolean allSounds = true;
    /** Lautstärke 0.0 bis 1.0, gleiche Reihenfolge wie chosen. */
    static final float[] volume = {1f, 1f, 1f};
    static boolean chams = true;
    static final String[] ANIMS = {"Aus", "Arme ausbreiten", "Hände zum Himmel", "Drehen", "Versinken", "Winken"};
    static int killAnim = 1;
    static int popAnim = 0;
    private static boolean wasDead = false;

    static String soundName(int slot) { return SOUNDS[chosen[slot]][0]; }
    static void test(int slot) { play(SOUNDS[chosen[slot]], volume[slot]); }

    static void reset() {
        chosen[0] = 1;
        chosen[1] = 16;
        chosen[2] = 24;
        allSounds = chams = true;
        killAnim = 1;
        popAnim = 0;
        java.util.Arrays.fill(volume, 1f);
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
            Ghost.removeExpired();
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
            if (chams) Ghost.spawn(mc.level, p, popAnim == 4 ? -0.025 : 0.04, 40, popAnim);
        } else if (packet.getEventId() == 3) {
            kill(p);
        }
    }

    private static void kill(AbstractClientPlayer p) {
        if (targets.remove(p.getUUID()) == null) return;
        if (killAnim != 0) {
            double rise = killAnim == 4 ? -0.025 : 0.015;
            Ghost.spawn(Minecraft.getInstance().level, p, rise, 60, killAnim);
        }
        test(1);
    }

    private static void play(String[] entry, float loudness) {
        String id = entry[1];
        float pitch = entry.length > 2 ? Float.parseFloat(entry[2]) : 1.0f;
        if (!allSounds || id.isEmpty()) return;
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.parse(id));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, loudness));
    }

    private static void load() {
        try {
            String[] v = Files.readString(CONFIG).trim().split(",");
            if (v.length < 6) return;
            for (int i = 0; i < 3; i++) chosen[i] = Math.clamp(Integer.parseInt(v[i]), 0, SOUNDS.length - 1);
            allSounds = Boolean.parseBoolean(v[3]);
            chams = Boolean.parseBoolean(v[4]);
            killAnim = Math.clamp(Integer.parseInt(v[5]), 0, ANIMS.length - 1);
            if (v.length > 6) popAnim = Math.clamp(Integer.parseInt(v[6]), 0, ANIMS.length - 1);
            if (v.length > 9) {
                for (int i = 0; i < 3; i++) volume[i] = Math.clamp(Float.parseFloat(v[7 + i]), 0f, 1f);
            }
        } catch (IOException | NumberFormatException ignored) { }
    }

    static void save() {
        try {
            Files.writeString(CONFIG, chosen[0] + "," + chosen[1] + "," + chosen[2] + "," + allSounds + "," + chams + "," + killAnim + "," + popAnim + "," + volume[0] + "," + volume[1] + "," + volume[2]);
        } catch (IOException ignored) { }
    }
}
