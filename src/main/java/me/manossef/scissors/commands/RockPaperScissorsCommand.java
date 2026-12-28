package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import me.manossef.scissors.LazilyFormattedText;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.arguments.UserArgumentType;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.games.RockPaperScissors;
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
import static net.dv8tion.jda.api.utils.MarkdownUtil.*;

public class RockPaperScissorsCommand {
    private static final LazilyFormattedText.ExceptionType NO_SCISSORS = Commands.lazyExceptionWithCommand("Use %s to play with the bot!", "rockpaperscissors (rock|paper|scissors)");
    private static final SimpleCommandExceptionType SAME_USER = new SimpleCommandExceptionType(new LiteralMessage("You cannot play rock paper scissors with yourself"));
    private static final SimpleCommandExceptionType NO_BOTS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play rock paper scissors with that bot"));
    private static final SimpleCommandExceptionType NO_DMS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play rock paper scissors with users outside the DM"));
    private static final SimpleCommandExceptionType NO_OUTSIDE_USERS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play rock paper scissors with users outside the server"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "rockpaperscissors";
        String paper = "paper";
        String rock = "rock";
        String scissors = "scissors";
        String user = "user";
        String opponent = "opponent";
        LiteralCommandNode<CommandSource> node = dispatcher.register(Commands.literal(baseLiteral)
            .then(Commands.literal(paper)
                .executes(context -> rockPaperScissors(context.getSource(), RockPaperScissors.Move.PAPER))
            )
            .then(Commands.literal(rock)
                .executes(context -> rockPaperScissors(context.getSource(), RockPaperScissors.Move.ROCK))
            )
            .then(Commands.literal(scissors)
                .executes(context -> rockPaperScissors(context.getSource(), RockPaperScissors.Move.SCISSORS))
            )
            .then(Commands.literal(user)
                .then(Commands.argument(opponent, UserArgumentType.user())
                    .executes(context -> startRockPaperScissorsGame(context.getSource(), context.getArgument(opponent, User.class)))
                )
            )
            .then(Commands.argument(opponent, UserArgumentType.user())
                .executes(context -> startRockPaperScissorsGame(context.getSource(), context.getArgument(opponent, User.class)))
            )
        );
        String alias = "rps";
        dispatcher.register(Commands.literal(alias).redirect(node));
        String description = "Plays rock paper scissors with the bot or starts a game of rock paper scissors with another user.";
        slashCommands.add(slash(baseLiteral, description)
            .addSubcommands(
                new SubcommandData(paper, "Plays paper against the bot."),
                new SubcommandData(rock, "Plays rock against the bot."),
                new SubcommandData(scissors, "Plays scissors against the bot."),
                new SubcommandData(user, "Starts a game of rock paper scissors with another user.").addOption(OptionType.USER, opponent, "The user to play against.", true)
            ));
        Commands.registerSlashCommand(baseLiteral + " " + paper, source -> rockPaperScissors(source, RockPaperScissors.Move.PAPER));
        Commands.registerSlashCommand(baseLiteral + " " + rock, source -> rockPaperScissors(source, RockPaperScissors.Move.ROCK));
        Commands.registerSlashCommand(baseLiteral + " " + scissors, source -> rockPaperScissors(source, RockPaperScissors.Move.SCISSORS));
        Commands.registerSlashCommand(baseLiteral + " " + user, source -> startRockPaperScissorsGame(source, Objects.requireNonNull(source.event().getOption(opponent, OptionMapping::getAsUser))));
        HelpCommand.addLine(baseLiteral, description, alias);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Plays rock paper scissors with the bot or starts a game of rock paper scissors with another user.
                
                Here are all available syntaxes for this command:
                - %s: Rock paper scissors where your move is the specified move and the bot's move is random. Replies with the winner.
                - %s: Starts a game of rock paper scissors between you and the specified user. Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot.
                
                For the %s argument, you can use a user ID or a mention (ping) of the user in question.""",
                Commands.format(baseLiteral + " (rock|paper|scissors)", channel),
                Commands.format(baseLiteral + " <opponent>", channel) + " / " + Commands.format(baseLiteral + " " + user + " <opponent>", channel),
                monospace("<opponent>"));
        }, alias);
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Plays rock paper scissors with the bot or starts a game of rock paper scissors with another user.
            
            This command has the following subcommands:
            - %s: Plays paper against the bot.
            - %s: Plays rock against the bot.
            - %s: Plays scissors against the bot.
            - %s: Starts a game of rock paper scissors between you and the specified user. Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot. Has the following option:
              - %s: The user to play against.""",
            monospace("/" + baseLiteral + " " + paper),
            monospace("/" + baseLiteral + " " + rock),
            monospace("/" + baseLiteral + " " + scissors),
            monospace("/" + baseLiteral + " " + user),
            monospace(opponent)));
    }

    private static int rockPaperScissors(CommandSource source, RockPaperScissors.Move move) {
        int random = Scissors.RANDOM.nextInt(-1, 2);
        switch(random) {
            case 0 -> source.sendSuccess("I chose " + bold(move.getName()) + "! It's a tie! Try again.", false);
            case -1 -> {
                RockPaperScissors.Move botMove = switch(move) {
                    case ROCK -> RockPaperScissors.Move.SCISSORS;
                    case PAPER -> RockPaperScissors.Move.ROCK;
                    case SCISSORS -> RockPaperScissors.Move.PAPER;
                };
                source.sendSuccess("I chose " + bold(botMove.getName()) + "! You win!" + (botMove == RockPaperScissors.Move.SCISSORS ? " " + italics("What?! How did I lose with scissors? This must be a glitch...") : ""), false);
            }
            case 1 -> {
                RockPaperScissors.Move botMove = switch(move) {
                    case ROCK -> RockPaperScissors.Move.PAPER;
                    case PAPER -> RockPaperScissors.Move.SCISSORS;
                    case SCISSORS -> RockPaperScissors.Move.ROCK;
                };
                source.sendSuccess("I chose " + bold(botMove.getName()) + "! I win!" + (botMove == RockPaperScissors.Move.SCISSORS ? " " + italics("Yay! I win with scissors again! I mean, that was expected.") : ""), false);
            }
        }
        return random;
    }

    private static int startRockPaperScissorsGame(CommandSource source, User user) throws CommandSyntaxException {
        if(user.getIdLong() == Scissors.botIdLong()) throw NO_SCISSORS.create(source);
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
        source.sendSuccess("Starting a game of rock paper scissors with " + user.getAsMention(), true);
        new RockPaperScissors(source.user(), user, source.channel());
        return 1;
    }
}