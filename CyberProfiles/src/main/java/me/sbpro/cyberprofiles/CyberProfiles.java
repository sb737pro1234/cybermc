package me.sbpro.cyberprofiles;

import me.sbpro.cyberprofiles.friends.FriendActions;
import me.sbpro.cyberprofiles.friends.FriendManager;
import me.sbpro.cyberprofiles.friends.FriendSettingsManager;
import me.sbpro.cyberprofiles.friends.FriendlyFireListener;
import me.sbpro.cyberprofiles.friends.FriendsCommand;
import me.sbpro.cyberprofiles.friends.FriendsListener;
import me.sbpro.cyberprofiles.friends.FriendsMenuListener;
import me.sbpro.cyberprofiles.friends.FriendsMenus;
import me.sbpro.cyberprofiles.profile.ProfileCommand;
import me.sbpro.cyberprofiles.profile.ProfileListener;
import me.sbpro.cyberprofiles.profile.ProfileMenu;
import me.sbpro.cyberprofiles.stats.StatisticsCommand;
import me.sbpro.cyberprofiles.stats.StatisticsListener;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyberProfiles extends JavaPlugin {

    private FriendManager friendManager;
    private FriendSettingsManager friendSettings;

    /** Used by CyberSurvival's /settings "Friends" section. */
    public FriendSettingsManager getFriendSettings() {
        return friendSettings;
    }

    public FriendManager getFriendManager() {
        return friendManager;
    }

    @Override
    public void onEnable() {
        // Stats
        getCommand("statistics").setExecutor(new StatisticsCommand(this));
        getServer().getPluginManager().registerEvents(new StatisticsListener(), this);

        // Friends
        friendManager = new FriendManager(this);
        friendSettings = new FriendSettingsManager(this);
        FriendActions friendActions = new FriendActions(friendManager, friendSettings);
        FriendsMenus friendsMenus = new FriendsMenus(this, friendActions);
        getCommand("friends").setExecutor(new FriendsCommand(friendActions, friendsMenus));
        getServer().getPluginManager().registerEvents(new FriendsListener(this, friendManager, friendSettings), this);
        getServer().getPluginManager().registerEvents(new FriendlyFireListener(friendManager, friendSettings), this);
        getServer().getPluginManager().registerEvents(new FriendsMenuListener(friendsMenus), this);

        // Profile
        ProfileMenu profileMenu = new ProfileMenu(friendManager, friendsMenus);
        friendsMenus.setProfileMenu(profileMenu);
        getCommand("profile").setExecutor(new ProfileCommand(profileMenu));
        getServer().getPluginManager().registerEvents(new ProfileListener(), this);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
