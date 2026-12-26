package com.roaa.expensetracker.redesign.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.R
import com.roaa.expensetracker.redesign.logic.KEY_DELETE
import com.roaa.expensetracker.redesign.system.AppLock
import com.roaa.expensetracker.redesign.system.eraseAndRestart
import com.roaa.expensetracker.redesign.ui.BigButton
import com.roaa.expensetracker.redesign.ui.ButtonKind
import com.roaa.expensetracker.redesign.ui.CircleIcon
import com.roaa.expensetracker.redesign.ui.ConfirmDialog
import com.roaa.expensetracker.redesign.ui.FieldShape
import com.roaa.expensetracker.redesign.ui.Keypad
import com.roaa.expensetracker.redesign.ui.Lucide
import com.roaa.expensetracker.redesign.ui.RoundButton
import com.roaa.expensetracker.redesign.ui.RowGroup
import com.roaa.expensetracker.redesign.ui.SettingRow
import com.roaa.expensetracker.redesign.ui.SidePadding
import com.roaa.expensetracker.redesign.ui.Txt
import com.roaa.expensetracker.redesign.ui.bottomGap
import com.roaa.expensetracker.redesign.ui.card
import com.roaa.expensetracker.redesign.ui.palette
import com.roaa.expensetracker.redesign.ui.part
import com.roaa.expensetracker.redesign.ui.vibrateDone
import com.roaa.expensetracker.redesign.ui.vibrateWrong
import kotlinx.coroutines.delay

private enum class LockStep { Fingerprint, Pin, Forgot, NewPin }

/** Everything shown while the app is locked. The screens behind it are not on display at all. */
@Composable
fun LockFlow(lock: AppLock) {
    val context = LocalContext.current
    val hasFingerprint = remember { hasFingerprint(context) }
    val first = if (hasFingerprint) LockStep.Fingerprint else LockStep.Pin
    var step by rememberSaveable { mutableStateOf(first) }
    BackHandler(step != first) { step = if (step == LockStep.Forgot) LockStep.Pin else first }
    when (step) {
        LockStep.Fingerprint -> FingerprintScreen(lock::unlock) { step = LockStep.Pin }
        LockStep.Pin -> EnterPin(
            lock, "Enter your PIN", lock::unlock, onFingerprint = if (hasFingerprint) ({ step = LockStep.Fingerprint }) else null,
            onForgot = { step = LockStep.Forgot }
        )
        LockStep.Forgot -> ForgotPin({ step = LockStep.Pin }) { step = LockStep.NewPin }
        LockStep.NewPin -> ChoosePin({ step = LockStep.Forgot }, lock::setPin)
    }
}

/** The logo drawable is mostly empty space around the ring. */
private const val LOGO_SCALE = 1.25f

@Composable
private fun AppIcon(size: Int) = Box(Modifier.size(size.dp).clip(FieldShape).background(palette.orange), Alignment.Center) {
    Image(painterResource(R.drawable.app_icon), null, Modifier.requiredSize((size * LOGO_SCALE).dp))
}

@Composable
private fun FingerprintScreen(onUnlock: () -> Unit, onUsePin: () -> Unit) {
    val context = LocalContext.current
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) askFingerprint(context, onUnlock, onUsePin) }
    Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(horizontal = SidePadding).padding(bottom = bottomGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        AppIcon(56)
        Txt("Expense Tracker is locked", Modifier.padding(vertical = 12.dp).semantics { heading() }, 20, align = TextAlign.Center)
        Txt("Your spending stays private on this phone.", weight = 500, color = palette.muted, align = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(128.dp).card().clickable(role = Role.Button) { round++ }, Alignment.Center
        ) { Icon(Lucide.Fingerprint, "Unlock with fingerprint", Modifier.size(56.dp), palette.orange) }
        Txt("Touch the sensor to unlock", Modifier.padding(top = 16.dp), 13, 500, palette.muted)
        Spacer(Modifier.weight(1f))
        BigButton("Use PIN instead", Modifier.fillMaxWidth(), ButtonKind.Second, onClick = onUsePin)
    }
}

private const val MAX_FINGERPRINT_TRIES = 3

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
private fun hasFingerprint(context: Context): Boolean = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
        context.getSystemService(BiometricManager::class.java)?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
        context.getSystemService(BiometricManager::class.java)?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
    // Android 9 cannot tell whether a finger is registered, so the prompt finds out
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    else -> false
}

