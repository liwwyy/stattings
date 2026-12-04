package com.roxiun.mellow.commands;

import com.roxiun.mellow.api.pika.PikaNetwork;
import com.roxiun.mellow.util.ChatUtils;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

public final class PikaBedwarsCommand extends CommandBase {
    @Override public String getCommandName() { return "pbw"; }
    @Override public String getCommandUsage(ICommandSender sender) { return "/pbw <username>"; }
    @Override public int getRequiredPermissionLevel() { return 0; }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String message = args.length == 1
            ? PikaNetwork.INSTANCE.lookupMessage(args[0])
            : "§7Usage: " + getCommandUsage(sender);
        ChatUtils.sendCommandMessage(sender, message);
    }
}
