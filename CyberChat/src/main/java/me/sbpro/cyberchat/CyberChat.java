package me.sbpro.cyberchat;

import me.sbpro.cyberchat.chatcolor.ChatColorCommand;
import me.sbpro.cyberchat.chatcolor.ChatColorListener;
import me.sbpro.cyberchat.chatcolor.ChatColorManager;
import me.sbpro.cyberchat.tags.TagChatListener;
import me.sbpro.cyberchat.tags.TagManager;
import me.sbpro.cyberchat.tags.TagMenuListener;
import me.sbpro.cyberchat.tags.TagsCommand;
import me.sbpro.cyberchat.tags.note.TagNoteListener;
import me.sbpro.cyberchat.tags.note.TagNoteManager;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class CyberChat extends JavaPlugin {

    private ChatColorManager chatColorManager;
    private TagManager tagManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        chatColorManager = new ChatColorManager(this);
        tagManager = new TagManager(this);
        TagNoteManager tagNotes = new TagNoteManager(this);

        getCommand("chatcolor").setExecutor(new ChatColorCommand(chatColorManager));
        getCommand("tags").setExecutor(new TagsCommand(this, tagManager, tagNotes));

        PluginManager plugins = getServer().getPluginManager();
        plugins.registerEvents(new ChatColorListener(chatColorManager), this);
        plugins.registerEvents(new TagChatListener(this, tagManager), this);
        plugins.registerEvents(new TagMenuListener(tagManager), this);
        plugins.registerEvents(new TagNoteListener(this, tagManager, tagNotes), this);

        getLogger().info("CyberChat enabled!");
    }

    public ChatColorManager getChatColorManager() {
        return chatColorManager;
    }

    public TagManager getTagManager() {
        return tagManager;
    }
}
