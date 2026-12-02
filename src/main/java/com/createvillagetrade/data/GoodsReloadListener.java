package com.createvillagetrade.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GoodsReloadListener extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "create_villagetrade/goods";

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private final Map<VillagerProfession, List<TradeGood>> goodsByProfession = new HashMap<>();

    public GoodsReloadListener() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        Map<VillagerProfession, List<TradeGood>> parsed = new HashMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                JsonObject root = entry.getValue().getAsJsonObject();

                String professionId = root.get("profession").getAsString();
                VillagerProfession profession = BuiltInRegistries.VILLAGER_PROFESSION
                        .get(ResourceLocation.parse(professionId));
                if (profession == null) {
                    throw new IllegalArgumentException("Unknown profession: " + professionId);
                }

                List<TradeGood> list = new ArrayList<>();
                for (JsonElement el : root.getAsJsonArray("goods")) {
                    JsonObject obj = el.getAsJsonObject();
                    String itemId = obj.get("item").getAsString();
                    Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
                    if (item == null) {
                        throw new IllegalArgumentException("Unknown item: " + itemId);
                    }
                    int baseAmount = obj.get("base_amount").getAsInt();
                    double emeraldPerItem = obj.get("emerald_per_item").getAsDouble();
                    list.add(new TradeGood(item, baseAmount, emeraldPerItem));
                }

                parsed.put(profession, List.copyOf(list));
            } catch (Exception e) {
                throw new JsonParseException("Bad goods file " + fileId + ": " + e.getMessage(), e);
            }
        }

        goodsByProfession.clear();
        goodsByProfession.putAll(parsed);
    }

    public List<TradeGood> getGoods(VillagerProfession profession) {
        return goodsByProfession.getOrDefault(profession, List.of());
    }

    public Map<VillagerProfession, List<TradeGood>> getGoodsForVillage(Map<VillagerProfession, Integer> counts) {
        Map<VillagerProfession, List<TradeGood>> result = new HashMap<>();
        for (Map.Entry<VillagerProfession, Integer> e : counts.entrySet()) {
            if (e.getValue() <= 0) continue;
            List<TradeGood> goods = goodsByProfession.get(e.getKey());
            if (goods != null && !goods.isEmpty()) {
                result.put(e.getKey(), goods);
            }
        }
        return result;
    }
}
