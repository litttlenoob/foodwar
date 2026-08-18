package com.littttlenoob.foodwar.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class ItemDropper {

    public static void dropItemDouble(ServerLevel serverLevel, Vec3 pos, ItemStack itemStack) {
        if (itemStack.isEmpty()) return;
        ItemEntity itemEntity = new ItemEntity(serverLevel, pos.x, pos.y, pos.z, itemStack);
        serverLevel.addFreshEntity(itemEntity);
    }

    public static void dropItemMotion(ServerLevel serverLevel, Vec3 pos, ItemStack itemStack, Vec3 motion) {
        if (itemStack.isEmpty()) return;
        ItemEntity itemEntity = new ItemEntity(serverLevel, pos.x, pos.y, pos.z, itemStack, motion.x, motion.y, motion.z);
        serverLevel.addFreshEntity(itemEntity);
    }
}
