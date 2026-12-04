package com.durpalla.booking.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.durpalla.booking.R
import com.durpalla.booking.core.*
import com.durpalla.booking.l10n.t
import com.durpalla.booking.ui.components.*
import com.durpalla.booking.ui.nav.LocalContainer
import com.durpalla.booking.ui.nav.LocalNav
import com.durpalla.booking.ui.nav.Routes
import com.durpalla.booking.ui.theme.Brand
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Enforces 6:00 AM – 10:00 PM boat operating window (mirrors web `lib/boatServiceHours.ts` & Flutter `boat_service_hours.dart`). */
object BoatServiceHours {
    const val OPEN_HOUR = 6
    const val CLOSE_HOUR = 22
    fun isWithinServiceHours(startHour: Int, endHour: Int): Boolean =
        startHour in OPEN_HOUR..CLOSE_HOUR && endHour in OPEN_HOUR..CLOSE_HOUR && endHour > startHour
}

@Composable
fun BoatListScreen(query: String = "", startsAt: String = "", endsAt: String = "") {
    val c = LocalContainer.current
    val nav = LocalNav.current
    var selectedType by remember { mutableStateOf("") }
    val start = startsAt.ifBlank { LocalDate.now().atTime(9, 0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
    val end = endsAt.ifBlank { LocalDate.now().plusDays(1).atTime(18, 0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
    val effectiveQuery = listOf(query.trim(), selectedType.trim()).filter { it.isNotEmpty() }.joinToString(" ")
    val vm = rememberLoad("boats-$effectiveQuery-$start-$end") { c.boats.search(effectiveQuery.ifBlank { null }, start, end) }
    val state by vm.state.collectAsState()
    val boatTypes = listOf(
        "" to R.string.boat_type_all,
        "House Boat" to R.string.boat_type_house,
        "Speed Boat" to R.string.boat_type_speed,
        "Steamer" to R.string.boat_type_steamer,
        "Fishing Boat" to R.string.boat_type_fishing,
    )

    Scaffold(
        topBar = {
            DTopBar(
                t(R.string.svc_boat),
                onBack = nav::back,
                actions = {
                    TextButton(onClick = { nav.go(Routes.BOAT_MY_REQUESTS) }) {
                        Icon(Icons.Default.ListAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(t(R.string.my_trip_requests))
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { nav.go(Routes.boatCustomTrip()) }) {
                Text(t(R.string.custom_trip))
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad)) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                boatTypes.forEach { (key, labelRes) ->
                    FilterChip(selectedType == key, { selectedType = key }, { Text(t(labelRes)) })
                }
            }
            Box(Modifier.weight(1f)) {
                when (val s = state) {
                    Load.Loading -> LoadingList()
                    is Load.Err -> ErrorState(s.message) { vm.reload() }
                    is Load.Ok -> {
                        val filtered = if (selectedType.isEmpty()) s.value else s.value.filter { e ->
                            val hay = "${e.title} ${e.location} ${e.duration} ${e.raw.str("boat_type", "category", "description")}"
                            hay.contains(selectedType, ignoreCase = true)
                        }.ifEmpty { s.value }
                        if (filtered.isEmpty()) {
                            EmptyState(Icons.Default.DirectionsBoat, t(R.string.no_boats_found), t(R.string.no_boats_body))
                        } else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(filtered, key = { it.id }) { e ->
                                SoftCard(onClick = { nav.go(Routes.boatDetails(e.id, start, end)) }) {
                                    if (e.photoUrl != null) {
                                        AsyncImage(e.photoUrl, null, Modifier.fillMaxWidth().height(150.dp), contentScale = ContentScale.Crop)
                                    }
                                    Column(Modifier.padding(14.dp)) {
                                        Text(e.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${e.location} • ${e.duration}", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
                                        Text(money(e.price), color = Brand.AmberDark, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoatDetailsScreen(id: Int, startsAt: String, endsAt: String) {
    val c = LocalContainer.current
    val nav = LocalNav.current
    val vm = rememberLoad("boat-$id") { c.boats.details(id) }
    val state by vm.state.collectAsState()
    var guests by remember { mutableIntStateOf(2) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val self = Routes.boatDetails(id, startsAt, endsAt)

    Scaffold(topBar = { DTopBar(t(R.string.svc_boat), onBack = nav::back) }) { pad ->
        when (val s = state) {
            Load.Loading -> Box(Modifier.padding(pad)) { LoadingList() }
            is Load.Err -> Box(Modifier.padding(pad)) { ErrorState(s.message) { vm.reload() } }
            is Load.Ok -> {
                val d = s.value
                val packages = d.a("packages").objects()
                var selectedPkgId by remember(d) { mutableStateOf(packages.firstOrNull()?.i("id")) }
                Column(
                    Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(d.str("name", "title", default = t(R.string.boat_numbered, id)), style = MaterialTheme.typography.headlineSmall)
                    Text(d.str("description", "details"), color = Brand.Muted)
                    if (packages.isNotEmpty()) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            packages.forEach { pkg ->
                                val pid = pkg.i("id") ?: return@forEach
                                val pTitle = pkg.str("name", "title", default = "#$pid")
                                FilterChip(selectedPkgId == pid, { selectedPkgId = pid }, { Text("$pTitle • ${money(pkg.d("price", "fare"))}") })
                            }
                        }
                    }
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(t(R.string.full_name)) })
                    OutlinedTextField(mobile, { mobile = it }, Modifier.fillMaxWidth(), label = { Text(t(R.string.mobile_number)) })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(R.string.guests), Modifier.weight(1f))
                        IconButton({ if (guests > 1) guests-- }) { Text("-") }
                        Text("$guests")
                        IconButton({ guests++ }) { Text("+") }
                    }
                    val callTripId = d.i("driver_trip_id", "driverTripId")
                    if (callTripId != null) {
                        CallDriverButton(
                            tripId = callTripId,
                            driverName = d.str("driver_name", "name", "title", default = t(R.string.call_driver)),
                            tripActive = true,
                        )
                        CallLogSection(callTripId, tripCallLog = d.a("callLog").objects())
                    }
                    err?.let { Text(it, color = Brand.Error) }
                    val guestErr = t(R.string.guest_name_mobile_required)
                    GradientButton(t(R.string.book_now), Modifier.fillMaxWidth(), loading = loading) {
                        if (!nav.ensureAuth(self)) return@GradientButton
                        if (name.isBlank() || mobile.isBlank()) {
                            err = guestErr
                            return@GradientButton
                        }
                        scope.launch {
                            loading = true
                            err = null
                            runCatching {
                                val rentalMode = d.str("rental_mode", default = if (selectedPkgId != null) "package" else "day")
                                c.boats.quote(
                                    jsonOf(
                                        "boat_id" to id,
                                        "rental_mode" to rentalMode,
                                        "starts_at" to startsAt,
                                        "ends_at" to endsAt,
                                        "guests" to guests,
                                        "package_id" to selectedPkgId,
                                    ),
                                )
                                val hold = c.boats.hold(
                                    boatId = id,
                                    rentalMode = rentalMode,
                                    startsAt = startsAt,
                                    endsAt = endsAt,
                                    guests = guests,
                                    guestName = name.trim(),
                                    guestMobile = mobile.trim(),
                                    packageId = selectedPkgId,
                                )
                                val holdId = hold.o("data").i("hold_id", "id") ?: hold.i("hold_id")
                                    ?: throw ApiException(AppCtx.str(R.string.err_hold_failed))
                                val conf = c.boats.confirm(holdId, name.trim(), mobile.trim())
                                val bid = conf.o("data").i("booking_id", "order_id", "id") ?: conf.i("booking_id")
                                    ?: throw ApiException(AppCtx.str(R.string.err_booking_id_short))
                                val amt = conf.o("data").d("total_payable", "amount", "total")
                                    ?: d.d("price", "price_from") ?: 0.0
                                bid to amt
                            }.onSuccess { (bid, amt) -> nav.go(Routes.payment(bid, amt)) }
                                .onFailure { err = it.message }
                            loading = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoatCustomTripScreen() {
    val c = LocalContainer.current
    val nav = LocalNav.current
    val vm = rememberLoad("boat-stoppages") { c.boats.stoppages() }
    val state by vm.state.collectAsState()
    var selected by remember { mutableStateOf(setOf<Int>()) }
    var boardingId by remember { mutableStateOf<Int?>(null) }
    var destinationId by remember { mutableStateOf<Int?>(null) }
    var tripDate by remember {
        val now = LocalDateTime.now(ZoneId.of("Asia/Dhaka"))
        mutableStateOf(now.toLocalDate().plusDays(if (now.hour >= 9) 1 else 0).toString())
    }
    var startHour by remember { mutableIntStateOf(9) }
    var endHour by remember { mutableIntStateOf(startHour + 1) }
    var guests by remember { mutableIntStateOf(4) }
    var notes by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val serviceHoursErr = t(R.string.boat_service_hours_blocked)

    Scaffold(
        topBar = {
            DTopBar(
                t(R.string.custom_boat_trip),
                onBack = nav::back,
                actions = {
                    TextButton(onClick = { nav.go(Routes.BOAT_MY_REQUESTS) }) {
                        Text(t(R.string.my_trip_requests))
                    }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .dismissKeyboardOnTap()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DateField(t(R.string.journey_date), tripDate, Modifier.fillMaxWidth()) { tripDate = it }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftCard(Modifier.weight(1f)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${t(R.string.starts)}: ${startHour}:00", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        IconButton({ if (startHour > 0) startHour-- }) { Text("-") }
                        IconButton({ if (startHour < 23) startHour++ }) { Text("+") }
                    }
                }
                SoftCard(Modifier.weight(1f)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${t(R.string.ends)}: ${endHour}:00", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        IconButton({ if (endHour > 0) endHour-- }) { Text("-") }
                        IconButton({ if (endHour < 23) endHour++ }) { Text("+") }
                    }
                }
            }
            if (!BoatServiceHours.isWithinServiceHours(startHour, endHour)) {
                Text(serviceHoursErr, color = Brand.Error, style = MaterialTheme.typography.bodySmall)
            }
            when (val s = state) {
                Load.Loading -> LoadingList(2)
                is Load.Err -> ErrorState(s.message) { vm.reload() }
                is Load.Ok -> {
                    val stops = s.value.mapNotNull { stop -> stop.i("id")?.let { it to stop.str("name", "title") } }
                    if (stops.size < 2) {
                        Text(t(R.string.boat_route_unavailable))
                    } else {
                        BoatStopPicker(t(R.string.boarding_point), stops.filter { it.first != destinationId }, boardingId) {
                            boardingId = it
                            selected = selected - it
                        }
                        BoatStopPicker(t(R.string.boat_destination), stops.filter { it.first != boardingId }, destinationId) {
                            destinationId = it
                            selected = selected - it
                        }
                        val intermediateStops = stops.filter { it.first != boardingId && it.first != destinationId }
                        if (boardingId != null && destinationId != null && intermediateStops.isNotEmpty()) {
                            Text(t(R.string.boat_other_stops), style = MaterialTheme.typography.titleMedium)
                            intermediateStops.forEach { (id, name) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(id in selected, { selected = if (it) selected + id else selected - id })
                                    Text(name)
                                }
                            }
                        }
                    }
                }
            }
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text(t(R.string.notes_optional)) })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t(R.string.guests), Modifier.weight(1f))
                IconButton({ if (guests > 1) guests-- }) { Text("-") }
                Text("$guests")
                IconButton({ guests++ }) { Text("+") }
            }
            err?.let { Text(it, color = Brand.Error) }
            GradientButton(
                t(R.string.request_bids),
                Modifier.fillMaxWidth(),
                enabled = boardingId != null && destinationId != null && BoatServiceHours.isWithinServiceHours(startHour, endHour),
                loading = loading,
            ) {
                if (!nav.ensureAuth(Routes.boatCustomTrip())) return@GradientButton
                val boarding = boardingId ?: return@GradientButton
                val destination = destinationId ?: return@GradientButton
                if (!BoatServiceHours.isWithinServiceHours(startHour, endHour)) {
                    err = serviceHoursErr
                    return@GradientButton
                }
                val date = LocalDate.parse(tripDate)
                val start = date.atTime(startHour, 0)
                if (!start.isAfter(LocalDateTime.now(ZoneId.of("Asia/Dhaka")))) {
                    err = AppCtx.str(R.string.boat_start_future)
                    return@GradientButton
                }
                val starts = start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                val ends = date.atTime(endHour, 0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                scope.launch {
                    loading = true
                    err = null
                    runCatching {
                        c.boats.createTripRequest(listOf(boarding) + selected + destination, starts, ends, guests, notes.ifBlank { null })
                    }.onSuccess { response ->
                        val id = response.o("data").i("id") ?: response.i("id")
                        nav.go(id?.let(Routes::boatRequestDetails) ?: Routes.BOAT_MY_REQUESTS)
                    }.onFailure { err = it.message }
                    loading = false
                }
            }
        }
    }
}

@Composable
private fun BoatStopPicker(label: String, stops: List<Pair<Int, String>>, selected: Int?, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stops.firstOrNull { it.first == selected }?.second ?: t(R.string.boat_select_stop))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                stops.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        onSelect(id)
                        expanded = false
                    })
                }
            }
        }
    }
}

private fun parseDateTimeOrNull(raw: String?): LocalDateTime? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    val dateTimeFormats = listOf(
        DateTimeFormatter.ISO_DATE_TIME,
        DateTimeFormatter.ISO_LOCAL_DATE_TIME,
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"),
        DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.US),
    )
    for (f in dateTimeFormats) {
        val dt = runCatching { LocalDateTime.parse(trimmed, f) }.getOrNull()
        if (dt != null) return dt
    }
    val d = runCatching { LocalDate.parse(trimmed.take(10)) }.getOrNull()
    if (d != null) return d.atStartOfDay()
    return null
}

private fun hasExplicitTime(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    return raw.contains(":")
}

private fun formatHumanDateTime(startsAt: String, endsAt: String? = null): String {
    if (startsAt.isBlank()) return ""
    val startDt = parseDateTimeOrNull(startsAt)
    val endDt = parseDateTimeOrNull(endsAt)
    val hasStartTime = hasExplicitTime(startsAt)
    val hasEndTime = hasExplicitTime(endsAt)
    val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    return when {
        startDt != null && endDt != null -> {
            val startDateStr = startDt.format(dateFormatter)
            if (startDt.toLocalDate() == endDt.toLocalDate()) {
                if (hasStartTime && hasEndTime) {
                    val startTimeStr = startDt.format(timeFormatter)
                    val endTimeStr = endDt.format(timeFormatter)
                    "$startDateStr, $startTimeStr – $endTimeStr"
                } else if (hasStartTime) {
                    "$startDateStr, ${startDt.format(timeFormatter)}"
                } else {
                    startDateStr
                }
            } else {
                val endDateStr = endDt.format(dateFormatter)
                if (hasStartTime && hasEndTime) {
                    "$startDateStr, ${startDt.format(timeFormatter)} – $endDateStr, ${endDt.format(timeFormatter)}"
                } else {
                    "$startDateStr – $endDateStr"
                }
            }
        }
        startDt != null -> {
            val startDateStr = startDt.format(dateFormatter)
            if (hasStartTime) {
                "$startDateStr, ${startDt.format(timeFormatter)}"
            } else {
                startDateStr
            }
        }
        else -> startsAt
    }
}

@Composable
fun BoatMyTripRequestsScreen() {
    val c = LocalContainer.current
    val nav = LocalNav.current
    val vm = rememberLoad("my-boat-requests") { c.boats.listTripRequests() }
    val state by vm.state.collectAsState()
    val scope = rememberCoroutineScope()
    var cancelTarget by remember { mutableStateOf<Int?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    var cancelError by remember { mutableStateOf<String?>(null) }
    val cancelFailed = t(R.string.boat_cancel_request_failed)
    cancelTarget?.let { requestId ->
        AlertDialog(
            onDismissRequest = { if (!cancelling) cancelTarget = null },
            title = { Text(t(R.string.cancel_request)) },
            text = { Text(cancelError ?: t(R.string.boat_cancel_request_confirm)) },
            confirmButton = {
                TextButton(enabled = !cancelling, onClick = {
                    scope.launch {
                        cancelling = true
                        cancelError = null
                        runCatching { c.boats.cancelTripRequest(requestId) }
                            .onSuccess { cancelTarget = null; vm.reload() }
                            .onFailure { cancelError = it.message ?: cancelFailed }
                        cancelling = false
                    }
                }) { Text(t(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(enabled = !cancelling, onClick = { cancelTarget = null }) { Text(t(R.string.cancel)) }
            },
        )
    }


    Scaffold(
        topBar = { DTopBar(t(R.string.my_trip_requests), onBack = nav::back) },
        floatingActionButtonPosition = FabPosition.End,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(t(R.string.request_trip)) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = { nav.go(Routes.boatCustomTrip()) },
                shape = CircleShape,
            )
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (val s = state) {
                Load.Loading -> LoadingList()
                is Load.Err -> ErrorState(s.message) { vm.reload() }
                is Load.Ok -> if (s.value.isEmpty()) {
                    EmptyState(Icons.Default.DirectionsBoat, t(R.string.no_trip_requests), t(R.string.no_boats_body))
                } else LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(s.value) { req ->
                        val reqId = req.i("id") ?: return@items
                        val rawStatus = req.str("status", default = "open").lowercase()
                        val starts = req.str("starts_at", "date", "schedule_date")
                        val ends = req.str("ends_at", "end_date")
                        val expiresAt = req.str("expires_at", "expiry_time")
                        val guests = req.i("guests") ?: 1

                        val startDt = parseDateTimeOrNull(starts)
                        val endDt = parseDateTimeOrNull(ends)
                        val expiresDt = parseDateTimeOrNull(expiresAt)
                        val now = LocalDateTime.now()

                        val isAwarded = rawStatus in listOf("awarded", "confirmed", "accepted")
                        val isCancelled = rawStatus in listOf("cancelled", "canceled")
                        val isExpired = !isAwarded && (rawStatus == "expired" ||
                            (expiresDt != null && now.isAfter(expiresDt)) ||
                            (expiresDt == null && endDt != null && (if (hasExplicitTime(ends)) now.isAfter(endDt) else now.toLocalDate().isAfter(endDt.toLocalDate()))) ||
                            (expiresDt == null && endDt == null && startDt != null && (if (hasExplicitTime(starts)) now.isAfter(startDt) else now.toLocalDate().isAfter(startDt.toLocalDate()))))

                        val displayStatus = when {
                            isCancelled -> t(R.string.cancelled)
                            isExpired -> t(R.string.auto_cancelled)
                            isAwarded -> "Awarded"
                            else -> rawStatus.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        }

                        SoftCard(onClick = { nav.go(Routes.boatRequestDetails(reqId)) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val dateTimeLabel = formatHumanDateTime(starts, ends)
                                    Text(
                                        "#$reqId • $dateTimeLabel",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    when {
                                        isCancelled || isExpired -> Pill(
                                            displayStatus,
                                            bg = Color(0xFFFEE2E2),
                                            fg = Brand.Error,
                                        )
                                        isAwarded -> Pill(
                                            displayStatus,
                                            bg = Color(0xFFDCFCE7),
                                            fg = Brand.Success,
                                        )
                                        else -> Pill(displayStatus)
                                    }
                                }
                                Text("${t(R.string.guests)}: $guests • ${req.str("notes")}", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
                                if (!isCancelled && !isExpired && !isAwarded && rawStatus == "open") {
                                    TextButton(
                                        onClick = { cancelError = null; cancelTarget = reqId },
                                    ) {
                                        Text(t(R.string.cancel_request), color = Brand.Error)
                                    }
                                }
                                TextButton(onClick = { nav.go(Routes.boatRequestDetails(reqId)) }) {
                                    Text(t(R.string.trip_details))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoatTripRequestDetailsScreen(requestId: Int, selectedBidId: Int = 0, bidAction: String = "") {
    val c = LocalContainer.current
    val nav = LocalNav.current
    val vm = rememberLoad("boat-request-$requestId") {
        val detail = c.boats.tripRequest(requestId)
        val stopIds = detail.a("stoppage_ids").orEmpty().mapNotNull { (it as? JsonPrimitive)?.intOrNull }
        val savedStops = detail.a("stoppages").objects()
        val stops = if (savedStops.isEmpty() && stopIds.isNotEmpty()) c.boats.stoppages() else savedStops
        val namesById = stops.mapNotNull { stop ->
            stop.i("id", "stoppage_id")?.let { it to stop.str("name") }
        }.toMap()
        detail to stopIds.map { namesById[it]?.takeIf(String::isNotBlank) }
    }
    val state by vm.state.collectAsState()
    var acceptedBidIds by remember { mutableStateOf(setOf<Int>()) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { DTopBar(t(R.string.trip_details), onBack = nav::back) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val loaded = state) {
                Load.Loading -> LoadingList()
                is Load.Err -> ErrorState(loaded.message) { vm.reload() }
                is Load.Ok -> {
                    val (detail, stops) = loaded.value
                    val unknown = t(R.string.boat_stop_unavailable)
                    val starts = detail.str("starts_at")
                    val ends = detail.str("ends_at")
                    val now = LocalDateTime.now(ZoneId.of("Asia/Dhaka"))
                    val departure = parseDateTimeOrNull(starts)
                    val expires = parseDateTimeOrNull(detail.str("expires_at"))
                    val reminders = detail.o("driver_reminders")
                    val pending = reminders?.b("pending") ?: (detail.str("status") == "open" &&
                        departure?.isAfter(now) == true && (expires == null || expires.isAfter(now)))
                    val status = when (detail.str("status")) {
                        "open" -> t(if (pending) R.string.boat_request_pending else R.string.auto_cancelled)
                        "cancelled" -> t(R.string.cancelled)
                        "expired" -> t(R.string.auto_cancelled)
                        "awarded", "accepted", "confirmed" -> t(R.string.boat_request_awarded)
                        else -> null
                    }
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(t(R.string.boat_request_number, requestId), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                                status?.let { Pill(it) }
                            }
                            Text(formatHumanDateTime(starts, ends), style = MaterialTheme.typography.bodyMedium)
                            Text("${t(R.string.guests)}: ${detail.i("guests") ?: 1}", color = Brand.Muted)
                            detail.str("notes").takeIf(String::isNotBlank)?.let { Text(it, color = Brand.Muted) }
                        }
                    }
                    SoftCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(t(R.string.boat_request_itinerary), style = MaterialTheme.typography.titleMedium)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(R.string.boarding_point), style = MaterialTheme.typography.labelLarge, color = Brand.Muted)
                                Text(stops.firstOrNull() ?: unknown)
                            }
                            if (stops.size > 2) {
                                HorizontalDivider()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(t(R.string.boat_other_stops), style = MaterialTheme.typography.labelLarge, color = Brand.Muted)
                                    stops.drop(1).dropLast(1).forEach { Text(it ?: unknown) }
                                }
                            }
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(R.string.boat_destination), style = MaterialTheme.typography.labelLarge, color = Brand.Muted)
                                Text(if (stops.size > 1) stops.last() ?: unknown else unknown)
                            }
                        }
                    }

                    if (pending) {
                        reminders?.let { DriverReminderAction(requestId, it) }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(t(R.string.bids), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { error = null; vm.reload() }) { Text(t(R.string.boat_refresh_bids)) }
                    }
                    error?.let { Text(it, color = Brand.Error) }
                    val bids = detail.a("bids").objects()
                    if (bids.isEmpty()) {
                        Text(t(R.string.boat_no_bids_yet), color = Brand.Muted)
                    } else {
                        BoatBidsList(
                            driverTripId = detail.i("driver_trip_id"),
                            bids = bids,
                            selectedBidId = selectedBidId,
                            bidAction = bidAction,
                            onDeclined = { vm.reload() },
                            acceptedBidIds = acceptedBidIds,
                            canAccept = pending,
                            onAccepted = { bidId, bookingId, amount ->
                                acceptedBidIds = acceptedBidIds + bidId
                                vm.reload()
                                nav.go(Routes.payment(bookingId, amount))
                            },
                            onMockAccepted = { bidId -> acceptedBidIds = acceptedBidIds + bidId },
                            onError = { error = it },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverReminderAction(requestId: Int, reminder: JsonObject) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var state by remember(requestId, reminder) { mutableStateOf(reminder) }
    var sending by remember(requestId) { mutableStateOf(false) }
    var sent by remember(requestId) { mutableStateOf(false) }
    var error by remember(requestId) { mutableStateOf<String?>(null) }
    val remaining = state.i("remaining") ?: 0
    val seconds = state.i("retry_after_seconds") ?: 0
    val deadline = remember(state) { SystemClock.elapsedRealtime() + seconds * 1000L }
    val countdown by produceState(seconds, deadline) {
        while (true) {
            value = ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0).toInt()
            if (value == 0) break
            delay(250)
        }
    }
    SoftCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t(R.string.boat_reminders_remaining, remaining), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !sending && remaining > 0 && countdown == 0,
                onClick = {
                    sending = true
                    sent = false
                    error = null
                    scope.launch {
                        try {
                            val result = c.boats.notifyTripRequestDrivers(requestId)
                            if (result != null) state = result
                            sent = true
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = failure.message ?: AppCtx.str(R.string.boat_driver_reminder_error)
                        } finally {
                            sending = false
                        }
                    }
                },
            ) {
                Text(t(if (sending) R.string.boat_driver_reminder_sending else R.string.boat_notify_drivers))
            }
            if (remaining == 0) {
                Text(t(R.string.boat_reminder_limit), style = MaterialTheme.typography.bodySmall)
            } else if (countdown > 0) {
                Text(t(R.string.boat_reminder_countdown, countdown / 60, countdown % 60), style = MaterialTheme.typography.bodySmall)
            }
            if (sent) Text(t(R.string.boat_driver_reminder_sent), color = Brand.Success)
            error?.let { Text(it, color = Brand.Error) }
        }
    }
}

@Composable
private fun BoatBidsList(
    driverTripId: Int?,
    bids: List<JsonObject>,
    acceptedBidIds: Set<Int>,
    canAccept: Boolean = true,
    onAccepted: (Int, Int, Double) -> Unit,
    onMockAccepted: (Int) -> Unit,
    onError: (String?) -> Unit,
    selectedBidId: Int,
    bidAction: String,
    onDeclined: () -> Unit,
) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var loadingBid by remember { mutableStateOf<Int?>(null) }

    var pendingAction by remember(selectedBidId, bidAction) {
        mutableStateOf(if (selectedBidId > 0 && bidAction in listOf("accept", "decline")) selectedBidId to bidAction else null)
    }

    bids.forEach { b ->
        val bidId = b.i("id") ?: return@forEach
        val status = b.str("status").lowercase()
        val acceptable = status in listOf("pending", "open", "") && canAccept && acceptedBidIds.isEmpty()
        val accepted = status in listOf("accepted", "confirmed") || acceptedBidIds.contains(bidId)
        val driverName = b.str("driver_name", "boat_name", "operator", default = t(R.string.call_driver))
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(money(b.d("amount", "price", "fare")), fontWeight = FontWeight.Bold)
                Text(b.str("driver_name", "boat_title", "boat_name", "operator", default = "#$bidId"))
                b.str("message").takeIf(String::isNotBlank)?.let { Text(it, color = Brand.Muted) }
                if (status.isNotBlank()) Text(status.replaceFirstChar { it.titlecase() }, color = Brand.Muted)
                if (acceptable) {
                    GradientButton(t(R.string.accept_bid), Modifier.fillMaxWidth(), enabled = loadingBid == null, loading = loadingBid == bidId) {
                        pendingAction = bidId to "accept"
                    }
                    TextButton(enabled = loadingBid == null, onClick = { pendingAction = bidId to "decline" }) {
                        Text(t(R.string.decline_bid))
                    }
                    val action = pendingAction?.takeIf { it.first == bidId }?.second
                    if (action != null) {
                        val accepting = action == "accept"
                        AlertDialog(
                            onDismissRequest = { pendingAction = null },
                            title = { Text(t(if (accepting) R.string.accept_bid else R.string.decline_bid)) },
                            text = { Text(t(if (accepting) R.string.boat_accept_bid_confirm else R.string.boat_decline_bid_confirm)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    pendingAction = null
                                    scope.launch {
                                        loadingBid = bidId
                                        onError(null)
                                        if (accepting) {
                                            runCatching {
                                                val hold = c.boats.acceptBid(bidId)
                                                val holdId = hold.o("data").i("hold_id", "id") ?: hold.i("hold_id")
                                                    ?: throw ApiException(AppCtx.str(R.string.err_no_hold))
                                                val user = c.session.user.value
                                                val conf = c.boats.confirm(holdId, user.str("name", default = AppCtx.str(R.string.guest)), user.str("mobile", "phone"))
                                                val bookingId = conf.o("data").i("booking_id", "order_id", "id")
                                                    ?: throw ApiException(AppCtx.str(R.string.err_no_booking))
                                                bookingId to (conf.o("data").d("total_payable", "amount") ?: 0.0)
                                            }.onSuccess { (bookingId, amount) -> onAccepted(bidId, bookingId, amount) }
                                                .onFailure {
                                                    if (com.durpalla.booking.BuildConfig.USE_MOCK_CALLS) onMockAccepted(bidId)
                                                    onError(it.message ?: AppCtx.str(R.string.err_accept_bid_failed))
                                                }
                                        } else {
                                            runCatching { c.boats.declineBid(bidId) }
                                                .onSuccess { onDeclined() }
                                                .onFailure { onError(it.message ?: AppCtx.str(R.string.err_decline_bid_failed)) }
                                        }
                                        loadingBid = null
                                    }
                                }) { Text(t(R.string.confirm)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { pendingAction = null }) { Text(t(R.string.cancel)) }
                            },
                        )
                    }
                }
                if (accepted && driverTripId != null) {
                    Spacer(Modifier.height(8.dp))
                    CallDriverButton(
                        tripId = driverTripId,
                        driverName = driverName,
                        bidAccepted = true,
                    )
                    CallLogSection(
                        driverTripId,
                        tripCallLog = b.a("callLog").objects(),
                    )
                }
            }
        }
    }
}
