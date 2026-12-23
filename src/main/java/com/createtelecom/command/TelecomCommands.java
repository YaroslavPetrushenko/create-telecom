package com.createtelecom.command;

import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.createtelecom.blockentity.RouterBlockEntity;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.createtelecom.item.PhoneItem;
import com.createtelecom.network.NetworkSnapshot;
import com.createtelecom.network.ProviderNetwork;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.provider.TariffOffer;
import com.createtelecom.provider.TariffType;
import com.createtelecom.registry.ModDataComponents;
import com.createtelecom.registry.ModItems;
import com.createtelecom.telecom.PhoneData;
import com.createtelecom.telecom.PhoneInventory;
import com.createtelecom.telecom.MessageRecord;
import com.createtelecom.telecom.MessageService;
import com.createtelecom.telecom.SignalService;
import com.createtelecom.telecom.SimData;
import com.createtelecom.telecom.BillingService;
import com.createtelecom.telecom.HomeInternetService;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/**
 * Server side management commands. The terminal GUI will call the same data
 * layer later; commands remain available for administration and debugging.
 */
public final class TelecomCommands {
    private static final SimpleCommandExceptionType NO_PROVIDER = new SimpleCommandExceptionType(
            Component.literal("У вас нет провайдера. Поставьте терминал провайдера."));
    private static final SimpleCommandExceptionType NOT_MANAGER = new SimpleCommandExceptionType(
            Component.literal("Вы не владелец и не менеджер этого провайдера."));
    private static final SimpleCommandExceptionType NO_TOWER = new SimpleCommandExceptionType(
            Component.literal("Посмотрите на излучатель-приёмник (не дальше 10 блоков)."));

    private TelecomCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("createtelecom");
        root.then(Commands.literal("status").executes(ctx -> status(ctx.getSource())));
        root.then(Commands.literal("settower").executes(ctx -> setMainTower(ctx.getSource())));
        root.then(Commands.literal("rename").then(Commands.argument("name", StringArgumentType.greedyString())
                .executes(ctx -> rename(ctx.getSource(), StringArgumentType.getString(ctx, "name")))));

        var sim = Commands.literal("sim");
        sim.then(Commands.literal("issue").executes(ctx -> issueSim(ctx.getSource())));
        root.then(sim);

