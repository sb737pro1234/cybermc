package me.sbpro.cyberstaff;

import me.sbpro.cyberstaff.commands.OtherCommand;
import me.sbpro.cyberstaff.commands.chatlock.ChatLockCommand;
import me.sbpro.cyberstaff.commands.chatlock.ChatLockListener;
import me.sbpro.cyberstaff.commands.clearchat.ClearChatCommand;
import me.sbpro.cyberstaff.commands.clearchat.ClearChatListener;
import me.sbpro.cyberstaff.commands.sign.SignCommand;
import me.sbpro.cyberstaff.commands.staffguide.StaffGuideCommand;
import me.sbpro.cyberstaff.config.PunishmentConfig;
import me.sbpro.cyberstaff.commands.CyberStaffCommand;
import me.sbpro.cyberstaff.database.DatabaseManager;
import me.sbpro.cyberstaff.database.OffenceRepository;
import me.sbpro.cyberstaff.database.PlayerRepository;
import me.sbpro.cyberstaff.freeze.FreezeCommand;
import me.sbpro.cyberstaff.freeze.FreezeListener;
import me.sbpro.cyberstaff.freeze.FreezeManager;
import me.sbpro.cyberstaff.offend.menu.OffendMenuListener;
import me.sbpro.cyberstaff.offend.menu.OffendMenus;
import me.sbpro.cyberstaff.players.InspectCommand;
import me.sbpro.cyberstaff.players.PlayersCommand;
import me.sbpro.cyberstaff.players.PlayersMenuListener;
import me.sbpro.cyberstaff.players.PlayersMenus;
import me.sbpro.cyberstaff.anticheat.AnticheatConfig;
import me.sbpro.cyberstaff.anticheat.AnticheatTracker;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.FlagRepository;
import me.sbpro.cyberstaff.anticheat.checks.CombatChecks;
import me.sbpro.cyberstaff.anticheat.checks.MovementChecks;
import me.sbpro.cyberstaff.anticheat.checks.WorldChecks;
import me.sbpro.cyberstaff.anticheat.menu.FlagsCommand;
import me.sbpro.cyberstaff.staff.StaffCommand;
import me.sbpro.cyberstaff.util.CommandPriority;
import me.sbpro.cyberstaff.util.MenuReturn;
import me.sbpro.cyberstaff.staff.StaffHub;
import me.sbpro.cyberstaff.staffmode.StaffModeCommand;
import me.sbpro.cyberstaff.staffmode.StaffModeListener;
import me.sbpro.cyberstaff.staffmode.StaffModeManager;
import me.sbpro.cyberstaff.listeners.PlayerIdentityListener;
import me.sbpro.cyberstaff.listeners.PunishmentChatListener;
import me.sbpro.cyberstaff.listeners.PunishmentLoginListener;
import me.sbpro.cyberstaff.offend.OffenceCommand;
import me.sbpro.cyberstaff.offend.OffendCommand;
import me.sbpro.cyberstaff.punishment.PunishmentCalculator;
import me.sbpro.cyberstaff.punishment.PunishmentEnforcementManager;
import me.sbpro.cyberstaff.punishment.PunishmentManager;
import me.sbpro.cyberstaff.reason.ReasonManager;
import me.sbpro.cyberstaff.staffchat.StaffChatCommand;
import me.sbpro.cyberstaff.staffchat.StaffChatListener;
import me.sbpro.cyberstaff.staffchat.StaffChatManager;
import me.sbpro.cyberstaff.sus.SusCommand;
import me.sbpro.cyberstaff.sus.SusManager;
import me.sbpro.cyberstaff.sus.SusMenuListener;
import me.sbpro.cyberstaff.sus.SusMenus;
import me.sbpro.cyberstaff.report.ReportCommand;
import me.sbpro.cyberstaff.rollback.RollbackCommand;
import me.sbpro.cyberstaff.rollback.RollbackManager;
import me.sbpro.cyberstaff.rollback.menu.RollbackMenuListener;
import me.sbpro.cyberstaff.rollback.menu.RollbackMenus;
import me.sbpro.cyberstaff.report.ReportListener;
import me.sbpro.cyberstaff.report.ReportManager;
import me.sbpro.cyberstaff.report.ReportMenus;
import me.sbpro.cyberstaff.report.ReportRepository;
import me.sbpro.cyberstaff.commands.invsee.InvseeCommand;
import me.sbpro.cyberstaff.commands.invsee.InvseeListener;
import me.sbpro.cyberstaff.sus.SusRepository;
import me.sbpro.cyberstaff.vanish.VanishCommand;
import me.sbpro.cyberstaff.vanish.VanishListener;
import me.sbpro.cyberstaff.vanish.VanishManager;
import me.sbpro.cyberstaff.vanish.VanishMenu;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyberStaff extends JavaPlugin {

    private DatabaseManager databaseManager;
    private OffenceRepository offenceRepository;
    private PunishmentConfig punishmentConfig;
    private ReasonManager reasonManager;
    private PunishmentCalculator punishmentCalculator;
    private PunishmentManager punishmentManager;
    private PunishmentEnforcementManager enforcementManager;
    private PlayerRepository playerRepository;

    private SusRepository susRepository;
    private SusManager susManager;
    private SusMenus susMenus;
    private ReportRepository reportRepository;
    private ReportManager reportManager;
    private StaffChatManager staffChatManager;
    private VanishManager vanishManager;
    private FreezeManager freezeManager;
    private PlayersMenus playersMenus;
    private VanishMenu vanishMenu;
    private final StaffHub staffHub = new StaffHub(this);
    private OffendMenus offendMenus;
    private ReportMenus reportMenus;
    private InvseeListener invseeListener;
    private StaffModeManager staffModeManager;
    private AnticheatConfig anticheatConfig;
    private FlagRepository flagRepository;
    private FlagManager flagManager;
    private RollbackManager rollbackManager;
    private RollbackMenus rollbackMenus;

    @Override
    public void onEnable() {

        saveDefaultConfig();
        saveResource("punishments.yml", false);

        // Created first: other commands check it.
        this.staffModeManager = new StaffModeManager(this);
        this.playersMenus = new PlayersMenus(this);
        this.offendMenus = new OffendMenus(this);

        /*
         * ============================================================
         *                    CONFIGURATION
         * ============================================================
         */

        this.punishmentConfig =
                new PunishmentConfig(this);

        this.reasonManager =
                new ReasonManager(
                        this,
                        punishmentConfig
                );

        this.punishmentCalculator =
                new PunishmentCalculator();

        /*
         * ============================================================
         *                       DATABASE
         * ============================================================
         */

        this.databaseManager =
                new DatabaseManager(this);

        if (!databaseManager.start()) {

            getLogger().severe(
                    "Database startup failed. Disabling CyberStaff."
            );

            getServer()
                    .getPluginManager()
                    .disablePlugin(this);

            return;
        }

        /*
         * ============================================================
         *                    OFFENCE DATABASE
         * ============================================================
         */

        this.offenceRepository =
                new OffenceRepository(
                        databaseManager
                );

        if (!offenceRepository.createTables()) {

            getLogger().severe(
                    "Database schema creation failed. Disabling CyberStaff."
            );

            getServer()
                    .getPluginManager()
                    .disablePlugin(this);

            return;
        }

        /*
         * ============================================================
         *                    PLAYER DATABASE
         * ============================================================
         */

        this.playerRepository =
                new PlayerRepository(
                        databaseManager
                );

        if (!playerRepository.createTable()) {

            getLogger().severe(
                    "Player database table creation failed. Disabling CyberStaff."
            );

            getServer()
                    .getPluginManager()
                    .disablePlugin(this);

            return;
        }

        /*
         * ============================================================
         *                         SUS SYSTEM
         * ============================================================
         */

        this.susRepository =
                new SusRepository(
                        databaseManager
                );

        if (!susRepository.createTable()) {

            getLogger().severe(
                    "SUS database table creation failed. Disabling CyberStaff."
            );

            getServer()
                    .getPluginManager()
                    .disablePlugin(this);

            return;
        }

        this.susManager =
                new SusManager(
                        this,
                        susRepository
                );

        this.susMenus =
                new SusMenus(
                        this,
                        susManager
                );

        /*
         * ============================================================
         *                     PLAYER REPORTS
         * ============================================================
         */

        this.reportRepository =
                new ReportRepository(
                        databaseManager
                );

        if (!reportRepository.createTable()) {

            getLogger().severe(
                    "Reports database table creation failed. Disabling CyberStaff."
            );

            getServer()
                    .getPluginManager()
                    .disablePlugin(this);

            return;
        }

        this.reportManager =
                new ReportManager(
                        this,
                        reportRepository
                );

        this.reportMenus =
                new ReportMenus(
                        this,
                        reportManager
                );

        ReportCommand reportCommand =
                new ReportCommand(
                        this,
                        reportMenus
                );

        getCommand("report").setExecutor(reportCommand);
        getCommand("report").setTabCompleter(reportCommand);
        getCommand("reports").setExecutor(reportCommand);

        getServer()
                .getPluginManager()
                .registerEvents(
                        new ReportListener(
                                this,
                                reportMenus
                        ),
                        this
                );

        /*
         * ============================================================
         *                       STAFF CHAT
         * ============================================================
         */

        // Staff Chat

        this.staffChatManager =
                new StaffChatManager(this);

        staffChatManager.start();

        StaffChatCommand staffChatCommand =
                new StaffChatCommand(
                        staffChatManager
                );

        getCommand("staffchat")
                .setExecutor(staffChatCommand);

        getCommand("staffchat")
                .setTabCompleter(staffChatCommand);

        getServer()
                .getPluginManager()
                .registerEvents(
                        new StaffChatListener(
                                staffChatManager
                        ),
                        this
                );

        /*
         * ============================================================
         *                    PUNISHMENT SYSTEM
         * ============================================================
         */

        this.punishmentManager =
                new PunishmentManager(
                        this,
                        offenceRepository,
                        punishmentConfig,
                        reasonManager,
                        punishmentCalculator
                );

        OffendCommand offendCommand =
                new OffendCommand(this, offendMenus);
        getServer().getPluginManager().registerEvents(new OffendMenuListener(offendMenus), this);

        OffenceCommand offenceCommand =
                new OffenceCommand(this);

        SusCommand susCommand =
                new SusCommand(this);

        /*
         * ============================================================
         *                      /OFFEND
         * ============================================================
         */

        getCommand("cyberstaff")
                .setExecutor(new CyberStaffCommand(this));

        getCommand("offend")
                .setExecutor(offendCommand);

        getCommand("offend")
                .setTabCompleter(offendCommand);

        /*
         * ============================================================
         *                      /OFFENCE
         * ============================================================
         */

        getCommand("offence")
                .setExecutor(offenceCommand);

        getCommand("offence")
                .setTabCompleter(offenceCommand);

        /*
         * ============================================================
         *                        /SUS
         * ============================================================
         */

        getCommand("sus")
                .setExecutor(susCommand);

        getCommand("sus")
                .setTabCompleter(susCommand);

        /*
         * ============================================================
         *                 PUNISHMENT ENFORCEMENT
         * ============================================================
         */

        this.enforcementManager =
                new PunishmentEnforcementManager(this);

        getServer()
                .getPluginManager()
                .registerEvents(
                        new PunishmentLoginListener(
                                this,
                                enforcementManager
                        ),
                        this
                );

        getServer()
                .getPluginManager()
                .registerEvents(
                        new PunishmentChatListener(
                                this,
                                enforcementManager
                        ),
                        this
                );

        /*
         * ============================================================
         *                    PLAYER IDENTITY
         * ============================================================
         */

        getServer()
                .getPluginManager()
                .registerEvents(
                        new PlayerIdentityListener(this),
                        this
                );

        /*
         * ============================================================
         *                       SUS GUI
         * ============================================================
         */

        getServer()
                .getPluginManager()
                .registerEvents(
                        new SusMenuListener(
                                susManager,
                                susMenus
                        ),
                        this
                );

        /*
         * ============================================================
         *                       /INVSEE
         * ============================================================
         */

        this.invseeListener = new InvseeListener();
        invseeListener.start(this);
        InvseeCommand invseeCommand = new InvseeCommand(staffModeManager);

        getCommand("invsee").setExecutor(invseeCommand);
        getCommand("invsee").setTabCompleter(invseeCommand);
        getServer().getPluginManager().registerEvents(invseeListener, this);

        /*
         * ============================================================
         *                      START SYSTEMS
         * ============================================================
         */

        enforcementManager.start();
        susManager.start();
        reportManager.start();

        /*
         * ============================================================
         *                    OTHER COMMANDS
         * ============================================================
         */

        OtherCommand otherCommand =
                new OtherCommand(this);

        getCommand("ban")
                .setExecutor(otherCommand);

        getCommand("mute")
                .setExecutor(otherCommand);

        getCommand("warn")
                .setExecutor(otherCommand);

        getCommand("punish")
                .setExecutor(otherCommand);

        /*
         * ============================================================
         *                      CHAT LOCK
         * ============================================================
         */

        getCommand("chatlock")
                .setExecutor(
                        new ChatLockCommand()
                );

        getServer()
                .getPluginManager()
                .registerEvents(
                        new ChatLockListener(),
                        this
                );

        /*
         * ============================================================
         *                      CLEAR CHAT
         * ============================================================
         */

        ClearChatCommand clearChatCommand =
                new ClearChatCommand();

        getCommand("clearchat")
                .setExecutor(clearChatCommand);

        getServer()
                .getPluginManager()
                .registerEvents(
                        new ClearChatListener(),
                        this
                );

        getCommand("sign").setExecutor(new SignCommand());

        getLogger().info(
                "CyberStaff enabled."
        );

        getCommand("staffguide").setExecutor(new StaffGuideCommand());

        /*
         * ============================================================
         *                        VANISH
         * ============================================================
         */

        this.vanishManager = new VanishManager(this);
        vanishManager.start();

        // Staff mode forces vanish, and you can't unvanish while in it.
        staffModeManager.setVanish(vanishManager);
        vanishManager.setUnvanishLock(staffModeManager::isActive);

        this.vanishMenu = new VanishMenu(this, vanishManager);
        VanishCommand vanishCommand = new VanishCommand(vanishManager, vanishMenu);
        getCommand("vanish").setExecutor(vanishCommand);
        getCommand("vanish").setTabCompleter(vanishCommand);

        getServer().getPluginManager().registerEvents(new VanishListener(this, vanishManager), this);

        /*
         * ============================================================
         *                        FREEZE
         * ============================================================
         */

        this.freezeManager = new FreezeManager(this);
        freezeManager.start();

        FreezeCommand freezeCommand = new FreezeCommand(freezeManager, staffModeManager);
        getCommand("freeze").setExecutor(freezeCommand);
        getCommand("freeze").setTabCompleter(freezeCommand);
        getCommand("freezeall").setExecutor(freezeCommand);
        getCommand("freezeall").setTabCompleter(freezeCommand);

        getServer().getPluginManager().registerEvents(new FreezeListener(freezeManager), this);

        /*
         * ============================================================
         *              /PLAYERS (sus, reports, flags in one)
         * ============================================================
         */

        PlayersCommand playersCommand = new PlayersCommand(this, playersMenus);
        getCommand("players").setExecutor(playersCommand);
        getCommand("players").setTabCompleter(playersCommand);

        InspectCommand inspectCommand = new InspectCommand(this, playersMenus, playersCommand);
        getCommand("inspect").setExecutor(inspectCommand);
        getCommand("inspect").setTabCompleter(inspectCommand);
        getServer().getPluginManager().registerEvents(new PlayersMenuListener(this, playersMenus), this);

        /*
         * ============================================================
         *            INVENTORY ROLLBACK (/inventoryrollback, /ir)
         * ============================================================
         */

        this.rollbackManager = new RollbackManager(this);
        this.rollbackMenus = new RollbackMenus(this, rollbackManager);
        getServer().getPluginManager().registerEvents(rollbackManager, this);
        getServer().getPluginManager().registerEvents(new RollbackMenuListener(rollbackMenus), this);

        RollbackCommand rollbackCommand = new RollbackCommand(this, rollbackManager, rollbackMenus);
        getCommand("inventoryrollback").setExecutor(rollbackCommand);
        getCommand("inventoryrollback").setTabCompleter(rollbackCommand);

        /*
         * ============================================================
         *                       STAFF MODE
         * ============================================================
         */

        StaffModeCommand staffModeCommand = new StaffModeCommand(staffModeManager);
        getCommand("staffmode").setExecutor(staffModeCommand);
        getCommand("staffmode").setTabCompleter(staffModeCommand);
        getServer().getPluginManager().registerEvents(new StaffModeListener(this, staffModeManager, playersMenus), this);

        /*
         * ============================================================
         *                       ANTICHEAT
         * ============================================================
         */

        this.anticheatConfig = new AnticheatConfig(this);
        anticheatConfig.reload();

        this.flagRepository = new FlagRepository(databaseManager);
        if (!flagRepository.createTable()) {
            getLogger().severe("Anticheat flags table creation failed. Disabling CyberStaff.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.flagManager = new FlagManager(this, flagRepository, anticheatConfig);
        flagManager.start();

        AnticheatTracker anticheatTracker = new AnticheatTracker(anticheatConfig, flagManager, staffModeManager, freezeManager);
        getServer().getPluginManager().registerEvents(anticheatTracker, this);
        getServer().getPluginManager().registerEvents(new MovementChecks(anticheatTracker), this);
        getServer().getPluginManager().registerEvents(new CombatChecks(anticheatTracker), this);
        getServer().getPluginManager().registerEvents(new WorldChecks(anticheatTracker), this);

        FlagsCommand flagsCommand = new FlagsCommand(this, flagManager, playersMenus, anticheatTracker);
        getCommand("flags").setExecutor(flagsCommand);
        getCommand("flags").setTabCompleter(flagsCommand);

        /*
         * ============================================================
         *                  /STAFF (central command)
         * ============================================================
         */

        StaffCommand staffCommand = new StaffCommand(this);
        getCommand("staff").setExecutor(staffCommand);
        getCommand("staff").setTabCompleter(staffCommand);

        // Other plugins (e.g. FAWE's /inspect) can't take CyberStaff's command names.
        getServer().getPluginManager().registerEvents(new CommandPriority(this), this);

        // Esc in a menu goes back to the previous one.
        getServer().getPluginManager().registerEvents(new MenuReturn(this), this);

        // After a /reload, staff who were in staff mode carry on in it.
        getServer().getOnlinePlayers().forEach(player -> staffModeManager.resume(player, false));
    }

    public StaffModeManager getStaffModeManager() {
        return staffModeManager;
    }

    @Override
    public void onDisable() {

        if (enforcementManager != null) {
            enforcementManager.shutdown();
        }

        if (susManager != null) {
            susManager.shutdown();
        }

        if (offenceRepository != null) {
            offenceRepository.shutdown();
        }

        if (susRepository != null) {
            susRepository.shutdown();
        }

        if (reportManager != null) {
            reportManager.shutdown();
        }

        if (flagManager != null) {
            flagManager.shutdown();
        }

        if (flagRepository != null) {
            flagRepository.shutdown();
        }

        if (reportRepository != null) {
            reportRepository.shutdown();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        if (playerRepository != null) {
            playerRepository.shutdown();
        }

        if (staffChatManager != null) {
            staffChatManager.stop();
        }

        if (vanishManager != null) {
            vanishManager.shutdown();
        }

        if (freezeManager != null) {
            freezeManager.shutdown();
        }

        // Lets queued inventory backups (e.g. from players quitting) finish writing.
        if (rollbackManager != null) {
            rollbackManager.shutdown();
        }

        if (invseeListener != null) {
            invseeListener.shutdown();
        }

        // Gives staff their real inventories and locations back before the server stops.
        if (staffModeManager != null) {
            staffModeManager.shutdown();
        }
    }

    public StaffHub getStaffHub() {
        return staffHub;
    }

    public VanishMenu getVanishMenu() {
        return vanishMenu;
    }

    public RollbackManager getRollbackManager() {
        return rollbackManager;
    }

    public RollbackMenus getRollbackMenus() {
        return rollbackMenus;
    }

    public PlayersMenus getPlayersMenus() {
        return playersMenus;
    }

    public OffendMenus getOffendMenus() {
        return offendMenus;
    }

    public ReportMenus getReportMenus() {
        return reportMenus;
    }

    public FreezeManager getFreezeManager() {
        return freezeManager;
    }

    public VanishManager getVanishManager() {
        return vanishManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public OffenceRepository getOffenceRepository() {
        return offenceRepository;
    }

    public PunishmentConfig getPunishmentConfig() {
        return punishmentConfig;
    }

    public ReasonManager getReasonManager() {
        return reasonManager;
    }

    public PunishmentCalculator getPunishmentCalculator() {
        return punishmentCalculator;
    }

    public PunishmentManager getPunishmentManager() {
        return punishmentManager;
    }

    public PunishmentEnforcementManager getEnforcementManager() {
        return enforcementManager;
    }

    public PlayerRepository getPlayerRepository() {
        return playerRepository;
    }

    public SusRepository getSusRepository() {
        return susRepository;
    }

    public SusManager getSusManager() {
        return susManager;
    }

    public SusMenus getSusMenus() {
        return susMenus;
    }

    public FlagManager getFlagManager() {
        return flagManager;
    }

    public AnticheatConfig getAnticheatConfig() {
        return anticheatConfig;
    }

    public ReportManager getReportManager() {
        return reportManager;
    }

    public StaffChatManager getStaffChatManager() {
        return staffChatManager;
    }
}