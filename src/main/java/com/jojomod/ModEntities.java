package com.jojomod;

import com.jojomod.entity.StandEntity;
import com.jojomod.entity.ZeppeliEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, JojoMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ZeppeliEntity>> ZEPPELI = ENTITIES.register("zeppeli",
            () -> EntityType.Builder.of(ZeppeliEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build("zeppeli"));

    /** O corpo visivel do Stand (segue o dono, nao e salvo no mundo). */
    public static final DeferredHolder<EntityType<?>, EntityType<StandEntity>> STAND = ENTITIES.register("stand",
            () -> EntityType.Builder.<StandEntity>of(StandEntity::new, MobCategory.MISC)
                    .sized(0.5F, 1.8F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .noSave()
                    .fireImmune()
                    .build("stand"));
}
