package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Messages;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.config.Option;
import me.manossef.scissors.config.Options;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.italics;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class InfoCommand {
    private static final SimpleCommandExceptionType IMPOSSIBLE_ERROR = new SimpleCommandExceptionType(new LiteralMessage("This error should not have happened! Options should have been bootstrapped by now!"));
    private static final Set<String> OPTIONS = new TreeSet<>();

    public static void addOption(Option<?> option, String line) {
        OPTIONS.add(monospace(option.getName()) + ": " + line);
    }

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "info";
        String bot = "bot";
        String devserver = "devserver";
        String github = "github";
        String options = "options";
        String servercount = "servercount";
        dispatcher.register(Commands.literal(baseLiteral)
            .executes(context -> sendGenericInfo(context.getSource(), false))
            .then(Commands.literal(bot)
                .executes(context -> sendGenericInfo(context.getSource(), false))
            )
            .then(Commands.literal(devserver)
                .executes(context -> sendDevServer(context.getSource()))
            )
            .then(Commands.literal(github)
                .executes(context -> sendGithub(context.getSource()))
            )
            .then(Commands.literal(options)
                .executes(context -> sendOptions(context.getSource(), false))
            )
            .then(Commands.literal(servercount)
                .executes(context -> sendGuildCount(context.getSource()))
            )
        );
        String description = "Provides information about the bot.";
        slashCommands.add(slash(baseLiteral, description).addSubcommands(new SubcommandData(bot, description), new SubcommandData(devserver, description), new SubcommandData(github, description),
            new SubcommandData(options, description), new SubcommandData(servercount, description)));
        Commands.registerSlashCommand(baseLiteral + " " + bot, source -> sendGenericInfo(source, true));
        Commands.registerSlashCommand(baseLiteral + " " + devserver, InfoCommand::sendDevServer);
        Commands.registerSlashCommand(baseLiteral + " " + github, InfoCommand::sendGithub);
        Commands.registerSlashCommand(baseLiteral + " " + options, source -> sendOptions(source, true));
        Commands.registerSlashCommand(baseLiteral + " " + servercount, InfoCommand::sendGuildCount);
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Provides information about the bot.
                
                Here are the available syntaxes for this command:
                - %s: Makes the bot introduce itself.
                - %s: Posts the invite link to the bot's development server.
                - %s: Posts the link to the bot's GitHub repository.
                - %s: Explains all of the bot's configuration options.
                - %s: Returns the number of servers the bot is in.""",
                Commands.format(baseLiteral, channel) + " / " + Commands.format(baseLiteral + " " + bot, channel),
                Commands.format(baseLiteral + " " + devserver, channel),
                Commands.format(baseLiteral + " " + github, channel),
                Commands.format(baseLiteral + " " + options, channel),
                Commands.format(baseLiteral + " " + servercount, channel));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Provides information about the bot.
            
            The command has the following subcommands:
            - %s: Makes the bot introduce itself.
            - %s: Posts the invite link to the bot's development server.
            - %s: Posts the link to the bot's GitHub repository.
            - %s: Explains all of the bot's configuration options.
            - %s: Returns the number of servers the bot is in.""",
            monospace("/" + baseLiteral + " " + bot),
            monospace("/" + baseLiteral + " " + devserver),
            monospace("/" + baseLiteral + " " + github),
            monospace("/" + baseLiteral + " " + options),
            monospace("/" + baseLiteral + " " + servercount)));
    }

    private static int sendGenericInfo(CommandSource source, boolean slash) {
        Channel channel = source.channel();
        source.sendSuccess(String.format("""
            Hi! I'm a Discord bot that can do one or two things. Mostly cutting paper.
            
            I was created for a server called Chess Rock Community, a server full of amazing people my developer has interacted with for quite a long time and made a lot of inside jokes with. A few of them are integrated into me, \
            so if you don't get them you either haven't been keeping up or have no idea what I'm talking about.
            
            I was created by %1$s. If this says "unknown user" for you, %2$s
            
            If you'd like to know what I can do, %3$s %4$s. You can also %3$s %5$s if you find something wrong with me, %6$s if you'd like to suggest a new feature for me, or %7$s if you have an idea for improving me.""",
            Messages.MY_MENTION,
            italics("how did I get here?"),
            slash ? "use" : "type",
            slash ? monospace("/help") : Commands.format("help", channel),
            slash ? monospace("/suggest bug") : Commands.format("suggest bug <summary>", channel),
            slash ? monospace("/suggest feature") : Commands.format("suggest feature <summary>", channel),
            slash ? monospace("/suggest improvement") : Commands.format("suggest improvement <summary>", channel)), false);
        return 1;
    }

    private static int sendDevServer(CommandSource source) {
        source.sendSuccess("My development server can be joined at https://discord.gg/FjRTdwBdM8", false);
        return 1;
    }

    private static int sendGithub(CommandSource source) {
        source.sendSuccess("The GitHub repository where my code is hosted can be found at https://github.com/ManosSef/Scissors", false);
        return 1;
    }

    private static int sendOptions(CommandSource source, boolean slash) throws CommandSyntaxException {
        if(Options.values().length != OPTIONS.size()) throw IMPOSSIBLE_ERROR.create();
        source.sendSuccessComponentsV2(Container.of(TextDisplay.of(getOptionsMessage(source, slash))));
        return OPTIONS.size();
    }

    public static String getOptionsMessage(CommandSource source, boolean slash) {
        StringBuilder builder = new StringBuilder("Here are all my configuration options, which can be queried or edited using " + (slash ? monospace("/config") : Commands.format("config", source.channel())) + ":");
        for(String line : OPTIONS)
            builder.append("\n- ").append(line);
        return builder.toString();
    }

    private static int sendGuildCount(CommandSource source) {
        int count = Scissors.DISCORD_API.getGuilds().size();
        source.sendSuccess("I am currently in " + count + " server" + (count == 1 ? "" : "s"), false);
        return count;
    }
}