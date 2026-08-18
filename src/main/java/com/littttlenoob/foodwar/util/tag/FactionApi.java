package com.littttlenoob.foodwar.util.tag;

import com.littttlenoob.foodwar.entity.plant.PlantEntity;
import com.littttlenoob.foodwar.entity.zombie.ZombieEntity;
import com.littttlenoob.foodwar.registry.ModAttachments;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class FactionApi {

    private FactionApi() {}

    public static Faction getFaction(Entity entity) {
        /*
         * 第一优先级：读取单个实体的阵营覆盖。
         * 没有写入过 Attachment 时返回 null，不会创建 Attachment。
         */
        Faction override =
                entity.getExistingDataOrNull(ModAttachments.FACTION);

        if (override != null) {
            return override;
        }

        /*
         * 第二优先级：FoodWar 自定义实体的默认阵营。
         */
        if (entity instanceof PlantEntity) {
            return Faction.PLANT;
        }

        if (entity instanceof ZombieEntity) {
            return Faction.ZOMBIE;
        }

        /*
         * 第三优先级：原版实体类型的默认阵营。
         *
         * 使用原版 EntityType Tag，不需要逐个判断
         * EntityType.ZOMBIE、EntityType.HUSK 等。
         */
        if (entity.is(EntityTypeTags.UNDEAD)) {
            return Faction.ZOMBIE;
        }

        if (entity.is(EntityType.PLAYER)) {
            return Faction.PLANT;
        }

        /*
         * 没有任何规则时才属于中立阵营。
         */
        return Faction.NEUTRAL;
    }

    public static void setFaction(
            Entity entity,
            Faction faction
    ) {
        entity.setData(
                ModAttachments.FACTION,
                faction
        );
    }
}