package me.manossef.scissors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import me.manossef.scissors.config.Configuration;
import me.manossef.scissors.config.Settings;
import me.manossef.scissors.config.SettingsAdapter;
import me.manossef.scissors.jira.JiraAPI;
import me.manossef.scissors.jira.JiraCheckLoop;
import me.manossef.scissors.listeners.CommandListener;
import me.manossef.scissors.listeners.MessageListeners;
import me.manossef.scissors.listeners.SecretListener;
import me.manossef.scissors.listeners.Startup;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import okhttp3.OkHttpClient;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.random.RandomGenerator;

public class Scissors {
    public static final JDA DISCORD_API = JDABuilder.createDefault(System.getenv("SCISSORS_BOT_TOKEN"))
        .enableIntents(GatewayIntent.MESSAGE_CONTENT)
        .addEventListeners(new Startup(), new CommandListener(), new MessageListeners(), new SecretListener())
        .build();
    public static final JiraAPI JIRA_API = new JiraAPI("https://manossef.atlassian.net/rest/api/2/");
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .registerTypeAdapter(Settings.class, new SettingsAdapter()).setStrictness(Strictness.STRICT).create();
    public static final RandomGenerator RANDOM = RandomGenerator.of("L64X128MixRandom");
    public static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder().build();

    private static final Logger LOGGER = LoggerFactory.getLogger(Scissors.class);
    private static final String CHECKED_ISSUES_FILE_NAME = "checked_issues.json";
    private static final String CONFIG_FILE_NAME = "config.json";

    private static Configuration config;
    private static JiraCheckLoop jcl;

    public static void main(String[] args) {
        try {
            DISCORD_API.awaitReady();
            if(!JIRA_API.isLoggedIn())
                DevGuild.logStatus("Failed to log into Jira. All interactions with Jira will fail during this session.");
            Thread.setDefaultUncaughtExceptionHandler((thread, exception) -> LOGGER.error("Uncaught exception thrown!", exception));
            JiraCheckLoop.CheckedIssues checkedIssues = getCheckedIssues();
            if(checkedIssues == null)
                checkedIssues = new JiraCheckLoop.CheckedIssues(new ArrayList<>(), new ArrayList<>());
            LOGGER.debug("Retrieved previous checked issues: {}", checkedIssues);
            startJiraCheckLoop(checkedIssues);
        } catch(InterruptedException e) {
            LOGGER.warn("The thread was interrupted!");
        }
    }

    public static Configuration getConfiguration() {
        if(config == null) {
            config = getConfigFromFile();
            if(config == null) config = new Configuration();
            saveConfiguration();
        }
        return config;
    }

    public static void saveConfiguration() {
        Resources.saveJsonToFile(CONFIG_FILE_NAME, config);
    }

    public static void saveCheckedIssues(JiraCheckLoop.CheckedIssues checkedIssues) {
        Resources.saveJsonToFile(CHECKED_ISSUES_FILE_NAME, checkedIssues);
    }

    public static JiraCheckLoop getJiraCheckLoop() {
        return jcl;
    }

    public static void startJiraCheckLoop() {
        jcl = new JiraCheckLoop(getCheckedIssues());
        jcl.start();
    }

    public static void startJiraCheckLoop(JiraCheckLoop.CheckedIssues checkedIssues) {
        jcl = new JiraCheckLoop(checkedIssues);
        jcl.start();
    }

    public static SelfUser bot() {
        return DISCORD_API.getSelfUser();
    }

    public static String botId() {
        return DISCORD_API.getSelfUser().getId();
    }

    public static long botIdLong() {
        return DISCORD_API.getSelfUser().getIdLong();
    }

    public static String botMention() {
        return DISCORD_API.getSelfUser().getAsMention();
    }

    private static Configuration getConfigFromFile() {
        return Resources.getJsonFromFile(CONFIG_FILE_NAME, Configuration.class);
    }

    private static JiraCheckLoop.CheckedIssues getCheckedIssues() {
        return Resources.getJsonFromFile(CHECKED_ISSUES_FILE_NAME, JiraCheckLoop.CheckedIssues.class);
    }

    static {
        if(Environment.IS_STAGING) Scissors.DISCORD_API.addEventListener(new ListenerAdapter() {
            @Override
            public void onMessageReceived(@NotNull MessageReceivedEvent event) {
                if(event.getChannel().getIdLong() != DevGuild.getStatusLogChannel().getIdLong()) return;
                if(event.getAuthor().getIdLong() != Messages.MY_USER_ID) return;
                String update = event.getMessage().getContentRaw().replace(Scissors.botMention(), "").strip();
                event.getMessage().delete().queue();
                DevGuild.postFixedIssues(update);
            }
        });
    }
}