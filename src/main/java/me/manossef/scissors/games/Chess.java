package me.manossef.scissors.games;

import com.github.bhlangonijr.chesslib.*;
import com.github.bhlangonijr.chesslib.move.Move;
import com.github.bhlangonijr.chesslib.move.MoveConversionException;
import me.manossef.commoncode.MyArrays;
import me.manossef.scissors.Emojis;
import me.manossef.scissors.Scissors;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.exceptions.InsufficientPermissionException;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static net.dv8tion.jda.api.utils.MarkdownUtil.bold;

public class Chess extends Game {
    private Message message;
    private final Board board;

    public Chess(User player1, User player2, MessageChannel channel) {
        super(player1, player2, channel);
        this.board = new Board();
        Scissors.DISCORD_API.addEventListener(this);
        this.start();
    }

    @Override
    public void start() {
        this.message = this.getChannel().sendMessageComponents(Container.of(TextDisplay.of(
            "## Chess game\n" + bold("White: ") + this.getPlayer1().getAsMention() + "\n" + bold("Black: ") + this.getPlayer2().getAsMention() + "\n" + this.getBoardText()
        )).withAccentColor(0xB88762)).useComponentsV2().setAllowedMentions(Collections.emptyList()).complete();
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
        if(this.board.isMated() || this.board.isDraw()) this.end();
    }

    private void move(Message message) {
        if(this.board.getSideToMove().equals(Side.WHITE)) {
            if(message.getAuthor().getIdLong() == this.getPlayer2().getIdLong()) {
                message.reply("It is not your turn!").queue();
                return;
            }
            if(message.getAuthor().getIdLong() != this.getPlayer1().getIdLong()) return;
        } else {
            if(message.getAuthor().getIdLong() == this.getPlayer1().getIdLong()) {
                message.reply("It is not your turn!").queue();
                return;
            }
            if(message.getAuthor().getIdLong() != this.getPlayer2().getIdLong()) return;
        }
        List<Move> legalMoves = this.board.legalMoves();
        try {
            if(!this.board.doMove(message.getContentRaw())) {
                message.reply("That move is illegal").queue();
                return;
            }
        } catch(MoveConversionException e) {
            message.reply("I don't understand that move").queue();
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
        this.updateMessage();
    }

    private void updateMessage() {
        this.message.editMessageComponents(Container.of(TextDisplay.of(
            "## Chess game\n" + bold("White: ") + this.getPlayer1().getAsMention() + "\n" + bold("Black: ") + this.getPlayer2().getAsMention() + "\n" + this.getBoardText()
        )).withAccentColor(0xB88762)).useComponentsV2().setAllowedMentions(Collections.emptyList()).queue();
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
        else if(this.board.isStaleMate()) builder.append(bold("Draw by stalemate!"));
        else if(this.board.isInsufficientMaterial()) builder.append(bold("Draw by insufficient material!"));
        else if(this.board.getHalfMoveCounter() >= 100) builder.append(bold("Draw by 50-move rule!"));
        else if(this.board.isRepetition()) builder.append(bold("Draw by repetition!"));
        else builder.append(whiteToMove ? "White to move" : "Black to move").append("\n\nReply to this message with your move!");
        return builder.toString();
    }
}