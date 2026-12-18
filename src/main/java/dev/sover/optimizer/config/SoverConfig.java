package dev.sover.optimizer.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** All persistent settings. Saved to {@code config/sover_optimizer.json}. */
public final class SoverConfig {
    public static final Logger LOG = LoggerFactory.getLogger("SoverOptimizer");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Default HUD anchors (fractions of free screen space).
    public static final float INV_DEF_X = 0.01f, INV_DEF_Y = 0.45f;
    public static final float INFO_DEF_X = 0.01f, INFO_DEF_Y = 0.01f;

    public enum ScaleMode { FIXED, DISTANCE, COMBINED }
    public enum Orientation { HORIZONTAL, VERTICAL }
    public enum SortOrder { NAME, COUNT, TYPE, RARITY }

    public static final class NameTagSettings {
        public boolean enabled = true;
        public ScaleMode mode = ScaleMode.FIXED;
        /** Used by FIXED and COMBINED. */
        public float fixedScale = 1.5f;
        /** Distance scaling: scale at/below distanceStart. */
        public float distanceMinScale = 1.0f;
        /** Distance scaling: scale at/above distanceEnd (the clamp). */
        public float distanceMaxScale = 3.0f;
        public float distanceStart = 8.0f;
        public float distanceEnd = 64.0f;
        public boolean showPlayers = true;
        public boolean showOtherEntities = true;
        /** Hide nametags farther than this many blocks. 0 = vanilla behaviour. */
        public float hideBeyond = 0.0f;
    }

    public static final class InventorySettings {
        public boolean enabled = true;
        public boolean showMain = true;
        public boolean showHotbar = true;
        public boolean showArmor = false;
        public boolean showOffhand = false;
        public boolean background = true;
        public float backgroundOpacity = 0.55f;
        public boolean border = true;
        public boolean slotBackground = true;
        public boolean showCount = true;
        public boolean showDurability = true;
        public Orientation orientation = Orientation.HORIZONTAL;
        public HudPlacement placement = new HudPlacement(INV_DEF_X, INV_DEF_Y);
    }

    public static final class InfoSettings {
        public boolean enabled = true;
        public boolean showFps = true;
        public boolean showPing = true;
        public boolean colorByValue = true;
        public boolean textShadow = true;
        public boolean background = true;
        public float backgroundOpacity = 0.45f;
        public Orientation orientation = Orientation.HORIZONTAL;
        /** Measure RTT with a ping-request/pong packet pair (falls back to tab-list latency). */
        public boolean usePingPacket = true;
        public HudPlacement placement = new HudPlacement(INFO_DEF_X, INFO_DEF_Y);
    }

    /** Dropped-item world scale (original implementation, not copied from any other mod). */
    public static final class ItemScaleSettings {
        public boolean enabled = true;
        /** Base multiplier for every dropped item (1.0 = vanilla). */
        public float generalScale = 1.5f;
        /**
         * Extra scale per block of camera distance. 0 = off.
         * final = generalScale * (1 + distanceScale * distance).
         */
        public float distanceScale = 0.0f;
        public float minScale = 0.25f;
        public float maxScale = 8.0f;
    }

    /** Inventory / container sorting buttons (original implementation). */
    public static final class SortingSettings {
        public boolean enabled = true;
        public boolean showSortButton = true;
        public boolean showMergeButton = true;
        /** Save / Load exact inventory layout (kit-style). */
        public Boolean showLayoutButtons = Boolean.TRUE;
        public SortOrder order = SortOrder.NAME;
        public boolean ascending = true;
        /** Also place buttons on chest / barrel / shulker screens. */
        public boolean containers = true;
        public boolean playerInventory = true;
    }


    public static final class TotemHudSettings {
        public boolean enabled = true;
        public boolean background = true;
        public float backgroundOpacity = 0.45f;
        public boolean showIcon = true;
        public HudPlacement placement = new HudPlacement(0.01f, 0.12f);
    }

