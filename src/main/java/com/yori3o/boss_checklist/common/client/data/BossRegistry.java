package com.yori3o.boss_checklist.common.client.data;


import com.yori3o.boss_checklist.common.client.boss.BossDefinition;
import com.yori3o.boss_checklist.common.client.gui.BossChecklistScreen;
import com.yori3o.boss_checklist.common.util.LoggerUtil;
import com.yori3o.boss_checklist.common.util.MoveCursorUtil;
import com.yori3o.boss_checklist.impl.PlatformUtil;

import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.io.Reader;
import java.lang.reflect.Type;


/**
 * This class is used to register bosses on the client from all bosses.json.
 */
public class BossRegistry {


    private static final Identifier BOSSES_JSON = Identifier.fromNamespaceAndPath("boss_checklist", "bosses.json");
    private static final Gson GSON = new Gson();

    public static final Map<String, BossDefinition> DEFINITIONS = new LinkedHashMap<>();


    public static void reload() {
        DEFINITIONS.clear();

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null) {
            LoggerUtil.warn("ResourceManager not ready yet!");
            return;
        }

        List<BossDefinition> loaded = new ArrayList<>();

        for (var res : mc.getResourceManager().getResourceStack(BOSSES_JSON)) {
            try (Reader reader = res.openAsReader()) {
                Type listType = TypeToken.getParameterized(List.class, BossDefinition.class).getType();
                List<BossDefinition> definitions = GSON.fromJson(reader, listType);
                if (definitions != null) loaded.addAll(definitions);

            } catch (Exception e) {
                LoggerUtil.errorWithException("Failed to read bosses.json from " + res.sourcePackId(), e);
            }
        }
        OverrideManager.loadOverrides();
        loaded.addAll(OverrideManager.OVERRIDE_DEFINITIONS.values());

        loaded.removeIf(def -> {
            if (def == null || def.id() == null || Identifier.tryParse(def.id()) == null) {
                LoggerUtil.warn("Ignoring boss definition with a missing or invalid id");
                return true;
            }
            return false;
        });

        if (!OverrideManager.OVERRIDE_POSITIONS.isEmpty()) {
            for (BossDefinition def : loaded) {
                if (OverrideManager.OVERRIDE_POSITIONS.containsKey(def.id())) {
                    def.setPosition(OverrideManager.OVERRIDE_POSITIONS.get(def.id()));
                }
            }
        }

        Map<String, BossDefinition> merged = new LinkedHashMap<>();

        for (BossDefinition def : loaded) {
            if (def == null || def.id() == null) {
                LoggerUtil.error("BossDefinition without id!");
                continue;
            }

            BossDefinition existing = merged.get(def.id());

            if (existing == null) {
                merged.put(def.id(), def);
            } else {
                if (def.replace) {
                    merged.put(def.id(), def);
                } else if (existing.replace) {
                    merged.put(existing.id(),existing);
                } else {
                    mergeDefinitions(existing, def);
                }
            }
        }

        merged.values().forEach(BossDefinition::applyDefaults);

        merged.values().forEach(BossDefinition::applyPostLoadFixes);

        List<BossDefinition> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingDouble(BossDefinition::position));
        for (BossDefinition def : sorted) {
            if (OverrideManager.BLACKLIST.contains(def.id())) continue;
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(Identifier.parse(def.id()))) {
                DEFINITIONS.put(def.id(), def);
            }
        }

        BossNameCache.rebuild();

        LoggerUtil.info("Number of registered bosses: " + DEFINITIONS.size());
    }


    public static BossDefinition get(String id) {
        return DEFINITIONS.get(id);
    }


    public static Collection<BossDefinition> all() {
        return DEFINITIONS.values();
    }


    public static boolean isBoss(String id) {
        return DEFINITIONS.keySet().contains(id);
    }


    private static void mergeDefinitions(BossDefinition base, BossDefinition addition) {
        base.mergeFrom(addition);
    }

    public static boolean moveBossPosition(boolean up, BossDefinition boss, BossChecklistScreen screen, boolean moveCursor, long window) {
        List<BossDefinition> list = new ArrayList<>(DEFINITIONS.values());

        int index = list.indexOf(boss);
        if (index == -1) return false;

        int newIndex = up ? index - 1 : index + 1;
        if (newIndex < 0 || newIndex >= list.size()) return false;

        Collections.swap(list, index, newIndex);

        DEFINITIONS.clear();
        for (BossDefinition def : list) {
            DEFINITIONS.put(def.id(), def);
        }

        // Assign distinct positions even when add-ons used the same default (999).
        for (int i = 0; i < list.size(); i++) {
            BossDefinition definition = list.get(i);
            float position = i + 1;
            definition.setPosition(position);
            OverrideManager.addPositionOverride(definition.id(), position);
        }
        OverrideManager.savePositionOverride(OverrideManager.OVERRIDE_POSITIONS);

        if (moveCursor) {
            int oldPage = index / 7;
            int oldSpread = oldPage / 2;
            int oldSlot = index % 7;

            int newPage = newIndex / 7;
            int newSpread = newPage / 2;
            int newSlot = newIndex % 7;

            int rowDelta = newSlot - oldSlot;
            int pageDelta = newPage - oldPage;
            int spreadDelta = newSpread - oldSpread;

            if (spreadDelta != 0) pageDelta = -pageDelta;

            MoveCursorUtil.moveCursorInChecklist(window, rowDelta, pageDelta);
            screen.flipPage(spreadDelta);
        }

        return true;
    }
}
