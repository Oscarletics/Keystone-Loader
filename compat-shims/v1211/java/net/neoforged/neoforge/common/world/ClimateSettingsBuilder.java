package net.neoforged.neoforge.common.world;

import net.minecraft.world.level.biome.Biome;

public class ClimateSettingsBuilder {
    private boolean hasPrecipitation; private float temperature; private Biome.TemperatureModifier temperatureModifier; private float downfall;
    private ClimateSettingsBuilder(boolean p, float t, Biome.TemperatureModifier m, float d) { hasPrecipitation = p; temperature = t; temperatureModifier = m; downfall = d; }
    public static ClimateSettingsBuilder copyOf(Biome.ClimateSettings s) { return create(s.hasPrecipitation(), s.temperature(), s.temperatureModifier(), s.downfall()); }
    public static ClimateSettingsBuilder create(boolean p, float t, Biome.TemperatureModifier m, float d) { return new ClimateSettingsBuilder(p, t, m, d); }
    public Biome.ClimateSettings build() { return new Biome.ClimateSettings(hasPrecipitation, temperature, temperatureModifier, downfall); }
    public boolean hasPrecipitation() { return hasPrecipitation; }
    public void setHasPrecipitation(boolean v) { hasPrecipitation = v; }
    public float getTemperature() { return temperature; }
    public void setTemperature(float v) { temperature = v; }
    public Biome.TemperatureModifier getTemperatureModifier() { return temperatureModifier; }
    public void setTemperatureModifier(Biome.TemperatureModifier v) { temperatureModifier = v; }
    public float getDownfall() { return downfall; }
    public void setDownfall(float v) { downfall = v; }
}
