package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Messages;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.puzzles.Hangman;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.util.List;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class HangmanCommand {
    private static final SimpleCommandExceptionType CANNOT_START = new SimpleCommandExceptionType(new LiteralMessage("Cannot start hangman games in this session. Please yell at " + Messages.MY_MENTION + " to restart me"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "hangman";
        String normal = "normal";
        String hard = "hard";
        String impossible = "impossible";
        dispatcher.register(Commands.literal(baseLiteral)
            .executes(context -> startHangman(context.getSource(), Hangman.Difficulty.NORMAL))
            .then(Commands.literal(normal)
                .executes(context -> startHangman(context.getSource(), Hangman.Difficulty.NORMAL))
            )
            .then(Commands.literal(hard)
                .executes(context -> startHangman(context.getSource(), Hangman.Difficulty.HARD))
            )
            .then(Commands.literal(impossible)
                .executes(context -> startHangman(context.getSource(), Hangman.Difficulty.IMPOSSIBLE))
            )
        );
        String description = "Starts a game of hangman.";
        slashCommands.add(slash(baseLiteral, description).addSubcommands(new SubcommandData(normal, description), new SubcommandData(hard, description), new SubcommandData(impossible, description)));
        Commands.registerSlashCommand(baseLiteral + " " + normal, source -> startHangman(source, Hangman.Difficulty.NORMAL));
        Commands.registerSlashCommand(baseLiteral + " " + hard, source -> startHangman(source, Hangman.Difficulty.HARD));
        Commands.registerSlashCommand(baseLiteral + " " + impossible, source -> startHangman(source, Hangman.Difficulty.IMPOSSIBLE));
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Starts a game of hangman. A message that will keep track of your progress is posted after this command is run. Replying to that message with a letter or a word will guess that letter or word, causing the bot to edit the message \
                to reveal any appearances of the guessed letter or whether the guessed word is correct.
                
                Here are all available syntaxes for this command:
                - %s: Starts a game of hangman where you lose if you make 6 mistakes.
                - %s: Starts a game of hangman where you lose if you make 3 mistakes.
                - %s: Starts a game of hangman where you lose if you make 1 mistake.""",
                Commands.format(baseLiteral, channel) + " / " + Commands.format(baseLiteral + " " + normal, channel),
                Commands.format(baseLiteral + " " + hard, channel),
                Commands.format(baseLiteral + " " + impossible, channel));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Starts a game of hangman. A message that will keep track of your progress is posted after this command is run. Replying to that message with a letter or a word will guess that letter or word, causing the bot to edit the message \
            to reveal any appearances of the guessed letter or whether the guessed word is correct.
            
            The command has the following subcommands:
            - %s: Starts a game of hangman where you lose if you make 6 mistakes.
            - %s: Starts a game of hangman where you lose if you make 3 mistakes.
            - %s: Starts a game of hangman where you lose if you make 1 mistake.""",
            monospace("/" + baseLiteral + " " + normal),
            monospace("/" + baseLiteral + " " + hard),
            monospace("/" + baseLiteral + " " + impossible)));
    }

    private static int startHangman(CommandSource source, Hangman.Difficulty difficulty) throws CommandSyntaxException {
        if(Hangman.canStart()) {
            source.sendSuccess("Starting a game of hangman of " + difficulty.toString().toLowerCase() + " difficulty", true);
            new Hangman(source.channel(), difficulty);
            return 1;
        }
        throw CANNOT_START.create();
    }
}