@RequiresApi(Build.VERSION_CODES.P)
private fun askFingerprint(context: Context, onUnlock: () -> Unit, onUsePin: () -> Unit) {
    val cancel = CancellationSignal()
    var failed = 0
    BiometricPrompt.Builder(context).setTitle("Unlock Expense Tracker")
        .setNegativeButton("Use PIN", context.mainExecutor) { _, _ -> onUsePin() }
        .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG) }
        .build().authenticate(cancel, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onUnlock()

            override fun onAuthenticationFailed() {
                if (++failed == MAX_FINGERPRINT_TRIES) {
                    cancel.cancel()
                    onUsePin()
                }
            }

            override fun onAuthenticationError(code: Int, message: CharSequence?) {
                // Closing the prompt or leaving the app stays here, anything else cannot be solved with a finger
                if (code != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && code != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                    code != BiometricPrompt.BIOMETRIC_ERROR_TIMEOUT
                ) onUsePin()
            }
        })
}

/** Title, four dots, a line for problems and the number pad. */
@Composable
private fun PinPad(
    title: String, sub: String?, pin: String, message: String, isEnabled: Boolean = true, wrongTimes: Int = 0, onBack: (() -> Unit)? = null, showIcon: Boolean = false,
    below: (@Composable () -> Unit)? = null, onKey: (Char) -> Unit
) = BoxWithConstraints(Modifier.fillMaxSize().background(palette.background)) {
    val keyHeight = if (maxHeight < 740.dp) 48.dp else 56.dp
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wrongTimes) { if (wrongTimes > 0) SHAKE.forEach { shake.animateTo(it, tween(SHAKE_MILLIS)) } }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp, bottom = bottomGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (onBack != null) RoundButton(Lucide.Back, "Back", Modifier.align(Alignment.Start).offset(x = (-12).dp), onBack)
        Column(Modifier.weight(1f), Arrangement.Center, Alignment.CenterHorizontally) {
            if (showIcon) AppIcon(56)
            Txt(title, Modifier.padding(top = 16.dp).semantics { heading() }, 24, align = TextAlign.Center)
            if (sub != null) Txt(sub, Modifier.padding(top = 8.dp), weight = 500, color = palette.muted, align = TextAlign.Center)
            Row(
                Modifier.padding(top = 24.dp, bottom = 16.dp).graphicsLayer { translationX = shake.value.dp.toPx() }
                    .semantics { contentDescription = "${pin.length} of ${AppLock.PIN_LENGTH} digits" },
                Arrangement.spacedBy(16.dp)
            ) {
                repeat(AppLock.PIN_LENGTH) {
                    val isFilled = it < pin.length
                    val inside by animateColorAsState(if (isFilled) palette.orange else palette.background, part(), label = "dot")
                    val line by animateColorAsState(if (isFilled) palette.orange else palette.muted, part(), label = "dot line")
                    Box(
                        Modifier.size(18.dp).background(inside, CircleShape).border(2.dp, line, CircleShape)
                    )
                }
            }
            Txt(
                message, Modifier.heightIn(min = 24.dp).semantics { liveRegion = LiveRegionMode.Polite }, 13, 600, palette.error, TextAlign.Center
            )
        }
        Keypad(hasDot = false, keyHeight, isEnabled, onKey = onKey)
        if (below != null) Box(Modifier.padding(top = 16.dp)) { below() }
    }
}

/** How far the dots move aside for a wrong PIN. */
private val SHAKE = listOf(-10f, 10f, -6f, 6f, 0f)
private const val SHAKE_MILLIS = 50

/** Asks for the saved PIN and counts wrong tries. */
@Composable
private fun EnterPin(
    lock: AppLock, title: String, onRight: () -> Unit, onBack: (() -> Unit)? = null, onFingerprint: (() -> Unit)? = null, onForgot: (() -> Unit)? = null
) {
    val view = LocalView.current
    var pin by remember { mutableStateOf("") }
    var isWrong by remember { mutableStateOf(false) }
    var wrongTimes by remember { mutableIntStateOf(0) }
    var wait by remember { mutableIntStateOf(lock.secondsToWait()) }
    LaunchedEffect(wait > 0) {
        while (wait > 0) {
            delay(1000)
            wait = lock.secondsToWait()
            if (wait == 0) isWrong = false
        }
    }
    val tries = lock.triesLeft
    val message = when {
        wait > 0 -> "Too many tries. Wait $wait ${if (wait == 1) "second" else "seconds"}"
        isWrong -> "Wrong PIN. $tries ${if (tries == 1) "try" else "tries"} left"
        else -> ""
    }
    PinPad(title, null, pin, message, wait == 0, wrongTimes, onBack, onBack == null, below = if (onForgot == null) null else ({
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            if (onFingerprint != null) BigButton("Use fingerprint", Modifier.weight(1f), ButtonKind.Quiet, onClick = onFingerprint)
            BigButton("Forgot PIN?", Modifier.weight(1f), ButtonKind.Quiet, onClick = onForgot)
        }
    })) { key ->
        pin = if (key == KEY_DELETE) pin.dropLast(1) else pin + key
        if (pin.length == AppLock.PIN_LENGTH) {
            if (lock.check(pin)) { view.vibrateDone(); onRight() } else {
                view.vibrateWrong()
                isWrong = true
                wrongTimes++
                wait = lock.secondsToWait()
                pin = ""
            }
        }
    }
}

