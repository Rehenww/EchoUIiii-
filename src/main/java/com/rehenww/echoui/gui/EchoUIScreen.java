package com.rehenww.echoui.gui;

import com.rehenww.echoui.EchoUIClient;
import com.rehenww.echoui.client.CustomSounds;
import com.rehenww.echoui.config.EchoConfig;
import com.rehenww.echoui.config.Presets;
import com.rehenww.echoui.config.Profile;
import com.rehenww.echoui.config.Theme;
import com.rehenww.echoui.sound.EchoCategory;
import com.rehenww.echoui.sound.EchoSound;
import com.rehenww.echoui.sound.EchoSoundPlayer;
import com.rehenww.echoui.sound.SoundActivity;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;

/**
 * GUI khusus EchoUI (V1.3). Digambar manual (tanpa widget vanilla) supaya ringan dan bisa dianimasikan:
 * panel meluncur masuk, indikator tab mengalir, saklar dan slider halus, meter aktivitas suara live.
 * Mendukung scroll dengan roda mouse maupun geser (drag) untuk layar sentuh.
 */
public class EchoUIScreen extends Screen {
    private enum Tab {
        VOLUME, SOUNDS, PROFILES, CUSTOM, THEME;

        String key() {
            return "echoui.tab." + name().toLowerCase();
        }
    }

    private static final int TAB_H = 18;
    private static final int PAD = 8;

    private final Screen parent;
    private Tab tab = Tab.VOLUME;
    private final List<Control> controls = new ArrayList<>();
    private final Set<String> customKeys = new HashSet<>();
    private int contentHeight;
    private float scroll;
    private float scrollTarget;

    // waktu & animasi
    private long openStart;
    private long lastFrame;
    private long tabSwitchStart;
    private float frameDt;
    private float tabIndicator = -1f;

    // layout (dihitung ulang tiap frame karena panel meluncur)
    private int px, py, pw, ph, cx, cy, cw, ch;

    // input
    private Control pressed;
    private double pressX, pressY;
    private boolean moved;
    private boolean dragCapture;

    private String status = "";
    private long statusUntil;

    public EchoUIScreen(Screen parent) {
        super(Text.translatable("echoui.title"));
        this.parent = parent;
    }

    // ================================================================= siklus layar

    @Override
    protected void init() {
        long now = Util.getMeasuringTimeMs();
        if (openStart == 0L) {
            openStart = now;
        }
        lastFrame = now;
        tabSwitchStart = now - 1000L;
        CustomSounds.ensureSourceDir();
        buildTab();
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        EchoConfig.get().save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext g, int mouseX, int mouseY, float delta) {
        // tanpa blur (lebih ringan di HP): cukup gradasi gelap
        g.fillGradient(0, 0, width, height, 0xC0080B10, 0xE0050709);
    }

    // ================================================================= util

    private static String tr(String key, Object... args) {
        return Text.translatable(key, args).getString();
    }

    private static int argb(int color, float alpha) {
        int a = (int) (((color >>> 24) & 0xFF) * MathHelper.clamp(alpha, 0f, 1f));
        return (a << 24) | (color & 0xFFFFFF);
    }

