package ti4.discord.interactions.commands.milty;

import java.util.List;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.helpers.Constants;
import ti4.service.milty.MiltyService;

public class StartDraft implements ParentCommand {

    @Override
    public String getName() {
        return Constants.START_DRAFT;
    }

    @Override
    public String getDescription() {
        return "Start a Milty draft for all ActivePlayers";
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue();
        if (!"1514080898784690186".equals(event.getChannel().getId())) {
            event.getHook()
                    .editOriginal("This command can only be run in the designated draft channel.")
                    .queue();
            return;
        }

        List<Role> roles = event.getGuild().getRolesByName("ActivePlayer", true);
        if (roles.isEmpty()) {
            event.getHook().editOriginal("Could not find 'ActivePlayer' role.").queue();
            return;
        }
        Role activePlayerRole = roles.get(0);
        List<Member> members = event.getGuild().getMembersWithRoles(activePlayerRole);

        if (members.isEmpty()) {
            event.getHook()
                    .editOriginal("No members found with 'ActivePlayer' role.")
                    .queue();
            return;
        }

        String gameName = "draft_" + System.currentTimeMillis();
        Game game = new Game();
        game.newGameSetup();
        game.setName(gameName);
        game.setGuildID(event.getGuild().getId());
        game.setMainChannelID(event.getChannel().getId());
        game.setOwnerID(event.getUser().getId());
        game.setOwnerName(event.getMember().getEffectiveName());

        // Remove any default players added by initialization (none should be there but just in case)
        game.getPlayers().clear();

        for (Member member : members) {
            game.addPlayer(member.getUser().getId(), member.getEffectiveName());
        }

        GameManager.save(game, "Draft started");

        MiltyService.miltySetup(event, game);
        event.getHook()
                .editOriginal("Draft setup initiated for " + members.size() + " players.")
                .queue();
    }
}
