package com.yori3o.boss_checklist.common.client.gui;


import com.yori3o.boss_checklist.common.config.DynamicConfigHandler;
import com.yori3o.boss_checklist.common.util.LoggerUtil;
import com.yori3o.boss_checklist.common.util.TooltipUtil;
import com.yori3o.boss_checklist.impl.PlatformUtil;
import com.yori3o.boss_checklist.common.client.boss.BossEntry;
import com.yori3o.boss_checklist.common.client.boss.CustomBossEntry;
import com.yori3o.boss_checklist.common.client.data.BossDefeatedHandler;
import com.yori3o.boss_checklist.common.client.data.BossService;
import com.yori3o.boss_checklist.common.client.data.ClientBossAttempt;
import com.yori3o.boss_checklist.common.client.gui.widget.CustomButton;
import com.yori3o.boss_checklist.common.BossChecklistClient;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? } elif <26.1 {
//import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//? if >=26.1 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//? } elif <26.1 {
//?}
import net.minecraft.locale.Language;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
import net.minecraft.world.entity.EntitySpawnReason;
//? } elif <26.1 {
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder.Reference;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//? if >=26.1 {
import org.joml.Matrix3x2fStack;
//? } elif <26.1 {
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.math.Axis;
//?}
import org.joml.Quaternionf;
import org.joml.Vector3f;



public class BossInfoScreen extends Screen {

    private static final Map<String, String> SPECIAL_MOD_COMPATIBILITIES = Map.of(
        "minecraft:wither", "witherreincarnated",
        "minecraft:ender_dragon", "endertrigon"
    );

    
    private Identifier BOSS_IMG;
    private int modNameYoffset;
    private Component summonText;
    private Component descriptionText = Component.empty();
    private boolean dropsAreLoaded;
    private LivingEntity entity;
    private boolean isBossDefeatedInWorld;
    private boolean isLocalServerOrAnyoneBossKilled;
    private int bossHealth;
    private int bossArmor;
    private boolean additionalInfo;
    private boolean showInfo = true;
    private boolean wikiLinkEnabled;
    private String wikiLink = "";
    private boolean showAdditionalInfo = true;
    private List<String> drops = new ArrayList<>();

    private final Screen parent;
    private final BossEntry boss;
    private String bossName;
    private String modName;

    private CustomButton dropButton, spawnButton, openAttemptButton, closeButton;

    private enum InfoTab { NONE, DROP, SPAWN }
    private InfoTab currentTab = InfoTab.NONE;

    private long lastTime;
    private float rotationY;
    private float rotationX;
    private boolean dragging = false;
    private boolean allowRotation = true;

    private ClientBossAttempt lastAttempt;
    private boolean showLastAttempt = false;
    private boolean showLastAttemptInfo = false;
    private String[] top3names;
    private String[] top3damages;

    private List<Component> tooltip_health = new ArrayList<>();
    private String tooltip_notDefeated;
    private List<Component> tooltip_defeated = new ArrayList<>();
    private List<Component> tooltip_attemptTime = new ArrayList<>();
    private List<Component> tooltip_attemptTop3 = new ArrayList<>();
    private String tooltip_duration = "";

    private Component additionalInfoComponent;

    private boolean ignoreProgressionMode;
    private boolean entityNotLivingError;


    
    

    public BossInfoScreen(Screen parent, String bossId) {
        this(parent, BossService.get(bossId), false);
    }

    public BossInfoScreen(Screen parent, CustomBossEntry boss) {
        this(parent, boss, true);
    }

    private BossInfoScreen(Screen parent, BossEntry boss, boolean editorPreview) {
        super(Component.literal("Boss Info"));
        lastTime = System.nanoTime();
        this.parent = parent;
        this.boss = boss;

        if (editorPreview && boss instanceof CustomBossEntry customBoss) {
            bossName = customBoss.name();
            modName = customBoss.modName();
            summonText = Component.literal(customBoss.spawnInfo());
            descriptionText = Component.literal(customBoss.description());
            additionalInfoComponent = Component.literal(customBoss.addtlInfo());
            ignoreProgressionMode = true;
        } else {
            initializeTranslatedBossText();
        }
    }

    private void initializeTranslatedBossText() {
        modName = Component.translatable(modNameTranslationKey(boss)).getString();

        bossName = Component.translatable("boss_checklist.boss." + boss.id().replace(":", "_")).getString();
        String bossTranslationId = boss.id().replace(":", "_");
        summonText = Component.translatable("boss_checklist.summon." + bossTranslationId);
        String descriptionKey = "boss_checklist.desc." + bossTranslationId;
        if (Language.getInstance().has(descriptionKey)) {
            descriptionText = Component.translatable(descriptionKey);
        }
        additionalInfoComponent = Component.translatable("boss_checklist.info." + boss.id().replace(":", "_"));
    }

    static String modNameTranslationKey(BossEntry boss) {
        String compatibleModId = SPECIAL_MOD_COMPATIBILITIES.get(boss.id());
        String modId = compatibleModId != null && PlatformUtil.isModLoaded(compatibleModId)
            ? compatibleModId
            : boss.definition().modId();
        return "boss_checklist.mod." + modId;
    }

    BossInfoScreen createRefreshedScreen() {
        return new BossInfoScreen(parent, BossService.get(boss.id()), false);
    }

    public void init() {
        super.init();

        initializeBossAppearance();
        entity = createEntityFromId(boss.id());
        updateBossNameOffset();

        if (entity != null) {
            initializeEntityStats();
            initializeDefeatInfo();
            initializeAdditionalInfo();
            applyProgressionMode();
            initializeWikiLink();
            initializeDrops();
            initializeLastAttemptInfo();
            initializeHealthTooltip();
            initializeVersionTooltip();
        }

        createButtons();
    }

    private void initializeBossAppearance() {
        if (boss.definition().brokenModel()) {
            BOSS_IMG = Identifier.fromNamespaceAndPath("boss_checklist", "textures/gui/bosses/" + boss.id().replace(":", "_") + ".png");
        } else {
//? if >=26.1 {
            rotationY = boss.definition().rotateY() + 180;
//? } else {
//            rotationY = boss.definition().rotateY();
//?}
        }
    }

    private void updateBossNameOffset() {
        modNameYoffset = (font.split(Component.literal("§l" + bossName), 110).size() * font.lineHeight) + 55;
    }

    private void initializeEntityStats() {
        if (boss.definition().health() == -1) {
            bossHealth = (int) entity.getAttributeValue(Attributes.MAX_HEALTH);
        } else {
            bossHealth = boss.definition().health();
        }
        if (boss.definition().armor() == -1) {
            bossArmor = (int) entity.getAttributeValue(Attributes.ARMOR);
        } else {
            bossArmor = boss.definition().armor();
        }
    }

    private void initializeDefeatInfo() {
        isBossDefeatedInWorld = boss.progress().isDefeated();
        isLocalServerOrAnyoneBossKilled = BossDefeatedHandler.anyoneBossKilledOnce || Minecraft.getInstance().isLocalServer();

        if (isBossDefeatedInWorld) {
            String killerName = boss.progress().killerName();
            String defeatedMessage = boss.definition().type() == 2
                ? "gui.boss_checklist.miniboss_defeated"
                : "gui.boss_checklist.defeated";

            tooltip_defeated.clear();
            tooltip_defeated.add(Component.literal(Component.translatable(defeatedMessage).getString()));
            if (!killerName.equals("")) {
                tooltip_defeated.add(Component.literal(Component.translatable("gui.boss_checklist.killer_name").getString() + killerName));
            }
        } else if (boss.definition().type() == 2) {
            tooltip_notDefeated = Component.translatable("gui.boss_checklist.miniboss_not_defeated").getString();
        } else {
            tooltip_notDefeated = Component.translatable("gui.boss_checklist.not_defeated").getString();
        }
    }

    private void initializeAdditionalInfo() {
        additionalInfo = boss.definition().additionalInfo();
    }

    private void applyProgressionMode() {
        if (!ignoreProgressionMode) {
            if (DynamicConfigHandler.client().progressionMode && !isBossDefeatedInWorld) {
                showInfo = false;
                bossName = "???";
                if (DynamicConfigHandler.client().progressionModePlus) {
                    showAdditionalInfo = false;
                    modName = "???";
                    wikiLink = "";
                    additionalInfo = false;
                }
            }
        }
    }

    private void initializeWikiLink() {
        if (!boss.definition().wikiLink().equals("")) {
            wikiLinkEnabled = true;
            wikiLink = boss.definition().wikiLink();
        }
    }

    private void initializeDrops() {
        if (!dropsAreLoaded) {
            for (String dropId : boss.definition().drops()) {
                if (PlatformUtil.isModLoaded(dropId.split(":")[0])) {
                    drops.add(dropId);
                }
            }

            if (PlatformUtil.isModLoaded("endrem_additions") && boss.id().equals("bosses_of_mass_destruction:void_blossom")) {
                drops.add("endrem:blossom_eye");
            }

            dropsAreLoaded = true;
        }
    }

    private void initializeLastAttemptInfo() {
        lastAttempt = boss.progress().lastAttempt();
        if (lastAttempt != null) {
            showLastAttempt = true;
            tooltip_duration = Component.translatable("gui.boss_checklist.duration").getString() + "§l" + lastAttempt.duration;
            top3names = lastAttempt.damageMap_top3.keySet().toArray(new String[lastAttempt.damageMap_top3.size()]);
            top3damages = lastAttempt.damageMap_top3.values().toArray(new String[lastAttempt.damageMap_top3.size()]);
            tooltip_attemptTime.clear();
            tooltip_attemptTop3.clear();
            tooltip_attemptTime.add(Component.literal(Component.translatable("gui.boss_checklist.last_battle").getString()));
            tooltip_attemptTime.add(Component.literal("§l" + lastAttempt.dateAndTime));
            if (lastAttempt.damageMap_top3.size() >= 1) {
                tooltip_attemptTop3.add(Component.literal(Component.translatable("gui.boss_checklist.top_players").getString()));
                tooltip_attemptTop3.add(Component.literal("1. " + top3names[0] + " - §c" + top3damages[0]));
                if (lastAttempt.damageMap_top3.size() >= 2) {
                    tooltip_attemptTop3.add(Component.literal("2. " + top3names[1] + " - §c" + top3damages[1]));
                    if (lastAttempt.damageMap_top3.size() >= 3) {
                        tooltip_attemptTop3.add(Component.literal("3. " + top3names[2] + " - §c" + top3damages[2]));
                    }
                }
            }
        }
    }

    private void initializeHealthTooltip() {
        tooltip_health.clear();
        if (DynamicConfigHandler.client().showHealthAndArmor) {
            if (showInfo) {
                tooltip_health.add(Component.literal(Component.translatable("gui.boss_checklist.health").getString() + bossHealth));
                tooltip_health.add(Component.literal(Component.translatable("gui.boss_checklist.armor").getString() + bossArmor));
            } else {
                tooltip_health.add(Component.literal(Component.translatable("gui.boss_checklist.health").getString() + "?"));
                tooltip_health.add(Component.literal(Component.translatable("gui.boss_checklist.armor").getString() + "?"));
            }
        }
    }

    private void initializeVersionTooltip() {
        String bossVersion = boss.definition().modVersion();
        if (!bossVersion.equals("")) {
            String installedVersion = PlatformUtil.getVerison(boss.definition().modId());
            String versionColor = bossVersion.equals(installedVersion) ? "" : "§4";
            tooltip_health.add(Component.literal("§7" + Component.translatable("gui.boss_checklist.boss_version").getString() + versionColor + bossVersion));
            tooltip_health.add(Component.literal("§7" + Component.translatable("gui.boss_checklist.mod_version").getString() + versionColor + installedVersion));
        }
    }







    private LivingEntity createEntityFromId(String id) {
        Identifier i = Identifier.parse(id);

//? if >=26.1 {
        Optional<Reference<EntityType<?>>> a = BuiltInRegistries.ENTITY_TYPE.get(i);
//? } elif <26.1 {
//        Optional<Reference<EntityType<?>>> a = BuiltInRegistries.ENTITY_TYPE.getHolder(i);
//?}
        EntityType<?> type = null;
        if (a.isPresent()) {
            type = a.get().value();
        } else {
            return null;
        }
        
//? if >=26.1 {
        Entity entity = type.create(Minecraft.getInstance().level, EntitySpawnReason.LOAD);
//? } elif <26.1 {
//        Entity entity = type.create(Minecraft.getInstance().level);
//?}

        entity.setId(-1);
        
        if (entity instanceof LivingEntity livingEntity) {
            return livingEntity;
        } else {
            entityNotLivingError = true;
            return null;
        }
    }




    private void createButtons() {
        int bookX = (this.width - 512) / 2;
        int bookY = (this.height - 256) / 2;

        if (showInfo) {
            dropButton = new CustomButton(
                bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y, GuiConstants.MEDIUM_BUTTONS_WIDTH, GuiConstants.MEDIUM_BUTTONS_HEIGHT, 
                GuiConstants.MEDIUM_BUTTONS_OVERLAY_WIDTH, GuiConstants.MEDIUM_BUTTONS_OVERLAY_HEIGHT, 
                Component.translatable("gui.boss_checklist.drop"), 
                GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE_hovered, GuiConstants.BUTTON_TEXTURE_pressed, GuiConstants.BUTTON_TEXTURE_overlay, 
                () -> {
                    currentTab = InfoTab.DROP;
                }
            );
        } else {
            dropButton = new CustomButton(
                bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y, GuiConstants.MEDIUM_BUTTONS_WIDTH, GuiConstants.MEDIUM_BUTTONS_HEIGHT, 
                GuiConstants.MEDIUM_BUTTONS_OVERLAY_WIDTH, GuiConstants.MEDIUM_BUTTONS_OVERLAY_HEIGHT, 
                Component.translatable("gui.boss_checklist.drop"), GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE_overlay, () -> {
            });
        }

        if (showAdditionalInfo) {
            spawnButton = new CustomButton(bookX + GuiConstants.SPAWN_BUTTON_X, bookY + GuiConstants.SPAWN_BUTTON_Y, GuiConstants.MEDIUM_BUTTONS_WIDTH, GuiConstants.MEDIUM_BUTTONS_HEIGHT, GuiConstants.MEDIUM_BUTTONS_OVERLAY_WIDTH, GuiConstants.MEDIUM_BUTTONS_OVERLAY_HEIGHT, Component.translatable("gui.boss_checklist.spawn_info"), GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE_hovered, GuiConstants.BUTTON_TEXTURE_pressed, GuiConstants.BUTTON_TEXTURE_overlay, () -> {
                currentTab = InfoTab.SPAWN;
            });
        } else {
            spawnButton = new CustomButton(bookX + GuiConstants.SPAWN_BUTTON_X, bookY + GuiConstants.SPAWN_BUTTON_Y, GuiConstants.MEDIUM_BUTTONS_WIDTH, GuiConstants.MEDIUM_BUTTONS_HEIGHT, GuiConstants.MEDIUM_BUTTONS_OVERLAY_WIDTH, GuiConstants.MEDIUM_BUTTONS_OVERLAY_HEIGHT, Component.translatable("gui.boss_checklist.spawn_info"), GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE, GuiConstants.BUTTON_TEXTURE_overlay, () -> {
            });
        }

        if (showLastAttempt) {
            openAttemptButton = new CustomButton(bookX + GuiConstants.STATS_TAB_X, bookY + GuiConstants.STATS_TAB_Y, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH, 0, 0, Component.empty(), GuiConstants.SMALL_BUTTON_TEXTURE, GuiConstants.SMALL_BUTTON_TEXTURE_hovered, GuiConstants.SMALL_BUTTON_TEXTURE_pressed, null, () -> {
                showLastAttemptInfo = !showLastAttemptInfo;
            });
            addRenderableWidget(openAttemptButton);
        }

        closeButton = new CustomButton(bookX + GuiConstants.CLOSE_BUTTON_X, bookY + GuiConstants.CLOSE_BUTTON_Y, GuiConstants.CLOSE_BUTTON_SIZE, GuiConstants.CLOSE_BUTTON_SIZE, 0, 0, Component.empty(), GuiConstants.CLOSE_BUTTON_TEXTURE, GuiConstants.CLOSE_BUTTON_TEXTURE_hovered, GuiConstants.CLOSE_BUTTON_TEXTURE_hovered, null, () -> {
            onClose();
        });

        addRenderableWidget(closeButton);
        if (!ignoreProgressionMode && showInfo && DynamicConfigHandler.client().showEditorButton) {
            CustomButton editButton = new CustomButton(
                bookX + GuiConstants.CLOSE_BUTTON_X,
                bookY + GuiConstants.CLOSE_BUTTON_Y + 160,
                GuiConstants.EDITOR_BUTTON_SIZE,
                GuiConstants.EDITOR_BUTTON_SIZE,
                0,
                0,
                Component.empty(),
                GuiConstants.EDITOR_BUTTON_TEXTURE,
                GuiConstants.EDITOR_BUTTON_TEXTURE_hovered,
                GuiConstants.EDITOR_BUTTON_TEXTURE_hovered,
                null,
//? if >=26.2 {
                () -> minecraft.gui.setScreen(new EditorScreen(this, boss, modNameTranslationKey(boss)))
//? } elif <26.2 {
//                () -> minecraft.setScreen(new EditorScreen(this, boss, modNameTranslationKey(boss)))
//?}
            );
            addRenderableWidget(editButton);
        }
        if (entity == null) return;
        addRenderableWidget(dropButton);
        addRenderableWidget(spawnButton);
    }








    @Override
//? if >=26.1 {
//? if >=26.4 {
    /*public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
    *///? } else {
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
    //? }
//? } elif <26.1 {
//    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
//        super.render(guiGraphics, mouseX, mouseY, partialTick);
//?}
        int bookX = (this.width - 512) / 2;
        int bookY = (this.height - 256) / 2;

        if (DynamicConfigHandler.client().animationsEnabled) {
            long now = System.nanoTime();
            float delta = (now - lastTime) / 1_000_000_000.0f; // seconds
            lastTime = now;

            if (allowRotation) {
                rotationY += 7.5f * delta;
            }
        }

        GuiTexture.blit(guiGraphics, GuiConstants.BOOKMARK, bookX + 145, bookY + 210, 0, 0, 16, 27, 16, 27);
        if (isLocalServerOrAnyoneBossKilled) {
            if (isBossDefeatedInWorld) {
                GuiTexture.blit(guiGraphics, GuiConstants.BOOKMARK_DEFEATED, bookX + 172, bookY + 209, 0, 0, 16, 27, 16, 27);
            } else {
                GuiTexture.blit(guiGraphics, GuiConstants.BOOKMARK_NOT_DEFEATED, bookX + 172, bookY + 209, 0, 0, 16, 27, 16, 27);
            }
        }
        if (additionalInfo && showInfo) {
            GuiTexture.blit(guiGraphics, GuiConstants.BOOKMARK_INFO, bookX + 199, bookY + 209, 0, 0, 16, 27, 16, 27);
        }
        if (wikiLinkEnabled && showAdditionalInfo) {
            GuiTexture.blit(guiGraphics, GuiConstants.BOOKMARK_WIKI, bookX + 350, bookY + 210, 0, 0, 16, 27, 16, 27);
        }
        if (showLastAttempt) {
            if (showLastAttemptInfo) {
                GuiTexture.blitStatisticsPanel(guiGraphics, bookX + GuiConstants.STATS_TAB_X, bookY + GuiConstants.STATS_TAB_Y);
                GuiTexture.blit(guiGraphics, GuiConstants.BATTLE_ICON, bookX + GuiConstants.STATS_TAB_X + 4, bookY + GuiConstants.STATS_TAB_Y + 24, 0, 0, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE);
                GuiTexture.blit(guiGraphics, GuiConstants.DURATION_ICON, bookX + GuiConstants.STATS_TAB_X + 4, bookY + GuiConstants.STATS_TAB_Y + 38, 0, 0, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE);
                if (!lastAttempt.damageMap_top3.isEmpty()) {
                    GuiTexture.blit(guiGraphics, GuiConstants.TOP_ICON, bookX + GuiConstants.STATS_TAB_X + 4, bookY + GuiConstants.STATS_TAB_Y + 52, 0, 0, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE, GuiConstants.ICONS_SIZE);
                }
            }
        }

//? if >=26.1 {
        guiGraphics.textWithWordWrap(font, Component.literal("§l" + bossName), bookX + 137, bookY + 53, 110, 0xFF000000, false);
//? } elif <26.1 {
//        guiGraphics.drawWordWrap(font, Component.literal("§l" + bossName), bookX + 137, bookY + 53, 110, 0xFF000000);
//?}

//? if >=26.1 {
        guiGraphics.textWithWordWrap(font, Component.literal(modName), bookX + 137, bookY + modNameYoffset, 110, 0xFF616161, false);
//? } elif <26.1 {
//        guiGraphics.drawWordWrap(font, Component.literal(modName), bookX + 137, bookY + modNameYoffset, 110, 0xFF616161);
//?}


        if (showInfo) {
            if (boss.definition().brokenModel()) {
                GuiTexture.blit(guiGraphics, BOSS_IMG, bookX + 137, bookY + 100, 0, 0, 100, 100, 100, 100);
            } else {
                renderEntityInGui(guiGraphics, bookX + 132 + 56, bookY + 90 + 85, boss.definition().scale(), partialTick);
            }
        }


//? if >=26.1 {
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
//?}

        renderTooltips(guiGraphics, mouseX, mouseY, bookX, bookY);

        if (currentTab == InfoTab.DROP) {
            renderDrops(guiGraphics, mouseX, mouseY, bookX + 265, bookY + 80);
        } else if (currentTab == InfoTab.SPAWN) {
//? if >=26.1 {
            guiGraphics.textWithWordWrap(font,  summonText,  bookX + 265,  bookY + 80, 117, 0xFF000000, false);
//? } elif <26.1 {
//            guiGraphics.drawWordWrap(font,  summonText,  bookX + 265,  bookY + 80, 117, 0xFF000000);
//?}
        } else if (!descriptionText.getString().isEmpty()) {
//? if >=26.1 {
            guiGraphics.textWithWordWrap(font, descriptionText, bookX + 265, bookY + 80, 117, 0xFF000000, false);
//? } elif <26.1 {
//            guiGraphics.drawWordWrap(font, descriptionText, bookX + 265, bookY + 80, 117, 0xFF000000);
//?}
        }

        if (showLastAttempt) {
             
            if (showLastAttemptInfo) {
                GuiTexture.blit(guiGraphics, GuiConstants.ARROW_UP, bookX + GuiConstants.STATS_TAB_X, bookY + GuiConstants.STATS_TAB_Y, 0, 0, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH);
            } else {
                GuiTexture.blit(guiGraphics, GuiConstants.ARROW_DOWN, bookX + GuiConstants.STATS_TAB_X, bookY + GuiConstants.STATS_TAB_Y, 0, 0, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH, GuiConstants.STATS_TAB_WIDTH);
            }
        }

        if (entity == null) {
            if (entityNotLivingError) {
//? if >=26.1 {
                guiGraphics.textWithWordWrap(this.font, Component.translatable("gui.boss_checklist.entity_not_living"), bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y + 8, 115, 0xFF616161, false);
//? } elif <26.1 {
//                guiGraphics.drawWordWrap(this.font, Component.translatable("gui.boss_checklist.entity_not_living"), bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y + 8, 115, 0xFF616161);
//?}
            } else {
//? if >=26.1 {
                guiGraphics.textWithWordWrap(this.font, Component.translatable("gui.boss_checklist.no_entity").append("\"" + boss.id() + "\""), bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y + 8, 115, 0xFF616161, false);
//? } elif <26.1 {
//                guiGraphics.drawWordWrap(this.font, Component.translatable("gui.boss_checklist.no_entity").append("\"" + boss.id() + "\""), bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y + 8, 115, 0xFF616161);
//?}
            }
        }

        if (!showInfo) {
            guiGraphics.fill(bookX + GuiConstants.DROP_BUTTON_X, bookY + GuiConstants.DROP_BUTTON_Y, bookX + GuiConstants.DROP_BUTTON_X + GuiConstants.MEDIUM_BUTTONS_WIDTH, bookY + GuiConstants.DROP_BUTTON_Y + GuiConstants.MEDIUM_BUTTONS_HEIGHT, 0x88AAAAAA);
            if (!showAdditionalInfo) {
                guiGraphics.fill(bookX + GuiConstants.SPAWN_BUTTON_X, bookY + GuiConstants.SPAWN_BUTTON_Y, bookX + GuiConstants.SPAWN_BUTTON_X + GuiConstants.MEDIUM_BUTTONS_WIDTH, bookY + GuiConstants.SPAWN_BUTTON_Y + GuiConstants.MEDIUM_BUTTONS_HEIGHT, 0x88AAAAAA);
            }
        }
    }





//? if >=26.1 {
    public void renderTooltips(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, int bookX, int bookY) {
//? } elif <26.1 {
//    public void renderTooltips(GuiGraphics guiGraphics, int mouseX, int mouseY, int bookX, int bookY) {
//?}
        if (entity == null) return;
        if (mouseX >= bookX + 145 && mouseX < bookX + 145 + 16 && mouseY >= bookY + 209 && mouseY < bookY + 209 + 27) {
            TooltipUtil.renderTooltip(guiGraphics, tooltip_health, mouseX, mouseY);
        } else {
            if (mouseX >= bookX + 172 && mouseX < bookX + 172 + 16 && mouseY >= bookY + 210 && mouseY < bookY + 210 + 27) {
                if (isBossDefeatedInWorld) { // yes
                    TooltipUtil.renderTooltip(guiGraphics, tooltip_defeated, mouseX, mouseY);
                } else {
                    if (isLocalServerOrAnyoneBossKilled) { // no
                        TooltipUtil.renderTooltip(guiGraphics, tooltip_notDefeated, mouseX, mouseY);
                    }
                }
            } else { // Here are tooltips with checks to see if they are needed.
                if (wikiLinkEnabled && showAdditionalInfo) {
                    if (mouseX >= bookX + 350 && mouseX < bookX + 350 + 16 && mouseY >= bookY + 210 && mouseY < bookY + 210 + 27) {
                        TooltipUtil.renderTooltip(guiGraphics, Component.translatable("gui.boss_checklist.wiki_link_info"), mouseX, mouseY);
                    }
                }
                if (additionalInfo && showInfo) {
                    if (mouseX >= bookX + 199 && mouseX < bookX + 199 + 16 && mouseY >= bookY + 210 && mouseY < bookY + 210 + 27) {
                        TooltipUtil.renderTooltip(guiGraphics, additionalInfoComponent, mouseX, mouseY);
                    }
                }
                if (showLastAttempt) {
                    if (showLastAttemptInfo) {
                        if (mouseX >= bookX + GuiConstants.STATS_TAB_X + 3 && mouseX < bookX + GuiConstants.STATS_TAB_X + GuiConstants.STATS_TAB_WIDTH - 3 && mouseY >= bookY + GuiConstants.STATS_TAB_Y + 23 && mouseY < bookY + GuiConstants.STATS_TAB_Y + 34) {
                            TooltipUtil.renderTooltip(guiGraphics, tooltip_attemptTime, mouseX, mouseY);
                        } else {
                            if (mouseX >= bookX + GuiConstants.STATS_TAB_X + 3 && mouseX < bookX + GuiConstants.STATS_TAB_X + GuiConstants.STATS_TAB_WIDTH - 3 && mouseY >= bookY + GuiConstants.STATS_TAB_Y + 37 && mouseY < bookY + GuiConstants.STATS_TAB_Y + 48) {
                                TooltipUtil.renderTooltip(guiGraphics, tooltip_duration, mouseX, mouseY);
                            } else if (!lastAttempt.damageMap_top3.isEmpty()) {
                                if (mouseX >= bookX + GuiConstants.STATS_TAB_X + 3 && mouseX < bookX + GuiConstants.STATS_TAB_X + GuiConstants.STATS_TAB_WIDTH - 3 && mouseY >= bookY + GuiConstants.STATS_TAB_Y + 53 && mouseY < bookY + GuiConstants.STATS_TAB_Y + 64) {
                                    TooltipUtil.renderTooltip(guiGraphics, tooltip_attemptTop3, mouseX, mouseY);
                                }
                            }
                        }
                    }
                }
            }
        }
    }






//? if >=26.1 {
    private void renderDrops(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, int x, int y) {
//? } elif <26.1 {
//    private void renderDrops(GuiGraphics guiGraphics, int mouseX, int mouseY, int x, int y) {
//?}
        boolean renderTooltip = false;
        List<Component> tooltip = new ArrayList<>();

        if (drops == null || drops.isEmpty()) {
//? if >=26.1 {
            guiGraphics.text(this.font, Component.translatable("gui.boss_checklist.no_drop").getString(), x, y, 0xFF616161, false);
//? } elif <26.1 {
//            guiGraphics.drawString(this.font, Component.translatable("gui.boss_checklist.no_drop").getString(), x, y, 0xFF616161, false);
//?}
            return;
        }
        

        int i = 0;
        boolean hasInvalidItem = false;
        for (String id : drops) {
            final int PER_ROW = 5;
            final int DROP_SPACING = 22;
            
            int row = i / PER_ROW;
            int col = i % PER_ROW;

            int xPos = x + col * DROP_SPACING;
            int yPos = y + row * DROP_SPACING;

            String[] a = id.split("#");

            String itemId = a[0];
            String dropChance = null;
            if (a.length > 1) dropChance = a[1];

            Identifier itemIdentifier = Identifier.tryParse(itemId);
            Optional<Reference<Item>> item = itemIdentifier == null
                ? Optional.empty()
//? if >=26.1 {
                : BuiltInRegistries.ITEM.get(itemIdentifier);
//? } elif <26.1 {
//                : BuiltInRegistries.ITEM.getHolder(itemIdentifier);
//?}
            if (item.isEmpty()) {
                hasInvalidItem = true;
                i++;
                continue;
            }
            ItemStack stack = new ItemStack(item.get().value());
            
//? if >=26.1 {
            guiGraphics.item(stack, xPos, yPos);
//? } elif <26.1 {
//            guiGraphics.renderItem(stack, xPos, yPos);
//?}

            if (dropChance != null) {
//? if >=26.1 {
                Matrix3x2fStack poseStack = guiGraphics.pose();
                poseStack.pushMatrix();
                guiGraphics.pose().scale(0.75f, 0.75f);
                guiGraphics.text(this.font, dropChance, (int) (xPos / 0.75 + 4), (int) (yPos / 0.75 + 22), 0xFF616161, false);
                poseStack.popMatrix();
//? } elif <26.1 {
//                PoseStack poseStack = guiGraphics.pose();
//                poseStack.pushPose();
//                guiGraphics.pose().scale(0.75f, 0.75f, 1);
//                guiGraphics.drawString(this.font, dropChance, (int) (xPos / 0.75 + 4), (int) (yPos / 0.75 + 22), 0xFF616161, false);
//                poseStack.popPose();
//?}
            }

            if (mouseX >= xPos && mouseX <= xPos + 16 && mouseY >= yPos && mouseY <= yPos + 16) {
                renderTooltip = true;
                tooltip.clear();

                List<Component> b = InventoryScreen.getTooltipFromItem(Minecraft.getInstance(), stack);

                for (Component c : b) {
                    tooltip.add(c);
                }
            }
            i++;
        }
        if (hasInvalidItem) {
            int renderedRows = (drops.size() + 4) / 5;
//? if >=26.1 {
            guiGraphics.textWithWordWrap(
//? } elif <26.1 {
//            guiGraphics.drawWordWrap(
//?}
                this.font,
                Component.translatable("gui.boss_checklist.invalid_drop_item"),
                x,
                y + renderedRows * 22 + 2,
                117,
//? if >=26.1 {
                0xFF616161,
                false
            );
//? } elif <26.1 {
//                0xFF616161);
//?}
        }
        if (renderTooltip) {
            TooltipUtil.renderTooltip(guiGraphics, tooltip, mouseX, mouseY);
        }
    }



//? if >=26.1 {
    public void renderEntityInGui(GuiGraphicsExtractor graphics, int x, int y, int scale, float partialTicks) {
//?} else {
//    public void renderEntityInGui(GuiGraphics graphics, int x, int y, int scale, float partialTicks) {
//?}
        try {
            if (entity == null) return;
//? if >=26.1 {
            EntityRenderState renderState = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, partialTicks);
            renderState.shadowPieces.clear();
            renderState.outlineColor = 0;
            Quaternionf mainRotation = new Quaternionf()
                .rotateZ((float) Math.PI)
                .rotateX(rotationX * ((float) Math.PI / 180F))
                .rotateY(rotationY * ((float) Math.PI / 180F));
            float entityOffset = -renderState.boundingBoxHeight / 2.0F;
            Vector3f translation = new Vector3f(0.0F,
                entityOffset / scale + boss.definition().yOffset() / (float) scale - 1.1f, 0.0F);
            graphics.entity(renderState, (float) scale, translation, mainRotation, null,
                x - 71, y - 90, x + 71, y + 90);
//?} else {
//            PoseStack poseStack = graphics.pose();
//            graphics.flush();
//            graphics.enableScissor(x - 71, y - 90, x + 71, y + 90);
//            poseStack.pushPose();
//            try {
//                com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
//                poseStack.translate(x, y + boss.definition().yOffset(), 100);
//                poseStack.scale((float) scale, (float) scale, (float) scale);
//                poseStack.translate(0, -entity.getBbHeight() / 2.0F, 0);
//                poseStack.mulPose(Axis.XP.rotationDegrees(rotationX + 180));
//                poseStack.mulPose(Axis.YP.rotationDegrees(-rotationY + 180));
//                Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0, 0, 0, 0, partialTicks,
//                    poseStack, Minecraft.getInstance().renderBuffers().bufferSource(), 15728880);
//            } finally {
//                Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
//                poseStack.popPose();
//                graphics.disableScissor();
//                com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
//            }
//?}
        } catch (Exception e) {
            LoggerUtil.errorWithException("Error when rendering boss in gui: ", e);
            onClose();
        }
    }

    @Override
