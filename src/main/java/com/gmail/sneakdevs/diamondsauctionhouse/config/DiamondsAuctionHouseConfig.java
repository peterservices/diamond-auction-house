package com.gmail.sneakdevs.diamondsauctionhouse.config;

import com.gmail.sneakdevs.diamondsauctionhouse.DiamondsAuctionHouse;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Comment;
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;

@Config(name = DiamondsAuctionHouse.MODID)
public class DiamondsAuctionHouseConfig implements ConfigData {
    @Comment("Name of the command to open the auction house GUI")
    public String auctionHouseCommandName = "auc";
    @Comment("Name of the sub-command to put something up for auction")
    public String auctionCommandName = "auc";
    @Comment("Use the base diamond economy command")
    public boolean useBaseCommand = false;
    @Comment("Maximum items a player can have up for auction (expired included)")
    public int maxPlayerItems = 5;
    @Comment("Maximum number of pages the auction house can have")
    public int maxPages = 8;
    @Comment("Seconds the item is put on the auction for")
    public int auctionSeconds = 259200;

    public static DiamondsAuctionHouseConfig getInstance() {
        return AutoConfig.getConfigHolder(DiamondsAuctionHouseConfig.class).getConfig();
    }

    public static int getPlayerMaxItems(ServerPlayer player) {
        PermissionContext context = player.getPermissionContext();
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/infinite")))) {
            return -1;
        }
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/none")))) {
            return 0;
        }
        int items = getInstance().maxPlayerItems;
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/quintuple")))) {
            return items * 5;
        }
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/quadruple")))) {
            return items * 4;
        }
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/triple")))) {
            return items * 3;
        }
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/double")))) {
            return items * 2;
        }
        if (Boolean.TRUE.equals(player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "item/half")))) {
            return items / 2;
        }
        return items;
    }
}