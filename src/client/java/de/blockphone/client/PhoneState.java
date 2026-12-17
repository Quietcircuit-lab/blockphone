package de.blockphone.client;

import de.blockphone.net.Payloads.*;
import de.blockphone.net.PostData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.network.packet.CustomPayload;

import java.util.*;

/** Was das Handy gerade weiß: Anruf, Nachrichten, Feeds, Hinweise. */
public final class PhoneState {
    private PhoneState() {}

    // ---- Anruf ----
    public static int callState = CallState.NONE;
    public static String callOther = "";
    public static boolean callVoice;
    public static String callInfo = "";
    public static long callStart;
    public static long callEndedAt;
    public static int missedCalls;

    public record CallLog(String name, boolean outgoing, boolean missed, long time) {}
    public static final List<CallLog> callLog = new ArrayList<>();

    // ---- Feeds ----
    public static final List<PostData> posts = new ArrayList<>();
    public static boolean feedRequested;
    public static int feedVersion;

    // ---- Hinweise oben im Bild ----
    public record Banner(String title, String text, int color, long until) {}
    public static Banner banner;
    public static String toast;
    public static long toastUntil;

    // ---- SMS ----
    public static final Map<String, Integer> unread = new HashMap<>();
    public static String openChat;

    public static boolean serverHasMod() {
        return ClientPlayNetworking.canSend(CallRequest.ID);
    }

    public static void send(CustomPayload p) {
        if (ClientPlayNetworking.canSend(p.getId())) ClientPlayNetworking.send(p);
        else toast("Der Server hat BlockPhone nicht installiert.");
    }

    public static void toast(String s) {
        toast = s;
        toastUntil = System.currentTimeMillis() + 3500;
    }

    public static String me() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null ? "" : mc.player.getGameProfile().name();
    }

    /** Alle anderen Spieler, die gerade online sind. */
    public static List<String> onlinePlayers() {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<String> out = new ArrayList<>();
        if (mc.getNetworkHandler() == null) return out;
        String me = me();
        for (PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
            String n = e.getProfile().name();
            if (!n.equals(me)) out.add(n);
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static boolean isOnline(String name) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerListEntry(name) != null;
    }

    // ---- SMS-Speicher (pro Server) ----
    public static String serverKey() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ServerInfo info = mc.getCurrentServerEntry();
        if (info != null) return info.address;
        return "Einzelspieler";
    }

    public static Map<String, List<PhoneConfig.Sms>> chats() {
        return PhoneConfig.get().sms.computeIfAbsent(serverKey(), k -> new HashMap<>());
    }

    public static List<PhoneConfig.Sms> chat(String name) {
        return chats().computeIfAbsent(name, k -> new ArrayList<>());
    }

    public static void addSms(String name, boolean me, String text) {
        List<PhoneConfig.Sms> l = chat(name);
        l.add(new PhoneConfig.Sms(me, text, System.currentTimeMillis()));
        while (l.size() > 200) l.remove(0);
        PhoneConfig.get().save();
    }

    public static int totalUnread() {
        int n = 0;
        for (int v : unread.values()) n += v;
        return n;
    }

    // ---- Beiträge ----
    public static void requestFeed() {
        if (!feedRequested && serverHasMod()) {
            feedRequested = true;
            send(new FeedRequest());
        }
    }

    public static List<PostData> posts(int kind) {
        List<PostData> out = new ArrayList<>();
        for (int i = posts.size() - 1; i >= 0; i--) if (posts.get(i).kind == kind) out.add(posts.get(i));
        return out;
    }

    public static PostData find(long id) {
        for (PostData p : posts) if (p.id == id) return p;
        return null;
    }

    public static void reset() {
        callState = CallState.NONE;
        callOther = "";
        callInfo = "";
        callVoice = false;
        posts.clear();
        feedRequested = false;
        feedVersion++;
        banner = null;
        unread.clear();
        callLog.clear();
        missedCalls = 0;
        ImageCache.clear();
        HeldPhone.others.clear();
        HeldPhone.localHeld = false;
    }

    public static String timeAgo(long t) {
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return Lang.t("gerade eben");
        if (s < 3600) return Lang.f("vor %s Min.", s / 60);
        if (s < 86400) return Lang.f("vor %s Std.", s / 3600);
        return Lang.f("vor %s T.", s / 86400);
    }
}
