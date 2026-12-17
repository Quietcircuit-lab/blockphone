package de.blockphone.client;

import de.blockphone.net.Payloads.PhoneHeld;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Das Handy in der linken Hand (Offhand). Es ist nur eine Grafik:
 * Das echte Item in der Offhand bleibt, wo es ist, und funktioniert ganz normal.
 */
public final class HeldPhone {
    private HeldPhone() {}

    /** Andere Spieler, die gerade ihr Handy offen haben -> Farbe. */
    public static final Map<UUID, Integer> others = new HashMap<>();
    public static boolean localHeld;
    private static final ItemStack[] STACKS = new ItemStack[PhoneColors.ALL.length];

    public static ItemStack stack(int color) {
        color = Math.max(0, Math.min(STACKS.length - 1, color));
        if (STACKS[color] == null) {
            ItemStack s = new ItemStack(Items.PAPER);
            s.set(DataComponentTypes.ITEM_MODEL, Identifier.of("blockphone", "phone_" + color));
            STACKS[color] = s;
        }
        return STACKS[color];
    }

    /** Handyfarbe, falls dieser Spieler gerade sein Handy hält, sonst -1. */
    public static int colorOf(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (e == mc.player) return localHeld ? PhoneConfig.get().color : -1;
        Integer c = others.get(e.getUuid());
        return c == null ? -1 : c;
    }

    public static void setLocal(boolean held) {
        if (held == localHeld) return;
        localHeld = held;
        if (PhoneState.serverHasMod()) PhoneState.send(new PhoneHeld(held, PhoneConfig.get().color));
    }

    public static void colorChanged() {
        if (localHeld && PhoneState.serverHasMod()) PhoneState.send(new PhoneHeld(true, PhoneConfig.get().color));
    }
}
