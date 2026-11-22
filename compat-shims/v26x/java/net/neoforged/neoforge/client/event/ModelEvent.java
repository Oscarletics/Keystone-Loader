package net.neoforged.neoforge.client.event;

import java.util.Map;
import java.util.Objects;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;

/** Official 26.x model events. */
public abstract class ModelEvent extends Event {
    public ModelEvent() {}

    public static class RegisterLoaders extends ModelEvent implements IModBusEvent {
        private final Map<Identifier, UnbakedModelLoader<?>> loaders;

        public RegisterLoaders(Map<Identifier, UnbakedModelLoader<?>> loaders) {
            this.loaders = loaders;
        }

        public void register(Identifier id, UnbakedModelLoader<?> loader) {
            Objects.requireNonNull(id, "loader id");
            Objects.requireNonNull(loader, "loader");
            if (loaders.putIfAbsent(id, loader) != null) {
                throw new IllegalStateException("Duplicate unbaked model loader " + id);
            }
        }
    }

    public static class RegisterStandalone extends ModelEvent implements IModBusEvent {
        private final Map<StandaloneModelKey<?>, UnbakedStandaloneModel<?>> models;

        public RegisterStandalone(Map<StandaloneModelKey<?>, UnbakedStandaloneModel<?>> models) {
            this.models = models;
        }

        public <T> void register(StandaloneModelKey<T> key, UnbakedStandaloneModel<T> model) {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(model, "model");
            models.put(key, model);
        }
    }

    public static class ModifyBakingResult extends ModelEvent implements IModBusEvent {
        private final ModelBakery.BakingResult bakingResult;
        private final MaterialBaker materialBaker;
        private final SpriteLoader.Preparations blockAtlasPreparations;
        private final SpriteLoader.Preparations itemAtlasPreparations;
        private final ModelBakery modelBakery;

        public ModifyBakingResult(ModelBakery.BakingResult bakingResult, MaterialBaker materialBaker,
                SpriteLoader.Preparations blockAtlasPreparations, SpriteLoader.Preparations itemAtlasPreparations,
                ModelBakery modelBakery) {
            this.bakingResult = bakingResult;
            this.materialBaker = materialBaker;
            this.blockAtlasPreparations = blockAtlasPreparations;
            this.itemAtlasPreparations = itemAtlasPreparations;
            this.modelBakery = modelBakery;
        }

        public ModelBakery.BakingResult getBakingResult() { return bakingResult; }
        public MaterialBaker getMaterialBaker() { return materialBaker; }
        public SpriteLoader.Preparations getBlockAtlasPreparations() { return blockAtlasPreparations; }
        public SpriteLoader.Preparations getItemAtlasPreparations() { return itemAtlasPreparations; }
        public ModelBakery getModelBakery() { return modelBakery; }
    }

    public static class BakingCompleted extends ModelEvent implements IModBusEvent {
        private final ModelManager modelManager;
        private final ModelBakery.BakingResult bakingResult;
        private final ModelBakery modelBakery;

        public BakingCompleted(ModelManager modelManager, ModelBakery.BakingResult bakingResult, ModelBakery modelBakery) {
            this.modelManager = modelManager;
            this.bakingResult = bakingResult;
            this.modelBakery = modelBakery;
        }

        public ModelManager getModelManager() { return modelManager; }
        public ModelBakery.BakingResult getBakingResult() { return bakingResult; }
        public ModelBakery getModelBakery() { return modelBakery; }
    }
}
