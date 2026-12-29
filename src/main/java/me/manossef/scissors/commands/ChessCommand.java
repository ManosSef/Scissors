package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.arguments.UserArgumentType;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.games.Chess;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.List;
import java.util.Objects;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class ChessCommand {
    private static final SimpleCommandExceptionType SAME_USER = new SimpleCommandExceptionType(new LiteralMessage("You cannot play chess with yourself"));
    private static final SimpleCommandExceptionType NO_BOTS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play chess with bots"));
    private static final SimpleCommandExceptionType NO_DMS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play chess in DMs, since I don't know how to play"));
    private static final SimpleCommandExceptionType NO_OUTSIDE_USERS = new SimpleCommandExceptionType(new LiteralMessage("You cannot play chess with users outside the server"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "chess";
        String opponent = "opponent";
        dispatcher.register(Commands.literal(baseLiteral)
            .then(Commands.argument(opponent, UserArgumentType.user())
                .executes(context -> startChessGame(context.getSource(), context.getArgument(opponent, User.class)))
            )
        );
        String description = "Starts a chess game between you and another user.";
        slashCommands.add(slash(baseLiteral, description).addOption(OptionType.USER, opponent, "The user to play against.", true));
        Commands.registerSlashCommand(baseLiteral, source -> startChessGame(source, Objects.requireNonNull(source.event().getOption(opponent, OptionMapping::getAsUser))));
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Starts a game of chess between you and the specified user.
                
                Syntax: %s
                
                Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot.
                
                For the %s argument, you can use a user ID or a mention (ping) of the user in question.""",
                Commands.format(baseLiteral + " <opponent>", channel),
                monospace("<opponent>"));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Starts a game of chess between you and the specified user.
            
            The command has the following option:
            - %s: The user to play against.
            
            Fails if the specified user does not exist in the server, is the same as the user running the command, or is a bot.""",
            monospace(opponent)));
    }

    private static int startChessGame(CommandSource source, User user) throws CommandSyntaxException {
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
        source.sendSuccess("Starting a chess game with " + user.getAsMention(), true);
        if(Scissors.RANDOM.nextBoolean()) new Chess(source.user(), user, source.channel());
        else new Chess(user, source.user(), source.channel());
        return 1;
    }
}