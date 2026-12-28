package me.manossef.scissors.commands.debug;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import me.manossef.scissors.games.Game;
import me.manossef.scissors.puzzles.Puzzle;

public class StopAllGamesCommand {
    private static final SimpleCommandExceptionType NO_RUNNING_GAMES = new SimpleCommandExceptionType(new LiteralMessage("No running games"));

    public static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("stopallgames")
            .requires(Commands.devRestricted())
            .executes(context -> stopAllGames(context.getSource()))
        );
    }

    private static int stopAllGames(CommandSource source) throws CommandSyntaxException {
        int stopped = 0;
        for(Object listener : Scissors.DISCORD_API.getRegisteredListeners()) {
            if(listener instanceof Game game) {
                game.end();
                stopped++;
            } else if(listener instanceof Puzzle puzzle) {
                puzzle.end();
                stopped++;
            }
        }
        if(stopped == 0) throw NO_RUNNING_GAMES.create();
        source.sendSuccess("Stopped all running games", true);
        return stopped;
    }
}