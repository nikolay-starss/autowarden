package com.panda.autowarden;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import java.util.*;

public class WalkTrainer {
    public static class Sample {
        public float yaw, pitch;
        public boolean forward, back, left, right, sprint, sneak, jump;
        public int delay;
    }

    public static final List<Sample> recording = new ArrayList<>();
    public static boolean isRecording = false;
    public static boolean isPlaying = false;
    public static boolean isPaused = false;
    private static int playIndex = 0;
    private static int tickCounter = 0;

    public static void startRecording() {
        recording.clear();
        isRecording = true;
        isPlaying = false;
        isPaused = false;
        playIndex = 0;
        tickCounter = 0;
    }

    public static void stopRecording() {
        isRecording = false;
        isPaused = false;
    }

    public static void pauseRecording() {
        isPaused = !isPaused;
    }

    public static void startPlayback() {
        if (recording.isEmpty()) return;
        isPlaying = true;
        playIndex = 0;
        tickCounter = 0;
    }

    public static void stopPlayback() {
        isPlaying = false;
    }

    public static String getStatus() {
        if (isRecording && isPaused) return "REC PAUSED";
        if (isRecording) return "REC ON";
        if (isPlaying) return "PLAY";
        return "IDLE";
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null) return;
        ClientPlayerEntity p = client.player;

        if (isRecording) {
            if (isPaused) return;
            Sample s = new Sample();
            s.yaw = p.getYaw();
            s.pitch = p.getPitch();
            s.forward = client.options.forwardKey.isPressed();
            s.back = client.options.backKey.isPressed();
            s.left = client.options.leftKey.isPressed();
            s.right = client.options.rightKey.isPressed();
            s.sprint = client.options.sprintKey.isPressed();
            s.sneak = client.options.sneakKey.isPressed();
            s.jump = client.options.jumpKey.isPressed();
            s.delay = 1;
            recording.add(s);
            return;
        }

        if (isPlaying && !recording.isEmpty()) {
            Sample s = recording.get(playIndex);
            if (tickCounter >= s.delay) {
                p.setYaw(s.yaw);
                p.setPitch(s.pitch);
                client.options.forwardKey.setPressed(s.forward);
                client.options.backKey.setPressed(s.back);
                client.options.leftKey.setPressed(s.left);
                client.options.rightKey.setPressed(s.right);
                client.options.sprintKey.setPressed(s.sprint);
                client.options.sneakKey.setPressed(s.sneak);
                client.options.jumpKey.setPressed(s.jump);
                playIndex = (playIndex + 1) % recording.size();
                tickCounter = 0;
            } else {
                tickCounter++;
            }
        }
    }
}
