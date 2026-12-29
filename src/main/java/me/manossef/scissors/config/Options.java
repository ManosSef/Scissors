package me.manossef.scissors.config;

import me.manossef.scissors.commands.InfoCommand;
import me.manossef.scissors.listeners.responses.GPPCTHandling;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static net.dv8tion.jda.api.utils.MarkdownUtil.monospace;

public class Options {
    private static final Map<String, Option<?>> OPTIONS = new LinkedHashMap<>();
    public static final Option<Boolean> GPPCT_RESPONSES = register(
        Option.bool("gppctResponses", true),
        "Whether counting responses are posted. The value is either %s or %s.".formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Integer> GPPCT_RESPONSE_CHANCE = register(
        Option.integer("gppctResponseChance", 10, 0, 100),
        "The chance (from 0 to 100) that a response to each new message with only a number is posted."
    );
    public static final Option<Boolean> PING_RESPONSES = register(
        Option.bool("pingResponses", true),
        "Whether responses to messages mentioning the bot are posted. The value is either %s or %s.".formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Boolean> SCISSORS_RESPONSES = register(
        Option.bool("scissorsResponses", true),
        "Whether responses to mentions of scissors are posted. The value is either %s or %s.".formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Integer> SCISSORS_RESPONSE_CHANCE = register(
        Option.integer("scissorsResponseChance", 20, 0, 100),
        "The chance (from 0 to 100) that a response to each new message with a mention of scissors is posted."
    );
    public static final Option<Boolean> REACT_TO_PAPER = register(
        Option.bool("reactToPaper", true),
        "Whether the bot reacts to mentions of paper with the scissors emoji. The value is either %s or %s.".formatted(monospace("true"), monospace("false"))
    );
    public static final Option<GPPCTHandling> GPPCT_HANDLING = register(
        Option.enumOp("gppctHandling", GPPCTHandling.class, GPPCTHandling.NUMBER), """
                The kinds of numbers counting responses are posted to. The value can be %s to reply to all numbers, %s to only reply to integers, %s to only reply to non-negative integers, \
                or %s to only reply to messages with only digits (including leading zeroes).""".formatted(Arrays.stream(GPPCTHandling.values()).map(v -> monospace(v.toString())).toArray())
    );
    public static final Option<String> COMMAND_PREFIX = register(
        Option.string("commandPrefix", 10, "8<"),
        "The prefix that command messages must start with."
    );
    public static final Option<Integer> PING_RESPONSE_CHANCE = register(
        Option.integer("pingResponseChance", 100, 0, 100),
        "The chance (from 0 to 100) that a response to each new message mentioning the bot is posted."
    );
    public static final Option<Boolean> REACT_TO_ROCK = register(
        Option.bool("reactToRock", true),
        "Whether the bot reacts to mentions of rocks with an emoji. The value is either %s or %s.".formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Boolean> RESEND_PUZZLE_MESSAGES = register(
        Option.bool("resendPuzzleMessages", false),
        "Whether hangman and Wordle messages are sent anew after every guess, so that they're not lost if the chat is flooded with messages. The value is either %s or %s."
            .formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Boolean> REPLY_TO_FAILED_COMMANDS = register(
        Option.bool("replyToFailedCommands", true),
        "Whether the bot should reply to failing chat commands with the reason they failed. It is only recommended that you turn this off on channels where you know no confusing commands will be run. The value is either %s or %s."
            .formatted(monospace("true"), monospace("false"))
    );
    public static final Option<Boolean> RESEND_GAME_MESSAGES = register(
        Option.bool("resendGameMessages", false),
        "Whether chess messages are sent anew after every move and button interaction, so that they're not lost if the chat is flooded with messages. The value is either %s or %s."
            .formatted(monospace("true"), monospace("false"))
    );

    private static final Map<String, Option<?>> LEGACY_OPTIONS = new HashMap<>();
    private static final Option<Boolean> GPPCT_ON_INTEGERS_ONLY = registerLegacy(Option.bool("gppctOnIntegersOnly", false));

    public static Option<?>[] values() {
        return OPTIONS.values().toArray(new Option[0]);
    }

    public static Option<?> valueOf(String name) {
        return OPTIONS.get(name);
    }

    static Option<?> getByName(String name) {
        Option<?> option = OPTIONS.get(name);
        if(option == null) {
            option = LEGACY_OPTIONS.get(name);
            if(option == null) throw new IllegalArgumentException("Unknown option: " + name);
            return option;
        }
        return option;
    }

    static OptionValue<?> upgradeIfLegacy(OptionValue<?> value) {
        if(!isLegacy(value.option().getName())) return value;
        if(value.option().equals(GPPCT_ON_INTEGERS_ONLY)) {
            OptionValue<Boolean> cast = GPPCT_ON_INTEGERS_ONLY.castValue(value.value());
            if(cast.value()) return new OptionValue<>(GPPCT_HANDLING, GPPCTHandling.NON_NEGATIVE_INTEGER);
            else return new OptionValue<>(GPPCT_HANDLING, GPPCTHandling.NUMBER);
        }
        throw new IllegalStateException("No upgrader has been specified for value " + value);
    }

    private static <T> Option<T> register(Option<T> option, String description) {
        OPTIONS.put(option.getName(), option);
        InfoCommand.addOption(option, description);
        return option;
    }

    private static <T> Option<T> registerLegacy(Option<T> option) {
        LEGACY_OPTIONS.put(option.getName(), option);
        return option;
    }

    private static boolean isLegacy(String name) {
        if(LEGACY_OPTIONS.containsKey(name)) return true;
        if(OPTIONS.containsKey(name)) return false;
        throw new IllegalArgumentException("Unknown option: " + name);
    }
}