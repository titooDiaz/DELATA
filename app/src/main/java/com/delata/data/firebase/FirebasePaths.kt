package com.delata.data.firebase

object FirebasePaths {
    const val ROOMS = "rooms"
    const val INFO_CONNECTED = ".info/connected"
    const val INFO_SERVER_TIME_OFFSET = ".info/serverTimeOffset"

    fun room(code: String) = "$ROOMS/$code"
    fun publicRoot(code: String) = "${room(code)}/public"
    fun metadata(code: String) = "${publicRoot(code)}/metadata"
    fun settings(code: String) = "${publicRoot(code)}/settings"
    fun players(code: String) = "${publicRoot(code)}/players"
    fun player(code: String, uid: String) = "${players(code)}/$uid"
    fun gameState(code: String) = "${publicRoot(code)}/gameState"
    fun progress(code: String) = "${publicRoot(code)}/progress"
    fun currentResult(code: String) = "${publicRoot(code)}/currentResult"
    fun reactions(code: String) = "${publicRoot(code)}/reactions"
    fun history(code: String) = "${publicRoot(code)}/history"
    fun historyRound(code: String, roundKey: String) = "${history(code)}/$roundKey"

    fun privateRoot(code: String) = "${room(code)}/private"
    fun submissions(code: String, cycle: Int) = "${privateRoot(code)}/submissions/$cycle"
    fun playerSubmissions(code: String, cycle: Int, uid: String) = "${submissions(code, cycle)}/$uid"
    fun playerSubmission(code: String, cycle: Int, uid: String, index: Int) = "${playerSubmissions(code, cycle, uid)}/$index"
    fun questionQueue(code: String, cycle: Int) = "${privateRoot(code)}/questionQueue/$cycle"
    fun votes(code: String, roundKey: String) = "${privateRoot(code)}/votes/$roundKey"
    fun playerVote(code: String, roundKey: String, uid: String) = "${votes(code, roundKey)}/$uid"
    fun predictions(code: String, roundKey: String) = "${privateRoot(code)}/predictions/$roundKey"
    fun playerPrediction(code: String, roundKey: String, uid: String) = "${predictions(code, roundKey)}/$uid"

    fun presence(code: String, uid: String) = "${room(code)}/presence/$uid"
}
