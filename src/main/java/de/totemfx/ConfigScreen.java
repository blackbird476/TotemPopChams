package de.totemfx;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Component.literal("TotemFX"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        add(0, "Pop-Sound: " + TotemFx.soundName(), b -> {
            TotemFx.nextSound();
            b.setMessage(Component.literal("Pop-Sound: " + TotemFx.soundName()));
        });
        add(1, "Sound testen", b -> TotemFx.test());
        add(2, "Pop-Chams: " + onOff(TotemFx.chams), b -> {
            TotemFx.chams = !TotemFx.chams;
            TotemFx.save();
            b.setMessage(Component.literal("Pop-Chams: " + onOff(TotemFx.chams)));
        });
        add(3, "Kill-Animation: " + onOff(TotemFx.killFx), b -> {
            TotemFx.killFx = !TotemFx.killFx;
            TotemFx.save();
            b.setMessage(Component.literal("Kill-Animation: " + onOff(TotemFx.killFx)));
        });
        add(5, "Fertig", b -> onClose());
    }

    private void add(int row, String label, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(label), action)
            .bounds(width / 2 - 100, height / 4 + row * 24, 200, 20).build());
    }

    private static String onOff(boolean value) { return value ? "An" : "Aus"; }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }
}