//? if >=26.1 {
//? if >=26.4 {
    /*public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
    *///? } else {
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
    //? }
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
//? } elif <26.1 {
//    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
//        super.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
//?}

        int bookX = (this.width - 512) / 2;
        int bookY = (this.height - 256) / 2;

        GuiTexture.blit(guiGraphics, GuiConstants.BOOK, bookX, bookY, 0, 0, 512, 256, 512, 256);
    }








    

    private boolean isMouseOverBoss(double mouseX, double mouseY) {
        return mouseX >= ((this.width - 512) / 2) + 135  && mouseX <= ((this.width - 512) / 2) + 135 + 110 &&
            mouseY >= ((this.height - 256) / 2) + 90 && mouseY <= ((this.height - 256) / 2) + 90 + 110;
    }


    @Override
//? if >=26.1 {
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        if (mouseButtonEvent.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        int mouseX = (int) mouseButtonEvent.x();
        int mouseY = (int) mouseButtonEvent.y();
//? } elif <26.1 {
//    public boolean mouseClicked(double mouseX, double mouseY, int button) {
//        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
//?}
        int bookX = (this.width - 512) / 2;
        int bookY = (this.height - 256) / 2;

        if (isMouseOverBoss(mouseX, mouseY)) {
            dragging = true;
            allowRotation = false;
            return true;
        }
        if (wikiLinkEnabled) {
            if (mouseX >= bookX + 350  && mouseX <= bookX + 350 + 16 && mouseY >= bookY + 210 && mouseY <= bookY + 210 + 27) {
                ConfirmLinkScreen.confirmLinkNow(this, URI.create(wikiLink));
                return true;
            }
        }

//? if >=26.1 {
        return super.mouseClicked(mouseButtonEvent, bl);
//? } elif <26.1 {
//        return super.mouseClicked(mouseX, mouseY, button);
//?}
    }

    @Override
