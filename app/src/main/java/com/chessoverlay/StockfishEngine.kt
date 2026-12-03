package com.chessoverlay

import android.content.Context
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class EngineResult(val move: String, val eval: String, val mateChance: Int)

class StockfishEngine(context: Context) {

    private var process: Process? = null
    private var writer: OutputStreamWriter? = null
    private var reader: BufferedReader? = null

    init {
        // Copy binary stockfish dari assets ke internal storage
        val sfFile = File(context.filesDir, "stockfish")
        if (!sfFile.exists()) {
            context.assets.open("stockfish").use { input ->
                sfFile.outputStream().use { out -> input.copyTo(out) }
            }
            sfFile.setExecutable(true)
        }

        process = ProcessBuilder(sfFile.absolutePath).redirectErrorStream(true).start()
        writer = OutputStreamWriter(process!!.outputStream)
        reader = BufferedReader(InputStreamReader(process!!.inputStream))

        send("uci")
        waitFor("uciok")
        send("isready")
        waitFor("readyok")
    }

    private fun send(cmd: String) {
        writer?.apply { write("$cmd\n"); flush() }
    }

    private fun waitFor(token: String) {
        var line: String?
        do { line = reader?.readLine() } while (line != null && !line.contains(token))
    }

    fun analyze(fen: String, depth: Int = 18): EngineResult {
        send("position fen $fen")
        send("go depth $depth")

        var bestMove = ""
        var lastEval = "0.00"
        var mateChance = 0

        while (true) {
            val line = reader?.readLine() ?: break
            if (line.startsWith("info") && line.contains("score")) {
                val cp = Regex("score cp (-?\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull()
                val mate = Regex("score mate (-?\\d+)").find(line)?.groupValues?.get(1)?.toIntOrNull()
                if (mate != null) {
                    lastEval = "M$mate"
                    mateChance = if (mate > 0) 100 else 0
                } else if (cp != null) {
                    lastEval = String.format("%+.2f", cp / 100f)
                    mateChance = cpToMateChance(cp)
                }
            }
            if (line.startsWith("bestmove")) {
                bestMove = line.split(" ")[1]
                break
            }
        }
        return EngineResult(bestMove, lastEval, mateChance)
    }

    private fun cpToMateChance(cp: Int): Int {
        // Konversi eval centipawn ke perkiraan peluang mate.
        // Band ini heuristik, disetel biar +3 ≈ 60%, +6 ≈ 85%.
        return when {
            cp >= 600 -> 88
            cp >= 400 -> 72
            cp >= 300 -> 60
            cp >= 150 -> 42
            cp >= 50 -> 28
            cp >= 0 -> 15
            cp >= -100 -> 8
            else -> 2
        }
    }

    fun close() {
        send("quit")
        process?.destroy()
    }
}
