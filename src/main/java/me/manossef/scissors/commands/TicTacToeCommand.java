package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.arguments.UserArgumentType;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.games.TicTacToe;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.util.List;
import java.util.Objects;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class TicTacToeCommand {
    private static final SimpleCommandExceptionType SAME_USER = new SimpleCommandExceptionType(new LiteralMessage("You cannot play tic-tac-toe with yourself"));
    private static final SimpleCommandExceptionType NO_BOTS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play tic-tac-toe with that bot"));
    private static final SimpleCommandExceptionType NO_DMS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play tic-tac-toe with users outside the DM"));
    private static final SimpleCommandExceptionType NO_OUTSIDE_USERS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play tic-tac-toe with users outside the server"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "tictactoe";
        String bot = "bot";
        String user = "user";
        String opponent = "opponent";
        dispatcher.register(Commands.literal(baseLiteral)
            .then(Commands.literal(bot)
                .executes(context -> startBotTicTacToeGame(context.getSource()))
            )
            .then(Commands.literal(user)
                .then(Commands.argument(opponent, UserArgumentType.user())
                    .executes(context -> startTicTacToeGame(context.getSource(), context.getArgument(opponent, User.class)))
                )
            )
            .then(Commands.argument(opponent, UserArgumentType.user())
                .executes(context -> startTicTacToeGame(context.getSource(), context.getArgument(opponent, User.class)))
            )
        );
        String description = "Starts a tic-tac-toe game between you and the bot or another user.";
        slashCommands.add(slash(baseLiteral, description)
            .addSubcommands(
                new SubcommandData(bot, "Starts a tic-tac-toe game between you and the bot."),
                new SubcommandData(user, "Starts a tic-tac-toe game between you and another user.").addOption(OptionType.USER, opponent, "The user to play against.", true)
            ));
        Commands.registerSlashCommand(baseLiteral + " " + bot, TicTacToeCommand::startBotTicTacToeGame);
        Commands.registerSlashCommand(baseLiteral + " " + user, source -> startTicTacToeGame(source, Objects.requireNonNull(source.event().getOption(opponent, OptionMapping::getAsUser))));
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Starts a game of tic-tac-toe between you and the bot or the specified user.
                
                Here are all available syntaxes for this command:
                - %s: Starts a game of tic-tac-toe between you and the bot.
                - %s: Starts a game of tic-tac-toe between you and the specified user. Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot other than Scissors.
                
                For the %s argument, you can use a user ID or a mention (ping) of the user in question.""",
                Commands.format(baseLiteral + " " + bot, channel),
                Commands.format(baseLiteral + " <opponent>", channel) + " / " + Commands.format(baseLiteral + " " + user + " <opponent>", channel),
                monospace("<opponent>"));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Starts a game of tic-tac-toe between you and the bot or the specified user.
            
            This command has the following subcommands:
            - %s: Starts a game of tic-tac-toe between you and the bot.
            - %s: Starts a game of tic-tac-toe between you and the specified user. Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot other than Scissors. Has the following option:
              - %s: The user to play against.""",
            monospace("/" + baseLiteral + " " + bot),
            monospace("/" + baseLiteral + " " + user),
            monospace(opponent)));
    }

    private static int startBotTicTacToeGame(CommandSource source) {
        source.sendSuccess("Starting a tic-tac-toe game with the bot", true);
        new TicTacToe(source.user(), Scissors.bot(), source.channel());
        return 1;
    }

    private static int startTicTacToeGame(CommandSource source, User user) throws CommandSyntaxException {
        if(user.isBot() && user.getIdLong() == Scissors.botIdLong())
            return startBotTicTacToeGame(source);
        if(source.channel() instanceof PrivateChannel) throw NO_DMS.create();
        if(user.isBot() || user.isSystem()) throw NO_BOTS.create();
        if(user.getIdLong() == source.user().getIdLong()) throw SAME_USER.create();
        if(source.channel() instanceof GuildChannel guildChannel) {
            try {
                guildChannel.getGuild().retrieveMember(user).complete();
            } catch(ErrorResponseException e) {
                throw NO_OUTSIDE_USERS.create();
            }
        }
        source.sendSuccess("Starting a tic-tac-toe game with " + user.getAsMention(), true);
        new TicTacToe(source.user(), user, source.channel());
        return 1;
    }
}