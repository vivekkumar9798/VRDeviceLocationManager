<p align="center">
  <img src="docs/banner.svg" alt="VRDeviceLocationManager" width="100%" />
</p>

<p align="center">
  <a href="https://jitpack.io/#vivekkumar9798/VRDeviceLocationManager"><img src="https://jitpack.io/v/vivekkumar9798/VRDeviceLocationManager.svg" alt="JitPack" /></a>
  <img src="https://img.shields.io/badge/API-24%2B-brightgreen.svg" alt="API 24+" />
  <img src="https://img.shields.io/badge/Kotlin-100%25-7F52FF.svg?logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-ready-4285F4.svg?logo=jetpackcompose&logoColor=white" alt="Compose" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="MIT" /></a>
</p>

<p align="center">
  <b>One library for everything location on Android.</b><br/>
  Permissions, GPS dialog, current location, live tracking, address, background tracking,<br/>
  trips with GPX, server sync and geofencing. Works with or without Google Play services.
</p>

---

## ✨ Showcase

> The demos were recorded with a test location around India Gate, New Delhi, so the app shows a **Fake GPS** badge. That badge is the library's own mock location detection at work.

<table>
  <tr>
    <td align="center"><b>Permission and current location</b></td>
    <td align="center"><b>Every worst case handled</b></td>
    <td align="center"><b>Live tracking</b></td>
  </tr>
  <tr>
    <td><img src="docs/demo/permission.gif" width="240" /></td>
    <td><img src="docs/demo/permission_denied.gif" width="240" /></td>
    <td><img src="docs/demo/live_tracking.gif" width="240" /></td>
  </tr>
  <tr>
    <td align="center"><b>Background tracking and trips</b></td>
    <td align="center"><b>Geofencing</b></td>
    <td align="center"><b>Jetpack Compose</b></td>
  </tr>
  <tr>
    <td><img src="docs/demo/background_tracking.gif" width="240" /></td>
    <td><img src="docs/demo/geofencing.gif" width="240" /></td>
    <td><img src="docs/demo/compose.gif" width="240" /></td>
  </tr>
  <tr>
    <td align="center"><b>Engine switch and address search</b></td>
    <td align="center"><b>Address in any language</b></td>
    <td align="center"><b>Dark mode</b></td>
  </tr>
  <tr>
    <td><img src="docs/demo/engine_search.gif" width="240" /></td>
    <td><img src="docs/demo/hindi_address.gif" width="240" /></td>
    <td><img src="docs/demo/dark_mode.gif" width="240" /></td>
  </tr>
</table>

<p align="center">
  <b>Tracking notification</b><br/>
  <img src="docs/demo/notification.gif" width="440" />
</p>

## 🚀 Features

<table>
  <tr>
    <td width="50%" valign="top">

**📍 Location**
- One call for permission, GPS dialog, location and address
- Precise or approximate, with a clear `PermissionLevel`
- Coroutines (`suspend`, `Flow`) and plain callbacks
- Cached last location for an instant first screen
- Jump filter and smoothing for clean live tracking

**🔐 Permissions, done right**
- Rationale dialog before the second request
- "Don't allow" twice is detected as permanently denied
- Open settings dialog, and auto retry when the user comes back
- Approximate only and "Only this time" supported

**🛰️ Works everywhere**
- Google Play services (Fused) engine by default
- Automatic fallback to Android `LocationManager`
- Devices without Play services keep working

  </td>
    <td width="50%" valign="top">

**🔋 Battery friendly**
- Adaptive mode: slows down when you stand still
- Low battery mode below 20%
- Updates pause when the app goes to background

**🧭 Background and trips** (`-tracking`)
- Foreground service with a live notification
- Trips saved on device, export as GPX
- Upload points to your server with WorkManager
- Geofences with enter, exit and dwell events

**🧩 Extras**
- Reverse geocoding and address search in any `Locale`
- Mock location detection
- Distance, bearing and travel time helpers
- Jetpack Compose helpers (`-compose`)
- No deprecated APIs, lifecycle safe, Java friendly

  </td>
  </tr>
</table>

### Why not use FusedLocationProviderClient directly?

