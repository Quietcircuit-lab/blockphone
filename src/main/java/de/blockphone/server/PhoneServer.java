package de.blockphone.server;

import de.blockphone.BlockPhone;
import de.blockphone.net.Payloads.*;
import de.blockphone.net.PostData;
import de.blockphone.voice.VoiceBridge;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Alles, was der Server für die Handys macht: Anrufe vermitteln, SMS weiterleiten, Beiträge speichern. */
public final class PhoneServer {
    private PhoneServer() {}

    private static final int RING_TICKS = 20 * 30; // 30 Sekunden klingeln
    private static final int MAX_GRAM = 30, MAX_TOK = 20;

    private static MinecraftServer server;
    private static final Map<UUID, Call> calls = new HashMap<>(); // Spieler -> Anruf
    private static final List<PostData> posts = new ArrayList<>();
    private static final Map<UUID, Long> lastPost = new HashMap<>();
    private static final Map<UUID, Integer> holders = new HashMap<>(); // Spieler -> Handyfarbe
    private static long nextId = 1;
    private static boolean dirty;

    private static final class Call {
        final UUID id = UUID.randomUUID();
        final UUID caller, callee;
        boolean active, voice;
        int ringTicks;

        Call(UUID caller, UUID callee) {
            this.caller = caller;
            this.callee = callee;
        }

        UUID other(UUID p) {
            return p.equals(caller) ? callee : caller;
        }
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { save(); calls.clear(); holders.clear(); posts.clear(); server = null; });
        ServerTickEvents.END_SERVER_TICK.register(PhoneServer::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> {
            endCall(handler.player.getUuid(), "Verbindung getrennt");
            setHeld(handler.player, false, 0);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> s.execute(() -> {
            for (var e : holders.entrySet()) send(handler.player, new PhoneHolder(e.getKey(), true, e.getValue()));
        }));
        ServerPlayNetworking.registerGlobalReceiver(PhoneHeld.ID, (p, ctx) -> setHeld(ctx.player(), p.held(), p.color()));

        ServerPlayNetworking.registerGlobalReceiver(CallRequest.ID, (p, ctx) -> startCall(ctx.player(), p.target()));
        ServerPlayNetworking.registerGlobalReceiver(CallAnswer.ID, (p, ctx) -> answer(ctx.player(), p.accept()));
        ServerPlayNetworking.registerGlobalReceiver(CallHangup.ID, (p, ctx) -> endCall(ctx.player().getUuid(), "Aufgelegt"));
        ServerPlayNetworking.registerGlobalReceiver(SmsSend.ID, (p, ctx) -> sms(ctx.player(), p.to(), p.text()));
        ServerPlayNetworking.registerGlobalReceiver(PostCreate.ID, (p, ctx) -> createPost(ctx.player(), p.post()));
        ServerPlayNetworking.registerGlobalReceiver(PostLike.ID, (p, ctx) -> like(ctx.player(), p.id()));
        ServerPlayNetworking.registerGlobalReceiver(PostComment.ID, (p, ctx) -> comment(ctx.player(), p.id(), p.text()));
        ServerPlayNetworking.registerGlobalReceiver(FeedRequest.ID, (p, ctx) -> send(ctx.player(), new FeedData(new ArrayList<>(posts))));
    }

    // ---------------- Hilfen ----------------

    private static void send(ServerPlayerEntity player, CustomPayload payload) {
        if (player != null && ServerPlayNetworking.canSend(player, payload.getId())) ServerPlayNetworking.send(player, payload);
    }

    private static ServerPlayerEntity player(UUID id) {
        return server == null ? null : server.getPlayerManager().getPlayer(id);
    }

    private static String name(ServerPlayerEntity p) {
        return p.getGameProfile().name();
    }

    private static String name(UUID id) {
        ServerPlayerEntity p = player(id);
        return p == null ? "?" : name(p);
    }

    /** Meldung mit Namen: Vorlage und Werte, getrennt durch \0. Das Handy übersetzt die Vorlage. */
    private static String fmt(String template, String... args) {
        return template + "\0" + String.join("\0", args);
    }

    private static void notice(ServerPlayerEntity p, String text) {
        send(p, new Notice(text));
    }

    // ---------------- Handy in der Hand ----------------

