package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicNCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import me.manossef.scissors.LazilyFormattedText;
import me.manossef.scissors.Messages;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.arguments.LengthLimitedStringArgumentType;
import me.manossef.scissors.arguments.UserArgumentType;
import me.manossef.scissors.commands.core.ChatCommandSource;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.jira.objects.Issue;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class SuggestCommand {
    private static final SimpleCommandExceptionType NO_JIRA = new SimpleCommandExceptionType(new LiteralMessage("Failed to create the issue; either the bot is not logged in or Jira is down"));
    private static final DynamicNCommandExceptionType ISSUE_CREATION_FAILED = new DynamicNCommandExceptionType(errors -> {
        StringBuilder builder = new StringBuilder();
        for(Object error : errors) builder.append("\n- ").append(error);
        return new LiteralMessage("The following error(s) occurred while trying to create the issue: " + builder);
    });
    private static final LazilyFormattedText.ExceptionType NO_ISSUE_TYPE = Commands.lazyExceptionWithCommand(
        "Please add " + monospace("bug") + ", " + monospace("feature") + " or " + monospace("improvement") + " after %s depending on what you're suggesting",
        "suggest"
    );

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "suggest";
        String bug = "bug";
        String feature = "feature";
        String improvement = "improvement";
        String task = "task";
        String bugShort = "b";
        String featureShort = "f";
        String improvementShort = "i";
        String taskShort = "t";
        String summary = "summary";
        ArgumentBuilder<CommandSource, ?> bugArgument = argumentsForIssueType(bug, Issue.Fields.Issuetype.BUG, false);
        ArgumentBuilder<CommandSource, ?> featureArgument = argumentsForIssueType(feature, Issue.Fields.Issuetype.FEATURE, false);
        ArgumentBuilder<CommandSource, ?> improvementArgument = argumentsForIssueType(improvement, Issue.Fields.Issuetype.IMPROVEMENT, false);
        ArgumentBuilder<CommandSource, ?> taskArgument = argumentsForIssueType(task, Issue.Fields.Issuetype.TASK, false).requires(Commands.devRestricted());
        ArgumentBuilder<CommandSource, ?> bugWithUser = argumentsForIssueType(bug, Issue.Fields.Issuetype.BUG, true);
        ArgumentBuilder<CommandSource, ?> featureWithUser = argumentsForIssueType(feature, Issue.Fields.Issuetype.FEATURE, true);
        ArgumentBuilder<CommandSource, ?> improvementWithUser = argumentsForIssueType(improvement, Issue.Fields.Issuetype.IMPROVEMENT, true);
        ArgumentBuilder<CommandSource, ?> taskWithUser = argumentsForIssueType(task, Issue.Fields.Issuetype.TASK, true);
        LiteralCommandNode<CommandSource> baseNode = dispatcher.register(Commands.literal(baseLiteral)
            .executes(context -> sendIssueTypeHint(context.getSource()))
            .then(bugArgument)
            .then(featureArgument)
            .then(improvementArgument)
            .then(taskArgument)
            .then(Commands.literal(bugShort).redirect(bugArgument.build()))
            .then(Commands.literal(featureShort).redirect(featureArgument.build()))
            .then(Commands.literal(improvementShort).redirect(improvementArgument.build()))
            .then(Commands.literal(taskShort).redirect(taskArgument.build()))
            .then(Commands.argument("reporter", UserArgumentType.user())
                .requires(Commands.devRestricted())
                .then(bugWithUser)
                .then(featureWithUser)
                .then(improvementWithUser)
                .then(taskWithUser)
                .then(Commands.literal(bugShort).redirect(bugWithUser.build()))
                .then(Commands.literal(featureShort).redirect(featureWithUser.build()))
                .then(Commands.literal(improvementShort).redirect(improvementWithUser.build()))
                .then(Commands.literal(taskShort).redirect(taskWithUser.build()))
            )
            .then(Commands.argument(summary, StringArgumentType.greedyString())
                .executes(context -> sendIssueTypeHint(context.getSource()))
            )
        );
        String alias = "s";
        dispatcher.register(Commands.literal(alias).redirect(baseNode));
        String description = "Posts a suggestion for the bot.";
        slashCommands.add(slash(baseLiteral, description).addSubcommands(
            new SubcommandData(bug, description).addOption(OptionType.STRING, summary, "The suggestion.", true),
            new SubcommandData(feature, description).addOption(OptionType.STRING, summary, "The suggestion.", true),
            new SubcommandData(improvement, description).addOption(OptionType.STRING, summary, "The suggestion.", true)
        ));
        Commands.registerSlashCommand(baseLiteral + " " + bug, source -> createIssue(source, Issue.Fields.Issuetype.BUG, source.event().getOption(summary, OptionMapping::getAsString), source.user(), null));
        Commands.registerSlashCommand(baseLiteral + " " + feature, source -> createIssue(source, Issue.Fields.Issuetype.FEATURE, source.event().getOption(summary, OptionMapping::getAsString), source.user(), null));
        Commands.registerSlashCommand(baseLiteral + " " + improvement, source -> createIssue(source, Issue.Fields.Issuetype.IMPROVEMENT, source.event().getOption(summary, OptionMapping::getAsString), source.user(), null));
        HelpCommand.addLine(baseLiteral, description);
        LazilyFormattedText helpLiteral = source -> {
            Channel channel = source.channel();
            return String.format("""
                Posts a suggestion or bug report for the bot. A work item with the provided summary is created in the bot's internal Jira instance for %s to eventually take a look at.
                
                Here are the available syntaxes for this command:
                - %s: Creates a work item with the "Bug" issue type. This should be used to report bugs.
                - %s: Creates a work item with the "New Feature" issue type. This should be used to suggest new features to be added to the bot.
                - %s: Creates a work item with the "Improvement" issue type. This should be used to suggest improvements to the bot's existing features.
                
                Fails if the provided summary is longer than 255 characters, or if anything else goes wrong while trying to submit the work item.""",
                Messages.MY_MENTION,
                Commands.format(baseLiteral + " " + bug + " <summary>", channel),
                Commands.format(baseLiteral + " " + feature + " <summary>", channel),
                Commands.format(baseLiteral + " " + improvement + " <summary>", channel));
        };
        HelpCommand.addLiteral(baseLiteral, helpLiteral);
        HelpCommand.addLiteral(alias, helpLiteral);
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Posts a suggestion or bug report for the bot. A work item with the provided summary is created in the bot's internal Jira instance for %s to eventually take a look at.
            
            All subcommands have the following option:
            - %s: The suggestion.
            
            This command has the following subcommands:
            - %s: Creates a work item with the "Bug" issue type. This should be used to report bugs.
            - %s: Creates a work item with the "New Feature" issue type. This should be used to suggest new features to be added to the bot.
            - %s: Creates a work item with the "Improvement" issue type. This should be used to suggest improvements to the bot's existing features.
            
            Fails if the provided summary is longer than 255 characters, or if anything else goes wrong while trying to submit the work item.""",
            Messages.MY_MENTION,
            monospace(summary),
            monospace("/" + baseLiteral + " " + bug),
            monospace("/" + baseLiteral + " " + feature),
            monospace("/" + baseLiteral + " " + improvement)));
    }

    private static ArgumentBuilder<CommandSource, ?> argumentsForIssueType(String literal, Issue.Fields.Issuetype type, boolean withUser) {
        return Commands.literal(literal)
            .then(argumentForPriority("vi", type, withUser, Issue.Fields.Priority.VERY_IMPORTANT))
            .then(argumentForPriority("i", type, withUser, Issue.Fields.Priority.IMPORTANT))
            .then(argumentForPriority("n", type, withUser, Issue.Fields.Priority.NORMAL))
            .then(argumentForPriority("l", type, withUser, Issue.Fields.Priority.LOW))
            .then(summaryArgument(type, withUser, null));
    }

    private static ArgumentBuilder<CommandSource, ?> argumentForPriority(String literal, Issue.Fields.Issuetype type, boolean withUser, Issue.Fields.Priority priority) {
        return Commands.literal(literal)
            .requires(Commands.devRestricted())
            .then(summaryArgument(type, withUser, priority));
    }

    private static ArgumentBuilder<CommandSource, ?> summaryArgument(Issue.Fields.Issuetype type, boolean withUser, Issue.Fields.Priority priority) {
        return Commands.argument("summary", LengthLimitedStringArgumentType.greedyString(255))
            .executes(context -> createIssueWithContext(context, type, withUser, priority));
    }

    private static int createIssueWithContext(CommandContext<CommandSource> context, Issue.Fields.Issuetype type, boolean withUser, Issue.Fields.Priority priority) throws CommandSyntaxException {
        try {
            return createIssue(context.getSource(), type, context.getArgument("summary", String.class), withUser ? context.getArgument("reporter", User.class) : context.getSource().user(), priority);
        } catch(UncheckedIOException e) {
            throw Commands.IO_EXCEPTION.create();
        }
    }

    private static int createIssue(CommandSource source, Issue.Fields.Issuetype type, String summary, User user, Issue.Fields.Priority priority) throws CommandSyntaxException {
        String description = "Reported by " + user.getName() + " (" + user.getId() + ")";
        if(source instanceof ChatCommandSource pSource) description += "\nOriginal message: " + pSource.commandMessage().getJumpUrl();
        Issue issue = Scissors.JIRA_API.createIssue(
            summary,
            description,
            type,
            Issue.Fields.Project.SCIS,
            user.getId(),
            priority,
            null,
            null
        );
        if(issue == null) throw NO_JIRA.create();
        if(issue.id() == null) {
            List<String> errors = new ArrayList<>();
            if(issue.errorMessages() != null) errors.addAll(Arrays.stream(issue.errorMessages()).toList());
            if(issue.errors() != null) errors.addAll(issue.errors().values());
            throw ISSUE_CREATION_FAILED.create(null, errors.toArray());
        }
        source.sendSuccess("Successfully created issue " + issue.key() + ". Thanks for the feedback!", true);
        return 1;
    }

    private static int sendIssueTypeHint(CommandSource source) throws CommandSyntaxException {
        throw NO_ISSUE_TYPE.create(source);
    }
}