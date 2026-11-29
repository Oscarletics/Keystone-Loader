
package dev.keystone.compat.mixin.neo;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Composites vanilla HUD extractors with layers registered on {@link RegisterGuiLayersEvent}, matching
 * NeoForge's {@code Hud} patch (unsplit hotbar decorations stay under {@link VanillaGuiLayers#HOTBAR};
 * the other vanilla ids are anchors so mods can insert above or below them).
 */
@Mixin(Hud.class)
public abstract class HudMixin implements dev.keystone.compat.neoforge.HudAccess {
    @Shadow @Final private Minecraft minecraft;
    @Shadow public abstract boolean isHidden();
    @Shadow protected abstract void extractCameraOverlays(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractHotbarAndDecorations(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractEffects(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractBossOverlay(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractSleepOverlay(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractDemoOverlay(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractScoreboardSidebar(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractOverlayMessage(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractTitle(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractChat(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractTabList(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker);
    @Shadow protected abstract void extractSubtitleOverlay(GuiGraphicsExtractor graphics, boolean inGameUi);

    @Unique private final GuiLayerManager keystone$layers = new GuiLayerManager();
    @Unique private boolean keystone$modded;
    @Unique public int leftHeight;
    @Unique public int rightHeight;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void keystone$registerVanilla(Minecraft minecraft, CallbackInfo ci) {
        java.util.function.BooleanSupplier hudVisible = () -> !isHidden();
        java.util.function.BooleanSupplier survivalVisible = () -> this.minecraft.gameMode != null && this.minecraft.gameMode.canHurtPlayer() && hudVisible.getAsBoolean();
        GuiLayerManager m = keystone$layers;
        m.add(VanillaGuiLayers.CAMERA_OVERLAYS, this::extractCameraOverlays, hudVisible);
        m.add(VanillaGuiLayers.CROSSHAIR, this::extractCrosshair, hudVisible);
        m.add(VanillaGuiLayers.AFTER_CAMERA_DECORATIONS, (g, t) -> g.nextStratum(), hudVisible);
        m.add(VanillaGuiLayers.HOTBAR, this::extractHotbarAndDecorations, hudVisible);
        m.add(VanillaGuiLayers.PLAYER_HEALTH, (g, t) -> {}, survivalVisible);
        m.add(VanillaGuiLayers.ARMOR_LEVEL, (g, t) -> {}, survivalVisible);
        m.add(VanillaGuiLayers.FOOD_LEVEL, (g, t) -> {}, survivalVisible);
        m.add(VanillaGuiLayers.VEHICLE_HEALTH, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.AIR_LEVEL, (g, t) -> {}, survivalVisible);
        m.add(VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.EXPERIENCE_LEVEL, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.CONTEXTUAL_INFO_BAR, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.SELECTED_ITEM_NAME, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.SPECTATOR_TOOLTIP, (g, t) -> {}, hudVisible);
        m.add(VanillaGuiLayers.EFFECTS, this::extractEffects, hudVisible);
        m.add(VanillaGuiLayers.BOSS_OVERLAY, this::extractBossOverlay, hudVisible);
        m.add(VanillaGuiLayers.SLEEP_OVERLAY, this::extractSleepOverlay);
        m.add(VanillaGuiLayers.DEMO_OVERLAY, this::extractDemoOverlay, hudVisible);
        m.add(VanillaGuiLayers.SCOREBOARD_SIDEBAR, this::extractScoreboardSidebar, hudVisible);
        m.add(VanillaGuiLayers.OVERLAY_MESSAGE, this::extractOverlayMessage, hudVisible);
        m.add(VanillaGuiLayers.TITLE, this::extractTitle, hudVisible);
        m.add(VanillaGuiLayers.CHAT, this::extractChat, hudVisible);
        m.add(VanillaGuiLayers.TAB_LIST, this::extractTabList, hudVisible);
        m.add(VanillaGuiLayers.SUBTITLE_OVERLAY, (g, t) -> {
            if (!isHidden()) extractSubtitleOverlay(g, this.minecraft.gui.screen() == null || this.minecraft.gui.screen().isInGameUi());
            else if (this.minecraft.gui.screen() != null && this.minecraft.gui.screen().isInGameUi()) extractSubtitleOverlay(g, true);
        });
    }

    /** NeoForge's {@code Hud.initModdedOverlays()}: posts {@link RegisterGuiLayersEvent} once vanilla layers are present. */
    public void initModdedOverlays() {
        if (keystone$modded) return;
        keystone$modded = true;
        dev.keystone.compat.neoforge.NeoForgeRuntime.postAll(new RegisterGuiLayersEvent(keystone$layers.layers()));
        dev.keystone.loader.KeystoneLoader.log("HUD layer manager: " + keystone$layers.getLayerCount() + " layers after RegisterGuiLayersEvent");
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void keystone$composite(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!keystone$modded) initModdedOverlays();
        leftHeight = 39;
        rightHeight = 39;
        if (!(this.minecraft.gui.screen() instanceof LevelLoadingScreen)) {
            keystone$layers.render(graphics, deltaTracker);
        }
        ci.cancel();
    }
}