| | Raw APIs | **VRDeviceLocationManager** |
|---|:---:|:---:|
| Permission, rationale and permanently denied flow | ❌ | ✅ |
| Turn on GPS dialog | ❌ | ✅ |
| Address with the location | ❌ | ✅ |
| Works without Google Play services | ❌ | ✅ |
| Filters GPS jumps and bad accuracy | ❌ | ✅ |
| Adaptive, battery aware tracking | ❌ | ✅ |
| Background tracking with trips and GPX | ❌ | ✅ |
| Lifecycle safe, never leaks | ❌ | ✅ |

## 📦 Installation

**Step 1.** Add JitPack to your repositories:

<details open>
<summary><b>Kotlin DSL</b> (<code>settings.gradle.kts</code>)</summary>

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

</details>

<details>
<summary><b>Groovy</b> (<code>settings.gradle</code>)</summary>

```groovy
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

</details>

**Step 2.** Add only what you need:

```kotlin
dependencies {
    implementation("com.github.vivekkumar9798.VRDeviceLocationManager:VRDeviceLocationManager:1.0.0")

    implementation("com.github.vivekkumar9798.VRDeviceLocationManager:VRDeviceLocationManager-tracking:1.0.0")

    implementation("com.github.vivekkumar9798.VRDeviceLocationManager:VRDeviceLocationManager-compose:1.0.0")
}
```

| Artifact | What you get |
|---|---|
| `VRDeviceLocationManager` | Core: permission, GPS dialog, location, live updates, address |
| `VRDeviceLocationManager-tracking` | Background tracking service, trips and GPX, server sync, geofencing (includes core) |
| `VRDeviceLocationManager-compose` | Compose helpers (includes core) |

<details>
<summary><b>Or use GitHub Packages</b></summary>

The same artifacts are also published to [GitHub Packages](https://github.com/vivekkumar9798?tab=packages&repo_name=VRDeviceLocationManager). GitHub needs a personal access token with `read:packages` even for public packages, so JitPack is the easier choice.

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/vivekkumar9798/VRDeviceLocationManager")
        credentials {
            username = providers.gradleProperty("gpr.user").get()
            password = providers.gradleProperty("gpr.key").get()
        }
    }
}

dependencies {
    implementation("com.github.vivekkumar9798:vrdevicelocationmanager:1.0.0")
    implementation("com.github.vivekkumar9798:vrdevicelocationmanager-tracking:1.0.0")
    implementation("com.github.vivekkumar9798:vrdevicelocationmanager-compose:1.0.0")
}
```

</details>

## ⚡ Quick start

### Get the current location

```kotlin
class MainActivity : AppCompatActivity() {

    private val locationManager by lazy { VRDeviceLocationManager.Builder(this).build() }

    fun findMe() {
        lifecycleScope.launch {
            locationManager.getCurrentLocation()
                .onSuccess { result ->
                    showText("${result.latitude}, ${result.longitude}")
                    showText(result.address?.fullAddress.orEmpty())
                }
                .onFailure { error -> showError(error as LocationError) }
        }
    }
}
```

That single call asks for permission, shows the rationale or settings dialog if needed, asks the user to turn on GPS, gets a fresh location and its address.

### Callback style (no coroutines)

```kotlin
class MainActivity : AppCompatActivity(), LocationCallBacks {

    private val locationManager by lazy { VRDeviceLocationManager.Builder(this).build() }

    fun findMe() = locationManager.createLocationRequest()

    override fun onCurrentLocationFound(location: Location, pincode: String) { }

    override fun onGpsNotAllowedByUser() { }

    override fun onLocationPermissionDenied() { }

    override fun onLocationResult(result: VRLocation) { }

    override fun onLocationError(error: LocationError) { }
}
```

### Live tracking

```kotlin
lifecycleScope.launch {
    locationManager.locationUpdates().collect { location ->
        marker.position = LatLng(location.latitude, location.longitude)
    }
}
```

Or with a listener:

```kotlin
locationManager.startLocationUpdates { location -> updateMap(location) }
locationManager.stopLocationUpdates()
```

## 🛠️ Configuration

