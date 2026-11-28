package me.sbpro.cybervoicechatmusic.util;

import java.lang.reflect.Method;
import java.util.logging.Logger;

import org.apache.logging.log4j.Level;

/**
 * Quiets the music libraries' console spam (visitor id updates, native library loading, huge "loading formats"
 * dumps, stack traces for every failed song) unless debug is on. Real errors and the YouTube sign-in code always show.
 *
 * <p>The libraries log through SLF4J into the server's Log4j, whose level setter lives in log4j-core (not part of
 * the Paper API), so it is called by reflection.</p>
 */
public final class LogLevels {

    private LogLevels() {}

    public static void apply(boolean debug, Logger logger) {
        Level quiet = debug ? Level.INFO : Level.ERROR;
        set("com.sedmelluq", quiet, logger);
        set("dev.lavalink.youtube", quiet, logger);
        // The OAuth sign-in instructions (google.com/device link + code) must always show
        set("dev.lavalink.youtube.http.YoutubeOauth2Handler", Level.INFO, logger);
        set("org.apache.http", debug ? Level.INFO : Level.ERROR, logger);
    }

    private static void set(String name, Level level, Logger logger) {
        try {
            Class<?> configurator = Class.forName("org.apache.logging.log4j.core.config.Configurator");
            Method setLevel = configurator.getMethod("setLevel", String.class, Level.class);
            setLevel.invoke(null, name, level);
        } catch (ReflectiveOperationException | LinkageError e) {
            logger.fine("Could not change the log level of " + name + ": " + e);
        }
    }
}
