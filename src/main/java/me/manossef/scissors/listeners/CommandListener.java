package me.manossef.scissors.listeners;

import me.manossef.scissors.InteractionIds;
import me.manossef.scissors.Scissors;
import me.manossef.scissors.commands.HelpCommand;
import me.manossef.scissors.commands.InfoCommand;
import me.manossef.scissors.commands.core.ChatCommandSource;
import me.manossef.scissors.commands.core.Commands;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

public class CommandListener extends ListenerAdapter {
    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        MessageChannel channel = event.getChannel();
        if(!channel.canTalk()) return;
        Message message = event.getMessage();
        if(!message.getContentRaw().startsWith(Commands.getPrefix(channel))) return;
        User user = event.getAuthor();
        if(user.isBot() || user.isSystem()) return;
        Commands.dispatch(message, user);
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        Commands.dispatchSlash(event);
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        if(event.getCustomId().equals(InteractionIds.HELP_CONFIG_CHAT)) {
            event.replyComponents(Container.of(TextDisplay.of(InfoCommand.getOptionsMessage(ChatCommandSource.of(event.getMessage()), false))))
                .useComponentsV2().mentionRepliedUser(false).queue();
        } else if(event.getCustomId().equals(InteractionIds.HELP_CONFIG_SLASH)) {
            event.replyComponents(Container.of(TextDisplay.of(InfoCommand.getOptionsMessage(ChatCommandSource.of(event.getMessage()), true))))
                .useComponentsV2().setEphemeral(true).mentionRepliedUser(false).queue();
        }
    }

    @Override
    public void onStringSelectInteraction(StringSelectInteractionEvent event) {
        Message message = event.getMessage();
        if(!message.getAuthor().getId().equals(Scissors.DISCORD_API.getSelfUser().getId())) return;
        event.getInteraction().deferEdit().queue();
        String baseLiteral = event.getValues().getFirst();
        event.getInteraction().getHook().editOriginalComponents(HelpCommand.editMessageForCommand(message, baseLiteral)).useComponentsV2().queue();
    }
}