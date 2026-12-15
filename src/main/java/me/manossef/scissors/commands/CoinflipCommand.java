package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import me.manossef.scissors.Emojis;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.List;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class CoinflipCommand {
    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "coinflip";
        String nofunnybusiness = "nofunnybusiness";
        dispatcher.register(Commands.literal(baseLiteral)
            .executes(context -> flipCoin(context.getSource()))
            .then(Commands.literal(nofunnybusiness)
                .executes(context -> flipCoinNoFunnyBusiness(context.getSource()))
            )
            .then(Commands.literal("edge")
                .requires(Commands.devRestricted())
                .executes(context -> rollEdge(context.getSource()))
            )
        );
        String description = "Flips a coin.";
        slashCommands.add(slash(baseLiteral, description).addOption(OptionType.BOOLEAN, nofunnybusiness, "Whether the coin should be flipped with no funny business."));
        Commands.registerSlashCommand(baseLiteral, source -> {
            Boolean serious = source.event().getOption(nofunnybusiness, OptionMapping::getAsBoolean);
            if(serious == null || !serious) flipCoin(source);
            else flipCoinNoFunnyBusiness(source);
        });
        HelpCommand.addLine(baseLiteral, s -> description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Flips a coin and returns either %s or %s.
                
                Here are all available syntaxes for this command:
                - %s: Flips a coin.
                - %s: Flips a coin with no funny business.""",
                bold("heads"),
                bold("tails"),
                Commands.format(baseLiteral, channel),
                Commands.format(baseLiteral + " nofunnybusiness", channel));
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Flips a coin and returns either %s or %s.
            
            The command has the following option:
            - %s: Controls whether the coin should be flipped with no funny business. Can be true or false, and defaults to false.""",
            bold("heads"),
            bold("tails"),
            monospace(nofunnybusiness)));
    }

    private static int flipCoin(CommandSource source) {
        int random = Scissors.RANDOM.nextInt(12000);
        if(random < 5999) source.sendSuccess("You rolled " + bold("heads"), false);
        else if(random < 11998) source.sendSuccess("You rolled " + bold("tails"), false);
        else sendEdgeSuccess(source);
        return random;
    }

    private static int flipCoinNoFunnyBusiness(CommandSource source) {
        boolean random = Scissors.RANDOM.nextBoolean();
        if(random) source.sendSuccess("You rolled " + bold("heads"), false);
        else source.sendSuccess("You rolled " + bold("tails"), false);
        return random ? 1 : 0;
    }

    private static int rollEdge(CommandSource source) {
        int random = 11998 + Scissors.RANDOM.nextInt(2);
        sendEdgeSuccess(source);
        return random;
    }

    private static void sendEdgeSuccess(CommandSource source) {
        source.sendSuccess(bold("The coin landed on the edge!") + " " + Emojis.COIN.getFormatted() + Emojis.FOUR_LEAF_CLOVER.getFormatted(), false);
    }
}