/** Asks for a new PIN twice. */
@Composable
private fun ChoosePin(onBack: () -> Unit, onDone: (String) -> Unit) {
    val view = LocalView.current
    var pin by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var isDifferent by remember { mutableStateOf(false) }
    var wrongTimes by remember { mutableIntStateOf(0) }
    PinPad(
        if (first.isEmpty()) "Create a PIN" else "Type it again",
        if (first.isEmpty()) "You can use it when your fingerprint does not work." else "To make sure it is the one you meant.",
        pin, if (isDifferent) "They did not match. Start again" else "", wrongTimes = wrongTimes, onBack = onBack
    ) { key ->
        pin = if (key == KEY_DELETE) pin.dropLast(1) else pin + key
        if (pin.length == AppLock.PIN_LENGTH) {
            when (first) {
                "" -> { first = pin; isDifferent = false }
                pin -> onDone(pin)
                else -> {
                    view.vibrateWrong()
                    first = ""
                    isDifferent = true
                    wrongTimes++
                }
            }
            pin = ""
        }
    }
}

/** Turns the lock on, or changes its PIN after the old one was entered. */
@Composable
fun CreatePinScreen(lock: AppLock, isChange: Boolean, onBack: () -> Unit, onDone: () -> Unit) {
    var isAllowed by remember { mutableStateOf(!isChange) }
    if (isAllowed) ChoosePin(onBack) { lock.setPin(it); onDone() }
    else EnterPin(lock, "Enter your old PIN", { isAllowed = true }, onBack)
}

/** The phone's own screen lock proves who it is, because the app has no account to send an email to. */
@Suppress("DEPRECATION")
@Composable
private fun ForgotPin(onBack: () -> Unit, onProved: () -> Unit) {
    val activity = LocalActivity.current
    val keyguard = LocalContext.current.getSystemService(KeyguardManager::class.java)
    var isAsking by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(StartActivityForResult()) { if (it.resultCode == Activity.RESULT_OK) onProved() }
    Column(
        Modifier.fillMaxSize().background(palette.background).statusBarsPadding().padding(horizontal = SidePadding).padding(top = 16.dp, bottom = bottomGap)
    ) {
        RoundButton(Lucide.Back, "Back", Modifier.offset(x = (-12).dp), onBack)
        Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            CircleIcon(Lucide.Lock)
            Txt("Forgot your PIN?", Modifier.semantics { heading() }, 24, align = TextAlign.Center)
            Txt(
                "Unlock with the same screen lock you use for this phone, then choose a new PIN.", weight = 500, color = palette.muted,
                align = TextAlign.Center
            )
            RowGroup(listOf { SettingRow(Lucide.Check, "Your expenses stay", "Only the PIN changes", onClick = null) })
        }
        val intent = if (keyguard.isDeviceSecure) keyguard.createConfirmDeviceCredentialIntent("Forgot your PIN?", "Unlock to choose a new one") else null
        BigButton("Use phone lock", Modifier.fillMaxWidth(), enabled = intent != null) { if (intent != null) ask.launch(intent) }
        BigButton("My phone has no screen lock", Modifier.fillMaxWidth().padding(top = 8.dp), ButtonKind.Quiet) { isAsking = true }
    }
    if (isAsking) ConfirmDialog(
        Lucide.Trash, "Erase everything and start again?",
        "Without a phone lock, this is the only way in. You can restore a backup afterwards if you made one.", "Erase and start again", "Cancel", true,
        { activity?.let(::eraseAndRestart) }
    ) { isAsking = false }
}
