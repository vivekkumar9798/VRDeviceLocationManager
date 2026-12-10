package com.tecorb.vrdevicelocationmanager.ui.compose

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecorb.vrdevicelocationmanager.R
import io.github.vivekkumar9798.devicelocation.compose.CurrentLocationEffect
import io.github.vivekkumar9798.devicelocation.compose.rememberLiveLocation
import io.github.vivekkumar9798.devicelocation.compose.rememberLocationEnabledState
import io.github.vivekkumar9798.devicelocation.compose.rememberLocationPermissionState
import io.github.vivekkumar9798.devicelocation.compose.rememberVRLocationClient
import io.github.vivekkumar9798.devicelocation.config.LocationConfig
import io.github.vivekkumar9798.devicelocation.distance.DistanceUtils
import io.github.vivekkumar9798.devicelocation.model.VRLocation
import java.util.Locale

class ComposeDemoActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                ComposeDemoScreen(onBack = ::finish)
            }
        }
    }
}

@Composable
private fun ComposeDemoScreen(onBack: () -> Unit) {
    val client = rememberVRLocationClient(LocationConfig(fetchAddressOnUpdates = true))
    val permission = rememberLocationPermissionState()
    val locationEnabled by rememberLocationEnabledState(client)
    var live by rememberSaveable { mutableStateOf(false) }
    val liveState by rememberLiveLocation(enabled = live && permission.isGranted, client = client)
    var fetchKey by remember { mutableIntStateOf(0) }
    var fetched by remember { mutableStateOf<VRLocation?>(null) }

    CurrentLocationEffect(key = fetchKey.takeIf { it > 0 }, client = client) { result ->
        result.onSuccess { fetched = it }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Header(onBack)
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(
                title = stringResource(
                    R.string.compose_gps,
                    stringResource(if (locationEnabled) R.string.compose_on else R.string.compose_off),
                ),
                accent = colorResource(if (locationEnabled) R.color.accent_green else R.color.accent_red),
                container = colorResource(
                    if (locationEnabled) R.color.accent_green_container else R.color.accent_red_container
                ),
                icon = if (locationEnabled) R.drawable.ic_gps else R.drawable.ic_gps_off,
            )

            if (!permission.isGranted) {
                if (permission.isDenied) {
                    StatusCard(
                        title = stringResource(
                            if (permission.isPermanentlyDenied) R.string.compose_denied_forever else R.string.compose_denied
                        ),
                        accent = colorResource(R.color.accent_red),
                        container = colorResource(R.color.accent_red_container),
                        icon = R.drawable.ic_lock,
                    )
                }
                Button(
                    onClick = permission::request,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.accent_purple)),
                ) {
                    Text(
                        stringResource(
                            if (permission.isPermanentlyDenied) R.string.compose_open_settings else R.string.compose_allow
                        )
                    )
                }
            }

            DemoCard(accent = R.color.accent_blue, container = R.color.accent_blue_container, icon = R.drawable.ic_navigation) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.compose_live),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = live, onCheckedChange = { live = it }, enabled = permission.isGranted)
                }
                Spacer(Modifier.height(8.dp))
                LocationText(liveState.location)
            }

            DemoCard(accent = R.color.accent_orange, container = R.color.accent_orange_container, icon = R.drawable.ic_location) {
                Button(
                    onClick = { fetchKey++ },
                    enabled = permission.isGranted,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(R.color.accent_orange)),
                ) {
                    Text(stringResource(R.string.compose_fetch))
                }
                Spacer(Modifier.height(12.dp))
                LocationText(fetched)
            }
        }
    }
}

@Composable
private fun Header(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colorResource(R.color.brand_start),
                        colorResource(R.color.brand_mid),
                        colorResource(R.color.brand_end),
                    )
                )
            )
            .statusBarsPadding()
            .padding(start = 8.dp, end = 20.dp, bottom = 28.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back),
                tint = ComposeColor.White,
            )
        }
        Text(
            stringResource(R.string.compose_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = ComposeColor.White,
            modifier = Modifier.padding(start = 12.dp),
        )
        Text(
            stringResource(R.string.compose_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colorResource(R.color.white_80),
            modifier = Modifier.padding(start = 12.dp, top = 4.dp),
        )
    }
}

@Composable
private fun StatusCard(
    title: String,
    accent: ComposeColor,
    container: ComposeColor,
    icon: Int,
) {
    val background by animateColorAsState(container, label = "status")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun DemoCard(accent: Int, container: Int, icon: Int, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(20.dp)) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = colorResource(accent),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colorResource(container))
                    .padding(9.dp),
            )
            Column(modifier = Modifier.padding(start = 14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun LocationText(location: VRLocation?) {
    AnimatedContent(targetState = location, label = "location") { value ->
        if (value == null) {
            Text(
                stringResource(R.string.compose_waiting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                Text(
                    String.format(Locale.US, "%.6f, %.6f", value.latitude, value.longitude),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "± " + DistanceUtils.formatDistance(value.accuracyMeters.toDouble()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                value.address?.fullAddress?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}
