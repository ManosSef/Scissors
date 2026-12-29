package me.manossef.scissors.games;

import me.manossef.scissors.Emojis;
import me.manossef.scissors.InteractionIds;
import me.manossef.scissors.Scissors;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;

import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;

public class RockPaperScissors extends Game {
    private static final MessageTopLevelComponent BUTTONS = ActionRow.of(
        Button.success(InteractionIds.RPS_ROCK, Emojis.ROCK.getFormatted() + " Rock"), Button.success(InteractionIds.RPS_PAPER, Emojis.ROLL_OF_PAPER.getFormatted() + " Paper"), Button.success(InteractionIds.RPS_SCISSORS, Emojis.SCISSORS.getFormatted() + " Scissors")
    );

    private Message message;
    private Move player1Move;
    private Move player2Move;

    public RockPaperScissors(User player1, User player2, MessageChannel channel) {
        super(player1, player2, channel);
        Scissors.DISCORD_API.addEventListener(this);
        this.start();
    }

    public void start() {
        this.message = this.getChannel().sendMessageComponents(
            Container.of(TextDisplay.of(
                "### Rock paper scissors\n" + this.getPlayer1().getAsMention() + " vs. " + this.getPlayer2().getAsMention() + "\nChoose your move:"
            )).withAccentColor(0xDE6868),
            BUTTONS
        ).useComponentsV2().setAllowedMentions(Collections.emptyList()).complete();
    }

    public void end() {
        Scissors.DISCORD_API.removeEventListener(this);
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if(this.message == null) return;
        Message message = event.getMessage();
        if(this.message.getIdLong() != message.getIdLong()) return;
        event.getInteraction().deferEdit().queue();
        this.makeMove(event.getInteraction().getMember(), switch(event.getCustomId()) {
            case InteractionIds.RPS_ROCK -> Move.ROCK;
            case InteractionIds.RPS_PAPER -> Move.PAPER;
            case InteractionIds.RPS_SCISSORS -> Move.SCISSORS;
            default -> null;
        });
    }

    private void makeMove(Member member, Move move) {
        if(move == null) return;
        if(member.getIdLong() == this.getPlayer1().getIdLong()) {
            if(this.player1Move != null) return;
            this.player1Move = move;
        } else if(member.getIdLong() == this.getPlayer2().getIdLong()) {
            if(this.player2Move != null) return;
            this.player2Move = move;
        } else return;
        this.update();
    }

    private void update() {
        StringBuilder description = new StringBuilder();
        Status status = this.getStatus();
        if(status == Status.ONGOING) {
            if(player1Move != null)
                description.append(bold(this.getPlayer1().getAsMention() + " has chosen their move!")).append("\n");
            if(player2Move != null)
                description.append(bold(this.getPlayer2().getAsMention() + " has chosen their move!")).append("\n");
            description.append("Choose your move:");
        } else {
            StringBuilder result = new StringBuilder();
            result.append(this.getPlayer1().getAsMention()).append(" has chosen ").append(this.player1Move.getName()).append(" and ").append(this.getPlayer2().getAsMention()).append(" has chosen ").append(this.player2Move.getName()).append("!\n");
            switch(status) {
                case PLAYER_1_WON -> result.append(this.getPlayer1().getAsMention()).append(" won!");
                case PLAYER_2_WON -> result.append(this.getPlayer2().getAsMention()).append(" won!");
                case DRAW -> result.append("It's a tie!");
            }
            description.append(bold(result.toString()));
            this.end();
        }
        this.message.editMessageComponents(
            Container.of(TextDisplay.of(
                "### Rock paper scissors\n" + this.getPlayer1().getAsMention() + " vs. " + this.getPlayer2().getAsMention() + "\n" + description
            )).withAccentColor(0xDE6868),
            BUTTONS
        ).useComponentsV2().setAllowedMentions(Collections.emptyList()).queue();
    }

    private Status getStatus() {
        if(player1Move == null || player2Move == null) return Status.ONGOING;
        if(player1Move == player2Move) return Status.DRAW;
        if((player1Move == Move.ROCK && player2Move == Move.SCISSORS)
            || (player1Move == Move.SCISSORS && player2Move == Move.PAPER)
            || (player1Move == Move.PAPER && player2Move == Move.ROCK)) return Status.PLAYER_1_WON;
        return Status.PLAYER_2_WON;
    }

    public enum Move {
        ROCK("rock"),
        PAPER("paper"),
        SCISSORS("scissors");

        private final String name;

        Move(String name) {
            this.name = name;
        }

        public String getName() {
            return this.name;
        }
    }
}