//? if >=26.1 {
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double dragX, double dragY) {
//? } elif <26.1 {
//    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
//?}
        if (dragging) {
            final float MOUSE_SENSITIVITY = 0.7f;
            rotationY += (float)(dragX * MOUSE_SENSITIVITY);
            rotationX -= (float)(dragY * MOUSE_SENSITIVITY);
            rotationX = Mth.clamp(rotationX, -75f, 75f);
            return true;
        }
        
//? if >=26.1 {
        return super.mouseDragged(mouseButtonEvent, dragX, dragY);
//? } elif <26.1 {
//        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
//?}
    }

    @Override
//? if >=26.1 {
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
//? } elif <26.1 {
//    public boolean mouseReleased(double mouseX, double mouseY, int button) {
//?}
        if (dragging) {
            dragging = false;
            allowRotation = true; // rotation unpaused
            return true;
        }
//? if >=26.1 {
        return super.mouseReleased(mouseButtonEvent);
//? } elif <26.1 {
//        return super.mouseReleased(mouseX, mouseY, button);
//?}
    }


    @Override
    public void onClose() {
//? if >=26.2 {
        Minecraft.getInstance().gui.setScreen(parent);
//? } elif <26.2 {
//        Minecraft.getInstance().setScreen(parent);
//?}
    }

    @Override
//? if >=26.1 {
    public boolean keyPressed(KeyEvent keyEvent) {
        if (BossChecklistClient.OPEN_CHECKLIST.matches(keyEvent)) {
//? } elif <26.1 {
//    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//        if (BossChecklistClient.OPEN_CHECKLIST.matches(keyCode, scanCode)) {
//?}
            onClose();
            return true;
        }
//? if >=26.1 {
        return super.keyPressed(keyEvent);
//? } elif <26.1 {
//        return super.keyPressed(keyCode, scanCode, modifiers);
//?}
    }

}
