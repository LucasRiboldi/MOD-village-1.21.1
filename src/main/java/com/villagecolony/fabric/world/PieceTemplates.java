package com.villagecolony.fabric.world;

import com.mojang.serialization.JsonOps;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.Identifier;

import java.util.Optional;

/** O molde de cada peça da vila gerada, pelo {@code location} que o codec público dela expõe. */
public final class PieceTemplates {

    private PieceTemplates() {
    }

    /** O molde da peça; vazio na peça sem molde (enfeite de feature). */
    public static Optional<StructureTemplate> templateOf(StructurePoolElement element, StructureTemplateManager templates,
                                                         DynamicRegistryManager registries) {
        return locationOf(element, registries).flatMap(templates::getTemplate);
    }

    /** O nome do molde da peça. */
    public static Optional<Identifier> locationOf(StructurePoolElement element, DynamicRegistryManager registries) {
        return StructurePoolElement.CODEC.encodeStart(registries.getOps(JsonOps.INSTANCE), element).result()
                .filter(json -> json.isJsonObject() && json.getAsJsonObject().has("location"))
                .map(json -> json.getAsJsonObject().get("location"))
                .filter(location -> location.isJsonPrimitive())
                .map(location -> Identifier.tryParse(location.getAsString()));
    }
}
