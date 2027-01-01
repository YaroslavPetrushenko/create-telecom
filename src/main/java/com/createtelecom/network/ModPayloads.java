package com.createtelecom.network;

import com.createtelecom.client.ClientUiPayloadHandler;
import com.createtelecom.network.TelecomPayloads.PhoneActionPayload;
import com.createtelecom.network.TelecomPayloads.PhoneScreenPayload;
import com.createtelecom.network.TelecomPayloads.TerminalActionPayload;
import com.createtelecom.network.TelecomPayloads.TerminalScreenPayload;
import com.createtelecom.network.TelecomPayloads.TowerListPayload;
import com.createtelecom.network.TelecomPayloads.TariffEditorOpenPayload;
import com.createtelecom.network.TelecomPayloads.UiNoticePayload;
import com.createtelecom.network.TelecomPayloads.WifiActionPayload;
import com.createtelecom.network.TelecomPayloads.WifiScanPayload;
import com.createtelecom.network.TelecomPayloads.TariffEditorSavePayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffActionPayload;
import com.createtelecom.network.TelecomPayloads.ProviderStaffPayload;
import com.createtelecom.network.TelecomPayloads.ProviderRenamePayload;
import com.createtelecom.telecom.TelecomUiService;
import com.createtelecom.telecom.DeviceUiService;
import com.createtelecom.network.TelecomPayloads.DeviceActionPayload;
import com.createtelecom.network.TelecomPayloads.DeviceScreenPayload;
import com.createtelecom.network.TelecomPayloads.RouterSettingsSavePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModPayloads {
    private ModPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");

        registrar.playToClient(PhoneScreenPayload.TYPE, PhoneScreenPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openPhone(payload)));
        registrar.playToClient(TerminalScreenPayload.TYPE, TerminalScreenPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openTerminal(payload)));
        registrar.playToClient(UiNoticePayload.TYPE, UiNoticePayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.notice(payload)));
        registrar.playToClient(DeviceScreenPayload.TYPE, DeviceScreenPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openDevice(payload)));
        registrar.playToClient(WifiScanPayload.TYPE, WifiScanPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openWifi(payload)));
        registrar.playToClient(ProviderStaffPayload.TYPE, ProviderStaffPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openProviderStaff(payload)));
        registrar.playToClient(TowerListPayload.TYPE, TowerListPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openTowerSelect(payload)));
        registrar.playToClient(TariffEditorOpenPayload.TYPE, TariffEditorOpenPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> ClientUiPayloadHandler.openTariffEditor(payload)));

        registrar.playToServer(PhoneActionPayload.TYPE, PhoneActionPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handlePhoneAction(player, payload);
                    }
                }));
        registrar.playToServer(TerminalActionPayload.TYPE, TerminalActionPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handleTerminalAction(player, payload);
                    }
                }));
        registrar.playToServer(DeviceActionPayload.TYPE, DeviceActionPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        DeviceUiService.handleAction(player, payload);
                    }
                }));
        registrar.playToServer(RouterSettingsSavePayload.TYPE, RouterSettingsSavePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        DeviceUiService.handleRouterSettings(player, payload);
                    }
                }));
        registrar.playToServer(WifiActionPayload.TYPE, WifiActionPayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handleWifiAction(player, payload);
                    }
                }));
        registrar.playToServer(TariffEditorSavePayload.TYPE, TariffEditorSavePayload.CODEC, (payload, ctx) ->
                ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handleTariffEditorSave(player, payload);
                    }
                }));
        registrar.playToServer(ProviderStaffActionPayload.TYPE, ProviderStaffActionPayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handleStaffAction(player, payload);
                    }
                }));
        registrar.playToServer(ProviderRenamePayload.TYPE, ProviderRenamePayload.CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        TelecomUiService.handleProviderRename(player, payload);
                    }
                }));
    }
}