    private static float ease(float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float smooth(float dt, float speed) {
        return 1f - (float) Math.exp(-dt * speed);
    }

    private Theme theme() {
        return EchoConfig.get().theme();
    }

    private boolean animated() {
        EchoConfig cfg = EchoConfig.get();
        return cfg.animations && !cfg.performanceMode;
    }

    private void text(DrawContext g, String s, int x, int y, int color, float alpha) {
        int c = argb(color, alpha);
        if (((c >>> 24) & 0xFF) < 8) {
            return;
        }
        g.drawText(textRenderer, s, x, y, c, false);
    }

    private int textW(String s) {
        return textRenderer.getWidth(s);
    }

    /** Kotak dengan sudut terpotong 1px (efek membulat murah). */
    private static void box(DrawContext g, int x, int y, int w, int h, int color) {
        if (w <= 2 || h <= 2) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x + 1, y, x + w - 1, y + h, color);
        g.fill(x, y + 1, x + w, y + h - 1, color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void setStatus(String s) {
        status = s;
        statusUntil = Util.getMeasuringTimeMs() + 3500L;
    }

    private int panelWidth() {
        return Math.min(width - 10, 380);
    }

    private int tabWidth() {
        return (pw - PAD * 2) / Tab.values().length;
    }

    // ================================================================= layout

    private void layout(float open) {
        pw = panelWidth();
        ph = Math.min(height - 10, 250);
        px = (width - pw) / 2;
        py = (height - ph) / 2 + (int) ((1f - open) * 14f);
        cx = px + PAD;
        cy = py + 26 + TAB_H + 4;
        cw = pw - PAD * 2;
        ch = ph - (cy - py) - 30;
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - ch);
    }

    private void clampScroll() {
        scrollTarget = MathHelper.clamp(scrollTarget, 0f, maxScroll());
        scroll = MathHelper.clamp(scroll, 0f, maxScroll());
    }

    private void setTab(Tab t) {
        if (t == tab) {
            return;
        }
        tab = t;
        scroll = 0f;
        scrollTarget = 0f;
        tabSwitchStart = Util.getMeasuringTimeMs();
        buildTab();
        EchoSoundPlayer.play(EchoSound.GUI_SELECT);
    }

    // ================================================================= render

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        frameDt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        boolean anim = animated();
        float open = anim ? ease((now - openStart) / 240f) : 1f;
        Theme th = theme();
        EchoConfig cfg = EchoConfig.get();

        layout(open);
        renderBackground(g, mouseX, mouseY, delta);

        // panel + garis tepi bercahaya
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, argb(th.accent, 0.30f * open));
        g.fill(px, py, px + pw, py + ph, argb(th.panel, open));
        g.fillGradient(px, py, px + pw, py + 24, argb(th.accentDark, open), argb(th.panel, open));
        g.fill(px, py + 23, px + pw, py + 24, argb(th.accent, 0.5f * open));

        // judul + profil aktif
        text(g, tr("echoui.title"), px + PAD + 2, py + 8, th.accent, open);
        String prof = tr("echoui.label.profile", cfg.activeProfile);
        text(g, prof, px + pw - PAD - textW(prof), py + 8, Theme.DIM, open);