    private static void setHeld(ServerPlayerEntity player, boolean held, int color) {
        UUID id = player.getUuid();
        if (held) holders.put(id, Math.max(0, Math.min(19, color)));
        else if (holders.remove(id) == null) return;
        if (server == null) return;
        PhoneHolder msg = new PhoneHolder(id, held, held ? holders.get(id) : 0);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) if (p != player) send(p, msg);
    }

    // ---------------- Anrufe ----------------

    private static void startCall(ServerPlayerEntity caller, String targetName) {
        ServerPlayerEntity target = server.getPlayerManager().getPlayer(targetName);
        if (target == null) { send(caller, new CallState(CallState.ENDED, targetName, false, "Nicht erreichbar")); return; }
        if (target == caller) { send(caller, new CallState(CallState.ENDED, targetName, false, "Du kannst dich nicht selbst anrufen")); return; }
        if (calls.containsKey(caller.getUuid())) { notice(caller, "Du telefonierst schon."); return; }
        if (!ServerPlayNetworking.canSend(target, CallState.ID)) {
            send(caller, new CallState(CallState.ENDED, targetName, false, fmt("%s hat kein BlockPhone", name(target))));
            return;
        }
        if (calls.containsKey(target.getUuid())) { send(caller, new CallState(CallState.ENDED, name(target), false, "Besetzt")); return; }
        Call c = new Call(caller.getUuid(), target.getUuid());
        calls.put(c.caller, c);
        calls.put(c.callee, c);
        send(caller, new CallState(CallState.OUTGOING, name(target), false, ""));
        send(target, new CallState(CallState.INCOMING, name(caller), false, ""));
    }

    private static void answer(ServerPlayerEntity player, boolean accept) {
        Call c = calls.get(player.getUuid());
        if (c == null || c.active || !c.callee.equals(player.getUuid())) return;
        if (!accept) {
            remove(c);
            send(player(c.caller), new CallState(CallState.ENDED, name(c.callee), false, "Abgelehnt"));
            send(player, new CallState(CallState.ENDED, name(c.caller), false, "Abgelehnt"));
            return;
        }
        c.active = true;
        c.voice = VoiceBridge.connect(c.id, c.caller, c.callee, "Anruf " + name(c.caller) + " & " + name(c.callee));
        String info = c.voice ? "" : "Ohne Ton: Beide brauchen die Mod Simple Voice Chat";
        send(player(c.caller), new CallState(CallState.ACTIVE, name(c.callee), c.voice, info));
        send(player(c.callee), new CallState(CallState.ACTIVE, name(c.caller), c.voice, info));
    }

    private static void endCall(UUID who, String reason) {
        Call c = calls.get(who);
        if (c == null) return;
        remove(c);
        String r = c.active ? "Anruf beendet" : (who.equals(c.callee) ? "Abgelehnt" : reason);
        if (reason.equals("Verbindung getrennt")) r = "Verbindung getrennt";
        send(player(c.caller), new CallState(CallState.ENDED, name(c.callee), false, r));
        send(player(c.callee), new CallState(CallState.ENDED, name(c.caller), false, c.active ? r : "Verpasster Anruf"));
    }

    private static void remove(Call c) {
        calls.remove(c.caller);
        calls.remove(c.callee);
        if (c.voice) VoiceBridge.disconnect(c.id, c.caller, c.callee);
    }

    private static void tick(MinecraftServer s) {
        if (!calls.isEmpty()) {
            for (Call c : new HashSet<>(calls.values())) {
                if (!c.active && ++c.ringTicks > RING_TICKS) {
                    remove(c);
                    send(player(c.caller), new CallState(CallState.ENDED, name(c.callee), false, "Keine Antwort"));
                    send(player(c.callee), new CallState(CallState.ENDED, name(c.caller), false, "Verpasster Anruf"));
                }
            }
        }
        if (dirty && s.getTicks() % (20 * 60) == 0) save();
    }

    // ---------------- SMS ----------------

    private static void sms(ServerPlayerEntity from, String to, String text) {
        text = text.strip();
        if (text.isEmpty()) return;
        ServerPlayerEntity target = server.getPlayerManager().getPlayer(to);
        if (target == null) { notice(from, fmt("%s ist offline. Die SMS wurde nicht zugestellt.", to)); return; }
        if (!ServerPlayNetworking.canSend(target, SmsReceive.ID)) { notice(from, fmt("%s hat kein BlockPhone.", name(target))); return; }
        send(target, new SmsReceive(name(from), text));
    }

    // ---------------- Beiträge ----------------

    private static void createPost(ServerPlayerEntity player, PostData post) {
        if (!post.isValid()) return;
        long now = System.currentTimeMillis();
        Long last = lastPost.get(player.getUuid());
        if (last != null && now - last < 5000) { notice(player, "Warte kurz, bevor du wieder postest."); return; }
        lastPost.put(player.getUuid(), now);
        post.id = nextId++;
        post.author = name(player);
        post.caption = post.caption.length() > 120 ? post.caption.substring(0, 120) : post.caption;
        post.time = now;
        post.likedBy = new ArrayList<>();
        post.comments = new ArrayList<>();
        posts.add(post);
        trim();
        dirty = true;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) send(p, new PostNew(post));
    }

    private static void trim() {
        for (int kind = 0; kind < 2; kind++) {
            int max = kind == PostData.KIND_GRAM ? MAX_GRAM : MAX_TOK;
            int count = 0;
            for (int i = posts.size() - 1; i >= 0; i--) {
                if (posts.get(i).kind != kind) continue;
                if (++count > max) posts.remove(i);
            }
        }
    }

    private static PostData find(long id) {
        for (PostData p : posts) if (p.id == id) return p;
        return null;
    }

    private static void like(ServerPlayerEntity player, long id) {
        PostData p = find(id);
        if (p == null) return;
        String n = name(player);
        if (!p.likedBy.remove(n)) p.likedBy.add(n);
        broadcastMeta(p);
    }

    private static void comment(ServerPlayerEntity player, long id, String text) {
        PostData p = find(id);
        text = text.strip();
        if (p == null || text.isEmpty()) return;
        p.comments.add(name(player) + ": " + text);
        while (p.comments.size() > 50) p.comments.remove(0);
        broadcastMeta(p);
    }

    private static void broadcastMeta(PostData p) {
        dirty = true;
        PostMeta meta = new PostMeta(p.id, p.likedBy, p.comments);
        for (ServerPlayerEntity pl : server.getPlayerManager().getPlayerList()) send(pl, meta);
    }

    // ---------------- Speichern ----------------

    private static Path file() {
        return server.getSavePath(WorldSavePath.ROOT).resolve("blockphone_posts.dat");
    }

    private static void load() {
        posts.clear();
        nextId = 1;
        Path f = file();
        if (!Files.exists(f)) return;
        try (DataInputStream in = new DataInputStream(new GZIPInputStream(new BufferedInputStream(Files.newInputStream(f))))) {
            int version = in.readInt();
            if (version != 1) return;
            nextId = in.readLong();
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                PostData p = new PostData();
                p.id = in.readLong();
                p.kind = in.readInt();
                p.author = in.readUTF();
                p.caption = in.readUTF();
                p.width = in.readInt();
                p.height = in.readInt();
                p.frames = in.readInt();
                p.pixels = new byte[in.readInt()];
                in.readFully(p.pixels);
                p.time = in.readLong();
                int l = in.readInt();
                for (int k = 0; k < l; k++) p.likedBy.add(in.readUTF());
                int c = in.readInt();
                for (int k = 0; k < c; k++) p.comments.add(in.readUTF());
                if (p.isValid()) posts.add(p);
            }
        } catch (IOException e) {
            BlockPhone.LOGGER.warn("BlockPhone: Beiträge konnten nicht geladen werden", e);
        }
    }

    private static void save() {
        if (server == null || !dirty) return;
        dirty = false;
        Path f = file();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(new BufferedOutputStream(Files.newOutputStream(f))))) {
            out.writeInt(1);
            out.writeLong(nextId);
            out.writeInt(posts.size());
            for (PostData p : posts) {
                out.writeLong(p.id);
                out.writeInt(p.kind);
                out.writeUTF(p.author);
                out.writeUTF(p.caption);
                out.writeInt(p.width);
                out.writeInt(p.height);
                out.writeInt(p.frames);
                out.writeInt(p.pixels.length);
                out.write(p.pixels);
                out.writeLong(p.time);
                out.writeInt(p.likedBy.size());
                for (String s : p.likedBy) out.writeUTF(s);
                out.writeInt(p.comments.size());
                for (String s : p.comments) out.writeUTF(s);
            }
        } catch (IOException e) {
            BlockPhone.LOGGER.warn("BlockPhone: Beiträge konnten nicht gespeichert werden", e);
        }
    }
}
