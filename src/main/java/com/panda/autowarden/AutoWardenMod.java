package com.panda.autowarden;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class AutoWardenMod implements ClientModInitializer {
    private static KeyBinding toggleAuto;
    private static KeyBinding toggleTrainer;
    private static KeyBinding startRec;
    private static KeyBinding stopRec;

    @Override
    public void onInitializeClient() {
        toggleAuto = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.autowarden.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.autowarden"));
        toggleTrainer = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.autowarden.trainer", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_T, "category.autowarden"));
        startRec = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.autowarden.record", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.autowarden"));
        stopRec = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.autowarden.stop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.autowarden"));


        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleAuto.wasPressed()) {
                Config c = Config.get();
                c.autoWarden = !c.autoWarden;
                c.save();
            }
            while (toggleTrainer.wasPressed()) {
                Config c = Config.get();
                c.walkTrainer = !c.walkTrainer;
                if (c.walkTrainer) WalkTrainer.startPlayback(); else WalkTrainer.stopPlayback();
                c.save();
            }
            while (startRec.wasPressed()) WalkTrainer.startRecording();
            while (stopRec.wasPressed()) WalkTrainer.stopRecording();

            if (Config.get().walkTrainer) WalkTrainer.tick(client);
            AutoWardenLogic.tick();
        });
    }
}