    public static final class PopHudSettings {
        public boolean enabled = true;
        public boolean background = true;
        public float backgroundOpacity = 0.45f;
        public int maxEntries = 5;
        public int entryTimeMs = 8000;
        public HudPlacement placement = new HudPlacement(0.70f, 0.01f);
    }

    public static final class EquipmentHudSettings {
        public boolean enabled = true;
        public boolean showArmor = true;
        public boolean showMainHand = true;
        public boolean showOffhand = true;
        public boolean showDurabilityText = true;
        public boolean showDurabilityBar = true;
        public boolean background = true;
        public float backgroundOpacity = 0.45f;
        public boolean border = true;
        public Orientation orientation = Orientation.VERTICAL;
        public HudPlacement placement = new HudPlacement(0.01f, 0.25f);
    }

    public static final class HitboxSettings {
        public boolean enabled = false;
        public boolean playersOnly = true;
        public float lineWidth = 1.5f;
        public float red = 1.0f;
        public float green = 0.2f;
        public float blue = 0.2f;
        public float alpha = 0.85f;
    }

    public static final class MouseTweaksSettings {
        public boolean enabled = true;
        /** Scroll over a slot to move items one-by-one between a container and your inventory. */
        public boolean scrollTransfer = true;
    }

    public NameTagSettings nameTags = new NameTagSettings();
    public InventorySettings inventoryHud = new InventorySettings();
    public InfoSettings infoHud = new InfoSettings();
    public ItemScaleSettings itemScale = new ItemScaleSettings();
    public SortingSettings sorting = new SortingSettings();
    public TotemHudSettings totemHud = new TotemHudSettings();
    public PopHudSettings popHud = new PopHudSettings();
    public EquipmentHudSettings equipmentHud = new EquipmentHudSettings();
    public HitboxSettings hitbox = new HitboxSettings();
    public MouseTweaksSettings mouseTweaks = new MouseTweaksSettings();

    // ---- singleton / persistence ----
    private static SoverConfig instance = new SoverConfig();
    private static int revision = 0;

    public static SoverConfig get() { return instance; }

    /** Bumps when anything changed; HUDs compare this int to know when to rebuild caches. */
    public static int revision() { return revision; }

    public static void touch() { revision++; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("sover_optimizer.json");
    }

