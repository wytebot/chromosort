package app.waterrush.gamev1.ui

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*

data class Room(val code: String, val host: String, val level: Int, val max: Int, val status: String, val round: Long, val members: List<String>)
data class Player(val id: String, val name: String, val round: Long, val readyRound: Long, val moves: Long, val seconds: Long, val done: Boolean)

/** A private race room: rooms/{code} holds the settings, rooms/{code}/players/{uid} each player's state. */
class RoomViewModel : ViewModel() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private var listeners = listOf<ListenerRegistration>()

    var room by mutableStateOf<Room?>(null); private set
    var players by mutableStateOf(listOf<Player>()); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var startedRound by mutableLongStateOf(0L)
    private var startedAt = 0L

    val uid get() = auth.currentUser?.uid.orEmpty()
    val isHost get() = room?.host == uid
    val elapsed get() = (System.currentTimeMillis() - startedAt) / 1000

    fun started(round: Long) { startedRound = round; startedAt = System.currentTimeMillis() }

    private fun fail(e: Exception) { busy = false; error = e.message ?: "Something went wrong" }

    private fun signedIn(then: () -> Unit) {
        error = null
        // Without google-services.json there is no Firebase app, and getInstance() throws.
        if (runCatching { auth }.isFailure) { error = "Multiplayer isn't set up yet"; return }
        busy = true
        if (auth.currentUser != null) then()
        else auth.signInAnonymously().addOnSuccessListener { then() }.addOnFailureListener(::fail)
    }

    private fun doc(code: String) = db.collection("rooms").document(code)
    private fun me(code: String) = doc(code).collection("players").document(uid)
    private fun newPlayer(name: String) =
        mapOf("name" to name, "round" to 0L, "readyRound" to 0L, "moves" to 0L, "seconds" to 0L, "done" to false)

    fun host(name: String, level: Int, max: Int) = signedIn {
        // No 0/O or 1/I, so codes are easy to read out.
        val code = (1..6).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")
        db.runTransaction { t ->
            check(!t.get(doc(code)).exists()) { "Code taken, try again" }
            t.set(doc(code), mapOf("hostId" to uid, "level" to level, "max" to max, "status" to "lobby", "round" to 1L, "members" to listOf(uid)))
            t.set(me(code), newPlayer(name))
            null
        }.addOnSuccessListener { listen(code) }.addOnFailureListener(::fail)
    }

    fun join(code: String, name: String) = signedIn {
        db.runTransaction { t ->
            val r = t.get(doc(code))
            val members = r.get("members") as? List<*> ?: emptyList<Any>()
            val problem = when {
                !r.exists() || r.getString("status") == "closed" -> "No room with that code"
                uid in members -> null
                r.getString("status") != "lobby" -> "That race has already started"
                members.size >= (r.getLong("max") ?: 0) -> "That room is full"
                else -> null
            }
            if (problem == null) {
                if (uid !in members) t.update(doc(code), "members", FieldValue.arrayUnion(uid))
                t.set(me(code), newPlayer(name))
            }
            problem
        }.addOnSuccessListener { if (it == null) listen(code) else { busy = false; error = it } }
            .addOnFailureListener(::fail)
    }

    private fun listen(code: String) {
        stop()
        listeners = listOf(
            doc(code).addSnapshotListener { s, e ->
                if (e != null) return@addSnapshotListener fail(e)
                if (s == null || !s.exists()) return@addSnapshotListener
                if (s.getString("status") == "closed") {
                    reset(); error = "The host closed the room"
                    return@addSnapshotListener
                }
                busy = false
                room = Room(
                    code, s.getString("hostId").orEmpty(), (s.getLong("level") ?: 1L).toInt(), (s.getLong("max") ?: 2L).toInt(),
                    s.getString("status").orEmpty(), s.getLong("round") ?: 1L,
                    (s.get("members") as? List<*>)?.filterIsInstance<String>().orEmpty(),
                )
            },
            doc(code).collection("players").addSnapshotListener { s, e ->
                if (e != null) return@addSnapshotListener fail(e)
                players = s?.documents.orEmpty().map {
                    Player(it.id, it.getString("name").orEmpty(), it.getLong("round") ?: 0L, it.getLong("readyRound") ?: 0L,
                        it.getLong("moves") ?: 0L, it.getLong("seconds") ?: 0L, it.getBoolean("done") == true)
                }
            },
        )
    }

    fun ready() { room?.let { me(it.code).update("readyRound", it.round) } }
    fun start() { room?.let { doc(it.code).update("status", "racing").addOnFailureListener(::fail) } }
    fun rematch() { room?.let { doc(it.code).update(mapOf("status" to "lobby", "round" to it.round + 1)) } }

    fun report(moves: Int, done: Boolean) {
        val r = room ?: return
        me(r.code).update(mapOf("round" to r.round, "moves" to moves.toLong(), "seconds" to elapsed, "done" to done))
    }

    fun leave() {
        room?.let {
            if (isHost) doc(it.code).update("status", "closed")
            else {
                me(it.code).delete()
                doc(it.code).update("members", FieldValue.arrayRemove(uid))
            }
        }
        reset()
    }

    private fun stop() { listeners.forEach { it.remove() }; listeners = emptyList() }
    private fun reset() { stop(); room = null; players = emptyList(); busy = false; startedRound = 0 }
    override fun onCleared() = stop()
}
