package com.yori3o.boss_checklist;

import com.yori3o.boss_checklist.telemetry.ModTelemetry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TelemetryTest {
    @TempDir Path config;

    private void startDisabled() {
        assertNull(ModTelemetry.open(false, config, "1.21.1", "fabric", "0.16.10",
            Map.of("boss_checklist", "5.5.0"), "en_us"));
    }

    @Test void noIdentityBeforeConsent() throws Exception {
        startDisabled();
        assertFalse(ModTelemetry.requestDeletion(config));
        assertFalse(Files.exists(config.resolve("yori3o-telemetry")));
    }

    @Test void disablingClearsSnapshotsButPreservesDeletionCredentials() throws Exception {
        Path dir = Files.createDirectories(config.resolve("yori3o-telemetry"));
        Path identity = Files.writeString(dir.resolve("identity.json"), "keep");
        Path session = Files.writeString(dir.resolve(UUID.randomUUID() + ".json"), "session");
        Path temporary = Files.writeString(dir.resolve("checkpoint.tmp"), "partial");
        startDisabled();
        assertFalse(Files.exists(session));
        assertFalse(Files.exists(temporary));
        assertEquals("keep", Files.readString(identity));
        assertFalse(ModTelemetry.deletionPending(config));
    }
}
