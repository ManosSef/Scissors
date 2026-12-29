package me.manossef.scissors.games;

import com.github.bhlangonijr.chesslib.*;
import com.github.bhlangonijr.chesslib.move.Move;
import com.github.bhlangonijr.chesslib.move.MoveConversionException;
import me.manossef.commoncode.MyArrays;
import me.manossef.scissors.Emojis;
import me.manossef.scissors.InteractionIds;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.config.Options;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.exceptions.InsufficientPermissionException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;

public class Chess extends Game {
    private Message message;
    private final Board board;
    private boolean player1Resigned = false;
    private boolean player2Resigned = false;
    private boolean player1OfferedDraw = false;
    private boolean player2OfferedDraw = false;
    private boolean agreed = false;
    private boolean claimed = false;

    public Chess(User player1, User player2, MessageChannel channel) {
        super(player1, player2, channel);
        this.board = new Board();
        Scissors.DISCORD_API.addEventListener(this);
        this.start();
    }

    @Override
    public void start() {
        this.message = this.getChannel().sendMessageComponents(
            Container.of(TextDisplay.of(
                "### Chess\n" + bold("White: ") + this.getPlayer1().getAsMention() + "\n" + bold("Black: ") + this.getPlayer2().getAsMention() + "\n" + this.getBoardText()
            )).withAccentColor(0xB88762),
            this.getActionRow()
        ).useComponentsV2().setAllowedMentions(Collections.emptyList()).complete();
    }

    @Override
    public void end() {
        Scissors.DISCORD_API.removeEventListener(this);
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        Message message = event.getMessage();
        Message referencedMessage = message.getReferencedMessage();
        if(referencedMessage == null) return;
        if(referencedMessage.getIdLong() != this.message.getIdLong()) return;
        if(message.getAuthor().isBot() || message.getAuthor().isSystem()) return;
        this.move(message);
        if(this.isFinished()) this.end();
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if(this.message == null) return;
        Message message = event.getMessage();
        if(this.message.getIdLong() != message.getIdLong()) return;
        event.getInteraction().deferEdit().queue();
        User user = event.getUser();
        long userId = user.getIdLong();
        switch(event.getCustomId()) {
            case InteractionIds.CHESS_RESIGN -> {
                if(userId == this.getPlayer1().getIdLong()) this.player1Resigned = true;
                else if(userId == this.getPlayer2().getIdLong()) this.player2Resigned = true;
            }
            case InteractionIds.CHESS_DRAW_OFFER -> {
                if(userId == this.getPlayer1().getIdLong()) this.player1OfferedDraw = true;
                else if(userId == this.getPlayer2().getIdLong()) this.player2OfferedDraw = true;
            }
            case InteractionIds.CHESS_DRAW_ACCEPT -> {
                if(this.player1OfferedDraw && userId == this.getPlayer2().getIdLong()) this.agreed = true;
                else if(this.player2OfferedDraw && userId == this.getPlayer1().getIdLong()) this.agreed = true;
            }
            case InteractionIds.CHESS_DRAW_DECLINE -> this.declineDrawOffer(user);
            case InteractionIds.CHESS_DRAW_CLAIM -> {
                if(this.canClaimDraw()
                    && (userId == this.getPlayer1().getIdLong() || userId == this.getPlayer2().getIdLong()))
                    this.claimed = true;
            }
        }
        this.updateMessage();
        if(this.isFinished()) this.end();
    }

    private void move(Message message) {
        User user = message.getAuthor();
        if(this.board.getSideToMove().equals(Side.WHITE)) {
            if(user.getIdLong() == this.getPlayer2().getIdLong()) {
                message.reply("It is not your turn!").queue();
                return;
            }
            if(user.getIdLong() != this.getPlayer1().getIdLong()) return;
        } else {
            if(user.getIdLong() == this.getPlayer1().getIdLong()) {
                message.reply("It is not your turn!").queue();
                return;
            }
            if(user.getIdLong() != this.getPlayer2().getIdLong()) return;
        }
        List<Move> legalMoves = this.board.legalMoves();
        try {
            if(!this.board.doMove(message.getContentRaw())) {
                message.reply("That move is illegal").queue();
                return;
            }
        } catch(MoveConversionException e) {
            message.reply("That move is invalid or not specific enough").queue();
            return;
        }
        Move move = this.board.undoMove();
        if(!legalMoves.contains(move)) {
            message.reply("That move is illegal").queue();
            return;
        }
        this.board.doMove(move);
        if(message.getType().canDelete() && message.getChannel() instanceof GuildChannel) {
            try {
                message.delete().queue();
            } catch(InsufficientPermissionException ignored) {
            }
        }
        this.declineDrawOffer(user);
        this.updateMessage();
    }

    private void updateMessage() {
        List<MessageTopLevelComponent> components = new ArrayList<>();
        components.add(Container.of(TextDisplay.of(
            "### Chess\n" + bold("White: ") + this.getPlayer1().getAsMention() + "\n" + bold("Black: ") + this.getPlayer2().getAsMention() + "\n" + this.getBoardText()
        )).withAccentColor(0xB88762));
        components.addAll(List.of(this.getActionRow()));
        MessageChannelUnion channel;
        if(Scissors.getConfiguration().getOptionForChannel(Options.RESEND_GAME_MESSAGES, (channel = this.message.getChannel())))
            this.message = channel.sendMessageComponents(components).useComponentsV2().setAllowedMentions(Collections.emptyList()).complete();
        else this.message.editMessageComponents(components).useComponentsV2().setAllowedMentions(Collections.emptyList()).queue();
    }

