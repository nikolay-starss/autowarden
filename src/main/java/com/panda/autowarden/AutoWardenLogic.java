package com.panda.autowarden;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class AutoWardenLogic {
    private static final MinecraftClient client = MinecraftClient.getInstance();
    private static int cooldown = 0;
    private static int lootedChests = 0;
    private static BlockPos currentTarget = null;
    private static boolean waitingForChest = false;
    private static boolean waitingForDump = false;
    private static int guiTimeout = 0;
    private static boolean returningHome = false;
    private static boolean sentTp = false;
    private static int stuckCounter = 0;
    private static Vec3d lastPos = Vec3d.ZERO;

    public static void tick() {
        if (client.player == null || client.world == null) return;
        if (client.currentScreen != null) return;
        if (cooldown > 0) { cooldown--; return; }

        Config cfg = Config.get();
        ClientPlayerEntity p = client.player;

        if (waitingForChest) {
            if (client.currentScreen instanceof GenericContainerScreen screen) {
                lootChest(screen);
                client.player.closeHandledScreen();
                waitingForChest = false;
                lootedChests++;
                cooldown = 10;
            } else if (--guiTimeout <= 0) {
                waitingForChest = false;
                cooldown = 20;
            }
            return;
        }

        if (waitingForDump) {
            if (client.currentScreen instanceof GenericContainerScreen screen) {
                depositToChest(screen);
                client.player.closeHandledScreen();
                waitingForDump = false;
                returningHome = false;
                lootedChests = 0;
                sentTp = false;
                cooldown = 20;
            } else if (--guiTimeout <= 0) {
                waitingForDump = false;
                returningHome = false;
                sentTp = false;
                cooldown = 20;
            }
            return;
        }

        if (cfg.autoEat && p.getHungerManager().getFoodLevel() < cfg.eatThreshold) {
            int slot = findFoodSlot(p);
            if (slot >= 0) {
                p.getInventory().setSelectedSlot(slot);
                client.options.useKey.setPressed(true);
                cooldown = 40;
                return;
            }
        }

        if (cfg.autoInvisibility && !p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY)) {
            int slot = findPotionSlot(p, "invisibility");
            if (slot >= 0) {
                p.getInventory().setSelectedSlot(slot);
                client.options.useKey.setPressed(true);
                cooldown = 40;
                return;
            }
        }

        if (cfg.autoWarden) {
            if (lootedChests >= cfg.chestsBeforeReturn || isInventoryFull(p)) {
                returningHome = true;
            }

            if (returningHome) {
                if (!sentTp) {
                    sendCommand(cfg.homeCommand + " " + cfg.homeName);
                    sentTp = true;
                    cooldown = 60;
                    return;
                }
                BlockPos dumpChest = findNearestChest(p, 8);
                if (dumpChest != null) {
                    openChest(p, dumpChest);
                    waitingForDump = true;
                    guiTimeout = 60;
                }
                return;
            }

            if (!sentTp) {
                sendCommand(cfg.tpCommand + " " + cfg.tpName);
                sentTp = true;
                cooldown = 60;
                return;
            }

            if (currentTarget == null || !isChestAt(currentTarget)) {
                currentTarget = findNearestChest(p, cfg.scanRadius);
            }
            if (currentTarget != null) {
                Vec3d target = Vec3d.ofCenter(currentTarget);
                if (p.getEntityPos().distanceTo(target) > 2.5) {
                    moveToward(p, target);
                    if (p.getEntityPos().distanceTo(lastPos) < 0.05) {
                        stuckCounter++;
                        if (stuckCounter > cfg.stuckTicks) {
                            client.options.jumpKey.setPressed(true);
                            stuckCounter = 0;
                        }
                    } else {
                        stuckCounter = 0;
                    }
                    lastPos = p.getEntityPos();
                } else {
                    openChest(p, currentTarget);
                    waitingForChest = true;
                    guiTimeout = 60;
                    currentTarget = null;
                }
            }
        }
    }

    private static void sendCommand(String cmd) {
        if (client.player == null) return;
        client.player.networkHandler.sendChatCommand(cmd);
    }

    private static void lootChest(GenericContainerScreen screen) {
        GenericContainerScreenHandler handler = screen.getScreenHandler();
        int chestSlots = handler.getRows() * 9;
        ClientPlayerEntity p = client.player;
        for (int i = 0; i < chestSlots; i++) {
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            client.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, p);
        }
    }

    private static void depositToChest(GenericContainerScreen screen) {
        GenericContainerScreenHandler handler = screen.getScreenHandler();
        ClientPlayerEntity p = client.player;
        int chestSlots = handler.getRows() * 9;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = handler.getSlot(chestSlots + i).getStack();
            if (stack.isEmpty()) continue;
            String id = stack.getItem().toString();
            if (id.contains("potion") || id.contains("sword") || id.contains("pickaxe")
                || id.contains("axe") || id.contains("shovel") || id.contains("helmet")
                || id.contains("chestplate") || id.contains("leggings") || id.contains("boots")) continue;
            if (stack.get(DataComponentTypes.FOOD) != null) continue;
            client.interactionManager.clickSlot(handler.syncId, chestSlots + i, 0, SlotActionType.QUICK_MOVE, p);
        }
    }

    private static void openChest(ClientPlayerEntity p, BlockPos pos) {
        p.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket(
            Hand.MAIN_HAND,
            new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(pos), net.minecraft.util.math.Direction.UP, pos, false),
            0));
    }

    private static int findFoodSlot(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).get(DataComponentTypes.FOOD) != null) return i;
        }
        return -1;
    }

    private static int findPotionSlot(ClientPlayerEntity p, String name) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).getItem().toString().contains(name)) return i;
        }
        return -1;
    }

    private static BlockPos findNearestChest(ClientPlayerEntity p, int radius) {
        BlockPos origin = p.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) {
            if (isChestAt(pos)) {
                double d = p.getEntityPos().squaredDistanceTo(Vec3d.ofCenter(pos));
                if (d < bestDist) { bestDist = d; best = pos.toImmutable(); }
            }
        }
        return best;
    }

    private static boolean isChestAt(BlockPos pos) {
        if (client.world == null) return false;
        BlockEntity be = client.world.getBlockEntity(pos);
        return be instanceof ChestBlockEntity;
    }

    private static boolean isInventoryFull(ClientPlayerEntity p) {
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getStack(i).isEmpty()) return false;
        }
        return true;
    }

    private static void moveToward(ClientPlayerEntity p, Vec3d target) {
        Vec3d dir = target.subtract(p.getEntityPos());
        float yaw = (float)(Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90);
        p.setYaw(yaw);
        p.setPitch(0);
        client.options.forwardKey.setPressed(true);
        client.options.sprintKey.setPressed(true);
    }
}
