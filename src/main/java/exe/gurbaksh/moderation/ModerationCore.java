package exe.gurbaksh.moderation;

import exe.gurbaksh.moderation.command.CommandDispatcher;
import exe.gurbaksh.moderation.command.CheckBanCommand;
import exe.gurbaksh.moderation.command.HistoryCommand;
import exe.gurbaksh.moderation.command.ModCommand;
import exe.gurbaksh.moderation.command.PluginCommand;
import exe.gurbaksh.moderation.command.PunishCommand;
import exe.gurbaksh.moderation.command.RevokeCommand;
import exe.gurbaksh.moderation.config.Messages;
import exe.gurbaksh.moderation.config.YamlConfig;
import exe.gurbaksh.moderation.database.Database;
import exe.gurbaksh.moderation.database.EventRepository;
import exe.gurbaksh.moderation.database.PlayerRepository;
import exe.gurbaksh.moderation.database.PunishmentRepository;
import exe.gurbaksh.moderation.model.PunishmentType;
import exe.gurbaksh.moderation.platform.Platform;
import exe.gurbaksh.moderation.service.LoginService;
import exe.gurbaksh.moderation.service.MuteCache;
import exe.gurbaksh.moderation.service.PlayerDirectory;
import exe.gurbaksh.moderation.service.PlayerResolver;
import exe.gurbaksh.moderation.service.PunishmentService;
import exe.gurbaksh.moderation.service.SyncService;
import exe.gurbaksh.moderation.webhook.DiscordWebhook;
import org.slf4j.Logger;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Platform independent heart of the plugin. The Paper/Folia and Velocity entry points
 * only create a {@link Platform}, call {@link #start(Platform)} and forward events.
 */
public final class ModerationCore {

    private final Platform platform;
    private final String instanceId = UUID.randomUUID().toString();

    private YamlConfig config;
    private YamlConfig messageFile;
    private Messages messages;
    private Database database;
    private PlayerRepository players;
    private PunishmentRepository punishments;
    private EventRepository events;
    private MuteCache muteCache;
    private PlayerDirectory directory;
    private PlayerResolver resolver;
    private SyncService sync;
    private LoginService login;
    private PunishmentService service;
    private DiscordWebhook webhook;
    private CommandDispatcher dispatcher;
    private final Map<String, ModCommand> commands = new LinkedHashMap<>();

    private ExecutorService workers;
    private ScheduledExecutorService scheduler;

    private ModerationCore(Platform platform) {
        this.platform = platform;
    }

    public static ModerationCore start(Platform platform) throws IOException, SQLException {
        ModerationCore core = new ModerationCore(platform);
        try {
            core.init();
        } catch (Exception e) {
            core.shutdown(); // do not leak threads or pool connections after a failed start
            throw e;
        }
        return core;
    }

    private void init() throws IOException, SQLException {
        config = new YamlConfig(platform.dataDirectory(), "config.yml");
        messageFile = new YamlConfig(platform.dataDirectory(), "messages.yml");
        config.load();
        messageFile.load();
        messages = new Messages(messageFile, config);

        AtomicInteger counter = new AtomicInteger();
        workers = Executors.newFixedThreadPool(4, r -> daemon(r, "Moderation-Worker-" + counter.incrementAndGet()));
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> daemon(r, "Moderation-Scheduler"));

        database = new Database(config);
        database.createTables();
        players = new PlayerRepository(database);
        punishments = new PunishmentRepository(database);
        events = new EventRepository(database);

        muteCache = new MuteCache(this);
        directory = new PlayerDirectory(this);
        resolver = new PlayerResolver(this);
        webhook = new DiscordWebhook(this);
        service = new PunishmentService(this);
        login = new LoginService(this);
        sync = new SyncService(this);
        dispatcher = new CommandDispatcher(this);

        registerCommands();

        sync.start();
        workers.execute(directory::refresh);
        scheduler.scheduleWithFixedDelay(directory::refresh, 60, 60, TimeUnit.SECONDS);

        platform.logger().info("Moderation enabled (server '{}', database {}:{}).", serverName(),
                config.string("database.host", "?"), config.integer("database.port", 3306));
    }

    private static Thread daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        return t;
    }

    private void registerCommands() {
        add(new PunishCommand(this, "ban", PunishmentType.BAN, false));
        add(new PunishCommand(this, "tempban", PunishmentType.BAN, true));
        add(new PunishCommand(this, "banip", PunishmentType.IPBAN, false));
        add(new PunishCommand(this, "kick", PunishmentType.KICK, false));
        add(new PunishCommand(this, "mute", PunishmentType.MUTE, false));
        add(new PunishCommand(this, "tempmute", PunishmentType.MUTE, true));
        add(new RevokeCommand(this, "unban", PunishmentType.BAN));
        add(new RevokeCommand(this, "unbanip", PunishmentType.IPBAN));
        add(new RevokeCommand(this, "unmute", PunishmentType.MUTE));
        add(new HistoryCommand(this));
        add(new CheckBanCommand(this));
        add(new PluginCommand(this));
    }

    private void add(ModCommand command) {
        commands.put(command.name(), command);
    }

    /** Re-reads config.yml and messages.yml (database settings need a restart). */
    public void reload() throws IOException {
        config.load();
        messageFile.load();
    }

    public void shutdown() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
        if (workers != null) {
            workers.shutdown();
            try {
                workers.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (database != null) {
            database.close();
        }
    }

    /** Runs a task on the plugin's own worker pool (never on a game/region thread). */
    public void async(Runnable task) {
        workers.execute(task);
    }

    public String serverName() {
        return config.string("settings.server-name", "Server");
    }

    public String instanceId() { return instanceId; }
    public Platform platform() { return platform; }
    public Logger logger() { return platform.logger(); }
    public YamlConfig config() { return config; }
    public Messages messages() { return messages; }
    public PlayerRepository players() { return players; }
    public PunishmentRepository punishments() { return punishments; }
    public EventRepository events() { return events; }
    public MuteCache muteCache() { return muteCache; }
    public PlayerDirectory directory() { return directory; }
    public PlayerResolver resolver() { return resolver; }
    public SyncService sync() { return sync; }
    public LoginService login() { return login; }
    public PunishmentService service() { return service; }
    public DiscordWebhook webhook() { return webhook; }
    public CommandDispatcher dispatcher() { return dispatcher; }
    public ScheduledExecutorService scheduler() { return scheduler; }
    public Map<String, ModCommand> commands() { return commands; }
}
