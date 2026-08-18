package com.littttlenoob.foodwar.registry;


import com.littttlenoob.foodwar.entity.plant.snow_pea.SnowPeaEntity;
import com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie.ModernNormalZombieEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = Constants.MODID)
public class ModEntityAttributes {

    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(
                ModEntities.SNOW_PEA.get(),
                SnowPeaEntity.createAttributes().build()
        );
        event.put(
                ModEntities.MODERN_NORMAL_ZOMBIE.get(),
                ModernNormalZombieEntity.createAttributes().build()
        );
    }
}
