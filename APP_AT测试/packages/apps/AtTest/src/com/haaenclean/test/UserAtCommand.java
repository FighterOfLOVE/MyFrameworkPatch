package com.haaenclean.test;

import com.android.server.atcommand.AtCommander;
import com.android.server.atcommand.basic.commands.BaseCommand;

public final class UserAtCommand extends BaseCommand {

    private static final String TYPE = "AT";

    public UserAtCommand(AtCommander atCommander) {
        super(TYPE, atCommander);
    }
}
