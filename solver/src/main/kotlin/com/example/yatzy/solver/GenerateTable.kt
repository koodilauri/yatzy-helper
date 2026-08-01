package com.example.yatzy.solver

import java.io.BufferedOutputStream
import java.io.File

/** Builds the EV table and writes it where the app can ship it as an asset. */
fun main(args: Array<String>) {
    val output = File(args.firstOrNull() ?: "yatzy_ev.bin")
    output.parentFile?.mkdirs()

    val threads = Runtime.getRuntime().availableProcessors()
    println("Precomputing ${EvTable.SIZE} states on $threads threads…")

    val started = System.nanoTime()
    var lastReported = -1
    val table = Precompute.run(threads) { percent ->
        if (percent / 10 != lastReported / 10) {
            lastReported = percent
            println("  $percent%")
        }
    }
    val seconds = (System.nanoTime() - started) / 1e9

    BufferedOutputStream(output.outputStream()).use { table.write(it) }

    println("Done in %.1fs -> %s (%.1f MB)".format(seconds, output.path, output.length() / 1e6))
    println("Expected score for an optimally played game: %.4f".format(table.expectedGameScore))
}
