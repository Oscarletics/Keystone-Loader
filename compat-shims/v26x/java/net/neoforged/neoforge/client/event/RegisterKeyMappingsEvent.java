package net.neoforged.neoforge.client.event;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

public class RegisterKeyMappingsEvent extends Event implements IModBusEvent {
    private final Options options;
    public RegisterKeyMappingsEvent(Options options) { this.options = options; }
    public void register(KeyMapping k) { dev.keystone.compat.GameHooks.addKeyMapping(k); }
    public void registerCategory(KeyMapping.Category category) { KeyMapping.Category.register(category.id()); }
    public void sortAndStoreCategories(List<KeyMapping.Category> categories) {}
}
