package de.blockphone.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Alle Netzwerk-Nachrichten zwischen Handy (Client) und Server. */
public final class Payloads {
    private Payloads() {}

    static <T extends CustomPayload> CustomPayload.Id<T> id(String path) {
        return new CustomPayload.Id<>(Identifier.of("blockphone", path));
    }

    // ---------- Client -> Server ----------

    public record CallRequest(String target) implements CustomPayload {
        public static final Id<CallRequest> ID = Payloads.id("call_request");
        public static final PacketCodec<RegistryByteBuf, CallRequest> CODEC =
                PacketCodec.of((v, b) -> b.writeString(v.target, 64), b -> new CallRequest(b.readString(64)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CallAnswer(boolean accept) implements CustomPayload {
        public static final Id<CallAnswer> ID = Payloads.id("call_answer");
        public static final PacketCodec<RegistryByteBuf, CallAnswer> CODEC =
                PacketCodec.of((v, b) -> b.writeBoolean(v.accept), b -> new CallAnswer(b.readBoolean()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record CallHangup() implements CustomPayload {
        public static final Id<CallHangup> ID = Payloads.id("call_hangup");
        public static final PacketCodec<RegistryByteBuf, CallHangup> CODEC =
                PacketCodec.of((v, b) -> {}, b -> new CallHangup());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SmsSend(String to, String text) implements CustomPayload {
        public static final Id<SmsSend> ID = Payloads.id("sms_send");
        public static final PacketCodec<RegistryByteBuf, SmsSend> CODEC = PacketCodec.of(
                (v, b) -> { b.writeString(v.to, 64); b.writeString(v.text, 256); },
                b -> new SmsSend(b.readString(64), b.readString(256)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record PostCreate(PostData post) implements CustomPayload {
        public static final Id<PostCreate> ID = Payloads.id("post_create");
        public static final PacketCodec<RegistryByteBuf, PostCreate> CODEC =
                PacketCodec.of((v, b) -> v.post.write(b), b -> new PostCreate(PostData.read(b)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record PostLike(long id) implements CustomPayload {
        public static final Id<PostLike> ID = Payloads.id("post_like");
        public static final PacketCodec<RegistryByteBuf, PostLike> CODEC =
                PacketCodec.of((v, b) -> b.writeLong(v.id), b -> new PostLike(b.readLong()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record PostComment(long id, String text) implements CustomPayload {
        public static final Id<PostComment> ID = Payloads.id("post_comment");
        public static final PacketCodec<RegistryByteBuf, PostComment> CODEC = PacketCodec.of(
                (v, b) -> { b.writeLong(v.id); b.writeString(v.text, 200); },
                b -> new PostComment(b.readLong(), b.readString(200)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record FeedRequest() implements CustomPayload {
        public static final Id<FeedRequest> ID = Payloads.id("feed_request");
        public static final PacketCodec<RegistryByteBuf, FeedRequest> CODEC =
                PacketCodec.of((v, b) -> {}, b -> new FeedRequest());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Handy offen/zu (damit andere es in der Hand sehen). */
    public record PhoneHeld(boolean held, int color) implements CustomPayload {
        public static final Id<PhoneHeld> ID = Payloads.id("phone_held");
        public static final PacketCodec<RegistryByteBuf, PhoneHeld> CODEC =
                PacketCodec.of((v, b) -> { b.writeBoolean(v.held); b.writeVarInt(v.color); }, b -> new PhoneHeld(b.readBoolean(), b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    // ---------- Server -> Client ----------

    /** Wer hält gerade sein Handy (und in welcher Farbe)? */
    public record PhoneHolder(java.util.UUID player, boolean held, int color) implements CustomPayload {
        public static final Id<PhoneHolder> ID = Payloads.id("phone_holder");
        public static final PacketCodec<RegistryByteBuf, PhoneHolder> CODEC = PacketCodec.of(
                (v, b) -> { b.writeUuid(v.player); b.writeBoolean(v.held); b.writeVarInt(v.color); },
                b -> new PhoneHolder(b.readUuid(), b.readBoolean(), b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** state: 0 = kein Anruf, 1 = ausgehend (klingelt), 2 = eingehend, 3 = verbunden, 4 = beendet. */
    public record CallState(int state, String other, boolean voice, String info) implements CustomPayload {
        public static final int NONE = 0, OUTGOING = 1, INCOMING = 2, ACTIVE = 3, ENDED = 4;
        public static final Id<CallState> ID = Payloads.id("call_state");
        public static final PacketCodec<RegistryByteBuf, CallState> CODEC = PacketCodec.of(
                (v, b) -> { b.writeVarInt(v.state); b.writeString(v.other, 64); b.writeBoolean(v.voice); b.writeString(v.info, 256); },
                b -> new CallState(b.readVarInt(), b.readString(64), b.readBoolean(), b.readString(256)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SmsReceive(String from, String text) implements CustomPayload {
        public static final Id<SmsReceive> ID = Payloads.id("sms_receive");
        public static final PacketCodec<RegistryByteBuf, SmsReceive> CODEC = PacketCodec.of(
                (v, b) -> { b.writeString(v.from, 64); b.writeString(v.text, 256); },
                b -> new SmsReceive(b.readString(64), b.readString(256)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record Notice(String text) implements CustomPayload {
        public static final Id<Notice> ID = Payloads.id("notice");
        public static final PacketCodec<RegistryByteBuf, Notice> CODEC =
                PacketCodec.of((v, b) -> b.writeString(v.text, 256), b -> new Notice(b.readString(256)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Ganzer Feed (alle Beiträge mit Bildern). */
    public record FeedData(List<PostData> posts) implements CustomPayload {
        public static final Id<FeedData> ID = Payloads.id("feed_data");
        public static final PacketCodec<RegistryByteBuf, FeedData> CODEC = PacketCodec.of(
                (v, b) -> { b.writeVarInt(v.posts.size()); for (PostData p : v.posts) p.write(b); },
                b -> {
                    int n = b.readVarInt();
                    if (n < 0 || n > 500) throw new IllegalArgumentException("Zu viele Beiträge");
                    List<PostData> l = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) l.add(PostData.read(b));
                    return new FeedData(l);
                });
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Ein neuer Beitrag mit Bildern. */
    public record PostNew(PostData post) implements CustomPayload {
        public static final Id<PostNew> ID = Payloads.id("post_new");
        public static final PacketCodec<RegistryByteBuf, PostNew> CODEC =
                PacketCodec.of((v, b) -> v.post.write(b), b -> new PostNew(PostData.read(b)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Neue Likes/Kommentare eines Beitrags. */
    public record PostMeta(long id, List<String> likedBy, List<String> comments) implements CustomPayload {
        public static final Id<PostMeta> ID = Payloads.id("post_meta");
        public static final PacketCodec<RegistryByteBuf, PostMeta> CODEC = PacketCodec.of(
                (v, b) -> { b.writeLong(v.id); PostData.writeList(b, v.likedBy, 64); PostData.writeList(b, v.comments, 512); },
                b -> new PostMeta(b.readLong(), PostData.readList(b, 64), PostData.readList(b, 512)));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void register() {
        var c2s = PayloadTypeRegistry.playC2S();
        c2s.register(CallRequest.ID, CallRequest.CODEC);
        c2s.register(CallAnswer.ID, CallAnswer.CODEC);
        c2s.register(CallHangup.ID, CallHangup.CODEC);
        c2s.register(SmsSend.ID, SmsSend.CODEC);
        c2s.registerLarge(PostCreate.ID, PostCreate.CODEC, 400_000);
        c2s.register(PostLike.ID, PostLike.CODEC);
        c2s.register(PostComment.ID, PostComment.CODEC);
        c2s.register(FeedRequest.ID, FeedRequest.CODEC);
        c2s.register(PhoneHeld.ID, PhoneHeld.CODEC);

        var s2c = PayloadTypeRegistry.playS2C();
        s2c.register(CallState.ID, CallState.CODEC);
        s2c.register(SmsReceive.ID, SmsReceive.CODEC);
        s2c.register(Notice.ID, Notice.CODEC);
        s2c.registerLarge(FeedData.ID, FeedData.CODEC, 16_000_000);
        s2c.registerLarge(PostNew.ID, PostNew.CODEC, 400_000);
        s2c.register(PostMeta.ID, PostMeta.CODEC);
        s2c.register(PhoneHolder.ID, PhoneHolder.CODEC);
    }
}
