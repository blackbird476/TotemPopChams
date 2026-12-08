package de.totemfx;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.components.AbstractSliderButton;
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
        soundRow(0, "Pop");
        soundRow(1, "Kill");
        soundRow(2, "Mein Tod");
        toggle(3, "Alle Sounds", () -> TotemFx.allSounds, () -> TotemFx.allSounds = !TotemFx.allSounds);
        toggle(4, "Pop-Geist", () -> TotemFx.chams, () -> TotemFx.chams = !TotemFx.chams);
        add(5, -100, 200, "Kill-Animation: " + TotemFx.ANIMS[TotemFx.killAnim], b -> {
            TotemFx.killAnim = (TotemFx.killAnim + 1) % TotemFx.ANIMS.length;
            TotemFx.save();
            b.setMessage(Component.literal("Kill-Animation: " + TotemFx.ANIMS[TotemFx.killAnim]));
        });
        add(6, -100, 200, "Pop-Animation: " + TotemFx.ANIMS[TotemFx.popAnim], b -> {
            TotemFx.popAnim = (TotemFx.popAnim + 1) % TotemFx.ANIMS.length;
            TotemFx.save();
            b.setMessage(Component.literal("Pop-Animation: " + TotemFx.ANIMS[TotemFx.popAnim]));
        });
        add(7, -100, 200, "Zurücksetzen", b -> {
            TotemFx.reset();
            rebuildWidgets();
        });
        add(8, -100, 200, "Fertig", b -> onClose());
    }

    private void soundRow(int slot, String label) {
        Button name = add(slot, -132, 162, label + ": " + TotemFx.soundName(slot), b -> TotemFx.test(slot));
        add(slot, -154, 20, "<", b -> change(slot, -1, label, name));
        add(slot, 32, 20, ">", b -> change(slot, 1, label, name));
        addRenderableWidget(new VolumeSlider(width / 2 + 56, rowY(slot), slot));
    }

    private void change(int slot, int step, String label, Button name) {
        TotemFx.change(slot, step);
        name.setMessage(Component.literal(label + ": " + TotemFx.soundName(slot)));
    }

    private void toggle(int row, String label, BooleanSupplier get, Runnable flip) {
        add(row, -100, 200, label + ": " + onOff(get.getAsBoolean()), b -> {
            flip.run();
            TotemFx.save();
            b.setMessage(Component.literal(label + ": " + onOff(get.getAsBoolean())));
        });
    }

    private Button add(int row, int x, int w, String label, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label), action)
            .bounds(width / 2 + x, rowY(row), w, 20).build());
    }

    private int rowY(int row) { return Math.max(4, height / 2 - 108) + row * 24; }

    private static class VolumeSlider extends AbstractSliderButton {
        private final int slot;

        VolumeSlider(int x, int y, int slot) {
            super(x, y, 98, 20, Component.empty(), TotemFx.volume[slot]);
            this.slot = slot;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Laut: " + Math.round(value * 100) + " %"));
        }

        @Override
        protected void applyValue() {
            TotemFx.volume[slot] = (float) value;
            TotemFx.save();
        }
    }

    private static String onOff(boolean value) { return value ? "An" : "Aus"; }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }
}
