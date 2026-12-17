package de.blockphone.client;

import de.blockphone.client.apps.SmsApp;
import de.blockphone.net.Payloads.*;
import de.blockphone.net.PostData;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class BlockPhoneClient implements ClientModInitializer {
    public static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of("blockphone", "phone"));
    public static KeyBinding OPEN_KEY;

    private static int ringTicks;

    @Override
    public void onInitializeClient() {
        OPEN_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.blockphone.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            fixKeyConflict(mc);
            while (OPEN_KEY.wasPressed()) {
                if (mc.currentScreen == null && mc.player != null && !Capture.active) mc.setScreen(new PhoneScreen());
            }
            Capture.tick(mc);
            ring(mc);
            if (PhoneState.callState == CallState.ENDED && System.currentTimeMillis() - PhoneState.callEndedAt > 3000)
                PhoneState.callState = CallState.NONE;
        });

        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(PhoneState::reset));
        ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> mc.execute(PhoneState::reset));

        ClientPlayNetworking.registerGlobalReceiver(CallState.ID, (p, ctx) -> onCall(p));
        ClientPlayNetworking.registerGlobalReceiver(SmsReceive.ID, (p, ctx) -> onSms(p));
        ClientPlayNetworking.registerGlobalReceiver(Notice.ID, (p, ctx) -> {
            String txt = Lang.t(p.text());
            PhoneState.toast(txt);
            banner("BlockPhone", txt, 0xFF8E8E93);
        });
        ClientPlayNetworking.registerGlobalReceiver(FeedData.ID, (p, ctx) -> {
            for (PostData old : PhoneState.posts) ImageCache.forget(old);
            PhoneState.posts.clear();
            PhoneState.posts.addAll(p.posts());
            PhoneState.feedVersion++;
        });
        ClientPlayNetworking.registerGlobalReceiver(PostNew.ID, (p, ctx) -> {
            PhoneState.posts.add(p.post());
            // nur die neuesten behalten (wie der Server)
            for (int kind = 0; kind < 2; kind++) {
                int max = kind == PostData.KIND_GRAM ? 30 : 20, n = 0;
                for (int i = PhoneState.posts.size() - 1; i >= 0; i--) {
                    PostData q = PhoneState.posts.get(i);
                    if (q.kind == kind && ++n > max) { ImageCache.forget(q); PhoneState.posts.remove(i); }
                }
            }
            PhoneState.feedVersion++;
            if (!p.post().author.equals(PhoneState.me()))
                banner(p.post().kind == PostData.KIND_GRAM ? "Minegram" : "Crafttok",
                        Lang.f(p.post().kind == PostData.KIND_GRAM ? "%s hat ein Foto gepostet" : "%s hat einen Clip gepostet", p.post().author),
                        p.post().kind == PostData.KIND_GRAM ? 0xFFD6366F : 0xFFFE2C55);
        });
        ClientPlayNetworking.registerGlobalReceiver(PhoneHolder.ID, (p, ctx) -> {
            if (p.held()) HeldPhone.others.put(p.player(), p.color());
            else HeldPhone.others.remove(p.player());
        });
        ClientPlayNetworking.registerGlobalReceiver(PostMeta.ID, (p, ctx) -> {
            PostData post = PhoneState.find(p.id());
            if (post != null) {
                post.likedBy = p.likedBy();
                post.comments = p.comments();
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.of("blockphone", "hud"), (c, tc) -> hud(c));
    }

    /** Minecraft benutzt P schon für "Soziale Interaktionen". Beim ersten Start einmal freimachen. */
    private static void fixKeyConflict(MinecraftClient mc) {
        PhoneConfig cfg = PhoneConfig.get();
        if (cfg.keyFixed || mc.options == null) return;
        cfg.keyFixed = true;
        cfg.save();
        if (mc.options.socialInteractionsKey.equals(OPEN_KEY)) {
            mc.options.socialInteractionsKey.setBoundKey(InputUtil.UNKNOWN_KEY);
            KeyBinding.updateKeysByCode();
            mc.options.write();
        }
    }

    private static void onCall(CallState p) {
        int old = PhoneState.callState;
        PhoneState.callState = p.state();
        PhoneState.callOther = p.other();
        PhoneState.callVoice = p.voice();
        PhoneState.callInfo = p.info();
        MinecraftClient mc = MinecraftClient.getInstance();
        switch (p.state()) {
            case CallState.INCOMING -> {
                ringTicks = 0;
                if (mc.currentScreen instanceof PhoneScreen ps) ps.open(PhoneScreen.AppId.PHONE);
            }
            case CallState.ACTIVE -> {
                PhoneState.callStart = System.currentTimeMillis();
                PhoneState.callLog.add(new PhoneState.CallLog(p.other(), old == CallState.OUTGOING, false, System.currentTimeMillis()));
                banner("Blockruf", Lang.f("Verbunden mit %s", p.other()), 0xFF34C759);
            }
            case CallState.ENDED -> {
                PhoneState.callEndedAt = System.currentTimeMillis();
                if (old == CallState.INCOMING && p.info().equals("Verpasster Anruf")) {
                    PhoneState.missedCalls++;
                    PhoneState.callLog.add(new PhoneState.CallLog(p.other(), false, true, System.currentTimeMillis()));
                    banner("Blockruf", Lang.f("Verpasster Anruf von %s", p.other()), 0xFFFF3B30);
                } else if (old == CallState.OUTGOING) {
                    PhoneState.callLog.add(new PhoneState.CallLog(p.other(), true, false, System.currentTimeMillis()));
                }
                if (old != CallState.NONE)
                    mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.7f, 0.6f));
            }
            default -> {}
        }
    }

    private static void onSms(SmsReceive p) {
        PhoneState.addSms(p.from(), false, p.text());
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean showing = mc.currentScreen instanceof PhoneScreen ps && ps.current() == PhoneScreen.AppId.SMS
                && PhoneScreen.app(PhoneScreen.AppId.SMS) instanceof SmsApp s && s.showing(p.from());
        if (!showing) {
            PhoneState.unread.merge(p.from(), 1, Integer::sum);
            banner(Lang.f("Pixel-SMS von %s", p.from()), p.text(), 0xFF2D8CF0);
        }
        mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.6f, 0.6f));
    }

    public static void banner(String title, String text, int color) {
        PhoneState.banner = new PhoneState.Banner(title, text, color, System.currentTimeMillis() + 4500);
    }

    /** Klingelton bei eingehendem Anruf, Freizeichen beim Anrufen. */
    private static void ring(MinecraftClient mc) {
        if (mc.player == null) return;
        int s = PhoneState.callState;
        if (s == CallState.INCOMING) {
            int k = ringTicks++ % 40;
            float[] melody = {1.19f, 1.5f, 1.78f, 1.5f};
            if (k < 16 && k % 4 == 0)
                mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), melody[k / 4], 0.7f));
        } else if (s == CallState.OUTGOING && mc.currentScreen instanceof PhoneScreen) {
            if (ringTicks++ % 60 == 0)
                mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value(), 0.84f, 0.35f));
        } else ringTicks = 0;
    }

    // ---------------- HUD ----------------

    private static void hud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int sw = c.getScaledWindowWidth();
        String cd = Capture.hudText();
        if (cd != null) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(sw / 2f, c.getScaledWindowHeight() / 2f - 40);
            m.scale(4, 4);
            Gfx.centerShadow(c, cd, 0, 0, 0xFFFFFFFF);
            m.popMatrix();
            Gfx.centerShadow(c, Capture.isVideo() ? "Crafttok-Aufnahme startet ... (2 Sekunden)" : "Minegram-Foto in ...", sw / 2, c.getScaledWindowHeight() / 2 + 2, 0xFFFFFFFF);
            return;
        }
        if (mc.currentScreen instanceof PhoneScreen) return;
        int s = PhoneState.callState;
        if (s == CallState.INCOMING) {
            card(c, sw, "Blockruf", Lang.f("%s ruft an!", PhoneState.callOther), Lang.f("Drücke %s zum Annehmen", OPEN_KEY.getBoundKeyLocalizedText().getString()), 0xFF34C759, PhoneState.callOther);
            return;
        }
        if (s == CallState.ACTIVE) {
            String t = de.blockphone.client.apps.PhoneApp.timer();
            String txt = Lang.f("Anruf mit %s", PhoneState.callOther) + "  " + t;
            int w = Gfx.width(txt) + 16;
            Gfx.round(c, sw / 2 - w / 2, 4, w, 14, 6, 0xE02BB24C);
            Gfx.center(c, txt, sw / 2, 7, 0xFFFFFFFF);
            return;
        }
        PhoneState.Banner b = PhoneState.banner;
        if (b != null) {
            if (System.currentTimeMillis() > b.until()) { PhoneState.banner = null; return; }
            card(c, sw, b.title(), b.text(), null, b.color(), null);
        }
    }

    private static void card(DrawContext c, int sw, String title, String text, String hint, int color, String head) {
        int w = Math.min(220, sw - 20), x = sw / 2 - w / 2, y = 6;
        int h = hint == null ? 30 : 38;
        Gfx.round(c, x, y + 1, w, h, 6, 0x60000000);
        Gfx.round(c, x, y, w, h, 6, 0xF0F4F4F6);
        Gfx.round(c, x + 5, y + 5, 20, 20, 4, color);
        if (head != null) Gfx.head(c, head, x + 7, y + 7, 16);
        else Gfx.item(c, net.minecraft.item.Items.BELL, x + 7, y + 7, 16);
        Gfx.text(c, Gfx.trim(title, w - 36), x + 30, y + 5, 0xFF111111);
        Gfx.text(c, Gfx.trim(text, w - 36), x + 30, y + 16, 0xFF444444);
        if (hint != null) Gfx.small(c, hint, x + 30, y + 28, 0xFF2BB24C);
    }
}
