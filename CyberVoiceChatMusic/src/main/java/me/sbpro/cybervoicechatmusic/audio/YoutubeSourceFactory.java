package me.sbpro.cybervoicechatmusic.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

import dev.lavalink.youtube.YoutubeAudioSourceManager;
import dev.lavalink.youtube.YoutubeSourceOptions;
import dev.lavalink.youtube.clients.AndroidMusic;
import dev.lavalink.youtube.clients.AndroidVr;
import dev.lavalink.youtube.clients.Ios;
import dev.lavalink.youtube.clients.MWeb;
import dev.lavalink.youtube.clients.Music;
import dev.lavalink.youtube.clients.Tv;
import dev.lavalink.youtube.clients.TvHtml5Simply;
import dev.lavalink.youtube.clients.Web;
import dev.lavalink.youtube.clients.WebEmbedded;
import dev.lavalink.youtube.clients.skeleton.Client;

import me.sbpro.cybervoicechatmusic.Settings;

/** Builds the YouTube source from the youtube section of config.yml (unchanged from SimpleVoiceChatMusic 3.1.5). */
final class YoutubeSourceFactory {

    private YoutubeSourceFactory() {}

    static YoutubeAudioSourceManager create(Settings settings, Logger logger) {
        YoutubeSourceOptions options = new YoutubeSourceOptions()
                .setAllowSearch(true)
                .setAllowDirectVideoIds(true)
                .setAllowDirectPlaylistIds(true);

        String cipherUrl = settings.youtubeRemoteCipherUrl();
        if (!cipherUrl.isEmpty()) {
            String password = settings.youtubeRemoteCipherPassword();
            options.setRemoteCipher(cipherUrl, password.isEmpty() ? null : password, "CyberVoiceChatMusic");
            logger.info("YouTube: using remote cipher server " + cipherUrl);
        }

        boolean oauth = settings.youtubeOauthEnabled();
        Client[] clients = parseClients(settings.youtubeClients(), oauth, logger);
        YoutubeAudioSourceManager youtube = new YoutubeAudioSourceManager(options, clients);

        String poToken = settings.youtubePoToken();
        String visitorData = settings.youtubeVisitorData();
        if (!poToken.isEmpty() && !visitorData.isEmpty()) {
            Web.setPoTokenAndVisitorData(poToken, visitorData);
            WebEmbedded.setPoTokenAndVisitorData(poToken, visitorData);
            logger.info("YouTube: poToken applied to WEB/WEBEMBEDDED clients");
        }

        if (oauth) {
            String refreshToken = settings.youtubeOauthRefreshToken();
            try {
                youtube.useOauth2(refreshToken.isEmpty() ? null : refreshToken, false);
                logger.info(refreshToken.isEmpty()
                        ? "YouTube: OAuth enabled - follow the instructions in the console to link an account (use a burner account!)"
                        : "YouTube: OAuth enabled with refresh token");
            } catch (Exception e) {
                logger.log(Level.WARNING, "YouTube: failed to enable OAuth", e);
            }
        } else if (poToken.isEmpty()) {
            logger.info("YouTube: if playback fails with 'requires login' or 'confirm you're not a bot', YouTube is "
                    + "blocking this server's IP. Set youtube.oauth.enabled: true in config.yml and restart.");
        }

        StringJoiner names = new StringJoiner(", ");
        for (Client client : clients) {
            names.add(client.getIdentifier());
        }
        logger.info("YouTube: clients = " + names);
        return youtube;
    }

    private static Client[] parseClients(List<String> names, boolean oauth, Logger logger) {
        List<Client> clients = new ArrayList<>();
        for (String name : names) {
            Client client = clientFor(name);
            if (client == null) {
                logger.warning("YouTube: unknown client '" + name + "' in config.yml, ignoring");
            } else {
                clients.add(client);
            }
        }

        if (clients.isEmpty()) {
            clients.add(new Music());
            clients.add(new AndroidVr());
            clients.add(new Web());
            clients.add(new WebEmbedded());
            clients.add(new TvHtml5Simply());
            clients.add(new MWeb());
            clients.add(new Ios());
        }

        // OAuth only works with the TV client
        if (oauth && clients.stream().noneMatch(client -> client instanceof Tv)) {
            clients.addFirst(new Tv());
        }
        return clients.toArray(new Client[0]);
    }

    private static Client clientFor(String name) {
        if (name == null) return null;
        return switch (name.trim().toUpperCase(Locale.ROOT)) {
            case "MUSIC" -> new Music();
            case "WEB" -> new Web();
            case "MWEB" -> new MWeb();
            case "WEBEMBEDDED" -> new WebEmbedded();
            case "ANDROID_MUSIC" -> new AndroidMusic();
            case "ANDROID_VR" -> new AndroidVr();
            case "IOS" -> new Ios();
            case "TV" -> new Tv();
            case "TVHTML5_SIMPLY" -> new TvHtml5Simply();
            default -> null;
        };
    }
}
