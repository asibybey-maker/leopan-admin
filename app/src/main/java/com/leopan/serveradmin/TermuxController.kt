package com.leopan.serveradmin

import android.content.Context
import android.content.Intent

object TermuxController {

    private const val TERMUX_PACKAGE = "com.termux"
    private const val BASH =
        "/data/data/com.termux/files/usr/bin/bash"

    private fun execute(context: Context, command: String) {
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setClassName(
                TERMUX_PACKAGE,
                "com.termux.app.RunCommandService"
            )
            putExtra("com.termux.RUN_COMMAND_PATH", BASH)
            putExtra(
                "com.termux.RUN_COMMAND_ARGUMENTS",
                arrayOf("-lc", command)
            )
            putExtra(
                "com.termux.RUN_COMMAND_WORKDIR",
                "/data/data/com.termux/files/home"
            )
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        }

        context.startService(intent)
    }

    fun prepare(context: Context) {
        execute(
            context,
            "mkdir -p ~/.termux && " +
            "grep -q allow-external-apps ~/.termux/termux.properties || " +
            "echo 'allow-external-apps=true' >> ~/.termux/termux.properties; " +
            "termux-reload-settings"
        )
    }

    fun startServer(context: Context) {
        execute(
            context,
            "tmux kill-session -t sunucu 2>/dev/null; " +
            "tmux new -d -s sunucu " +
            "'cd ~/leopan-server && while true; do node server.js >> server.log 2>&1; sleep 2; done'; " +
            "termux-wake-lock"
        )
    }

    fun stopServer(context: Context) {
        execute(
            context,
            "tmux kill-session -t sunucu 2>/dev/null; termux-wake-unlock"
        )
    }

    fun startFunnel(context: Context) {
        execute(context, "tailscale funnel --bg 3000")
    }

    fun restartServer(context: Context) {
        execute(
            context,
            "tmux kill-session -t sunucu 2>/dev/null; " +
            "tmux new -d -s sunucu " +
            "'cd ~/leopan-server && while true; do node server.js >> server.log 2>&1; sleep 2; done'"
        )
    }
}