        var phone = Commands.literal("phone");
        phone.then(Commands.literal("status").executes(ctx -> phoneStatus(ctx.getSource())));
        phone.then(Commands.literal("insert").executes(ctx -> insertSim(ctx.getSource())));
        phone.then(Commands.literal("eject").executes(ctx -> ejectSim(ctx.getSource())));
        phone.then(Commands.literal("upgrade").executes(ctx -> upgradePhone(ctx.getSource())));
        phone.then(Commands.literal("signal").executes(ctx -> signalStatus(ctx.getSource())));
        phone.then(Commands.literal("inbox").executes(ctx -> messageList(ctx.getSource(), true)));
        phone.then(Commands.literal("outbox").executes(ctx -> messageList(ctx.getSource(), false)));
        phone.then(Commands.literal("send")
                .then(Commands.argument("number", StringArgumentType.word())
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> sendMessage(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "number"),
                                        StringArgumentType.getString(ctx, "text"))))));
        root.then(phone);

        var serverCommand = Commands.literal("server");
        serverCommand.then(Commands.literal("restart").executes(ctx -> restartServer(ctx.getSource())));
        root.then(serverCommand);

        root.then(Commands.literal("offers").executes(ctx -> listOffers(ctx.getSource())));
        root.then(Commands.literal("buy")
                .then(Commands.argument("offer", StringArgumentType.word())
                        .executes(ctx -> buyOffer(ctx.getSource(),
                                StringArgumentType.getString(ctx, "offer")))));
        root.then(Commands.literal("cash").then(Commands.literal("take")
                .executes(ctx -> takeCash(ctx.getSource()))));

        var home = Commands.literal("home");
        home.then(Commands.literal("buy")
                .then(Commands.argument("offer", StringArgumentType.word())
                        .executes(ctx -> buyHome(ctx.getSource(),
                                StringArgumentType.getString(ctx, "offer")))));
        home.then(Commands.literal("download")
                .then(Commands.argument("profile", StringArgumentType.word())
                        .executes(ctx -> download(ctx.getSource(),
                                StringArgumentType.getString(ctx, "profile")))));
        home.then(Commands.literal("wifi").executes(ctx -> wifiStatus(ctx.getSource())));
        root.then(home);

        var router = Commands.literal("router");
        router.then(Commands.literal("name")
                .then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(ctx -> routerName(ctx.getSource(),
                                StringArgumentType.getString(ctx, "name")))));
        router.then(Commands.literal("password")
                .then(Commands.argument("password", StringArgumentType.word())
                        .executes(ctx -> routerPassword(ctx.getSource(),
                                StringArgumentType.getString(ctx, "password")))));
        router.then(Commands.literal("addmanager")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> routerManager(ctx.getSource(),
                                EntityArgument.getPlayer(ctx, "player"), true))));
        router.then(Commands.literal("removemanager")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> routerManager(ctx.getSource(),
                                EntityArgument.getPlayer(ctx, "player"), false))));
        root.then(router);

        var tariff = Commands.literal("tariff");
        tariff.then(Commands.literal("list").executes(ctx -> listTariffs(ctx.getSource())));
        var add = Commands.argument("type", StringArgumentType.word())
                .then(Commands.argument("days", IntegerArgumentType.integer(1, 3650))
                        .then(Commands.argument("item", StringArgumentType.word())
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(ctx -> addTariff(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "type"),
                                                        IntegerArgumentType.getInteger(ctx, "days"),
                                                        StringArgumentType.getString(ctx, "item"),
                                                        IntegerArgumentType.getInteger(ctx, "count"),
                                                        StringArgumentType.getString(ctx, "name")))))));
        tariff.then(Commands.literal("add").then(add));
        root.then(tariff);
        root.then(Commands.literal("network").executes(ctx -> networkStatus(ctx.getSource())));

        event.getDispatcher().register(root);
    }

    private static ProviderData requireProvider(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderSavedData data = ProviderSavedData.get(player.serverLevel());
        List<ProviderData> providers = data.getProvidersManagedBy(player.getUUID());
        if (providers.isEmpty()) {
            throw NO_PROVIDER.create();
        }
        return providers.getFirst();
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        NetworkSnapshot snapshot = ProviderNetwork.inspect(player.serverLevel(), provider);
        source.sendSuccess(() -> Component.literal("Провайдер: " + provider.getName()
                + " | тарифов: " + provider.getOffers().size()
                + " | сеть: " + Component.translatable(snapshot.code().translationKey()).getString()), false);
        return snapshot.isOnline() ? 1 : 0;
    }

    private static int networkStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        NetworkSnapshot snapshot = ProviderNetwork.inspect(player.serverLevel(), provider);
        String status = Component.translatable(snapshot.code().translationKey()).getString();
        source.sendSuccess(() -> Component.literal("Сеть: " + status
                + " | серверов в сети: " + snapshot.servers().size()
                + " | зарегистрировано: " + provider.getServers().size()
                + " | нагрузка: " + String.format(java.util.Locale.ROOT, "%.1f/%.1f",
                snapshot.load(), snapshot.capacity())), false);
        return snapshot.isOnline() ? 1 : 0;
    }

    private static int setMainTower(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        if (!provider.canManage(player.getUUID())) {
            throw NOT_MANAGER.create();
        }
        HitResult hit = player.pick(10.0D, 0.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK || !(hit instanceof BlockHitResult blockHit)) {
            throw NO_TOWER.create();
        }
        BlockPos pos = blockHit.getBlockPos();
        if (!(player.level().getBlockEntity(pos) instanceof SignalTransceiverBlockEntity tower)) {
            throw NO_TOWER.create();
        }

        GlobalPos old = provider.getMainTransceiver();
        if (old != null && old.dimension().equals(player.level().dimension())
                && !old.pos().equals(pos) && player.level().isLoaded(old.pos())
                && player.level().getBlockEntity(old.pos()) instanceof SignalTransceiverBlockEntity oldTower) {
            oldTower.setMainTower(false);
        }
        provider.setMainTransceiver(pos, player.level().dimension());
        tower.setMainTower(true);
        ProviderSavedData.get(player.serverLevel()).setDirty();
        source.sendSuccess(() -> Component.literal("Главный излучатель назначен: "
                + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()), true);
        return 1;
    }

    private static int rename(CommandSourceStack source, String name) throws CommandSyntaxException {
        ProviderData provider = requireProvider(source);
        ServerPlayer player = source.getPlayerOrException();
        if (!provider.canManage(player.getUUID())) {
            throw NOT_MANAGER.create();
        }
        provider.setName(name);
        ProviderSavedData.get(player.serverLevel()).setDirty();
        source.sendSuccess(() -> Component.literal("Провайдер переименован: " + provider.getName()), true);
        return 1;
    }

    private static int addTariff(CommandSourceStack source, String typeName, int days,
                                 String itemId, int count, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        if (!provider.canManage(player.getUUID())) {
            throw NOT_MANAGER.create();
        }
        TariffType type;
        try {
            type = TariffType.valueOf(typeName.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Тип тарифа должен быть mobile или home.")).create();
        }
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        Item item = location == null ? null : BuiltInRegistries.ITEM.getOptional(location).orElse(null);
        if (item == null) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Неизвестный предмет: " + itemId)).create();
        }
        ItemStack price = new ItemStack(item, Math.min(count, new ItemStack(item).getMaxStackSize()));
        if (price.isEmpty()) {
            throw new SimpleCommandExceptionType(Component.literal("Цена не может быть пустой.")).create();
        }
        TariffOffer offer = new TariffOffer(java.util.UUID.randomUUID(), name, type, price, days);
        provider.getOffers().add(offer);
        ProviderSavedData.get(player.serverLevel()).setDirty();
        source.sendSuccess(() -> Component.literal("Тариф добавлен: " + offer.getName()
                + " [" + offer.getType() + ", " + offer.getDurationDays() + " дн., "
                + price.getCount() + " × " + price.getHoverName().getString() + "] id=" + offer.getId()), true);
        return 1;
    }

    private static int listTariffs(CommandSourceStack source) throws CommandSyntaxException {
        ProviderData provider = requireProvider(source);
        if (provider.getOffers().isEmpty()) {
            source.sendSuccess(() -> Component.literal("У провайдера нет тарифов."), false);
            return 0;
        }
        for (TariffOffer offer : provider.getOffers()) {
            source.sendSuccess(() -> Component.literal("- " + offer.getName()
                    + " [" + offer.getType() + ", " + offer.getDurationDays() + " дн.] "
                    + offer.getPrice().getCount() + " × "
                    + offer.getPrice().getHoverName().getString()
                    + " (" + offer.getId() + ")"), false);
        }
        return provider.getOffers().size();
    }

    private static ItemStack requireHeldPhone(ServerPlayer player) throws CommandSyntaxException {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof PhoneItem)) {
            throw new SimpleCommandExceptionType(
                    Component.literal("Возьмите телефон в основную руку.")).create();
        }
        return stack;
    }

    private static int issueSim(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        if (!provider.canManage(player.getUUID())) {
            throw NOT_MANAGER.create();
        }
        ProviderSavedData savedData = ProviderSavedData.get(player.serverLevel());
        SimData sim = new SimData(provider.getId(), savedData.allocatePhoneNumber(), "", 0L);
        ItemStack stack = new ItemStack(ModItems.SIM_CARD.get());
        stack.set(ModDataComponents.SIM_DATA.get(), sim);
        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
        source.sendSuccess(() -> Component.literal("Выдана SIM-карта: " + sim.phoneNumber()
                + " (провайдер " + provider.getName() + ")"), false);
        return 1;
    }

    private static int phoneStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        PhoneData phoneData = phone.getOrDefault(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY);
        SimData sim = phoneData.sim().get(ModDataComponents.SIM_DATA.get());
        long gameTime = player.serverLevel().getGameTime();
        if (sim == null) {
            source.sendSuccess(() -> Component.literal("Телефон: без SIM | поколение до "
                    + phoneData.maxGeneration() + "G"), false);
            return 0;
        }
        ProviderData provider = ProviderSavedData.get(player.serverLevel()).getProvider(sim.providerId());
        String providerName = provider == null ? "?" : provider.getName();
        long daysLeft = (sim.remainingTicks(gameTime) + 23999L) / 24000L;
        source.sendSuccess(() -> Component.literal("Телефон " + sim.phoneNumber()
                + " | провайдер: " + providerName
                + " | поколение до " + phoneData.maxGeneration() + "G"
                + " | тариф: " + (sim.hasActiveTariff(gameTime) ? sim.tariffName() + ", осталось ~" + daysLeft + " дн." : "не активен")), false);
        return 1;
    }

    private static int insertSim(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        PhoneData phoneData = phone.getOrDefault(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY);
        if (phoneData.hasSim()) {
            throw new SimpleCommandExceptionType(Component.literal("В телефоне уже есть SIM.")).create();
        }
        ItemStack offhand = player.getOffhandItem();
        SimData sim = offhand.getItem() == ModItems.SIM_CARD.get()
                ? offhand.get(ModDataComponents.SIM_DATA.get()) : null;
        if (sim == null) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Возьмите SIM-карту во вторую руку (offhand).")).create();
        }
        phone.set(ModDataComponents.PHONE_DATA.get(), phoneData.withSim(offhand.copyWithCount(1)));
        offhand.shrink(1);
        source.sendSuccess(() -> Component.literal("SIM " + sim.phoneNumber() + " вставлена в телефон."), true);
        return 1;
    }

    private static int ejectSim(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        PhoneData phoneData = phone.getOrDefault(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY);
        if (!phoneData.hasSim()) {
            throw new SimpleCommandExceptionType(Component.literal("В телефоне нет SIM.")).create();
        }
        ItemStack simStack = phoneData.sim().copy();
        phone.set(ModDataComponents.PHONE_DATA.get(), phoneData.withSim(ItemStack.EMPTY));
        if (!player.addItem(simStack)) {
            player.drop(simStack, false);
        }
        source.sendSuccess(() -> Component.literal("SIM извлечена."), true);
        return 1;
    }

    private static int upgradePhone(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        PhoneData phoneData = phone.getOrDefault(ModDataComponents.PHONE_DATA.get(), PhoneData.EMPTY);
        Item chosen = null;
        int awardedGeneration = phoneData.maxGeneration();
        for (int i = ModItems.PHONE_MODULES.size() - 1; i >= 0; i--) {
            int generation = i + 2;
            if (generation <= phoneData.maxGeneration()) {
                continue;
            }
            Item candidate = ModItems.PHONE_MODULES.get(i).get();
            if (player.getInventory().contains(new ItemStack(candidate))) {
                chosen = candidate;
                awardedGeneration = generation;
                break;
            }
        }
        if (chosen == null) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "В инвентаре нет подходящего модуля поколения для этого телефона.")).create();
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack slot = player.getInventory().getItem(i);
            if (slot.is(chosen)) {
                slot.shrink(1);
                break;
            }
        }
        phone.set(ModDataComponents.PHONE_DATA.get(), phoneData.withMaxGeneration(awardedGeneration));
        int finalGeneration = awardedGeneration;
        source.sendSuccess(() -> Component.literal("Телефон улучшен до " + finalGeneration + "G."), true);
        return 1;
    }

    private static int signalStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        PhoneData data = PhoneInventory.phoneData(phone);
        SignalService.SignalInfo signal = SignalService.signalFor(player.serverLevel(), player, data);
        source.sendSuccess(() -> Component.literal("Сигнал: "
                + (signal.connected() ? "есть" : "нет")
                + " | сеть провайдера: " + (signal.networkOnline() ? "работает" : "лежит")
                + " | покрытие: " + (signal.coverage() ? "да" : "нет")
                + " | перегруз: " + (signal.slow() ? "да" : "нет")
                + " | сила: " + String.format(java.util.Locale.ROOT, "%.2f", signal.strength())
                + " | поколение: " + (signal.effectiveGeneration() == 0 ? "—" : signal.effectiveGeneration() + "G")
                + " | радиус: " + String.format(java.util.Locale.ROOT, "%.1f", signal.range())), false);
        return signal.connected() ? 1 : 0;
    }

    private static int sendMessage(CommandSourceStack source, String number, String text)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        requireHeldPhone(player);
        MessageService.SendResult result = MessageService.trySendFromPhone(player, number, text);
        if (!result.ok()) {
            throw new SimpleCommandExceptionType(Component.literal(result.message())).create();
        }
        source.sendSuccess(() -> Component.literal(result.message()), false);
        return 1;
    }

    private static int messageList(CommandSourceStack source, boolean inbox) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = requireHeldPhone(player);
        SimData sim = PhoneInventory.simData(phone);
        if (sim == null) {
            throw new SimpleCommandExceptionType(Component.literal("В телефоне нет SIM.")).create();
        }
        java.util.List<MessageRecord> messages = ProviderSavedData.get(player.serverLevel()).getMessages();
        int shown = 0;
        for (MessageRecord message : messages) {
            String own = inbox ? message.getToNumber() : message.getFromNumber();
            if (!own.equals(sim.phoneNumber())) {
                continue;
            }
            String other = inbox ? message.getFromNumber() : message.getToNumber();
            String status = message.isDelivered() ? "доставлено" : "ожидает";
            source.sendSuccess(() -> Component.literal("[" + status + "] " + other + ": "
                    + message.getText() + " (#" + message.getId() + ")"), false);
            shown++;
        }
        if (shown == 0) {
            source.sendSuccess(() -> Component.literal(inbox ? "Входящих сообщений нет." : "Исходящих сообщений нет."), false);
        }
        return shown;
    }

    private static int restartServer(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HitResult hit = player.pick(10.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Посмотрите на сервер провайдера (до 10 блоков).")).create();
        }
        if (!(player.level().getBlockEntity(blockHit.getBlockPos())
                instanceof ProviderServerBlockEntity serverEntity)) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Вы смотрите не на сервер провайдера.")).create();
        }
        if (!serverEntity.isFaulted()) {
            source.sendSuccess(() -> Component.literal(
                    "Сервер не в аварии; перезапуск не требуется."), false);
            return 0;
        }
        serverEntity.setFaulted(false);
        serverEntity.setOverloadTicks(0);
        source.sendSuccess(() -> Component.literal(
                "Сервер перезапущен вручную. Если нагрузка всё ещё выше ёмкости, он снова уйдёт в аварию."), true);
        return 1;
    }

    private static int listOffers(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int count = 0;
        for (ProviderData provider : ProviderSavedData.get(player.serverLevel()).getProviders()) {
            for (TariffOffer offer : provider.getOffers()) {
                count++;
                source.sendSuccess(() -> Component.literal(provider.getName() + " | "
                        + offer.getName() + " | " + offer.getType()
                        + " | " + offer.getDurationDays() + " дн. | "
                        + offer.getPrice().getCount() + " × "
                        + offer.getPrice().getHoverName().getString()
                        + " | id=" + offer.getId()), false);
            }
        }
        if (count == 0) {
            source.sendSuccess(() -> Component.literal("Тарифов пока нет."), false);
        }
        return count;
    }

    private static int buyOffer(CommandSourceStack source, String offerIdText)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        java.util.UUID offerId;
        try {
            offerId = java.util.UUID.fromString(offerIdText);
        } catch (IllegalArgumentException e) {
            throw new SimpleCommandExceptionType(Component.literal("Некорректный id тарифа.")).create();
        }
        for (ProviderData provider : ProviderSavedData.get(player.serverLevel()).getProviders()) {
            TariffOffer offer = provider.findOffer(offerId);
            if (offer == null) {
                continue;
            }
            BillingService.Result result = BillingService.buyMobile(player, provider, offer);
            if (!result.ok()) {
                throw new SimpleCommandExceptionType(Component.literal(result.message())).create();
            }
            source.sendSuccess(() -> Component.literal(result.message()), true);
            return 1;
        }
        throw new SimpleCommandExceptionType(Component.literal("Тариф не найден.")).create();
    }

    private static int takeCash(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ProviderData provider = requireProvider(source);
        if (!provider.isOwner(player.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Забрать кассу может только владелец провайдера.")).create();
        }
        int count = BillingService.withdrawCash(player, provider);
        if (count == 0) {
            source.sendSuccess(() -> Component.literal("Касса пуста."), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Из кассы забрано предметов: " + count), true);
        return 1;
    }

    private static int buyHome(CommandSourceStack source, String offerIdText) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HitResult hit = player.pick(10.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)
                || !(player.level().getBlockEntity(blockHit.getBlockPos()) instanceof RouterBlockEntity router)) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Посмотрите на домашний роутер (не дальше 10 блоков).")).create();
        }
        java.util.UUID offerId;
        try {
            offerId = java.util.UUID.fromString(offerIdText);
        } catch (IllegalArgumentException e) {
            throw new SimpleCommandExceptionType(Component.literal("Некорректный id тарифа.")).create();
        }
        for (ProviderData provider : ProviderSavedData.get(player.serverLevel()).getProviders()) {
            TariffOffer offer = provider.findOffer(offerId);
            if (offer == null) {
                continue;
            }
            BillingService.Result result = HomeInternetService.buyHome(player, provider, offer, router);
            if (!result.ok()) {
                throw new SimpleCommandExceptionType(Component.literal(result.message())).create();
            }
            source.sendSuccess(() -> Component.literal(result.message()), true);
            return 1;
        }
        throw new SimpleCommandExceptionType(Component.literal("Тариф не найден.")).create();
    }

    private static int download(CommandSourceStack source, String profileKey) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        HitResult hit = player.pick(10.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)
                || !(player.level().getBlockEntity(blockHit.getBlockPos()) instanceof HomeComputerBlockEntity computer)) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Посмотрите на домашний компьютер (не дальше 10 блоков).")).create();
        }
        if (computer.getOwner() != null && !computer.getOwner().equals(player.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Это чужой компьютер.")).create();
        }
        BillingService.Result result = HomeInternetService.startDownload(
                player.serverLevel(), computer, profileKey.toLowerCase(java.util.Locale.ROOT));
        if (!result.ok()) {
            throw new SimpleCommandExceptionType(Component.literal(result.message())).create();
        }
        source.sendSuccess(() -> Component.literal(result.message()), true);
        return 1;
    }

    private static int wifiStatus(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack phone = PhoneInventory.findPhone(player);
        if (phone.isEmpty()) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Возьмите телефон в инвентарь.")).create();
        }
        HomeInternetService.WifiInfo wifi = HomeInternetService.findConnectedWifi(
                player.serverLevel(), player, PhoneInventory.phoneData(phone));
        if (!wifi.connected()) {
            source.sendSuccess(() -> Component.literal(
                    "Wi-Fi не подключён. Откройте телефон → Wi-Fi сети."), false);
            return 0;
        }
        ProviderData provider = ProviderSavedData.get(player.serverLevel()).getProvider(wifi.providerId());
        source.sendSuccess(() -> Component.literal("Wi-Fi «" + wifi.ssid() + "», провайдер: "
                + (provider == null ? "?" : provider.getName())
                + ", роутер: " + wifi.routerPos().toShortString()), false);
        return 1;
    }

    private static RouterBlockEntity requireLookedAtRouter(ServerPlayer player)
            throws CommandSyntaxException {
        HitResult hit = player.pick(10.0D, 0.0F, false);
        if (!(hit instanceof BlockHitResult blockHit)
                || !(player.level().getBlockEntity(blockHit.getBlockPos()) instanceof RouterBlockEntity router)) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Посмотрите на домашний роутер (не дальше 10 блоков).")).create();
        }
        return router;
    }

    private static int routerName(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RouterBlockEntity router = requireLookedAtRouter(player);
        if (!router.canManage(player.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Управлять роутером могут только владелец и со-владельцы.")).create();
        }
        router.setNetworkName(name);
        source.sendSuccess(() -> Component.literal(
                "Имя Wi-Fi сети: " + router.getNetworkName()), true);
        return 1;
    }

    private static int routerPassword(CommandSourceStack source, String password)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RouterBlockEntity router = requireLookedAtRouter(player);
        if (!router.canManage(player.getUUID())) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Управлять роутером могут только владелец и со-владельцы.")).create();
        }
        boolean clear = password.equalsIgnoreCase("none")
                || password.equalsIgnoreCase("clear") || password.equals("-");
        router.setPassword(clear ? "" : password);
        source.sendSuccess(() -> Component.literal(clear
                ? "Пароль Wi-Fi снят." : "Пароль Wi-Fi установлен."), true);
        return 1;
    }

    private static int routerManager(CommandSourceStack source, ServerPlayer target, boolean add)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        RouterBlockEntity router = requireLookedAtRouter(player);
        if (!player.getUUID().equals(router.getOwner())) {
            throw new SimpleCommandExceptionType(Component.literal(
                    "Добавлять и убирать со-владельцев может только владелец роутера.")).create();
        }
        if (add) {
            if (target.getUUID().equals(router.getOwner())) {
                throw new SimpleCommandExceptionType(Component.literal(
                        "Этот игрок уже владелец роутера.")).create();
            }
            if (!router.addManager(target.getUUID())) {
                throw new SimpleCommandExceptionType(Component.literal(
                        "Игрок уже является со-владельцем.")).create();
            }
            source.sendSuccess(() -> Component.literal("Добавлен со-владелец: "
                    + target.getName().getString()), true);
        } else {
            if (!router.removeManager(target.getUUID())) {
                throw new SimpleCommandExceptionType(Component.literal(
                        "Игрок не является со-владельцем.")).create();
            }
            source.sendSuccess(() -> Component.literal("Удалён со-владелец: "
                    + target.getName().getString()), true);
        }
        return 1;
    }
}