```kotlin
val locationManager = VRDeviceLocationManager.Builder(this)
    .accuracy(LocationAccuracy.HIGH)
    .timeout(15_000)
    .maxLocationAge(30_000)
    .fetchAddress(true)
    .locale(Locale("hi", "IN"))
    .requirePreciseLocation(false)
    .rejectMockLocations(false)
    .updateInterval(5_000)
    .minUpdateDistance(5f)
    .adaptiveUpdates(true)
    .usePlatformFallback(true)
    .rationaleDialog(true, DialogText(title = "Location needed", message = "We use it to show nearby stores"))
    .settingsDialog(true)
    .build()
```

| Option | Default | Meaning |
|---|---|---|
| `accuracy` | `HIGH` | `HIGH`, `BALANCED`, `LOW_POWER` or `PASSIVE` |
| `timeout` | 15 s | Give up and return `LocationError.Timeout` |
| `maxLocationAge` | 30 s | Reuse a recent location if it is newer than this |
| `fetchAddress` | `true` | Reverse geocode the result |
| `locale` | device | Language of the address |
| `requirePreciseLocation` | `false` | Fail with `PreciseLocationDenied` on approximate only |
| `rejectMockLocations` | `false` | Fail with `MockLocationDetected` for fake GPS |
| `adaptiveUpdates` | `false` | Slow down when still or on low battery |
| `usePlatformFallback` | `true` | Use `LocationManager` when Play services is missing |
| `forcePlatformEngine` | `false` | Always use `LocationManager` |
| `pauseUpdatesInBackground` | `true` | Stop live updates while the app is in background |

## 🍳 Recipes

<details>
<summary><b>Address search and reverse geocoding</b></summary>

```kotlin
lifecycleScope.launch {
    val places = locationManager.searchAddress("Qutub Minar").getOrDefault(emptyList())
    val address = locationManager.getAddress(28.5244, 77.1855)
}
```

</details>

<details>
<summary><b>Without an Activity (ViewModel, Service, WorkManager)</b></summary>

`VRLocationClient` never shows UI, so it is safe anywhere. Ask for the permission somewhere else first.

```kotlin
val client = VRLocationClient(context)

if (client.hasPermission() && client.isLocationEnabled()) {
    val result = client.currentLocation()
}

client.observeLocationEnabled().collect { enabled -> }
```

</details>

<details>
<summary><b>Permission helpers</b></summary>

```kotlin
VRLocationPermission.level(context)
VRLocationPermission.hasPermission(context)
VRLocationPermission.isPermanentlyDenied(activity)
VRLocationPermission.openAppSettings(context)
```

</details>

<details>
<summary><b>Background tracking with trips</b> (<code>-tracking</code>)</summary>

```kotlin
VRBackgroundTracker.start(
    context,
    TrackingOptions(
        intervalMillis = 5_000,
        minDistanceMeters = 10f,
        adaptiveUpdates = true,
        recordTrip = true,
        syncToServer = true,
        notificationTitle = "Delivery in progress",
    )
)

lifecycleScope.launch {
    VRBackgroundTracker.state.collect { state ->
        distanceText.text = "${state.distanceMeters.toInt()} m"
    }
}

VRBackgroundTracker.stop(context)

val trips = VRTrips.list(context)
val gpxFile = VRTrips.exportGpx(context, trips.first())
```

Ask for `ACCESS_BACKGROUND_LOCATION` if you need tracking while the app is closed, and `POST_NOTIFICATIONS` on Android 13+ so the user sees the notification. Check it with `VRBackgroundTracker.hasNotificationPermission(context)`.

</details>

<details>
<summary><b>Send points to your server</b> (<code>-tracking</code>)</summary>

Set the uploader once in your `Application`. Points are queued on device and sent with WorkManager when there is internet. Return `false` to retry later.

```kotlin
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        VRLocationSync.setUploader { points ->
            api.uploadLocations(points).isSuccessful
        }
    }
}
```

</details>

<details>
<summary><b>Geofencing</b> (<code>-tracking</code>)</summary>

```kotlin
VRGeofencing.add(
    context,
    listOf(VRGeofence(id = "home", latitude = 28.6129, longitude = 77.2295, radiusMeters = 150f)),
) { result -> }

lifecycleScope.launch {
    VRGeofencing.events.collect { event ->
        Log.d("Geofence", "${event.transition} ${event.geofenceIds}")
    }
}

VRGeofencing.removeAll(context) { }
```

