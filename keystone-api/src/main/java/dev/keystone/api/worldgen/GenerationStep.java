package dev.keystone.api.worldgen;

/** When a feature is placed during chunk generation (vanilla's decoration steps, in order). */
public enum GenerationStep {
    /** */ RAW_GENERATION, /** */ LAKES, /** */ LOCAL_MODIFICATIONS, /** */ UNDERGROUND_STRUCTURES, /** */ SURFACE_STRUCTURES,
    /** */ STRONGHOLDS, /** ores */ UNDERGROUND_ORES, /** */ UNDERGROUND_DECORATION, /** */ FLUID_SPRINGS,
    /** plants, trees, flowers */ VEGETAL_DECORATION, /** */ TOP_LAYER_MODIFICATION
}
