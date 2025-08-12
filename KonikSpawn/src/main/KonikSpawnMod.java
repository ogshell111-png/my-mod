package com.example.konikspawn;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.*;

public class KonikSpawnMod implements ModInitializer {

    // Przykładowe listy pokemonów według tierów
    private static final Map<String, List<String>> TIERS = new HashMap<>();

    static {
		TIERS.put("F", Arrays.asList("Rattata", "Pidgey", "Magikarp", "Caterpie", "Weedle", "Poochyena", "Sentret", "Zigzagoon", "Surskit", "Ledyba", "Patrat", "Skwovet", "Bunnelby", "Wurmple", "Scatterbug", "Yamask", "Stufful", "Teddiursa", "Combee", "Fomantis", "Blipbug", "Cutiefly", "Wimpod", "Morelull", "Grubbin", "Snom", "Applin", "Silicobra", "Blipbug", "Scatterbug", "Pidove", "Kricketot", "Bidoof", "Patrat", "Purrloin", "Lillipup", "Rufflet"));
		TIERS.put("E", Arrays.asList("Zubat", "Sentret", "Swinub", "Whismur", "Drowzee", "Shinx", "Psyduck", "Ralts", "Crobat", "Pikachu", "Bellsprout", "Hoothoot", "Mareep", "Murkrow", "Spinarak", "Wooper", "Tympole", "Surskit", "Lotad", "Seedot", "Marill", "Azurill", "Natu", "Gulpin", "Skitty", "Slakoth", "Whismur", "Togepi", "Azurill", "Venonat", "Nidoran♂", "Nidoran♀", "Ekans", "Zigzagoon", "Poochyena", "Shroomish", "Budew", "Buneary", "Cherubi", "Patrat", "Swablu"));
		TIERS.put("D", Arrays.asList("Machop", "Growlithe", "Onix", "Mankey", "Sandshrew", "Geodude", "Ponyta", "Slugma", "Abra", "Magnemite", "Torkoal", "Larvitar", "Sneasel", "Ralts", "Piloswine", "Swellow", "Marill", "Meditite", "Goldeen", "Seel", "Dwebble", "Timburr", "Cubchoo", "Vullaby", "Gothita", "Ducklett", "Krokorok", "Trumbeak", "Binacle", "Yungoos", "Rufflet", "Rockruff", "Cutiefly", "Grubbin"));
		TIERS.put("C", Arrays.asList("Arcanine", "Gengar", "Vileplume", "Primeape", "Ninetales", "Jolteon", "Scyther", "Magneton", "Gardevoir", "Heracross", "Togekiss", "Glalie", "Exploud", "Sharpedo", "Manectric", "Breloom", "Luxray", "Sableye", "Mismagius", "Galvantula", "Crobat", "Froslass", "Torkoal", "Sigilyph", "Sawk", "Throh", "Seismitoad", "Roserade", "Excadrill", "Gallade", "Probopass", "Scrafty", "Zoroark"));
		TIERS.put("B", Arrays.asList("Tyranitar", "Salamence", "Gardevoir", "Heracross", "Blaziken", "Swampert", "Houndoom", "Crobat", "Metagross", "Dragonite", "Lucario", "Gallade", "Togekiss", "Aegislash", "Darmanitan", "Alakazam", "Hydreigon", "Haxorus", "Chandelure", "Garchomp", "Volcarona", "Greninja", "Infernape", "Empoleon", "Mienshao", "Goodra", "Talonflame", "Decidueye", "Hawlucha", "Noivern"));
		TIERS.put("A", Arrays.asList("Dragonite", "Garchomp", "Togekiss", "Metagross", "Tyrantrum", "Hydreigon", "Goodra", "Aegislash", "Salazzle", "Roserade", "Volcarona", "Talonflame", "Infernape", "Empoleon", "Dragapult", "Corviknight", "Duraludon", "Zygarde", "Cinderace", "Frosmoth", "Arcanine", "Golisopod", "Chandelure"));
		TIERS.put("S", Arrays.asList("Mewtwo", "Lugia", "Ho-Oh", "Rayquaza", "Giratina", "Dialga", "Palkia", "Zygarde", "Xerneas", "Yveltal", "Zacian", "Zamazenta", "Eternatus", "Reshiram", "Zekrom", "Landorus", "Thundurus", "Tornadus", "Kyurem"));
		TIERS.put("SSS", Arrays.asList("ShinyMewtwo", "ShinyLugia", "ShinyHo-Oh", "ShinyRayquaza", ));
    }

    // Pokemony wodne - lista przykładów, aby nie spawnować w wodzie jeśli pokemon nie jest wodny
    private static final Set<String> WATER_POKEMON = new HashSet<>(Arrays.asList(
            "Magikarp", "Gyarados", "Squirtle", "Psyduck", "Vaporeon"
    ));

    @Override
    public void onInitialize() {
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerKonikSpawnCommand(dispatcher);
        });
    }

    private void registerKonikSpawnCommand(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(Commands.literal("konikspawn")
                .then(Commands.argument("tier", StringArgumentType.word())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(context -> {
                                    String tier = StringArgumentType.getString(context, "tier").toUpperCase(Locale.ROOT);
                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                    ServerCommandSource source = context.getSource();

                                    if (!TIERS.containsKey(tier)) {
                                        source.sendFeedback(Text.literal("Niepoprawny tier!"), false);
                                        return 1;
                                    }

                                    if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
                                        source.sendFeedback(Text.literal("Tylko gracz może użyć tej komendy."), false);
                                        return 1;
                                    }

                                    spawnPokemony(player, tier, amount);

                                    source.sendFeedback(Text.literal("Wzywasz " + amount + " pokemonów z tieru " + tier + "!"), true);
                                    return 1;
                                }))));
    }

    private void spawnPokemony(ServerPlayerEntity player, String tier, int amount) {
        List<String> pokemonyTier = TIERS.get(tier);
        Random random = new Random();

        for (int i = 0; i < amount; i++) {
            String chosenPokemon = pokemonyTier.get(random.nextInt(pokemonyTier.size()));
            BlockPos playerPos = player.getBlockPos();
            int radius = 50;

            for (int attempt = 0; attempt < 10; attempt++) {
                int dx = random.nextInt(radius * 2 + 1) - radius;
                int dz = random.nextInt(radius * 2 + 1) - radius;

                int x = playerPos.getX() + dx;
                int z = playerPos.getZ() + dz;
                int y = player.getWorld().getTopY(Heightmap.Type.WORLD_SURFACE, x, z);

                BlockPos spawnPos = new BlockPos(x, y, z);

                boolean isWater = player.getWorld().getBlockState(spawnPos).getMaterial().isLiquid();

                if (isWater && !WATER_POKEMON.contains(chosenPokemon)) {
                    continue;
                }

                spawnCobblemonPokemon(player, spawnPos, chosenPokemon);

                break;
            }
        }
    }

    private void spawnCobblemonPokemon(ServerPlayerEntity player, BlockPos pos, String pokemonName) {
        // Placeholder - dostosuj do faktycznego API Cobblemon
        System.out.println("Spawning pokemon " + pokemonName + " at " + pos);
    }
}