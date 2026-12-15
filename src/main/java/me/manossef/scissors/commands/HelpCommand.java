package me.manossef.scissors.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.manossef.scissors.LazilyFormattedText;
import me.manossef.scissors.commands.core.ChatCommandSource;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.commands.core.SlashCommandSource;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.*;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;

public class HelpCommand {
    private static final String BASE_LITERAL = "help";
    private static final LiteralArgumentBuilder<CommandSource> BASE_ARGUMENT = Commands.literal(BASE_LITERAL)
        .executes(context -> showHelpMessage(context.getSource(), false));
    private static final Set<LazilyFormattedText> LINES = new HashSet<>();
    private static final Map<String, HelpMessage> SLASH_MESSAGES = new HashMap<>();

    public static void addLine(String baseLiteral, LazilyFormattedText line, String... aliases) {
        LINES.add(source -> {
            StringBuilder builder = new StringBuilder();
            Channel channel = source.channel();
            builder.append(Commands.format(baseLiteral, channel));
            for(String alias : aliases)
                builder.append("/").append(Commands.format(alias, channel));
            builder.append(" - ").append(line.format(source));
            return builder.toString();
        });
    }

    public static void addLiteral(String baseLiteral, LazilyFormattedText text, String... aliases) {
        Command<CommandSource> command = context -> showHelpForCommand(context.getSource(), baseLiteral, text, aliases);
        BASE_ARGUMENT.then(Commands.literal(baseLiteral).executes(command));
        for(String alias : aliases)
            BASE_ARGUMENT.then(Commands.literal(alias).executes(command));
    }

    public static void addLiteral(String baseLiteral, LazilyFormattedText text, String[] aliases, MessageTopLevelComponent... components) {
        Command<CommandSource> command = context -> showHelpForCommand(context.getSource(), baseLiteral, text, aliases, components);
        BASE_ARGUMENT.then(Commands.literal(baseLiteral).executes(command));
        for(String alias : aliases)
            BASE_ARGUMENT.then(Commands.literal(alias).executes(command));
    }

    public static void addSlash(String baseLiteral, LazilyFormattedText text, String... aliases) {
        SLASH_MESSAGES.put(baseLiteral, new HelpMessage(text));
        for(String alias : aliases) SLASH_MESSAGES.put(alias, new HelpMessage(text));
    }

    public static void addSlash(String baseLiteral, LazilyFormattedText text, String[] aliases, MessageTopLevelComponent... components) {
        SLASH_MESSAGES.put(baseLiteral, new HelpMessage(text, components));
        for(String alias : aliases) SLASH_MESSAGES.put(alias, new HelpMessage(text, components));
    }

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String description = "Shows all available commands or explains a command.";
        addLine(BASE_LITERAL, s -> description);
        addLiteral(BASE_LITERAL, source -> {
            Channel channel = source.channel();
            return String.format("""
                Lists all available commands or explains what a command does and how to use it in detail.
                
                Here are all available syntaxes for this command:
                - %s: Lists all available commands, explaining what each one does in one sentence.
                - %s: Explains the specified command in detail. Lists all available syntaxes for it, describes what each one does, and mentions any situations in which the command fails.""",
                Commands.format(BASE_LITERAL, channel),
                Commands.format(BASE_LITERAL + " <command>", channel));
        });
        addSlash(BASE_LITERAL, source -> """
            Lists all available commands. The message has a dropdown menu with all the commands so you can pick one and have it explained in detail, including all subcommands, options, and when the command might fail.
            
            Hold on, that's how you got here though, right? Why did I even say all that?""");
        dispatcher.register(BASE_ARGUMENT);
        slashCommands.add(slash(BASE_LITERAL, description));
        Commands.registerSlashCommand(BASE_LITERAL, source -> showHelpMessage(source, true));
    }

    private static int showHelpMessage(CommandSource source, boolean addDropdown) {
        StringBuilder builder = new StringBuilder();
        builder.append("All available commands are listed below. To learn more about a command, use ")
            .append(Commands.format("help <command>", source.channel())).append(".");
        for(LazilyFormattedText line : LINES)
            builder.append("\n- ").append(line.format(source));
        if(addDropdown) {
            StringSelectMenu.Builder selection = StringSelectMenu.create("help");
            for(Map.Entry<String, HelpMessage> entry : SLASH_MESSAGES.entrySet())
                selection.addOption("/" + entry.getKey(), entry.getKey());
            if(source instanceof SlashCommandSource sSource) sSource.sendEphemeralSuccess(builder.toString(), false, ActionRow.of(selection.build()));
            else source.sendSuccess(builder.toString(), false, ActionRow.of(selection.build()));
        } else if(source instanceof SlashCommandSource sSource) sSource.sendEphemeralSuccess(builder.toString(), false);
        else source.sendSuccess(builder.toString(), false);
        return LINES.size();
    }

    public static String editMessageForCommand(Message message, String baseLiteral) {
        return "/" + baseLiteral + "\n\n" + SLASH_MESSAGES.get(baseLiteral).helpText.format(ChatCommandSource.of(message));
    }

    private static int showHelpForCommand(CommandSource source, String baseLiteral, LazilyFormattedText helpText, String[] aliases, MessageTopLevelComponent... components) {
        Channel channel = source.channel();
        StringBuilder builder = getHelpForCommand(source, baseLiteral, helpText, aliases, channel);
        source.sendSuccess(builder.toString(), false, components);
        return 1;
    }

    private static StringBuilder getHelpForCommand(CommandSource source, String baseLiteral, LazilyFormattedText helpText, String[] aliases, Channel channel) {
        StringBuilder builder = new StringBuilder();
        builder.append(Commands.format(baseLiteral, channel));
        if(aliases.length > 0) {
            builder.append("\n\nAliases: ");
            for(String alias : aliases)
                builder.append(Commands.format(alias, channel)).append(", ");
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append("\n\n").append(helpText.format(source));
        return builder;
    }

    private record HelpMessage(LazilyFormattedText helpText, MessageTopLevelComponent... components) {
    }
}