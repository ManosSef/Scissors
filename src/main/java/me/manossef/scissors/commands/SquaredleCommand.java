package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.squaredle.PuzzleData;
import me.manossef.scissors.squaredle.PuzzleUtil;
import me.manossef.scissors.squaredle.TodayConfig;
import me.manossef.scissors.squaredle.TodayConfigReader;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class SquaredleCommand {
    private static final SimpleCommandExceptionType CONFIG_NOT_FOUND = new SimpleCommandExceptionType(new LiteralMessage("Failed to get the daily Squaredle puzzle configuration"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "squaredle";
        String daily = "daily";
        String xp = "xp";
        dispatcher.register(Commands.literal(baseLiteral)
            .executes(context -> sendDailySquaredle(context.getSource(), false))
            .then(Commands.literal(daily)
                .executes(context -> sendDailySquaredle(context.getSource(), false))
            )
            .then(Commands.literal(xp)
                .executes(context -> sendDailySquaredle(context.getSource(), true))
            )
        );
        String description = "Displays information about today's Squaredle puzzle.";
        slashCommands.add(slash(baseLiteral, description).addSubcommands(
            new SubcommandData(daily, "Displays information about today's Squaredle puzzle."),
            new SubcommandData(xp, "Displays information about today's Squaredle Express puzzle.")
        ));
        Commands.registerSlashCommand(baseLiteral + " " + daily, source -> sendDailySquaredle(source, false));
        Commands.registerSlashCommand(baseLiteral + " " + xp, source -> sendDailySquaredle(source, true));
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Provides information about today's Squaredle (https://squaredle.app/) puzzle. Displays the grid with emoji, and reports the word count (including the number of words of each length), the bonus word count, a hint for the \
                Bonus Word of the Day (the same as in-game), the difficulty, and the author.
                
                Here are the available syntaxes for this command:
                - %s: Provides information about today's Squaredle puzzle.
                - %s: Provides information about today's Squaredle Express puzzle.""",
                Commands.format(baseLiteral, channel) + " / " + Commands.format(baseLiteral + " " + daily, channel),
                Commands.format(baseLiteral + " " + xp, channel));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Provides information about today's Squaredle (https://squaredle.app/) puzzle. Displays the grid with emoji, and reports the word count (including the number of words of each length), the bonus word count, a hint for the \
            Bonus Word of the Day (the same as in-game), the difficulty, and the author.
        
            This command has the following subcommands:
            - %s: Provides information about today's Squaredle puzzle.
            - %s: Provides information about today's Squaredle Express puzzle.""",
            monospace("/" + baseLiteral + " " + daily),
            monospace("/" + baseLiteral + " " + xp)));
    }

    private static int sendDailySquaredle(CommandSource source, boolean xp) throws CommandSyntaxException {
        try {
            TodayConfig todayConfig = TodayConfigReader.readTodayPuzzleConfig();
            if(todayConfig == null) throw CONFIG_NOT_FOUND.create();
            String date = todayConfig.currentDate();
            PuzzleData puzzle = todayConfig.puzzles().get(date + (xp ? "-xp" : ""));
            String shownDate = LocalDate.parse(date.replace("/", "-")).minusDays(1).toString();
            source.sendSuccess(bold("Daily " + (xp ? "xp " : "") + shownDate) + "\n" + PuzzleUtil.getMessageText(puzzle), false);
            return 1;
        } catch(UncheckedIOException e) {
            throw Commands.IO_EXCEPTION.create();
        }
    }
}