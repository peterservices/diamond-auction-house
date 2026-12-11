package com.gmail.sneakdevs.diamondsauctionhouse.gui;

import com.gmail.sneakdevs.diamondeconomy.DiamondUtils;
import com.gmail.sneakdevs.diamondeconomy.config.DiamondEconomyConfig;
import com.gmail.sneakdevs.diamondsauctionhouse.DiamondsAuctionHouse;
import com.gmail.sneakdevs.diamondsauctionhouse.auction.AuctionItem;
import com.mojang.authlib.GameProfile;

import eu.pb4.sgui.api.elements.GuiElement;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.elements.GuiElementBuilderCreator;
import eu.pb4.sgui.api.elements.SimpleGuiElement;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

public class AuctionItemGui extends SimpleGui {
    private int ticker = 0;
    private final AuctionItem item;
    private final MinecraftServer server;

    public AuctionItemGui(ServerPlayer player, AuctionItem item) {
        super(MenuType.GENERIC_9x1, player, false);
        this.item = item;
        this.server = player.level().getServer();
    }

    public void updateDisplay() {
        if (!DiamondsAuctionHouse.getDatabaseManager().isItemForAuction(item.getId())) {
            close();
            return;
        }
        for (int i = 0; i < 9; i++) {
            var navElement = this.getNavElement(i);

            if (navElement == null) {
                navElement = DisplayElement.EMPTY;
            }

            if (navElement.element != null) {
                this.setSlot(i, navElement.element);
            } else if (navElement.slot != null) {
                this.setSlot(i, navElement.slot);
            }
        }
    }

    protected DisplayElement getNavElement(int id) {
        return switch (id) {
            case 0 -> DisplayElement.of(
                    new GuiElementBuilder(Items.CLOCK)
                            .setName(Component.literal("Time Left: " + item.getTimeLeft()).withStyle(ChatFormatting.BLUE))
            );
            case 1 -> DisplayElement.of(
                    new GuiElementBuilder(Items.PAPER)
                            .setName(Component.literal("Price: " + DiamondEconomyConfig.formatCurrency(item.getPrice())).withStyle(ChatFormatting.BLUE))
            );
            case 2 -> skull();
            case 4 -> DisplayElement.of(GuiElementBuilder.from(item.getItemStack()));
            case 6 -> confirm();
            case 7 -> DisplayElement.of(
                    new GuiElementBuilder(Items.STAINED_GLASS_PANE.red())
                            .setName(Component.literal("Cancel").withStyle(ChatFormatting.RED))
                            .setCallback(() -> {
                                playClickSound(this.player);
                                this.close();
                            })
            );
            case 8 -> trash();

            default -> DisplayElement.filler();
        };
    }

    @Override
    public void onTick() {
        ticker++;
        if (ticker >= 5) {
            ticker = 0;
            updateDisplay();
        }

        super.onTick();
    }

    public static void playClickSound(ServerPlayer player) {
        player.connection.send(new ClientboundSoundPacket(SoundEvents.UI_BUTTON_CLICK, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1, 1, player.getRandom().nextLong()));
    }

    private DisplayElement confirm() {
        if (item.getPrice() <= DiamondUtils.getDatabaseManager().getBalanceFromUUID(player.getStringUUID())) {
            return DisplayElement.of(
                    new GuiElementBuilder(Items.STAINED_GLASS_PANE.green())
                            .setName(Component.literal("Confirm").withStyle(ChatFormatting.GREEN))
                            .setCallback(() -> {
                                playClickSound(this.player);
                                this.buy();
                            }));
        } else {
            return DisplayElement.of(
                    new GuiElementBuilder(Items.STAINED_GLASS_PANE.gray())
                            .setName(Component.literal("Confirm").withStyle(ChatFormatting.DARK_GRAY)));
        }
    }

    private DisplayElement trash() {
        if (player.checkPermission(PermissionNode.of(DiamondsAuctionHouse.MODID, "admin/trash").key(), PermissionLevel.byId(DiamondEconomyConfig.getInstance().opCommandsPermissionLevel)) || player.getStringUUID().equals(item.getUuid())) {
            return DisplayElement.of(
                    new GuiElementBuilder(Items.HOPPER)
                            .setName(Component.literal("Remove from Auction").withStyle(ChatFormatting.RED))
                            .setCallback(() -> {
                                playClickSound(this.player);
                                this.remove();
                            }));
        } else {
            return DisplayElement.EMPTY;
        }
    }

    private DisplayElement skull() {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(server.services().profileResolver().fetchById(UUID.fromString(item.getUuid())).orElse(new GameProfile(UUID.fromString(item.getUuid()), item.getOwner()))));
        return DisplayElement.of(GuiElementBuilder.from(stack)
                .setName(Component.literal("Owner: " + item.getOwner()).withStyle(ChatFormatting.BLUE)));
    }

    @Override
    public void close() {
        AuctionHouseGui gui = new AuctionHouseGui(player);
        gui.updateDisplay();
        gui.setTitle(Component.literal("Auction House"));
        gui.open();
        super.close();
    }

    private void remove() {
        DiamondsAuctionHouse.getDatabaseManager().expireItem(item);
        close();
    }

    private void buy() {
        if (DiamondsAuctionHouse.getDatabaseManager().isItemForAuction(item.getId())) {
            if (player.getInventory().getFreeSlot() != -1) {
                if (DiamondUtils.getDatabaseManager().changeBalance(item.getUuid(), item.getPrice())) {
                    DiamondUtils.getDatabaseManager().changeBalance(player.getStringUUID(), -item.getPrice());
                    DiamondsAuctionHouse.getDatabaseManager().removeItemFromAuction(item);
                    DiamondsAuctionHouse.ah.removeItem(item);

                    Component itemDisplayName = item.getItemStack().getDisplayName();
                    Player otherPlayer = player.level().getPlayerByUUID(UUID.fromString(item.getUuid()));
                    if (otherPlayer != null) {
                        otherPlayer.sendSystemMessage(Component.literal(player.getName().getString() + " bought your ").append(itemDisplayName).append(" for " + DiamondEconomyConfig.formatCurrency(item.getPrice())));
                    }
                    player.createCommandSourceStack().sendSuccess(() -> Component.empty().append(itemDisplayName).append(" successfully bought from auction house for " + DiamondEconomyConfig.formatCurrency(item.getPrice())), true);

                    if (!player.getInventory().add(item.getItemStack())) { // Add items to inventory and drop excess
                        ItemEntity itemEntity = player.drop(item.getItemStack(), false, Prediction.SERVER_ONLY);
                        assert itemEntity != null;
                        itemEntity.setNoPickUpDelay();
                    }
                }
            }
        } else {
            player.sendSystemMessage(Component.literal("That item was already bought"), true);
        }
        super.close();
    }

    public record DisplayElement(@Nullable GuiElement element, @Nullable Slot slot) {
        private static final DisplayElement EMPTY = DisplayElement.of(new SimpleGuiElement(ItemStack.EMPTY, GuiElement.EMPTY_CALLBACK));
        private static final DisplayElement FILLER = DisplayElement.of(
                new GuiElementBuilder(Items.STAINED_GLASS_PANE.lightGray())
                        .setName(Component.literal(""))
        );

        public static DisplayElement of(GuiElement element) {
            return new DisplayElement(element, null);
        }

        public static DisplayElement of(GuiElementBuilderCreator<?> element) {
            return new DisplayElement(element.build(), null);
        }

        public static DisplayElement filler() {
            return FILLER;
        }
    }
}