Geofences need "Allow all the time". Check it with `VRGeofencing.hasBackgroundPermission(context)`.

</details>

<details>
<summary><b>Jetpack Compose</b> (<code>-compose</code>)</summary>

```kotlin
@Composable
fun LocationScreen() {
    val permission = rememberLocationPermissionState()
    val gpsOn by rememberLocationEnabledState()
    var live by remember { mutableStateOf(false) }
    val liveLocation by rememberLiveLocation(enabled = live && permission.isGranted)

    if (!permission.isGranted) {
        Button(onClick = permission::request) {
            Text(if (permission.isPermanentlyDenied) "Open settings" else "Allow location")
        }
    }

    Switch(checked = live, onCheckedChange = { live = it })
    Text(liveLocation.location?.address?.fullAddress ?: "Waiting for a location...")
}
```

`permission.request()` opens app settings by itself when the permission is permanently denied, and the state refreshes when the user comes back.

</details>

<details>
<summary><b>Distance helpers</b></summary>

```kotlin
val meters = DistanceUtils.distanceMeters(fromLat, fromLng, toLat, toLng)
val text = DistanceUtils.formatDistance(meters)
val bearing = DistanceUtils.bearingDegrees(fromLat, fromLng, toLat, toLng)
```

</details>

## 🛡️ Permission worst cases

Every case below was tested on a real device:

| Situation | What the library does |
|---|---|
| User taps "Don't allow" once | Returns `PermissionDenied` |
| Second request | Shows your rationale dialog first |
| "Don't allow" again | Detected as permanently denied, offers an Open settings dialog |
| Request while permanently denied | Goes straight to the settings dialog |
| User allows from Settings and comes back | You can retry, and the Compose state refreshes on its own |
| Approximate only | Works, `isPrecise = false`, or `PreciseLocationDenied` if you require precise |
| Location turned off | Shows the system "Turn on location" dialog, without Play services it opens location settings |
| Location turned off during tracking | Updates pause and resume when it is turned on |
| Notifications denied for background tracking | Tracking still runs, `hasNotificationPermission` tells you |

## ❗ Errors

All failures are a `LocationError`:

| Error | When |
|---|---|
| `PermissionDenied` | User denied the permission |
| `PermissionPermanentlyDenied` | User selected "Don't allow" twice |
| `PreciseLocationDenied` | Only approximate was granted and precise is required |
| `GpsNotEnabled` | User did not turn on location |
| `SettingsUnavailable` | Location settings could not be checked |
| `PlayServicesUnavailable` | No Play services and fallback is off |
| `Timeout` | No location within the timeout |
| `LocationUnavailable` | The device has no location right now |
| `MockLocationDetected` | Fake GPS while `rejectMockLocations` is on |
| `Unknown` | Anything else, with the cause |

## 🗂️ Project structure

```
devicelocation/            core library
  cache/  callback/  client/  config/  core/  distance/  geocoder/
  gps/  model/  permission/  power/  provider/  security/  settings/  ui/  utils/
devicelocation-tracking/   background service, trips, sync, geofence
devicelocation-compose/    Compose helpers
app/                       sample app shown in the GIFs
```

## ❓ FAQ

<details>
<summary><b>Does it work on devices without Google Play services?</b></summary>

Yes. When Play services is missing, the library switches to Android `LocationManager` automatically. The "Location engine" card in the sample app lets you try it.

</details>

<details>
<summary><b>Why does my approximate location show ±2000 m?</b></summary>

That is how Android gives approximate location. The library accepts it instead of filtering it out, and `VRLocation.isPrecise` tells you which one you have.

</details>

<details>
<summary><b>Can I call it from Java?</b></summary>

Yes. Use the `Builder`, `LocationCallBacks` and the static helpers. Functions with default values need every argument from Java.

</details>

<details>
<summary><b>Do I need to release anything?</b></summary>

No. The manager follows the Activity or Fragment lifecycle and stops itself. You can call `release()` if you want to stop early.

</details>

## 🤝 Contributing

Issues and pull requests are welcome. Run `./gradlew test lint` before opening a pull request.

## 📄 License

```
MIT License

Copyright (c) 2026 vivekkumar9798
```

See [LICENSE](LICENSE) for the full text.
