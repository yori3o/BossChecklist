package com.yori3o.boss_checklist;

import com.google.gson.Gson;
import com.yori3o.boss_checklist.common.client.boss.BossDefinition;
import com.yori3o.boss_checklist.common.server.ServerStorage;
import com.yori3o.boss_checklist.common.server.data.BossChecklistJsonDataSaver;
import com.yori3o.boss_checklist.common.server.data.ServerBossAttempt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegressionTest {
    private final Gson gson = new Gson();
    @TempDir Path world;

    @Test void blacklistPersistsAndCanBeRestoredWithoutRemovingDefinitions() throws Exception {
        Path path = world.resolve("override/blacklist.json");
        var blacklist = new com.yori3o.boss_checklist.common.config.BossBlacklist(path);
        blacklist.add("minecraft:wither");
        blacklist.add("minecraft:wither");
        blacklist.add("confluence:king_slime");
        var reloaded = new com.yori3o.boss_checklist.common.config.BossBlacklist(path);
        reloaded.load();
        assertTrue(reloaded.contains("minecraft:wither"));
        assertTrue(reloaded.contains("confluence:king_slime"));
        assertFalse(reloaded.contains("terra_entity:king_slime"));
        assertEquals(2, gson.fromJson(java.nio.file.Files.readString(path), List.class).size());
        java.nio.file.Files.writeString(path, "[]");
        reloaded.load();
        assertFalse(reloaded.contains("minecraft:wither"));
    }

    @Test void invalidBlacklistNeverOverwritesExistingExclusions() throws Exception {
        Path path = world.resolve("blacklist.json");
        var blacklist = new com.yori3o.boss_checklist.common.config.BossBlacklist(path);
        blacklist.add("minecraft:wither");
        assertThrows(IllegalArgumentException.class, () -> blacklist.add("INVALID"));
        java.nio.file.Files.writeString(path, "[\"invalid\"]");
        assertThrows(java.io.IOException.class, blacklist::load);
        assertTrue(blacklist.contains("minecraft:wither"));
        assertThrows(java.io.IOException.class, () -> blacklist.add("minecraft:ender_dragon"));
        assertEquals("[\"invalid\"]", java.nio.file.Files.readString(path));
    }

    @Test void partialAddonDoesNotResetAppearanceOrDuplicateDrops() {
        BossDefinition base = gson.fromJson("""
            {"id":"example:boss","broken_model":true,"additional_info":true,
             "rotate_y":45,"y_offset":12,"scale":22,"drops":["example:gem"]}
            """, BossDefinition.class);
        BossDefinition addon = gson.fromJson("""
            {"id":"example:boss","drops":["example:gem","example:weapon"],"position":2}
            """, BossDefinition.class);
        base.mergeFrom(addon);
        base.applyDefaults();
        assertTrue(base.brokenModel());
        assertTrue(base.additionalInfo());
        assertEquals(12, base.yOffset());
        assertEquals(45, base.rotateY());
        assertEquals(22, base.scale());
        assertEquals(2, base.position());
        assertEquals(List.of("example:gem", "example:weapon"), base.drops());
    }

    @Test void explicitFalseAndZeroOverrideEarlierValues() {
        BossDefinition base = gson.fromJson("""
            {"id":"example:boss","broken_model":true,"additional_info":true,"y_offset":12}
            """, BossDefinition.class);
        base.mergeFrom(gson.fromJson("""
            {"id":"example:boss","broken_model":false,"additional_info":false,"y_offset":0}
            """, BossDefinition.class));
        base.applyDefaults();
        assertFalse(base.brokenModel());
        assertFalse(base.additionalInfo());
        assertEquals(0, base.yOffset());
    }

    @Test void missingPositionAndOptionalFieldsHaveUsableDefaults() {
        BossDefinition boss = gson.fromJson("{\"id\":\"example:boss\"}", BossDefinition.class);
        boss.applyDefaults();
        assertEquals(999, boss.position());
        assertEquals(10, boss.scale());
        assertEquals(-1, boss.health());
        assertFalse(boss.brokenModel());
        assertTrue(boss.drops().isEmpty());
    }

    @Test void versionsAreSelectedForTheExactBuildTarget() {
        BossDefinition boss = gson.fromJson("""
            {"id":"example:boss","mod_version":"old",
             "mod_versions":{"1.21.1-fabric":"1.2","26.3-neoforge":"2.0"}}
            """, BossDefinition.class);
        assertEquals("1.2", boss.modVersion("1.21.1-fabric"));
        assertEquals("2.0", boss.modVersion("26.3-neoforge"));
        assertEquals("", boss.modVersion("26.2-fabric"));
        boss.mergeFrom(gson.fromJson("""
            {"id":"example:boss","mod_version":"pack-author-override"}
            """, BossDefinition.class));
        assertEquals("pack-author-override", boss.modVersion("26.2-fabric"));
    }

    @Test void zeroScaleCannotProduceAnInvalidEntityPreview() {
        BossDefinition boss = gson.fromJson("{\"id\":\"example:boss\",\"scale\":0}", BossDefinition.class);
        boss.applyDefaults();
        assertEquals(1, boss.scale());
        assertEquals(1, boss.copyForPreview(false, List.of(), 0, 0, "").scale());
    }

    @Test void switchingWorldsClearsAllServerState() {
        ServerStorage.defeatedBossesAndTheirKillers.put("example:boss", "Player");
        ServerStorage.serverBossAttempts.put("example:boss", new ServerBossAttempt("example:boss", "entity"));
        ServerStorage.playerDamages.put("Player", 20f);
        ServerStorage.needsSaving = true;
        ServerStorage.clear();
        assertTrue(ServerStorage.defeatedBossesAndTheirKillers.isEmpty());
        assertTrue(ServerStorage.serverBossAttempts.isEmpty());
        assertTrue(ServerStorage.playerDamages.isEmpty());
        assertFalse(ServerStorage.needsSaving);
    }

    @Test void worldDataRoundTripsParticipantsAndUnicode() throws Exception {
        ServerBossAttempt attempt = new ServerBossAttempt("example:boss", "entity");
        attempt.addParticipant("player-uuid");
        attempt.addPlayerDamage("Игрок", 42.5f);
        BossChecklistJsonDataSaver.saveDefeatedBosses(world.toFile(), Map.of("example:boss", "Игрок"));
        BossChecklistJsonDataSaver.saveLatestBossBattles(world.toFile(), Map.of("example:boss", attempt));
        BossChecklistJsonDataSaver.saveGlobalStatistics(world.toFile(), Map.of("Игрок", 42.5f));
        assertEquals("Игрок", BossChecklistJsonDataSaver.loadDefeatedBosses(world.toFile()).get("example:boss"));
        assertTrue(BossChecklistJsonDataSaver.loadLatestBossBattles(world.toFile()).get("example:boss").hasParticipant("player-uuid"));
        assertEquals(42.5f, BossChecklistJsonDataSaver.loadGlobalStatistics(world.toFile()).get("Игрок"));
    }
}
