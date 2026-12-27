package com.waterrush.gamev1.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.waterrush.gamev1.data.Progress
import com.waterrush.gamev1.engine.Levels

@Composable
fun Multiplayer(vm: GameViewModel, p: Progress, ads: Ads, exit: () -> Unit, rooms: RoomViewModel = viewModel()) {
    var page by rememberSaveable { mutableStateOf("menu") }
    var name by rememberSaveable { mutableStateOf("") }
    val room = rooms.room
    fun back() {
        when {
            room != null -> { rooms.leave(); page = "menu" }
            page != "menu" -> page = "menu"
            else -> exit()
        }
        rooms.error = null
    }
    BackHandler { back() }

    if (room == null) {
        Page(p, rooms, ::back) {
            when (page) {
                "host" -> HostSetup(rooms, name) { name = it }
                "join" -> JoinSetup(rooms, name) { name = it }
                else -> {
                    Label("PLAY WITH FRIENDS", 26, Gold)
                    Big("HOST A ROOM") { page = "host" }
                    Big("JOIN A ROOM") { page = "join" }
                }
            }
        }
        return
    }

    if (room.status == "lobby") {
        Page(p, rooms, ::back) { Waiting(rooms, room) }
        return
    }

    LaunchedEffect(room.round) {
        if (rooms.startedRound != room.round) {
            rooms.started(room.round)
            vm.open(room.level, race = true)
        }
    }
    if (rooms.startedRound != room.round) return

    LaunchedEffect(vm.game?.moves, vm.win) {
        vm.game?.let { rooms.report(it.moves, vm.win != null) }
    }

    if (vm.win == null) {
        val finished = rooms.players.count { it.done && it.round == room.round }
        GameScreen(vm, p, ads, { back() }, "Race ${room.code} · $finished of ${room.members.size} finished")
    } else {
        Page(p, rooms, ::back) { Results(rooms, room) }
    }
}

@Composable
private fun Page(p: Progress, rooms: RoomViewModel, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Backdrop(!p.lowGraphics) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            GlossButton(Electric, back, Modifier.align(Alignment.Start)) { Label("Back", 14) }
            content()
            if (rooms.busy) CircularProgressIndicator(color = Cyan)
            rooms.error?.let { Label(it, 14, Gold) }
        }
    }
}

@Composable
private fun Big(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    GlossButton(Electric, onClick, Modifier.fillMaxWidth().heightIn(min = 72.dp), enabled) { Label(text, 20) }

@Composable
private fun NameField(name: String, change: (String) -> Unit) =
    OutlinedTextField(name, { change(it.take(16)) }, Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true)

@Composable
private fun HostSetup(rooms: RoomViewModel, name: String, setName: (String) -> Unit) {
    var level by rememberSaveable { mutableIntStateOf(1) }
    var max by rememberSaveable { mutableIntStateOf(4) }
    Label("HOST SETUP", 26, Gold)
    NameField(name, setName)
    OutlinedTextField(
        if (level == 0) "" else level.toString(),
        { level = (it.filter(Char::isDigit).take(4).toIntOrNull() ?: 0).coerceAtMost(Levels.COUNT) },
        Modifier.fillMaxWidth(), label = { Text("Level (1 to ${Levels.COUNT})") }, singleLine = true,
    )
    Label("Max players")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(2, 4, 6, 8).forEach { FilterChip(max == it, { max = it }, { Text("$it") }) }
    }
    Big("CREATE ROOM", name.isNotBlank() && level > 0 && !rooms.busy) { rooms.host(name.trim(), level, max) }
}

@Composable
private fun JoinSetup(rooms: RoomViewModel, name: String, setName: (String) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    Label("JOIN A ROOM", 26, Gold)
    NameField(name, setName)
    OutlinedTextField(
        code, { code = it.uppercase().filter(Char::isLetterOrDigit).take(6) },
        Modifier.fillMaxWidth(), label = { Text("Room code") }, singleLine = true,
    )
    Big("JOIN", name.isNotBlank() && code.length == 6 && !rooms.busy) { rooms.join(code, name.trim()) }
}

@Composable
private fun Waiting(rooms: RoomViewModel, room: Room) {
    val players = rooms.players.filter { it.id in room.members }
    val others = players.filter { it.id != room.host }
    val mine = players.find { it.id == rooms.uid }
    Label("ROOM CODE", 16)
    Label(room.code, 40, Gold)
    Label("Level ${room.level} · ${players.size} of ${room.max} players")
    players.forEach {
        val tag = if (it.id == room.host) "HOST" else if (it.readyRound == room.round) "READY" else "not ready"
        Label("${it.name}${if (it.id == rooms.uid) " (you)" else ""}: $tag")
    }
    if (rooms.isHost) {
        Big("START RACE", others.isNotEmpty() && others.all { it.readyRound == room.round }) { rooms.start() }
    } else {
        val ready = mine?.readyRound == room.round
        Big(if (ready) "WAITING FOR HOST" else "I'M READY", !ready) { rooms.ready() }
    }
}

@Composable
private fun Results(rooms: RoomViewModel, room: Room) {
    Label("RACE RESULTS", 26, Gold)
    val players = rooms.players.filter { it.id in room.members }
    val done = players.filter { it.done && it.round == room.round }.sortedWith(compareBy({ it.seconds }, { it.moves }))
    done.forEachIndexed { i, it -> Label("${i + 1}. ${it.name}: ${it.seconds}s, ${it.moves} moves") }
    (players - done.toSet()).forEach { Label("${it.name}: still racing", 14) }
    if (rooms.isHost) Big("BACK TO LOBBY") { rooms.rematch() }
    else Label("The host can start another race", 14)
}
