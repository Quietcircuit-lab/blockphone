package de.blockphone.voice;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;

import java.util.UUID;

/**
 * Plugin für Simple Voice Chat. Ein Anruf ist eine versteckte, isolierte Gruppe:
 * Die beiden Spieler hören sich überall auf der Welt, aber niemand sonst hört sie.
 */
public class BlockPhoneVoicePlugin implements VoicechatPlugin {
    private static volatile VoicechatServerApi api;

    @Override
    public String getPluginId() {
        return "blockphone";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, e -> api = e.getVoicechat());
        registration.registerEvent(VoicechatServerStoppedEvent.class, e -> api = null);
    }

    static boolean connect(UUID callId, UUID a, UUID b, String name) {
        VoicechatServerApi v = api;
        if (v == null) return false;
        VoicechatConnection ca = v.getConnectionOf(a);
        VoicechatConnection cb = v.getConnectionOf(b);
        if (ca == null || cb == null || !ca.isInstalled() || !cb.isInstalled()) return false;
        Group group = v.groupBuilder()
                .setId(callId)
                .setName(name)
                .setHidden(true)
                .setPersistent(false)
                .setType(Group.Type.ISOLATED)
                .build();
        ca.setGroup(group);
        cb.setGroup(group);
        return true;
    }

    static void disconnect(UUID callId, UUID a, UUID b) {
        VoicechatServerApi v = api;
        if (v == null) return;
        for (UUID p : new UUID[]{a, b}) {
            VoicechatConnection c = v.getConnectionOf(p);
            if (c != null && c.getGroup() != null && callId.equals(c.getGroup().getId())) c.setGroup(null);
        }
        v.removeGroup(callId);
    }
}
