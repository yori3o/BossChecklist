package com.yori3o.boss_checklist.common.client.boss;


import com.yori3o.boss_checklist.impl.PlatformUtil;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;


/**
 * This class is, one might say, read-only. It contains information from bosses.json.
 */
public class BossDefinition {

    
    private final String id;

    private List<String> drops;
    
    private Integer scale;

    @SerializedName("y_offset")
    private Integer yOffset;

    @SerializedName("legacy_y_offset")
    private Integer legacyYOffset;
    @SerializedName("legacy_scale")
    private Integer legacyScale;

    @SerializedName("broken_model") // the variable names are different from the JSON ones, so you need to specify them
    private Boolean brokenModel;

    @SerializedName("rotate_y")
    private Integer rotateY;

    @SerializedName("additional_info")
    private Boolean additionalInfo;

    private Float position;

    @SerializedName("wiki_link")
    private String wikiLink;

    private Integer health;
    private Integer armor;

    private Integer type; // 1-boss, 2-miniboss

    @SerializedName("mod_version")
    private String modVersion;

    @SerializedName("mod_versions")
    private Map<String, String> modVersions;

    public boolean replace = false;


    public BossDefinition(String id) {
        this.id = id;
    }

    public BossDefinition(String id, float position, int scale, int yOffset, boolean brokenModel, boolean miniboss, List<String> drops, String version, String wikiLink, boolean additionalInfo) {
        this.id = id;
        this.position = position;
        this.scale = scale;
        this.yOffset = yOffset;
        this.brokenModel = brokenModel;
        if (miniboss) this.type = 2;
        this.drops = drops;
        this.modVersion = version;
        this.additionalInfo = additionalInfo;
        this.wikiLink = wikiLink;
        this.applyDefaults();
    }

    public BossDefinition copyForOverride(boolean additionalInfo, List<String> drops, int scale, int yOffset, String version) {
        BossDefinition copy = copyWithEditableValues(additionalInfo, drops, scale, yOffset, version);
        if (id.equals("minecraft:wither") && copy.scale != null && PlatformUtil.isModLoaded("witherreincarnated")) {
            copy.scale++;
        }
        copy.replace = true;
        return copy;
    }

    public BossDefinition copyForPreview(boolean additionalInfo, List<String> drops, int scale, int yOffset, String version) {
        return copyWithEditableValues(additionalInfo, drops, scale, yOffset, version);
    }

    private BossDefinition copyWithEditableValues(boolean additionalInfo, List<String> drops, int scale, int yOffset, String version) {
        BossDefinition copy = new BossDefinition(id);
        copy.drops = new ArrayList<>(drops);
        copy.scale = scale;
        copy.yOffset = yOffset;
        copy.brokenModel = brokenModel;
        copy.rotateY = rotateY;
        copy.additionalInfo = additionalInfo;
        copy.position = position;
        copy.wikiLink = wikiLink;
        copy.health = health;
        copy.armor = armor;
        copy.type = type;
        copy.modVersion = version;
        copy.applyDefaults();
        return copy;
    }

    public String id() {
        return id;
    }

    public String modId() {
        return id.split(":")[0];
    }

    public List<String> drops() {
        return drops;
    }

    public int scale() {
        return scale;
    }

    public int yOffset() {
        return yOffset;
    }

    public int rotateY() {
        return rotateY;
    }
    public boolean brokenModel() {
        return brokenModel;
    }

    public boolean additionalInfo() {
        return additionalInfo;
    }

    public float position() {
        return position;
    }

    public String wikiLink() {
        if (wikiLink == null) return "";
        return wikiLink;
    }

    public int health() {
        return health;
    }

    public int armor() {
        return armor;
    }

    public int type() {
        return type;
    }

    public String modVersion() {
        return modVersion(com.yori3o.boss_checklist.common.BossChecklist.BUILD_TARGET);
    }

    public String modVersion(String target) {
        if (modVersions != null) return modVersions.getOrDefault(target, "");
        if (modVersion == null) return "";
        return modVersion;
    }

    /** Merge only fields explicitly supplied by a later resource pack. */
    public void mergeFrom(BossDefinition addition) {
        if (!id.equals(addition.id)) throw new IllegalArgumentException("Cannot merge different bosses");
        if (addition.drops != null) {
            if (drops == null) drops = new ArrayList<>();
            for (String drop : addition.drops) {
                if (!drops.contains(drop)) drops.add(drop);
            }
        }
        if (addition.scale != null) scale = addition.scale;
        if (addition.yOffset != null) yOffset = addition.yOffset;
        if (addition.legacyYOffset != null) legacyYOffset = addition.legacyYOffset;
        if (addition.legacyScale != null) legacyScale = addition.legacyScale;
        if (addition.brokenModel != null) brokenModel = addition.brokenModel;
        if (addition.rotateY != null) rotateY = addition.rotateY;
        if (addition.additionalInfo != null) additionalInfo = addition.additionalInfo;
        if (addition.position != null) position = addition.position;
        if (addition.wikiLink != null) wikiLink = addition.wikiLink;
        if (addition.health != null) health = addition.health;
        if (addition.armor != null) armor = addition.armor;
        if (addition.type != null) type = addition.type;
        if (addition.modVersion != null) {
            modVersion = addition.modVersion;
            modVersions = null;
        }
        if (addition.modVersions != null) {
            if (modVersions == null) modVersions = new HashMap<>();
            modVersions.putAll(addition.modVersions);
        }
    }

    public void applyDefaults() {
        if (drops == null) drops = new ArrayList<>();
        if (yOffset == null) yOffset = 0;
        if (brokenModel == null) brokenModel = false;
        if (rotateY == null) rotateY = 0;
        if (additionalInfo == null) additionalInfo = false;
        if (scale == null) scale = 10;
        if (scale < 1) scale = 1;
        if (health == null) health = -1;
        if (armor == null) armor = -1;
        if (position == null || !Float.isFinite(position)) position = 999f;
        if (type == null) type = 1;
    }

    public void applyPostLoadFixes() {
        //? if <26.1 {
        //if (legacyYOffset != null) yOffset = legacyYOffset;
        //if (legacyScale != null) scale = legacyScale;
        //?}

        if (id.equals("minecraft:wither")) {
            if (PlatformUtil.isModLoaded("witherreincarnated")) {
                scale -= 1;
            }
        } else if (id.equals("minecraft:ender_dragon")) {
            if (PlatformUtil.isModLoaded("mr_limesplatus_ending") || PlatformUtil.isModLoaded("mr_true_ending")) {
                health = 300;
            }
        }
    }

    public void setPosition(float position) {
        this.position = position;
    }
}
