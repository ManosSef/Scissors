package me.manossef.scissors.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.commands.core.CommandSource;
import me.manossef.scissors.commands.core.Commands;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;

import java.util.List;
import java.util.Objects;

import static net.dv8tion.jda.api.interactions.commands.build.Commands.slash;
import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;
import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class RollCommand {
    private static final SimpleCommandExceptionType MAX_LESS_THAN_1 = new SimpleCommandExceptionType(new LiteralMessage("The maximum value cannot be less than 1"));
    private static final SimpleCommandExceptionType MAX_LESS_THAN_MIN = new SimpleCommandExceptionType(new LiteralMessage("The maximum value cannot be less than the minimum value"));
    private static final SimpleCommandExceptionType MAX_FLOAT_LESS_THAN_0 = new SimpleCommandExceptionType(new LiteralMessage("The maximum value must be greater than 0"));
    private static final SimpleCommandExceptionType MAX_FLOAT_LESS_THAN_MIN = new SimpleCommandExceptionType(new LiteralMessage("The maximum value must be greater than the minimum value"));

    public static void register(CommandDispatcher<CommandSource> dispatcher, List<SlashCommandData> slashCommands) {
        String baseLiteral = "roll";
        String number = "number";
        String longLiteral = "long";
        String doubleLiteral = "double";
        String maxLiteral = "max";
        String minLiteral = "min";
        dispatcher.register(Commands.literal(baseLiteral)
            .then(Commands.argument(maxLiteral, IntegerArgumentType.integer())
                .executes(context -> roll(context.getSource(), context.getArgument(maxLiteral, Integer.class)))
            )
            .then(Commands.argument(minLiteral, IntegerArgumentType.integer())
                .then(Commands.argument(maxLiteral, IntegerArgumentType.integer())
                    .executes(context -> roll(context.getSource(), context.getArgument(minLiteral, Integer.class), context.getArgument(maxLiteral, Integer.class)))
                )
            )
            .then(Commands.argument("maxFloat", FloatArgumentType.floatArg())
                .executes(context -> roll(context.getSource(), context.getArgument("maxFloat", Float.class)))
            )
            .then(Commands.argument("minFloat", FloatArgumentType.floatArg())
                .then(Commands.argument("maxFloat", FloatArgumentType.floatArg())
                    .executes(context -> roll(context.getSource(), context.getArgument("minFloat", Float.class), context.getArgument("maxFloat", Float.class)))
                )
            )
            .then(Commands.literal(number)
                .then(Commands.argument(maxLiteral, IntegerArgumentType.integer())
                    .executes(context -> roll(context.getSource(), context.getArgument(maxLiteral, Integer.class)))
                )
                .then(Commands.argument(minLiteral, IntegerArgumentType.integer())
                    .then(Commands.argument(maxLiteral, IntegerArgumentType.integer())
                        .executes(context -> roll(context.getSource(), context.getArgument(minLiteral, Integer.class), context.getArgument(maxLiteral, Integer.class)))
                    )
                )
                .then(Commands.argument("maxFloat", FloatArgumentType.floatArg())
                    .executes(context -> roll(context.getSource(), context.getArgument("maxFloat", Float.class)))
                )
                .then(Commands.argument("minFloat", FloatArgumentType.floatArg())
                    .then(Commands.argument("maxFloat", FloatArgumentType.floatArg())
                        .executes(context -> roll(context.getSource(), context.getArgument("minFloat", Float.class), context.getArgument("maxFloat", Float.class)))
                    )
                )
            )
            .then(Commands.literal(longLiteral)
                .then(Commands.argument("maxLong", LongArgumentType.longArg())
                    .executes(context -> roll(context.getSource(), context.getArgument("maxLong", Long.class)))
                )
                .then(Commands.argument("minLong", LongArgumentType.longArg())
                    .then(Commands.argument("maxLong", LongArgumentType.longArg())
                        .executes(context -> roll(context.getSource(), context.getArgument("minLong", Long.class), context.getArgument("maxLong", Long.class)))
                    )
                )
            )
            .then(Commands.literal(doubleLiteral)
                .then(Commands.argument("maxDouble", DoubleArgumentType.doubleArg())
                    .executes(context -> roll(context.getSource(), context.getArgument("maxDouble", Double.class)))
                )
                .then(Commands.argument("minDouble", DoubleArgumentType.doubleArg())
                    .then(Commands.argument("maxDouble", DoubleArgumentType.doubleArg())
                        .executes(context -> roll(context.getSource(), context.getArgument("minDouble", Double.class), context.getArgument("maxDouble", Double.class)))
                    )
                )
            )
        );
        String description = "Rolls a random number from a range.";
        slashCommands.add(slash(baseLiteral, description)
            .addSubcommands(
                new SubcommandData(number, description)
                    .addOption(OptionType.NUMBER, maxLiteral, "The maximum value.", true)
                    .addOption(OptionType.NUMBER, minLiteral, "The minimum value."),
                new SubcommandData(longLiteral, description)
                    .addOption(OptionType.INTEGER, maxLiteral, "The maximum value.", true)
                    .addOption(OptionType.INTEGER, minLiteral, "The minimum value."),
                new SubcommandData(doubleLiteral, description)
                    .addOption(OptionType.NUMBER, maxLiteral, "The maximum value.", true)
                    .addOption(OptionType.NUMBER, minLiteral, "The minimum value.")
            ));
        Commands.registerSlashCommand(baseLiteral + " " + number, source -> {
            double max = Objects.requireNonNull(source.event().getOption(maxLiteral, OptionMapping::getAsDouble));
            Double min = source.event().getOption(minLiteral, OptionMapping::getAsDouble);
            if(min == null) {
                if(max == (int) max) roll(source, (int) max);
                else roll(source, (float) max);
            } else {
                if(min == min.intValue() && max == (int) max) roll(source, min.intValue(), (int) max);
                else roll(source, min.floatValue(), (float) max);
            }
        });
        Commands.registerSlashCommand(baseLiteral + " " + longLiteral, source -> {
            long max = Objects.requireNonNull(source.event().getOption(maxLiteral, OptionMapping::getAsLong));
            Long min = source.event().getOption(minLiteral, OptionMapping::getAsLong);
            if(min == null) roll(source, max);
            else roll(source, min, max);
        });
        Commands.registerSlashCommand(baseLiteral + " " + doubleLiteral, source -> {
            double max = Objects.requireNonNull(source.event().getOption(maxLiteral, OptionMapping::getAsDouble));
            Double min = source.event().getOption(minLiteral, OptionMapping::getAsDouble);
            if(min == null) roll(source, max);
            else roll(source, min, max);
        });
        HelpCommand.addLine(baseLiteral, description);
        HelpCommand.addLiteral(baseLiteral, source -> {
            Channel channel = source.channel();
            return String.format("""
                Rolls a random number from a specific range.
                
                Here are the available syntaxes for this command:
                - %3$s: If %2$s is an integer (from 1 to %9$s), rolls an integer from 1 to %2$s (inclusive). Otherwise, rolls a decimal number from 0 to %2$s with at most 9 decimal digits.
                - %4$s: Rolls a number from %1$s to %2$s. If both %1$s and %2$s are integers (from %10$s to %9$s), only rolls integers. Otherwise, rolls any decimal number in the range with at most 9 decimal digits.
                - %7$s: Rolls an integer from 1 to %2$s (inclusive). %2$s must be at most %11$s.
                - %8$s: Rolls an integer from %1$s to %2$s. %1$s and %2$s must be between %12$s and %11$s (inclusive).
                - %5$s: Rolls a decimal number from 0 to %2$s with at most 17 decimal digits.
                - %6$s: Rolls a decimal number from %1$s to %2$s with at most 17 decimal digits.""",
                monospace("<min>"),
                monospace("<max>"),
                Commands.format(baseLiteral + " <max>", channel) + " / " + Commands.format(baseLiteral + " " + number + " <max>", channel),
                Commands.format(baseLiteral + " <min> <max>", channel) + " / " + Commands.format(baseLiteral + " " + number + " <min> <max>", channel),
                Commands.format(baseLiteral + " double <max>", channel),
                Commands.format(baseLiteral + " double <min> <max>", channel),
                Commands.format(baseLiteral + " long <max>", channel),
                Commands.format(baseLiteral + " long <min> <max>", channel),
                Integer.MAX_VALUE,
                Integer.MIN_VALUE,
                Long.MAX_VALUE,
                Long.MIN_VALUE);
        });
        HelpCommand.addSlash(baseLiteral, source -> String.format("""
            Rolls a random number from a specific range.
            
            All subcommands have the following options:
            - %1$s: The minimum value. Has a default value if not specified.
            - %2$s: The maximum value. This option must always be specified.
            
            This command has the following subcommands:
            - %3$s: Rolls a number from %1$s to %2$s. If both %1$s and %2$s are integers (from %6$s to %7$s), only rolls integers. Otherwise, rolls any decimal number in the range with at most 9 decimal digits. The default value of \
            %1$s for this subcommand is 1 if %2$s is an integer and 0 otherwise.
            - %4$s: Rolls an integer from %1$s to %2$s. %1$s and %2$s must be between %8$s and %9$s (inclusive). The default value of %1$s for this subcommand is 1.
            - %5$s: Rolls a decimal number from %1$s to %2$s with at most 17 decimal digits. The default value of %1$s for this subcommand is 0.""",
            monospace(minLiteral),
            monospace(maxLiteral),
            monospace("/" + baseLiteral + " " + number),
            monospace("/" + baseLiteral + " " + longLiteral),
            monospace("/" + baseLiteral + " " + doubleLiteral),
            Integer.MIN_VALUE,
            Integer.MAX_VALUE,
            Long.MIN_VALUE,
            Long.MAX_VALUE));
    }

    private static int roll(CommandSource source, int max) throws CommandSyntaxException {
        if(max < 1) throw MAX_LESS_THAN_1.create();
        return roll(source, 1, max);
    }

    private static int roll(CommandSource source, int min, int max) throws CommandSyntaxException {
        if(max < min) throw MAX_LESS_THAN_MIN.create();
        int random = Scissors.RANDOM.nextInt(min, max + 1);
        source.sendSuccess("You rolled " + bold(String.valueOf(random)), false);
        return random;
    }

    private static int roll(CommandSource source, long max) throws CommandSyntaxException {
        if(max < 1) throw MAX_LESS_THAN_1.create();
        return roll(source, 1, max);
    }

    private static int roll(CommandSource source, long min, long max) throws CommandSyntaxException {
        if(max < min) throw MAX_LESS_THAN_MIN.create();
        long random = Scissors.RANDOM.nextLong(min, max + 1);
        source.sendSuccess("You rolled " + bold(String.valueOf(random)), false);
        return (int) random;
    }

    private static int roll(CommandSource source, float max) throws CommandSyntaxException {
        if(max <= 0) throw MAX_FLOAT_LESS_THAN_0.create();
        return roll(source, 0, max);
    }

    private static int roll(CommandSource source, float min, float max) throws CommandSyntaxException {
        if(max <= min) throw MAX_FLOAT_LESS_THAN_MIN.create();
        float random = Scissors.RANDOM.nextFloat(min, max);
        source.sendSuccess("You rolled " + bold(String.valueOf(random)), false);
        return (int) random;
    }

    private static int roll(CommandSource source, double max) throws CommandSyntaxException {
        if(max <= 0) throw MAX_FLOAT_LESS_THAN_0.create();
        return roll(source, 0, max);
    }

    private static int roll(CommandSource source, double min, double max) throws CommandSyntaxException {
        if(max <= min) throw MAX_FLOAT_LESS_THAN_MIN.create();
        double random = Scissors.RANDOM.nextDouble(min, max);
        source.sendSuccess("You rolled " + bold(String.valueOf(random)), false);
        return (int) random;
    }
}