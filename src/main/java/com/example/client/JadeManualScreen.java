package com.example.client;

import com.example.cultivation.CultivationRealm;
import com.example.cultivation.MinorStageHelper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class JadeManualScreen extends Screen {
    private enum Tab {
        CURRENT_PATH("Current Path"),
        BREAKTHROUGHS("Breakthroughs"),
        REALMS("Realms & Perks"),
        ITEMS_KEYS("Items & Keys");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private final Screen parent;
    private Tab tab = Tab.CURRENT_PATH;
    private int scrollLine = 0;

    private int tabWidth = 80;
    private int tabStartX = 16;

    public JadeManualScreen(Screen parent) {
        super(Text.literal("Jade Manual"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        tabWidth = Math.max(70, (width - 44) / Tab.values().length);
        tabStartX = 16;
        int x = tabStartX;
        for (Tab t : Tab.values()) {
            final Tab target = t;
            ButtonWidget btn = ButtonWidget.builder(Text.literal(t.label), b -> {
                tab = target;
                scrollLine = 0;
                clearAndInit();
            }).dimensions(x, 24, tabWidth, 20).build();
            btn.active = (t != tab);
            addDrawableChild(btn);
            x += tabWidth + 4;
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Prev"), b -> scrollLine = Math.max(0, scrollLine - 4))
                .dimensions(16, height - 28, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Next"), b -> scrollLine += 4)
                .dimensions(82, height - 28, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Back"), b -> close())
                .dimensions(width - 96, height - 28, 80, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // 1. Opaque dark backdrop & panels (no renderBackground() blur pass)
        context.fill(0, 0, width, height, 0xFF090D14);

        // Header bar
        context.fill(12, 4, width - 12, 48, 0xFF111827);
        context.drawBorder(12, 4, width - 12, 44, 0xFF1E293B);

        // Main content panel
        int panelTop = 50;
        int panelBottom = height - 34;
        context.fill(12, panelTop, width - 12, panelBottom, 0xFF0F172A);
        context.drawBorder(12, panelTop, width - 12, panelBottom - panelTop, 0xFF334155);

        // Footer bar
        context.fill(12, height - 32, width - 12, height - 4, 0xFF111827);

        // 2. Buttons & widgets
        super.render(context, mouseX, mouseY, delta);

        // Active tab accent underline drawn over buttons
        int activeIndex = tab.ordinal();
        int activeX = tabStartX + activeIndex * (tabWidth + 4);
        context.fill(activeX, 44, activeX + tabWidth, 46, 0xFF38BDF8);

        // 3. Text pass after super.render without scissor
        List<LineEntry> lines = buildLines();
        int textTop = panelTop + 6;
        int lineHeight = 12;
        int visible = Math.max(1, (panelBottom - textTop - 6) / lineHeight);
        int maxScroll = Math.max(0, lines.size() - visible);
        if (scrollLine > maxScroll) {
            scrollLine = maxScroll;
        }

        context.getMatrices().push();
        context.getMatrices().translate(0, 0, 200);
        context.drawTextWithShadow(textRenderer, title, 18, 10, 0xFF38BDF8);

        for (int i = 0; i < visible && (scrollLine + i) < lines.size(); i++) {
            LineEntry entry = lines.get(scrollLine + i);
            if (entry.text().isEmpty()) {
                continue;
            }
            int opaqueColor = 0xFF000000 | entry.color();
            context.drawTextWithShadow(textRenderer, entry.text(), 20, textTop + i * lineHeight, opaqueColor);
        }
        context.getMatrices().pop();
    }

    private List<LineEntry> buildLines() {
        return switch (tab) {
            case CURRENT_PATH -> buildCurrentPathLines();
            case BREAKTHROUGHS -> buildBreakthroughLines();
            case REALMS -> buildRealmLines();
            case ITEMS_KEYS -> buildItemsAndKeysLines();
        };
    }

    private List<LineEntry> buildCurrentPathLines() {
        List<LineEntry> lines = new ArrayList<>();
        CultivationRealm[] realms = CultivationRealm.values();
        CultivationRealm realm = realms[Math.max(0, Math.min(realms.length - 1, WuxiaClient.clientRealmOrdinal))];
        CultivationRealm next = realm.next();

        lines.add(new LineEntry("Realm: " + realm.title + " (Stage " + WuxiaClient.clientMinorStage + "/" + MinorStageHelper.MAX_STAGE + ")", 0xFFFFFF));
        lines.add(new LineEntry(String.format("Qi: %.0f / %.0f   |   Progress: %d / %d",
                WuxiaClient.clientQi, WuxiaClient.clientMaxQi,
                WuxiaClient.clientProgress, WuxiaClient.clientRequiredProgress), 0x38BDF8));
        lines.add(new LineEntry("Root: " + WuxiaClient.clientSpiritualRoot + " (" + WuxiaClient.clientRootPurity + "%)"
                + (WuxiaClient.clientActiveBiomeBlessing ? " [Biome Blessing]" : "")
                + "   |   Body: " + WuxiaClient.clientInnateBody, 0xE879F9));
        lines.add(new LineEntry("Combat Trial Kills: " + WuxiaClient.clientCombatTrialKills, 0xD1D5DB));
        lines.add(new LineEntry("", 0xFFFFFF));

        if (WuxiaClient.clientCrippledMeridians) {
            lines.add(new LineEntry("[!] MERIDIANS CRIPPLED: Use a Restoration Pill before meditating or breaking through.", 0xEF4444));
        }

        if (WuxiaClient.clientRequireMonsterCoresForProgress) {
            int cap = WuxiaClient.clientRequiredProgress / 2;
            boolean capped = WuxiaClient.clientProgress >= cap && WuxiaClient.clientProgress < WuxiaClient.clientRequiredProgress;
            lines.add(new LineEntry((capped ? "[!] " : "[i] ") + "Core Bottleneck Active: meditation caps at " + cap
                    + "; absorb Monster Cores to finish.", capped ? 0xFBBF24 : 0x9CA3AF));
        }

        boolean progressOk = WuxiaClient.clientProgress >= WuxiaClient.clientRequiredProgress;
        boolean qiOk = WuxiaClient.clientQi >= WuxiaClient.clientMaxQi - 0.5f;
        lines.add(new LineEntry("Breakthrough Readiness Check:", 0xFDE047));
        lines.add(new LineEntry((progressOk ? "[OK] " : "[X] ") + "Stage Progress Full", progressOk ? 0x4ADE80 : 0xF87171));
        lines.add(new LineEntry((qiOk ? "[OK] " : "[X] ") + "Qi Reservoir Full", qiOk ? 0x4ADE80 : 0xF87171));

        if (WuxiaClient.clientMinorStage < MinorStageHelper.MAX_STAGE) {
            lines.add(new LineEntry("Next [V]: Minor stage advance to Stage " + (WuxiaClient.clientMinorStage + 1) + " (no catalyst).", 0x67E8F9));
        } else if (next == realm) {
            lines.add(new LineEntry("Peak realm and stage reached.", 0xFACC15));
        } else if (next.isAscension()) {
            boolean bypassed = WuxiaClient.clientBypassAscensionQuests || WuxiaClient.clientAscensionQuestsRequired <= 0;
            boolean questsOk = bypassed || WuxiaClient.clientAscensionQuestsCompleted >= WuxiaClient.clientAscensionQuestsRequired;
            lines.add(new LineEntry((questsOk ? "[OK] " : "[X] ") + "Ascension Quests: "
                    + WuxiaClient.clientAscensionQuestsCompleted + "/" + WuxiaClient.clientAscensionQuestsRequired
                    + (bypassed ? " (Bypassed)" : ""), questsOk ? 0x4ADE80 : 0xF87171));
        } else {
            CatalystReq req = catalystFor(next);
            boolean killsOk = WuxiaClient.clientCombatTrialKills >= req.kills();
            lines.add(new LineEntry((killsOk ? "[OK] " : "[X] ") + "Trial Kills: "
                    + WuxiaClient.clientCombatTrialKills + "/" + req.kills(), killsOk ? 0x4ADE80 : 0xF87171));
            lines.add(new LineEntry("Catalyst for " + next.title + ": " + req.items(), 0xFBBF24));
            lines.add(new LineEntry(String.format("Missing catalyst -> Reckless Gamble (base %.0f%% + root/body, Qi deviation risk).",
                    WuxiaClient.clientForcedBreakthroughBaseChance * 100.0), 0xFB923C));
        }
        return lines;
    }

    private List<LineEntry> buildBreakthroughLines() {
        List<LineEntry> lines = new ArrayList<>();
        lines.add(new LineEntry("Minor stages (1 -> 9) advance safely with [V] once Progress and Qi are full.", 0x67E8F9));
        lines.add(new LineEntry("Major breakthroughs from Stage 9 require kills + catalyst items:", 0xFDE047));
        lines.add(new LineEntry("  -> Qi Condensation: 10 kills + 1 Lapis Block", 0xD1D5DB));
        lines.add(new LineEntry("  -> Foundation Establishment: 25 kills + 1 Golden Apple", 0xD1D5DB));
        lines.add(new LineEntry("  -> Core Formation: 50 kills + 1 Heart of the Sea", 0xD1D5DB));
        lines.add(new LineEntry("  -> Nascent Soul: 80 kills + 1 Nether Star", 0xD1D5DB));
        lines.add(new LineEntry("  -> Soul Transformation: 120 kills + 1 Dragon Breath + 1 End Crystal", 0xD1D5DB));
        lines.add(new LineEntry("", 0xFFFFFF));
        lines.add(new LineEntry("Qi Deviation: Missing a catalyst triggers a risky gamble. Failure cripples", 0xF87171));
        lines.add(new LineEntry("meridians, resets stage/progress/Qi, drops HP, and blocks cultivation.", 0xF87171));
        lines.add(new LineEntry("Recovery: Consume a Restoration Pill to clear crippled meridians.", 0x4ADE80));
        return lines;
    }

    private List<LineEntry> buildRealmLines() {
        List<LineEntry> lines = new ArrayList<>();
        for (CultivationRealm r : CultivationRealm.values()) {
            lines.add(new LineEntry(r.title + " — " + r.abilitySummary, 0xFF000000 | r.heartTintRgb));
        }
        lines.add(new LineEntry("", 0xFFFFFF));
        lines.add(new LineEntry("Ascension immunity: Only Ascension cultivators can wound Ascension players.", 0xFACC15));
        return lines;
    }

    private List<LineEntry> buildItemsAndKeysLines() {
        List<LineEntry> lines = new ArrayList<>();
        lines.add(new LineEntry("Beast Cores (diminishing returns far below current realm):", 0x38BDF8));
        lines.add(new LineEntry("  Mortal / Spirit / Earth / Heavenly Cores boost Progress & Qi.", 0xD1D5DB));
        lines.add(new LineEntry("Restoration Pill: Repairs crippled meridians after Qi Deviation.", 0x4ADE80));
        lines.add(new LineEntry("", 0xFFFFFF));
        lines.add(new LineEntry("Controls:", 0xFDE047));
        lines.add(new LineEntry("  [Sneak] Meditate   |   [V] Breakthrough   |   [R] Qi Palm", 0xFFFFFF));
        lines.add(new LineEntry("  [G] Realm Info     |   [X] Divine Sense   |   [C] Filter & Manual", 0xFFFFFF));
        lines.add(new LineEntry("  [Space in air] Qinggong Jump   |   [K] Config (OP)", 0xFFFFFF));
        lines.add(new LineEntry("  /sense <query> — client-side Divine Sense search", 0x9CA3AF));
        return lines;
    }

    private record CatalystReq(int kills, String items) {}

    private static CatalystReq catalystFor(CultivationRealm target) {
        return switch (target) {
            case QI_CONDENSATION -> new CatalystReq(10, "1 Lapis Block");
            case FOUNDATION_ESTABLISHMENT -> new CatalystReq(25, "1 Golden Apple");
            case CORE_FORMATION -> new CatalystReq(50, "1 Heart of the Sea");
            case NASCENT_SOUL -> new CatalystReq(80, "1 Nether Star");
            case SOUL_TRANSFORMATION -> new CatalystReq(120, "1 Dragon Breath + 1 End Crystal");
            default -> new CatalystReq(0, "None");
        };
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }

    private record LineEntry(String text, int color) {}
}
