package com.kdf.studio.terminal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TerminalEngine @Inject constructor() {

    suspend fun executeCommand(command: String): String = withContext(Dispatchers.IO) {
        val output = StringBuilder()
        try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }
            process.waitFor()
        } catch (e: Exception) {
            output.append("Error de ejecución: ").append(e.localizedMessage)
        }
        output.toString()
    }
}