        renderTabs(g, mouseX, mouseY, th, open);
        renderContent(g, mouseX, mouseY, th, now, anim);
        renderFooter(g, mouseX, mouseY, th, open, now);
    }

    private void renderTabs(DrawContext g, int mx, int my, Theme th, float open) {
        int tw = tabWidth();
        int ty = py + 26;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int x = cx + i * tw;
            boolean active = tabs[i] == tab;
            boolean hov = inside(mx, my, x, ty, tw, TAB_H);
            if (hov && !active) {
                g.fill(x + 1, ty, x + tw - 1, ty + TAB_H, argb(0xFFFFFFFF, 0.06f * open));
            }
            String label = textRenderer.trimToWidth(tr(tabs[i].key()), tw - 4);
            text(g, label, x + (tw - textW(label)) / 2, ty + 5, active ? Theme.TEXT : Theme.DIM, open);
        }
        float target = cx + tab.ordinal() * tw;
        if (tabIndicator < 0f || !animated()) {
            tabIndicator = target;
        } else {
            tabIndicator += (target - tabIndicator) * smooth(frameDt, 16f);
        }
        int ix = Math.round(tabIndicator);
        g.fill(ix + 4, ty + TAB_H - 2, ix + tw - 4, ty + TAB_H, argb(th.accent, open));
    }

    private void renderContent(DrawContext g, int mx, int my, Theme th, long now, boolean anim) {
        float tp = anim ? ease((now - tabSwitchStart) / 220f) : 1f;
        int xoff = (int) ((1f - tp) * 18f);

        if (anim) {
            scroll += (scrollTarget - scroll) * smooth(frameDt, 18f);
            if (Math.abs(scrollTarget - scroll) < 0.4f) {
                scroll = scrollTarget;
            }
        } else {
            scroll = scrollTarget;
        }
        boolean needsBar = contentHeight > ch;
        int rw = cw - (needsBar ? 6 : 0);
        int scrollInt = Math.round(scroll);

        g.enableScissor(cx, cy, cx + cw, cy + ch);
        for (Control c : controls) {
            c.place(cx + xoff, cy + c.y - scrollInt, rw);
            if (c.ry + c.h < cy || c.ry > cy + ch) {
                continue;
            }
            boolean hov = inside(mx, my, c.rx, Math.max(c.ry, cy), c.rw, Math.min(c.ry + c.h, cy + ch) - Math.max(c.ry, cy));
            c.updateHover(frameDt, pressed == null ? hov : pressed == c);
            c.render(g, tp);
        }
        g.disableScissor();

        if (needsBar) {
            int trackX = cx + cw - 3;
            g.fill(trackX, cy, trackX + 2, cy + ch, argb(Theme.TRACK, 0.8f));
            float frac = ch / (float) contentHeight;
            int thumbH = Math.max(14, (int) (ch * frac));
            int thumbY = cy + (int) ((ch - thumbH) * (maxScroll() == 0 ? 0f : scroll / maxScroll()));
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, argb(th.accent, 0.9f));
        }
    }

    private void renderFooter(DrawContext g, int mx, int my, Theme th, float open, long now) {
        int fy = py + ph - 24;
        int bw = 70;
        int doneX = px + pw - PAD - bw;
        int resetX = px + PAD;

        boolean hovDone = inside(mx, my, doneX, fy, bw, 18);
        box(g, doneX, fy, bw, 18, argb(hovDone ? th.accent : th.accentDark, open));
        String done = tr("echoui.button.done");
        text(g, done, doneX + (bw - textW(done)) / 2, fy + 5, hovDone ? 0xFF10151B : Theme.TEXT, open);

        boolean hovReset = inside(mx, my, resetX, fy, bw, 18);
        box(g, resetX, fy, bw, 18, argb(hovReset ? 0xFF3A4452 : 0xFF2B3440, open));
        String reset = tr("echoui.button.reset");
        text(g, reset, resetX + (bw - textW(reset)) / 2, fy + 5, Theme.TEXT, open);

        if (now < statusUntil && !status.isEmpty()) {
            String s = textRenderer.trimToWidth(status, pw - bw * 2 - PAD * 4);
            text(g, s, px + (pw - textW(s)) / 2, fy + 5, th.accent, open);
        }
    }

    // ================================================================= input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) {
            return false;
        }
        Theme th = theme();

        // tab
        int tw = tabWidth();
        int ty = py + 26;
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (inside(mx, my, cx + i * tw, ty, tw, TAB_H)) {
                setTab(tabs[i]);
                return true;
            }
        }

        // footer
        int fy = py + ph - 24;
        int bw = 70;
        if (inside(mx, my, px + pw - PAD - bw, fy, bw, 18)) {
            EchoSoundPlayer.play(EchoSound.BUTTON_BACK);
            close();
            return true;
        }
        if (inside(mx, my, px + PAD, fy, bw, 18)) {
            EchoConfig.get().applyProfile(Presets.builtIn().get(0));
            buildTab();
            EchoSoundPlayer.play(EchoSound.BUTTON_CONFIRM);
            setStatus(tr("echoui.status.reset"));
            return true;
        }

        // konten
        pressed = null;
        moved = false;
        dragCapture = false;
        if (inside(mx, my, cx, cy, cw, ch)) {
            for (Control c : controls) {
                if (c.contains(mx, my)) {
                    pressed = c;
                    pressX = mx;
                    pressY = my;
                    if (c.capturesDrag()) {
                        dragCapture = true;
                        c.beginDrag();
                        c.drag(mx);
                    }
                    return true;
                }
            }
            // sentuh area kosong -> tetap bisa geser untuk scroll
            pressX = mx;
            pressY = my;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button != 0) {
            return false;
        }
        if (pressed != null && dragCapture) {
            pressed.drag(mx);
            return true;
        }
        if (Math.abs(my - pressY) > 4 || Math.abs(mx - pressX) > 4) {
            moved = true;
        }
        if (moved && contentHeight > ch) {
            scrollTarget -= (float) dy;
            clampScroll();
            scroll = scrollTarget;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button != 0) {
            return false;
        }
        Control c = pressed;
        pressed = null;
        if (c != null) {
            if (dragCapture) {
                c.release();
            } else if (!moved) {
                c.activate(mx, my);
            }
        }
        dragCapture = false;
        moved = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (inside(mx, my, cx, cy, cw, ch)) {
            scrollTarget -= (float) vertical * 24f;
            clampScroll();
            return true;
        }
        return false;
    }

    // ================================================================= isi tab

    private void add(Control c) {
        controls.add(c);
    }

    private int contentWidth() {
        return panelWidth() - PAD * 2 - 6;
    }

    private void buildTab() {
        controls.clear();
        customKeys.clear();
        for (EchoSound s : EchoSound.values()) {
            if (java.nio.file.Files.isRegularFile(CustomSounds.sourceFile(s))) {
                customKeys.add(s.key());
            }
        }
        EchoConfig cfg = EchoConfig.get();

        switch (tab) {
            case VOLUME -> {
                add(new Header(tr("echoui.header.volume")));
                add(new Visualizer());
                add(new Slider(tr("echoui.slider.master"), 0, 1, 0.01f,
                        () -> cfg.master, v -> cfg.master = (float) v, v -> Math.round(v * 100) + "%",
                        null, EchoSound.BUTTON_CLICK));
                for (EchoCategory c : EchoCategory.values()) {
                    add(new Slider(tr(c.translationKey()), 0, 1, 0.01f,
                            () -> cfg.categoryVolume(c), v -> cfg.setCategoryVolume(c, (float) v),
                            v -> Math.round(v * 100) + "%", c, previewFor(c)));
                }
                add(new Header(tr("echoui.header.pitch")));
                add(new Slider(tr("echoui.slider.pitch"), 0.5f, 1.5f, 0.01f,
                        () -> cfg.pitchShift, v -> cfg.pitchShift = (float) v,
                        v -> "x" + String.format("%.2f", v), null, EchoSound.BUTTON_CLICK));
                add(new Slider(tr("echoui.slider.variation"), 0, 0.3f, 0.01f,
                        () -> cfg.pitchVariation, v -> cfg.pitchVariation = (float) v,
                        v -> "\u00B1" + Math.round(v * 100) + "%", null, EchoSound.INVENTORY_PICKUP));
                add(new Header(tr("echoui.header.options")));
                add(new Toggle(tr("echoui.option.replace_vanilla"), () -> cfg.replaceVanilla, v -> cfg.replaceVanilla = v));
                add(new Toggle(tr("echoui.option.combat"), () -> cfg.combatEnabled, v -> cfg.combatEnabled = v));
                add(new Toggle(tr("echoui.option.environment"), () -> cfg.environmentEnabled, v -> cfg.environmentEnabled = v));
                add(new Toggle(tr("echoui.option.hover"), () -> cfg.hoverSounds, v -> cfg.hoverSounds = v));
            }
            case SOUNDS -> {
                add(new Note(tr("echoui.sounds.note"), contentWidth()));
                for (EchoCategory c : EchoCategory.values()) {
                    add(new Header(tr(c.translationKey())));
                    for (EchoSound s : EchoSound.values()) {
                        if (s.category == c) {
                            add(new SoundRow(s));
                        }
                    }
                }
            }
            case PROFILES -> {
                add(new Header(tr("echoui.header.presets")));
                add(new Note(tr("echoui.profiles.note"), contentWidth()));
                for (Profile p : cfg.allProfiles()) {
                    add(new ProfileRow(p, cfg.isBuiltIn(p)));
                }
                add(new ActionButton(tr("echoui.profiles.save"), this::saveCurrentProfile));
            }
            case CUSTOM -> {
                List<String> found = CustomSounds.detected();
                add(new Header(tr("echoui.header.custom")));
                add(new Note(tr("echoui.custom.note"), contentWidth()));
                add(new Note(tr("echoui.custom.folder", CustomSounds.sourceDir().toString()), contentWidth(), 0xFF9FB3C8));
                String list = found.isEmpty() ? tr("echoui.custom.none") : tr("echoui.custom.found", found.size(), String.join(", ", found));
                add(new Note(list, contentWidth(), Theme.DIM));
                add(new ActionButton(tr("echoui.custom.copy"), () -> {
                    if (client != null) {
                        client.keyboard.setClipboard(CustomSounds.sourceDir().toString());
                    }
                    setStatus(tr("echoui.custom.copied"));
                }));
                add(new ActionButton(tr("echoui.custom.apply"), () -> {
                    try {
                        int n = CustomSounds.apply();
                        setStatus(tr("echoui.custom.applied", n));
                    } catch (Exception e) {
                        EchoUIClient.LOGGER.error("Gagal menerapkan suara custom", e);
                        setStatus(tr("echoui.custom.error"));
                    }
                }));
                add(new ActionButton(tr("echoui.custom.reset"), () -> {
                    try {
                        CustomSounds.reset();
                        setStatus(tr("echoui.custom.reset_done"));
                    } catch (Exception e) {
                        EchoUIClient.LOGGER.error("Gagal mereset suara custom", e);
                        setStatus(tr("echoui.custom.error"));
                    }
                }));
            }
            case THEME -> {
                add(new Header(tr("echoui.header.themes")));
                add(new ThemeRow());
                add(new Header(tr("echoui.header.display")));
                add(new Toggle(tr("echoui.option.animations"), () -> cfg.animations, v -> cfg.animations = v));
                add(new Toggle(tr("echoui.option.performance"), () -> cfg.performanceMode, v -> cfg.performanceMode = v));
                add(new Note(tr("echoui.option.performance_note"), contentWidth()));
            }
        }

        int y = 0;
        for (Control c : controls) {
            c.y = y;
            y += c.h + 2;
        }
        contentHeight = y;
        clampScroll();
    }

    private static EchoSound previewFor(EchoCategory c) {
        return switch (c) {
            case INVENTORY -> EchoSound.INVENTORY_PICKUP;
            case GUI -> EchoSound.GUI_SELECT;
            case BUTTON -> EchoSound.BUTTON_CLICK;
            case ITEM -> EchoSound.ITEM_PICKUP;
            case TOOL -> EchoSound.TOOL_AXE_STRIP;
            case ARMOR -> EchoSound.ARMOR_IRON;
            case COMBAT -> EchoSound.COMBAT_HIT;
            case ENVIRONMENT -> EchoSound.ENV_NIGHT;
        };
    }

    private void saveCurrentProfile() {
        EchoConfig cfg = EchoConfig.get();
        int n = 1;
        String name;
        boolean taken;
        do {
            name = "Custom " + n++;
            final String candidate = name;
            taken = cfg.allProfiles().stream().anyMatch(p -> p.name.equals(candidate));
        } while (taken);
        cfg.userProfiles.add(cfg.snapshot(name));
        cfg.activeProfile = name;
        cfg.save();
        buildTab();
        setStatus(tr("echoui.profiles.saved", name));
    }

    // ================================================================= kontrol

    private abstract class Control {
        int y;
        int h = 20;
        int rx, ry, rw;
        float hover;

        void place(int x, int yy, int w) {
            rx = x;
            ry = yy;
            rw = w;
        }

        void updateHover(float dt, boolean hov) {
            float target = hov ? 1f : 0f;
            hover = animated() ? hover + (target - hover) * smooth(dt, 14f) : target;
        }

        boolean contains(double mx, double my) {
            return inside(mx, my, rx, ry, rw, h);
        }

        abstract void render(DrawContext g, float alpha);

        boolean capturesDrag() {
            return false;
        }

        void beginDrag() {
        }

        void drag(double mx) {
        }

        void release() {
        }

        void activate(double mx, double my) {
        }
    }

    /** Judul bagian. */
    private final class Header extends Control {
        private final String label;

        Header(String label) {
            this.label = label;
            this.h = 16;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            text(g, label, rx, ry + 5, th.accent, a);
            int lx = rx + textW(label) + 6;
            g.fill(lx, ry + 9, rx + rw, ry + 10, argb(th.accent, 0.25f * a));
        }
    }

    /** Teks catatan yang dibungkus otomatis. */
    private final class Note extends Control {
        private final List<OrderedText> lines;
        private final int color;

        Note(String s, int width) {
            this(s, width, Theme.DIM);
        }

        Note(String s, int width, int color) {
            this.lines = textRenderer.wrapLines(Text.literal(s), Math.max(40, width));
            this.color = color;
            this.h = lines.size() * 10 + 4;
        }

        @Override
        void render(DrawContext g, float a) {
            int yy = ry + 2;
            int c = argb(color, a);
            if (((c >>> 24) & 0xFF) < 8) {
                return;
            }
            for (OrderedText line : lines) {
                g.drawText(textRenderer, line, rx, yy, c, false);
                yy += 10;
            }
        }
    }

    /** Slider dengan meter aktivitas live di bawahnya. */
    private final class Slider extends Control {
        private final String label;
        private final float min;
        private final float max;
        private final float step;
        private final DoubleSupplier getter;
        private final DoubleConsumer setter;
        private final DoubleFunction<String> fmt;
        private final EchoCategory meter;
        private final EchoSound preview;
        private int lastStep = Integer.MIN_VALUE;

        Slider(String label, float min, float max, float step, DoubleSupplier getter, DoubleConsumer setter,
               DoubleFunction<String> fmt, EchoCategory meter, EchoSound preview) {
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.getter = getter;
            this.setter = setter;
            this.fmt = fmt;
            this.meter = meter;
            this.preview = preview;
            this.h = 28;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            float v = (float) getter.getAsDouble();
            float frac = MathHelper.clamp((v - min) / (max - min), 0f, 1f);
            String val = fmt.apply(v);
            text(g, label, rx, ry + 2, Theme.TEXT, a);
            text(g, val, rx + rw - textW(val), ry + 2, th.accent, a);

            int ty = ry + 15;
            box(g, rx, ty, rw, 6, argb(Theme.TRACK, a));
            int fillW = (int) (rw * frac);
            if (fillW > 0) {
                box(g, rx, ty, Math.max(fillW, 3), 6, argb(th.accent, a * (0.75f + 0.25f * hover)));
            }
            int kx = rx + MathHelper.clamp(fillW, 2, rw - 2);
            g.fill(kx - 2, ty - 2, kx + 2, ty + 8, argb(Theme.TEXT, a));

            if (meter != null) {
                float level = SoundActivity.level(meter);
                if (level > 0f) {
                    g.fill(rx, ty + 9, rx + (int) (rw * MathHelper.clamp(level, 0f, 1f)), ty + 11, argb(th.accent, a * 0.8f));
                }
            }
        }

        @Override
        boolean capturesDrag() {
            return true;
        }

        @Override
        void beginDrag() {
            lastStep = Integer.MIN_VALUE;
        }

        @Override
        void drag(double mx) {
            float frac = MathHelper.clamp((float) ((mx - rx) / rw), 0f, 1f);
            float raw = min + frac * (max - min);
            float snapped = MathHelper.clamp(Math.round(raw / step) * step, min, max);
            setter.accept(snapped);
            int idx = Math.round((snapped - min) / step);
            // bunyi tick tiap ~5% geseran
            int bucket = Math.round((snapped - min) / (max - min) * 20f);
            if (lastStep != Integer.MIN_VALUE && bucket != lastStep) {
                EchoSoundPlayer.play(EchoSound.GUI_SLIDER, 1.0f, 0.85f + 0.3f * frac);
            }
            lastStep = bucket;
        }

        @Override
        void release() {
            if (preview != null) {
                EchoSoundPlayer.play(preview);
            }
        }
    }

    /** Saklar on/off dengan animasi geser. */
    private final class Toggle extends Control {
        private final String label;
        private final BooleanSupplier getter;
        private final Consumer<Boolean> setter;
        private float pos = -1f;

        Toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
            this.label = label;
            this.getter = getter;
            this.setter = setter;
            this.h = 22;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            boolean on = getter.getAsBoolean();
            float target = on ? 1f : 0f;
            if (pos < 0f || !animated()) {
                pos = target;
            } else {
                pos += (target - pos) * smooth(frameDt, 20f);
            }
            if (hover > 0.01f) {
                box(g, rx, ry, rw, h, argb(0xFFFFFFFF, 0.05f * hover * a));
            }
            String shown = textRenderer.trimToWidth(label, rw - 40);
            text(g, shown, rx + 4, ry + 7, Theme.TEXT, a);

            int sw = 26;
            int sh = 12;
            int sx = rx + rw - sw - 4;
            int sy = ry + (h - sh) / 2;
            box(g, sx, sy, sw, sh, argb(on ? th.accent : 0xFF3A4452, a));
            int kx = sx + 2 + Math.round((sw - sh) * pos);
            g.fill(kx, sy + 2, kx + sh - 4, sy + sh - 2, argb(0xFFFFFFFF, a));
        }

        @Override
        void activate(double mx, double my) {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            EchoSoundPlayer.play(next ? EchoSound.BUTTON_TOGGLE_ON : EchoSound.BUTTON_TOGGLE_OFF);
        }
    }

    /** Tombol aksi selebar baris. */
    private final class ActionButton extends Control {
        private final String label;
        private final Runnable action;

        ActionButton(String label, Runnable action) {
            this.label = label;
            this.action = action;
            this.h = 22;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            int base = 0xFF2B3440;
            int bg = hover > 0.5f ? th.accentDark : base;
            box(g, rx, ry + 1, rw, h - 2, argb(bg, a));
            if (hover > 0.01f) {
                g.fill(rx + 1, ry + h - 3, rx + rw - 1, ry + h - 2, argb(th.accent, a * hover));
            }
            String shown = textRenderer.trimToWidth(label, rw - 8);
            text(g, shown, rx + (rw - textW(shown)) / 2, ry + 7, Theme.TEXT, a);
        }

        @Override
        void activate(double mx, double my) {
            EchoSoundPlayer.play(EchoSound.BUTTON_CLICK);
            action.run();
        }
    }

    /** Baris satu efek suara: ketuk untuk pratinjau, chip kanan untuk mute. */
    private final class SoundRow extends Control {
        private final EchoSound sound;

        SoundRow(EchoSound sound) {
            this.sound = sound;
            this.h = 22;
        }

        private int muteX() {
            return rx + rw - 46;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            EchoConfig cfg = EchoConfig.get();
            boolean muted = cfg.isMuted(sound);
            if (hover > 0.01f) {
                box(g, rx, ry, rw, h, argb(0xFFFFFFFF, 0.06f * hover * a));
            }
            String name = tr(sound.translationKey());
            if (customKeys.contains(sound.key())) {
                name = name + " *";
            }
            String shown = textRenderer.trimToWidth(name, muteX() - rx - 44);
            text(g, shown, rx + 4, ry + 7, muted ? Theme.DIM : Theme.TEXT, a);

            // tombol play (segitiga digambar dengan kolom piksel)
            int playX = muteX() - 34;
            box(g, playX, ry + 3, 30, h - 6, argb(th.accentDark, a));
            int tx = playX + 12;
            int ty = ry + h / 2;
            for (int i = 0; i < 5; i++) {
                g.fill(tx + i, ty - (4 - i), tx + i + 1, ty + (4 - i) + 1, argb(th.accent, a));
            }

            // chip mute
            String chip = muted ? tr("echoui.button.muted") : tr("echoui.button.on");
            box(g, muteX(), ry + 3, 42, h - 6, argb(muted ? 0xFF4A2B2B : 0xFF2B3440, a));
            text(g, chip, muteX() + (42 - textW(chip)) / 2, ry + 7, muted ? Theme.DANGER : Theme.DIM, a);
        }

        @Override
        void activate(double mx, double my) {
            EchoConfig cfg = EchoConfig.get();
            if (mx >= muteX()) {
                boolean next = !cfg.isMuted(sound);
                cfg.setMuted(sound, next);
                EchoSoundPlayer.play(next ? EchoSound.BUTTON_TOGGLE_OFF : EchoSound.BUTTON_TOGGLE_ON);
            } else {
                EchoSoundPlayer.preview(sound);
            }
        }
    }

    /** Baris profil/preset. */
    private final class ProfileRow extends Control {
        private final Profile profile;
        private final boolean builtIn;

        ProfileRow(Profile profile, boolean builtIn) {
            this.profile = profile;
            this.builtIn = builtIn;
            this.h = 24;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            boolean active = profile.name.equals(EchoConfig.get().activeProfile);
            int bg = active ? th.accentDark : 0xFF222B36;
            box(g, rx, ry + 1, rw, h - 2, argb(bg, a));
            if (active) {
                g.fill(rx, ry + 2, rx + 2, ry + h - 2, argb(th.accent, a));
            }
            if (hover > 0.01f) {
                box(g, rx, ry + 1, rw, h - 2, argb(0xFFFFFFFF, 0.06f * hover * a));
            }
            text(g, profile.name, rx + 8, ry + 8, Theme.TEXT, a);
            String tag = builtIn ? tr("echoui.profiles.builtin") : tr("echoui.profiles.mine");
            int right = rx + rw - 6;
            if (!builtIn) {
                text(g, "x", right - textW("x"), ry + 8, Theme.DANGER, a);
                right -= 18;
            }
            text(g, tag, right - textW(tag), ry + 8, Theme.DIM, a);
        }

        @Override
        void activate(double mx, double my) {
            EchoConfig cfg = EchoConfig.get();
            if (!builtIn && mx >= rx + rw - 24) {
                cfg.userProfiles.remove(profile);
                cfg.save();
                buildTab();
                EchoSoundPlayer.play(EchoSound.BUTTON_BACK);
                setStatus(tr("echoui.profiles.deleted", profile.name));
                return;
            }
            cfg.applyProfile(profile);
            cfg.save();
            EchoSoundPlayer.play(EchoSound.BUTTON_CONFIRM);
            setStatus(tr("echoui.profiles.applied", profile.name));
        }
    }

    /** Pilihan tema warna. */
    private final class ThemeRow extends Control {
        private static final int SIZE = 28;
        private static final int GAP = 8;

        ThemeRow() {
            this.h = 50;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme current = theme();
            Theme[] all = Theme.values();
            for (int i = 0; i < all.length; i++) {
                int x = rx + 4 + i * (SIZE + GAP);
                boolean selected = all[i] == current;
                if (selected) {
                    g.fill(x - 2, ry + 1, x + SIZE + 2, ry + SIZE + 5, argb(0xFFFFFFFF, a));
                }
                g.fill(x, ry + 3, x + SIZE, ry + SIZE + 3, argb(all[i].panel | 0xFF000000, a));
                g.fill(x + 3, ry + 6, x + SIZE - 3, ry + SIZE, argb(all[i].accent, a));
            }
            String name = tr(current.translationKey());
            text(g, name, rx + 4, ry + SIZE + 10, Theme.TEXT, a);
        }

        @Override
        void activate(double mx, double my) {
            Theme[] all = Theme.values();
            for (int i = 0; i < all.length; i++) {
                int x = rx + 4 + i * (SIZE + GAP);
                if (mx >= x - 2 && mx < x + SIZE + 2) {
                    EchoConfig.get().theme = all[i].name();
                    EchoConfig.get().save();
                    EchoSoundPlayer.play(EchoSound.GUI_SELECT);
                    return;
                }
            }
        }
    }

    /** Visual sound settings: batang volume terpasang + aktivitas suara live per kategori. */
    private final class Visualizer extends Control {
        Visualizer() {
            this.h = 52;
        }

        @Override
        void render(DrawContext g, float a) {
            Theme th = theme();
            EchoConfig cfg = EchoConfig.get();
            EchoCategory[] cats = EchoCategory.values();
            int colW = rw / cats.length;
            int maxH = 32;
            int base = ry + 2 + maxH;
            box(g, rx, ry, rw, h, argb(0xFF10161D, a));
            for (int i = 0; i < cats.length; i++) {
                EchoCategory c = cats[i];
                int x0 = rx + i * colW + 5;
                int bw = colW - 10;
                float configured = cfg.master * cfg.categoryVolume(c);
                boolean disabled = !EchoSoundPlayer.isCategoryEnabled(c);
                int hv = (int) (maxH * configured);
                g.fill(x0, base - hv, x0 + bw, base, argb(th.accent, (disabled ? 0.08f : 0.28f) * a));
                float live = SoundActivity.level(c);
                int lh = (int) (maxH * Math.min(1f, live) * Math.max(0.2f, configured));
                if (lh > 0) {
                    g.fill(x0, base - lh, x0 + bw, base, argb(th.accent, a));
                }
                g.fill(x0, base, x0 + bw, base + 1, argb(Theme.DIM, 0.6f * a));
                String name = textRenderer.trimToWidth(tr(c.translationKey()), colW - 2);
                text(g, name, rx + i * colW + (colW - textW(name)) / 2, base + 4, disabled ? Theme.DIM : Theme.TEXT, a);
            }
        }
    }
}