    private String getBoardText() {
        File[] files = Arrays.copyOf(File.values(), 8);
        Rank[] ranks = Arrays.copyOf(Rank.values(), 8);
        boolean whiteToMove = this.board.getSideToMove().equals(Side.WHITE);
        if(whiteToMove) MyArrays.reverse(ranks);
        else MyArrays.reverse(files);
        StringBuilder builder = new StringBuilder();
        for(Rank rank : ranks) {
            builder.append(Emojis.forDigit(rank.ordinal() + 1).getFormatted());
            for(File file : files) {
                Square square = Square.encode(rank, file);
                builder.append(Emojis.forChessPiece(this.board.getPiece(square), square).getFormatted());
            }
            builder.append("\n");
        }
        builder.append(Emojis.BLACK_LARGE_SQUARE.getFormatted());
        for(File file : files) builder.append(Emojis.forChessFileIndicator(file).getFormatted()).append("\u200b");
        builder.append("\n");
        if(this.board.isMated()) builder.append(bold(whiteToMove ? "Black won by checkmate!" : "White won by checkmate!"));
        else if(this.player1Resigned) builder.append(bold("Black won by resignation!"));
        else if(this.player2Resigned) builder.append(bold("White won by resignation!"));
        else if(this.board.isStaleMate()) builder.append(bold("Draw by stalemate!"));
        else if(this.board.isInsufficientMaterial()) builder.append(bold("Draw by insufficient material!"));
        else if(this.board.isRepetition(5)) builder.append(bold("Draw by fivefold repetition!"));
        else if(this.board.getHalfMoveCounter() >= 150) builder.append(bold("Draw by 75-move rule!"));
        else if(this.drawnByAgreement()) builder.append(bold("Draw by agreement!"));
        else if(this.board.isRepetition() && this.claimed) builder.append(bold("Draw by threefold repetition!"));
        else if(this.board.getHalfMoveCounter() >= 100 && this.claimed) builder.append(bold("Draw by 50-move rule!"));
        else {
            builder.append(whiteToMove ? "White to move" : "Black to move").append("\n\n");
            if(player1OfferedDraw && !this.agreed) {
                builder.append(bold(this.getPlayer1().getAsMention() + " is offering a draw!")).append("\n");
                if(this.board.getSideToMove().equals(Side.WHITE)) builder.append("Reply to this message with your move!");
                else builder.append("Click one of the buttons below or reply to this message with your move (this will decline the offer)!");
            } else if(player2OfferedDraw && !this.agreed) {
                builder.append(bold(this.getPlayer2().getAsMention() + " is offering a draw!")).append("\n");
                if(this.board.getSideToMove().equals(Side.BLACK)) builder.append("Reply to this message with your move!");
                else builder.append("Click one of the buttons below or reply to this message with your move (this will decline the offer)!");
            } else builder.append("Reply to this message with your move!");
        }
        return builder.toString();
    }

    private MessageTopLevelComponent[] getActionRow() {
        if(this.isFinished()) return new MessageTopLevelComponent[0];
        if((this.player1OfferedDraw || this.player2OfferedDraw) && !this.agreed) {
            if(this.canClaimDraw()) return new MessageTopLevelComponent[] {ActionRow.of(
                Button.primary(InteractionIds.CHESS_RESIGN, "Resign"),
                Button.primary(InteractionIds.CHESS_DRAW_CLAIM, "Claim Draw"),
                Button.success(InteractionIds.CHESS_DRAW_ACCEPT, "Accept Draw"),
                Button.danger(InteractionIds.CHESS_DRAW_DECLINE, "Decline Draw")
            )};
            else return new MessageTopLevelComponent[] {ActionRow.of(
                Button.primary(InteractionIds.CHESS_RESIGN, "Resign"),
                Button.success(InteractionIds.CHESS_DRAW_ACCEPT, "Accept Draw"),
                Button.danger(InteractionIds.CHESS_DRAW_DECLINE, "Decline Draw")
            )};
        }
        if(this.canClaimDraw()) return new MessageTopLevelComponent[] {ActionRow.of(
            Button.primary(InteractionIds.CHESS_RESIGN, "Resign"),
            Button.primary(InteractionIds.CHESS_DRAW_CLAIM, "Claim Draw"),
            Button.secondary(InteractionIds.CHESS_DRAW_OFFER, "Offer Draw")
        )};
        else return new MessageTopLevelComponent[] {ActionRow.of(
            Button.primary(InteractionIds.CHESS_RESIGN, "Resign"),
            Button.secondary(InteractionIds.CHESS_DRAW_OFFER, "Offer Draw")
        )};
    }

    private void declineDrawOffer(User user) {
        if((this.player1OfferedDraw && user.getIdLong() == this.getPlayer2().getIdLong())
            || (this.player2OfferedDraw && user.getIdLong() == this.getPlayer1().getIdLong())) {
            this.player1OfferedDraw = false;
            this.player2OfferedDraw = false;
        }
    }

    private boolean isFinished() {
        return this.board.isMated() || this.player1Resigned || this.player2Resigned || this.isDrawn();
    }

    private boolean canClaimDraw() {
        return this.board.isRepetition() || this.board.getHalfMoveCounter() >= 100;
    }

    private boolean isDrawn() {
        return this.board.isStaleMate()
            || this.board.isInsufficientMaterial()
            || this.board.isRepetition(5)
            || this.board.getHalfMoveCounter() >= 150
            || this.drawnByAgreement()
            || this.claimedDraw();
    }

    private boolean drawnByAgreement() {
        return this.agreed && (this.player1OfferedDraw || this.player2OfferedDraw);
    }

    private boolean claimedDraw() {
        return this.claimed && this.canClaimDraw();
    }
}