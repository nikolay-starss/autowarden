package com.panda.autowarden;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.BlockHitResult;

public class AutoWardenLogic {
    private static final MinecraftClient client = MinecraftClient.getInstance();
    private static BlockPos currentTarget = null;
    private static int cooldown = 0;
    private static boolean returningHome = false;
    private static boolean waitingForChest = false;
    private static boolean waitingForDump = false;
    private static int guiTimeout = 0;

    public static void tick() {
        if (client.player == null || client.world == null) return;
        Config cfg = Config.get();
        ClientPlayerEntity p = client.player;


        if (waitingForChest) {
            if (client.currentScreen instanceof GenericContainerScreen screen) {
                lootChest(screen);
                client.player.closeHandledScreen();
                waitingForChest = false;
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
                cooldown = 10;
            } else if (--guiTimeout <= 0) {
                waitingForDump = false;
                returningHome = false;
                cooldown = 20;
            }
            return;
        }

        if (cooldown > 0) { cooldown--; return; }

        if (cfg.autoEat && p.getHungerManager().getFoodLevel() < cfg.eatThreshold) {
            int slot = findFoodSlot(p);
            if (slot >= 0) {
                p.getInventory().selectedSlot = slot;
                client.options.useKey.setPressed(true);
                cooldown = 40;
                return;
            }
        }

        if (cfg.autoInvisibility && !p.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY)) {
            int slot = findPotionSlot(p, "invisibility");
            if (slot >= 0) {
                p.getInventory().selectedSlot = slot;
                client.options.useKey.setPressed(true);
                cooldown = 40;
                return;
            }
        }


        if (cfg.autoReturnHome && returningHome) {
            Vec3d home = parseCoords(cfg.homeCoords);
            Vec3d dump = parseCoords(cfg.dumpChestCoords);
            if (p.getPos().distanceTo(home) > 2.0) {
                moveToward(p, home);
            } else if (cfg.autoDump) {
                if (p.getPos().distanceTo(dump) > 2.5) {
                    moveToward(p, dump);
                } else {
                    openChest(p, BlockPos.ofFloored(dump));
                    waitingForDump = true;
                    guiTimeout = 60;
                }
            } else {
                returningHome = false;
            }
            return;
        }

        if (cfg.autoWarden) {
            if (currentTarget == null || !isChestAt(currentTarget)) {
                currentTarget = findNearestChest(p, 64);
            }
            if (currentTarget != null) {
                if (p.getPos().distanceTo(Vec3d.ofCenter(currentTarget)) > 2.5) {
                    moveToward(p, Vec3d.ofCenter(currentTarget));
                } else {
                    openChest(p, currentTarget);
                    waitingForChest = true;
                    guiTimeout = 60;
                    currentTarget = null;
                }
            }
            if (isInventoryFull(p)) {
                returningHome = true;
            }
        }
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
            if (id.contains("potion") || id.contains("sword") || id.contains("pickaxe") || id.contains("axe") || id.contains("shovel") || id.contains("helmet") || id.contains("chestplate") || id.contains("leggings") || id.contains("boots")) continue;
            if (stack.getItem().getFoodComponent() != null) continue;
            client.interactionManager.clickSlot(handler.syncId, chestSlots + i, 0, SlotActionType.QUICK_MOVE, p);
        }
    }

    private static void openChest(ClientPlayerEntity p, BlockPos pos) {
        p.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false)));
    }


    private static int findFoodSlot(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).getItem().getFoodComponent() != null) return i;
        }
        return -1;
    }

    private static int findPotionSlot(ClientPlayerEntity p, String name) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getStack(i).getItem().toString().contains(name)) return i;
        }
        return -1;
    }

    private static Vec3d parseCoords(String s) {
        String[] parts = s.split(",");
        return new Vec3d(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2]));
    }

    private static void moveToward(ClientPlayerEntity p, Vec3d target) {
        Vec3d dir = target.subtract(p.getPos());
        float yaw = (float)(Math.toDegrees(Math.atan2(dir.z, dir.x)) - 90);
        p.setYaw(yaw);
        p.setPitch(0);
        client.options.forwardKey.setPressed(true);
        client.options.sprintKey.setPressed(true);
    }

    private static BlockPos findNearestChest(ClientPlayerEntity p, int radius) {
        ClientWorld w = client.world;
        BlockPos origin = p.getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(origin.add(-radius, -radius, -radius), origin.add(radius, radius, radius))) {
            if (isChestAt(pos)) {
                double d = p.getPos().squaredDistanceTo(Vec3d.ofCenter(pos));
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
}
