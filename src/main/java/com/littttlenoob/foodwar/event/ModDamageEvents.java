package com.littttlenoob.foodwar.event;

import com.littttlenoob.foodwar.registry.ModDamageTypes;
import com.littttlenoob.foodwar.util.Constants;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** 统一调整 FoodWar 自定义伤害进入原版伤害流水线时的行为。 */
@EventBusSubscriber(modid = Constants.MODID)
public final class ModDamageEvents {

    @SubscribeEvent
    public static void onLivingIncomingDamage(
            LivingIncomingDamageEvent event
    ) {
        if (!event.getSource().is(ModDamageTypes.PEA)
                && !event.getSource().is(
                        ModDamageTypes.ZOMBIE_ATTACK
                )) {
            return;
        }

        /*
         * NeoForge 26.1.2 的 DamageContainer 不接受 0；而原版只有
         * invulnerableTime > 10 时才会进入 lastHurt 最大值比较分支。
         * 因此设置为允许的最小值 1，在伤害结算意义上等同于不产生无敌帧，
         * 也不会阻止紧接着到来的普通伤害。
         */
        event.setInvulnerabilityTicks(1);
    }

    private ModDamageEvents() {}
}
