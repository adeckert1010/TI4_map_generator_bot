package ti4.service.user;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import ti4.listeners.annotations.ButtonHandler;
import ti4.listeners.annotations.SelectionHandler;
import ti4.listeners.context.ButtonContext;
import ti4.listeners.context.SelectionMenuContext;
import ti4.map.Game;
import ti4.map.Player;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;

public class AvoidPlayerService {

    @ButtonHandler("avoidPlayers")
    public static void avoidPlayersButton(ButtonContext context) {
        Game game = context.getGame();
        String userId = context.getEvent().getUser().getId();
        Player player = game.getPlayer(userId);
        if (player == null) {
            context.getEvent()
                    .reply("You are not a player in this game.")
                    .setEphemeral(true)
                    .queue();
            return;
        }

        List<Player> otherPlayers = game.getRealPlayersExcludingThis(player);
        if (otherPlayers.isEmpty()) {
            context.getEvent()
                    .reply("There are no other players in this game to avoid.")
                    .setEphemeral(true)
                    .queue();
            return;
        }

        StringSelectMenu.Builder menuBuilder = StringSelectMenu.create("avoidPlayersSelect");
        menuBuilder.setPlaceholder("Select players you want to avoid");
        menuBuilder.setMinValues(1);
        menuBuilder.setMaxValues(Math.min(25, otherPlayers.size())); // Discord limit is 25

        for (Player p : otherPlayers) {
            menuBuilder.addOption(p.getUserName(), p.getUserID());
        }

        context.getEvent()
                .reply("Select players you don't want to play with in future games:")
                .setComponents(ActionRow.of(menuBuilder.build()))
                .setEphemeral(true)
                .queue();
    }

    @SelectionHandler("avoidPlayersSelect")
    public static void avoidPlayersSelect(SelectionMenuContext context) {
        String userId = context.getEvent().getUser().getId();
        List<String> selectedUserIds = context.getValues();

        UserSettings settings = UserSettingsManager.get(userId);
        List<String> avoidList = new ArrayList<>(settings.getAvoidPlayers());

        int addedCount = 0;
        for (String id : selectedUserIds) {
            if (!avoidList.contains(id)) {
                avoidList.add(id);
                addedCount++;
            }
        }

        if (addedCount > 0) {
            settings.setAvoidPlayers(avoidList);
            UserSettingsManager.save(settings);
            context.getEvent()
                    .reply("Updated your avoid list. You will be notified if you join a game with these players.")
                    .setEphemeral(true)
                    .queue();
        } else {
            context.getEvent()
                    .reply("These players were already on your avoid list.")
                    .setEphemeral(true)
                    .queue();
        }
    }

    public static void checkAvoidList(Game game, String userId, IReplyCallback event) {
        UserSettings settings = UserSettingsManager.get(userId);
        List<String> avoidList = settings.getAvoidPlayers();
        if (avoidList.isEmpty()) {
            return;
        }

        List<String> avoidedPlayersInGame = game.getRealPlayers().stream()
                .filter(p -> !p.getUserID().equals(userId))
                .filter(p -> avoidList.contains(p.getUserID()))
                .map(Player::getUserName)
                .distinct()
                .collect(Collectors.toList());

        if (!avoidedPlayersInGame.isEmpty()) {
            String message = "⚠️ A player you asked to not play again with is in the same game: "
                    + String.join(", ", avoidedPlayersInGame);
            event.getHook().sendMessage(message).setEphemeral(true).queue();
        }
    }
}
