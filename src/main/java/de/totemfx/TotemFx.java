package de.totemfx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

public class TotemFx implements ClientModInitializer {
    private static final String[][] SOUNDS = {
        {"Rakete", "entity.firework_rocket.launch"},
        {"Amboss", "block.anvil.land"},
        {"Level-Up", "entity.player.levelup"},
        {"Glocke", "block.bell.use"},
        {"Wither", "entity.wither.spawn"},
    };
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("totemfx.txt");
    /** Gegner, die du kürzlich getroffen hast -> Zeitpunkt. */
    private static final Map<UUID, Long> targets = new HashMap<>();
    private static int selected = 0;
    static boolean chams = true;
    static boolean killFx = true;

    static String soundName() { return SOUNDS[selected][0]; }
    static void test() { play(SOUNDS[selected][1]); }
    static void nextSound() {
        selected = (selected + 1) % SOUNDS.length;
        save();
        test();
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
            targets.values().removeIf(t -> System.currentTimeMillis() - t > 8000);
            for (AbstractClientPlayer p : java.util.List.copyOf(mc.level.players())) {
                if (p.isDeadOrDying()) kill(p);
            }
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.startsWith(".tfx")) return true;
            String arg = message.substring(4).trim();
            if (arg.matches("[1-5]")) {
                selected = Integer.parseInt(arg) - 1;
                save();
                play(SOUNDS[selected][1]);
                say("Pop-Sound: " + SOUNDS[selected][0]);
            } else {
                say(".tfx 1 Rakete, 2 Amboss, 3 Level-Up, 4 Glocke, 5 Wither");
            }
            return false;
        });
    }

    public static void onEntityEvent(ClientboundEntityEventPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (!(packet.getEntity(mc.level) instanceof AbstractClientPlayer p) || p == mc.player) return;
        if (packet.getEventId() == 35 && targets.containsKey(p.getUUID())) {
            targets.put(p.getUUID(), System.currentTimeMillis());
            play(SOUNDS[selected][1]);
            if (chams) Ghost.spawn(mc.level, p, 0.0, 30);
        } else if (packet.getEventId() == 3) {
            kill(p);
        }
    }

    private static void kill(AbstractClientPlayer p) {
        if (targets.remove(p.getUUID()) == null || !killFx) return;
        Ghost.spawn(Minecraft.getInstance().level, p, 0.35, 50);
        play("entity.firework_rocket.large_blast");
        play("entity.lightning_bolt.thunder");
    }

    private static void play(String id) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, 1.0f));
    }

    private static void say(String text) {
        Minecraft.getInstance().player.sendSystemMessage(Component.literal("[TotemFX] " + text));
    }

    private static void load() {
        try {
            String[] v = Files.readString(CONFIG).trim().split(",");
            selected = Math.clamp(Integer.parseInt(v[0]), 0, 4);
            if (v.length == 3) {
                chams = Boolean.parseBoolean(v[1]);
                killFx = Boolean.parseBoolean(v[2]);
            }
        } catch (IOException | NumberFormatException ignored) { }
    }

    static void save() {
        try { Files.writeString(CONFIG, selected + "," + chams + "," + killFx); } catch (IOException ignored) { }
    }
}
