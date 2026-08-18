package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.util.Constants;
import com.littttlenoob.foodwar.util.tag.Faction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>>
            ATTACHMENT_TYPES =
            DeferredRegister.create(
                    NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
                    Constants.MODID
            );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Faction>> FACTION =
            ATTACHMENT_TYPES.register(
                    "faction",
                    () -> AttachmentType
                            .builder(() -> Faction.NEUTRAL)
                            .serialize(
                                    Faction.CODEC.fieldOf("value")
                            )
                            .build()
            );

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }

    private ModAttachments() {}
}