    public static void load() {
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                SoverConfig loaded = GSON.fromJson(r, SoverConfig.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                LOG.warn("Could not read {}, using defaults", f, e);
            }
        }
        instance.sanitize();
        touch();
        save(); // writes defaults / fills in new keys on first run
    }

    public static void save() {
        Path f = file();
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        try {
            Files.createDirectories(f.getParent());
            try (Writer w = Files.newBufferedWriter(tmp)) {
                GSON.toJson(instance, w);
            }
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOG.warn("Could not save {}", f, e);
        }
    }

    public void resetPlacements() {
        inventoryHud.placement.reset(INV_DEF_X, INV_DEF_Y);
        infoHud.placement.reset(INFO_DEF_X, INFO_DEF_Y);
        if (totemHud != null && totemHud.placement != null) totemHud.placement.reset(0.01f, 0.12f);
        if (popHud != null && popHud.placement != null) popHud.placement.reset(0.70f, 0.01f);
        if (equipmentHud != null && equipmentHud.placement != null) equipmentHud.placement.reset(0.01f, 0.25f);
        touch();
    }

    /** Guards against hand-edited / corrupt values. */
    private void sanitize() {
        if (nameTags == null) nameTags = new NameTagSettings();
        if (inventoryHud == null) inventoryHud = new InventorySettings();
        if (infoHud == null) infoHud = new InfoSettings();
        if (itemScale == null) itemScale = new ItemScaleSettings();
        if (sorting == null) sorting = new SortingSettings();
        if (sorting.showLayoutButtons == null) sorting.showLayoutButtons = Boolean.TRUE;
        if (totemHud == null) totemHud = new TotemHudSettings();
        if (popHud == null) popHud = new PopHudSettings();
        if (equipmentHud == null) equipmentHud = new EquipmentHudSettings();
        if (hitbox == null) hitbox = new HitboxSettings();
        if (mouseTweaks == null) mouseTweaks = new MouseTweaksSettings();
        if (totemHud.placement == null) totemHud.placement = new HudPlacement(0.01f, 0.12f);
        if (popHud.placement == null) popHud.placement = new HudPlacement(0.70f, 0.01f);
        if (equipmentHud.placement == null) equipmentHud.placement = new HudPlacement(0.01f, 0.25f);
        if (equipmentHud.orientation == null) equipmentHud.orientation = Orientation.VERTICAL;
        clampPlacement(totemHud.placement);
        clampPlacement(popHud.placement);
        clampPlacement(equipmentHud.placement);
        totemHud.backgroundOpacity = clamp(totemHud.backgroundOpacity, 0f, 1f);
        popHud.backgroundOpacity = clamp(popHud.backgroundOpacity, 0f, 1f);
        equipmentHud.backgroundOpacity = clamp(equipmentHud.backgroundOpacity, 0f, 1f);
        hitbox.lineWidth = clamp(hitbox.lineWidth, 0.5f, 6f);
        hitbox.alpha = clamp(hitbox.alpha, 0.05f, 1f);
        hitbox.red = clamp(hitbox.red, 0f, 1f);
        hitbox.green = clamp(hitbox.green, 0f, 1f);
        hitbox.blue = clamp(hitbox.blue, 0f, 1f);
        popHud.maxEntries = Math.max(1, Math.min(20, popHud.maxEntries));
        popHud.entryTimeMs = Math.max(1000, Math.min(60000, popHud.entryTimeMs));
        if (nameTags.mode == null) nameTags.mode = ScaleMode.FIXED;
        if (inventoryHud.orientation == null) inventoryHud.orientation = Orientation.HORIZONTAL;
        if (infoHud.orientation == null) infoHud.orientation = Orientation.HORIZONTAL;
        if (sorting.order == null) sorting.order = SortOrder.NAME;
        if (inventoryHud.placement == null) inventoryHud.placement = new HudPlacement(INV_DEF_X, INV_DEF_Y);
        if (infoHud.placement == null) infoHud.placement = new HudPlacement(INFO_DEF_X, INFO_DEF_Y);
        clampPlacement(inventoryHud.placement);
        clampPlacement(infoHud.placement);
        nameTags.fixedScale = clamp(nameTags.fixedScale, 0.25f, 8f);
        nameTags.distanceMinScale = clamp(nameTags.distanceMinScale, 0.25f, 8f);
        nameTags.distanceMaxScale = clamp(nameTags.distanceMaxScale, nameTags.distanceMinScale, 12f);
        nameTags.distanceStart = clamp(nameTags.distanceStart, 0f, 256f);
        nameTags.distanceEnd = clamp(nameTags.distanceEnd, nameTags.distanceStart + 1f, 512f);
        nameTags.hideBeyond = clamp(nameTags.hideBeyond, 0f, 512f);
        inventoryHud.backgroundOpacity = clamp(inventoryHud.backgroundOpacity, 0f, 1f);
        infoHud.backgroundOpacity = clamp(infoHud.backgroundOpacity, 0f, 1f);
        itemScale.generalScale = clamp(itemScale.generalScale, 0.1f, 16f);
        itemScale.distanceScale = clamp(itemScale.distanceScale, 0f, 1f);
        itemScale.minScale = clamp(itemScale.minScale, 0.05f, 8f);
        itemScale.maxScale = clamp(itemScale.maxScale, itemScale.minScale, 32f);
    }

    private static void clampPlacement(HudPlacement p) {
        p.x = clamp(p.x, 0f, 1f);
        p.y = clamp(p.y, 0f, 1f);
        p.scale = clamp(p.scale, 0.5f, 4f);
    }

    public static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }
}
