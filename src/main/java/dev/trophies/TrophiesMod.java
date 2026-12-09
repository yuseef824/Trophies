package dev.trophies;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public final class TrophiesMod implements ModInitializer {
 public static final String MOD_ID = "trophies";
 public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
 @Override public void onInitialize() { LOGGER.info("Trophies initialized."); }
}
