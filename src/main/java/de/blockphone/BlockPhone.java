package de.blockphone;

import de.blockphone.net.Payloads;
import de.blockphone.server.PhoneServer;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlockPhone implements ModInitializer {
    public static final String MOD_ID = "blockphone";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Payloads.register();
        PhoneServer.init();
        LOGGER.info("BlockPhone ist bereit.");
    }
}
