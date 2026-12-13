package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BaruaSagarGeo
import com.example.data.model.NotificationPrefs
import com.example.data.model.UserSession
import com.example.ui.theme.BwrBlack
import com.example.ui.theme.BwrBorder
import com.example.ui.theme.BwrCanvas
import com.example.ui.theme.BwrCharcoal
import com.example.ui.theme.BwrMuted
import com.example.ui.theme.BwrRed
import com.example.ui.theme.BwrRedSoft
import com.example.ui.theme.BwrWhite
import com.example.ui.theme.VegGreen
import com.example.ui.theme.VegGreenSoft

enum class AuthMode { LOGIN, SIGNUP, FORGOT_PASSWORD }

@Composable
fun AuthScreen(
    isLoading: Boolean,
    isSupabaseConfigured: Boolean,
    onBack: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit
) {
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = BwrBlack)
            }
            Text(
                text = "BwrCart Account",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = BwrBlack
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_bwrcart_icon_1796866622801),
                    contentDescription = "BwrCart logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Welcome back"
                            AuthMode.SIGNUP -> "Create your account"
                            AuthMode.FORGOT_PASSWORD -> "Reset password"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BwrBlack
                    )
                    Text(
                        text = if (isSupabaseConfigured) {
                            "Secured by Supabase Authentication"
                        } else {
                            "Configure SUPABASE_ANON_KEY to connect live backend"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BwrMuted
                    )
                }
            }

            if (mode == AuthMode.SIGNUP) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("10-Digit Mobile Number") },
                    prefix = { Text("+91 ") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_phone_input")
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_email_input")
            )

            if (mode != AuthMode.FORGOT_PASSWORD) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input")
                )
            }

            if (mode == AuthMode.LOGIN) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    TextButton(
                        onClick = { mode = AuthMode.FORGOT_PASSWORD },
                        modifier = Modifier.testTag("auth_forgot_btn")
                    ) {
                        Text("Forgot Password?", color = BwrRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Button(
                enabled = !isLoading,
                onClick = {
                    when (mode) {
                        AuthMode.LOGIN -> onSignIn(email, password)
                        AuthMode.SIGNUP -> onSignUp(fullName, phone, email, password)
                        AuthMode.FORGOT_PASSWORD -> onForgotPassword(email)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("auth_submit_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = BwrWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Sign In"
                            AuthMode.SIGNUP -> "Create Account"
                            AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            HorizontalDivider(color = BwrBorder)

            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (mode) {
                    AuthMode.LOGIN -> {
                        Text("New to BwrCart?", style = MaterialTheme.typography.bodySmall, color = BwrMuted)
                        TextButton(
                            onClick = { mode = AuthMode.SIGNUP },
                            modifier = Modifier.testTag("switch_to_signup_btn")
                        ) {
                            Text("Sign Up", color = BwrRed, fontWeight = FontWeight.Bold)
                        }
                    }
                    AuthMode.SIGNUP, AuthMode.FORGOT_PASSWORD -> {
                        Text("Already have an account?", style = MaterialTheme.typography.bodySmall, color = BwrMuted)
                        TextButton(
                            onClick = { mode = AuthMode.LOGIN },
                            modifier = Modifier.testTag("switch_to_login_btn")
                        ) {
                            Text("Sign In", color = BwrRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userSession: UserSession,
    notificationPrefs: NotificationPrefs,
    savedAddressCount: Int,
    orderCount: Int,
    onOpenAuth: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenOrders: () -> Unit,
    onUpdateNotificationPrefs: (NotificationPrefs) -> Unit,
    onLogout: () -> Unit,
    bottomContentPadding: Dp
) {
    val context = LocalContext.current
    var showEditProfile by remember { mutableStateOf(false) }
    var showNotificationSheet by remember { mutableStateOf(false) }
    var showLegalSheet by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BwrCanvas)
    ) {
        Surface(color = BwrWhite, shadowElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "My profile",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = BwrBlack
                )
                Text(
                    text = "BwrCart  ·  $orderCount orders  ·  $savedAddressCount saved addresses",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrMuted
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomContentPadding + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Profile Header Card
            item(key = "profile_card") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (userSession.isLoggedIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(BwrBlack)
                            ) {
                                Text(
                                    text = userSession.fullName.firstOrNull()?.uppercase() ?: "B",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = BwrWhite
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userSession.fullName.ifBlank { "BwrCart Customer" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = BwrBlack
                                )
                                Text(
                                    text = userSession.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BwrMuted
                                )
                                if (userSession.phone.isNotBlank()) {
                                    Text(
                                        text = "+91 ${userSession.phone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BwrCharcoal
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfile = true },
                                modifier = Modifier.testTag("edit_profile_btn")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = BwrRed)
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "Sign in to BwrCart",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = BwrBlack
                            )
                            Text(
                                text = "Save your Barua Sagar addresses, sync order history, and receive instant delivery notifications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BwrMuted
                            )
                            Button(
                                onClick = onOpenAuth,
                                colors = ButtonDefaults.buttonColors(containerColor = BwrRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_signin_btn")
                            ) {
                                Text("Login / Sign Up", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Account Settings Menu
            item(key = "account_menu") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileMenuRow(
                            icon = Icons.Rounded.LocationOn,
                            title = "Saved Addresses",
                            subtitle = "$savedAddressCount saved Barua Sagar locations",
                            onClick = onOpenAddresses,
                            testTag = "profile_addresses_row"
                        )
                        HorizontalDivider(color = BwrBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuRow(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "Order History",
                            subtitle = "$orderCount orders placed",
                            onClick = onOpenOrders,
                            testTag = "profile_orders_row"
                        )
                        HorizontalDivider(color = BwrBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Notification Settings",
                            subtitle = if (notificationPrefs.orderUpdatesEnabled) "FCM & Order alerts ON" else "Alerts paused",
                            onClick = { showNotificationSheet = true },
                            testTag = "profile_notifications_row"
                        )
                    }
                }
            }

            // Support & Service Hours Card
            item(key = "support_card") {
                Surface(
                    color = BwrWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BwrBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileMenuRow(
                            icon = Icons.Rounded.HeadsetMic,
                            title = "Customer Support • ${BaruaSagarGeo.SUPPORT_PHONE}",
                            subtitle = "Tap to call Barua Sagar support desk",
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${BaruaSagarGeo.SUPPORT_PHONE}"))
                                runCatching { context.startActivity(dial) }
                            },
                            testTag = "profile_support_row"
                        )
                        HorizontalDivider(color = BwrBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuRow(
                            icon = Icons.Rounded.AccessTime,
                            title = "Delivery Service Hours",
                            subtitle = "Daily 6:00 AM – 10:00 PM IST • Exclusively Barua Sagar (284201)",
                            onClick = {},
                            showChevron = false
                        )
                        HorizontalDivider(color = BwrBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuRow(
                            icon = Icons.Rounded.Policy,
                            title = "Privacy Policy & Terms",
                            subtitle = "Cash on Delivery, cancellations & data protection",
                            onClick = { showLegalSheet = true },
                            testTag = "profile_legal_row"
                        )
                    }
                }
            }

            if (userSession.isLoggedIn) {
                item(key = "logout_btn") {
                    OutlinedButton(
                        onClick = { showLogoutConfirm = true },
                        border = BorderStroke(1.dp, BwrRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_logout_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = BwrRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Logout", color = BwrRed, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    // Edit Profile Dialog
    if (showEditProfile) {
        var nameInput by remember { mutableStateOf(userSession.fullName) }
        var phoneInput by remember { mutableStateOf(userSession.phone) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() }.take(10) },
                        label = { Text("Mobile Number") },
                        prefix = { Text("+91 ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateProfile(nameInput, phoneInput)
                        showEditProfile = false
                    }
                ) {
                    Text("Save", color = BwrRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) {
                    Text("Cancel", color = BwrBlack)
                }
            }
        )
    }

    // Notification Settings Bottom Sheet
    if (showNotificationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationSheet = false },
            containerColor = BwrWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Notification Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = BwrBlack
                )
                Text(
                    text = "Powered by Firebase Cloud Messaging for real-time Barua Sagar order alerts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrMuted
                )

                NotificationToggleRow(
                    title = "Live Order Status Updates",
                    subtitle = "Accepted, Preparing, Ready, Picked Up & Delivered alerts",
                    checked = notificationPrefs.orderUpdatesEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateNotificationPrefs(notificationPrefs.copy(orderUpdatesEnabled = enabled))
                    }
                )
                NotificationToggleRow(
                    title = "Rider Arrival Notifications",
                    subtitle = "Alert when your BwrCart rider is near your gate",
                    checked = notificationPrefs.riderArrivalAlertsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateNotificationPrefs(notificationPrefs.copy(riderArrivalAlertsEnabled = enabled))
                    }
                )
                NotificationToggleRow(
                    title = "Store & Service Announcements",
                    subtitle = "New Barua Sagar stores and festive hours",
                    checked = notificationPrefs.storeAnnouncementsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateNotificationPrefs(notificationPrefs.copy(storeAnnouncementsEnabled = enabled))
                    }
                )
            }
        }
    }

    // Privacy Policy & Terms Bottom Sheet
    if (showLegalSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLegalSheet = false },
            containerColor = BwrWhite
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "Privacy Policy & Terms of Service",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = BwrBlack
                )
                Text(
                    text = "1. Service Area & Hours: BwrCart serves customers exclusively within Barua Sagar, Jhansi (PIN 284201) daily from 6:00 AM to 10:00 PM IST.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal
                )
                Text(
                    text = "2. Payment Method: All orders are payable via Cash on Delivery (COD) directly to the assigned BwrCart delivery rider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal
                )
                Text(
                    text = "3. Cancellations: Customers may cancel an order free of charge within 60 seconds of order placement before rider pickup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal
                )
                Text(
                    text = "4. Privacy & Data Security: Account credentials, saved addresses, and order records are managed securely via Supabase. Location permissions are used solely to detect your delivery pin and verify Barua Sagar boundary eligibility. Firebase Cloud Messaging is used strictly for delivery status notifications.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal
                )
                Text(
                    text = "5. Support: For assistance with any order in Barua Sagar, call customer support at ${BaruaSagarGeo.SUPPORT_PHONE}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BwrCharcoal
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Logout from BwrCart?") },
            text = { Text("You will be signed out of your account on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    }
                ) {
                    Text("Logout", color = BwrRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancel", color = BwrBlack)
                }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showChevron: Boolean = true,
    testTag: String = ""
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = showChevron, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BwrRedSoft)
        ) {
            Icon(icon, contentDescription = null, tint = BwrRed, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = BwrBlack
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = BwrMuted
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BwrMuted
            )
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = BwrBlack
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = BwrMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BwrWhite,
                checkedTrackColor = VegGreen
            )
        )
    }
}
