package com.shortsmaster.ai.util

import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.ReturnCode

object FFmpegHelper {

    fun trim(
        inputPath: String,
        outputPath: String,
        startSec: Double,
        endSec: Double,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val cmd = "-y -i \"$inputPath\" -ss $startSec -to $endSec -c copy \"$outputPath\""
        FFmpegKit.executeAsync(cmd) { session ->
            if (ReturnCode.isSuccess(session.returnCode)) {
                onComplete(true, null)
            } else {
                onComplete(false, session.failStackTrace ?: "Trim failed")
            }
        }
    }

    fun split(
        inputPath: String,
        outputA: String,
        outputB: String,
        splitSec: Double,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val cmdA = "-y -i \"$inputPath\" -ss 0 -to $splitSec -c copy \"$outputA\""
        val sessionA = FFmpegKit.execute(cmdA)
        if (!ReturnCode.isSuccess(sessionA.returnCode)) {
            onComplete(false, "Split part A failed")
            return
        }
        val cmdB = "-y -i \"$inputPath\" -ss $splitSec -c copy \"$outputB\""
        val sessionB = FFmpegKit.execute(cmdB)
        if (ReturnCode.isSuccess(sessionB.returnCode)) {
            onComplete(true, null)
        } else {
            onComplete(false, "Split part B failed")
        }
    }

    fun cancel() {
        FFmpegKit.cancel()
    }
}
