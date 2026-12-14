package com.tazzifood.app.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.DeliveryAddress
import com.tazzifood.app.domain.model.UserSessionState
import com.tazzifood.app.ui.components.AddressEditorDialog
import com.tazzifood.app.ui.components.TazziSectionHeader
import com.tazzifood.app.ui.theme.TazziAccent
import com.tazzifood.app.ui.theme.TazziBackground
import com.tazzifood.app.ui.theme.TazziBorderHighlight
import com.tazzifood.app.ui.theme.TazziBorderSubtle
import com.tazzifood.app.ui.theme.TazziNavy
import com.tazzifood.app.ui.theme.TazziSurfaceCard
import com.tazzifood.app.ui.theme.TazziSurfaceElevated
import com.tazzifood.app.ui.theme.TazziSurfaceInteractive
import com.tazzifood.app.ui.theme.TazziTextSecondary
import com.tazzifood.app.ui.theme.TazziWhite
import com.tazzifood.app.ui.viewmodel.AuthFeedbackState

private enum class AuthDialogMode {
    SIGN_IN,
    SIGN_UP,
    PASSWORD_RESET,
}

@Composable
fun ProfileScreen(
    sessionState: UserSessionState,
    isFirebaseIntegrationActive: Boolean,
    authFeedback: AuthFeedbackState,
    deliveryAddress: DeliveryAddress,
    onSignInWithEmail: (email: String, password: String) -> Unit,
    onSignUpWithEmail: (name: String, email: String, password: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onGoogleSignInClick: (Context) -> Unit,
    onSignOutClick: () -> Unit,
    onClearAuthFeedback: () -> Unit,
    onSaveAddress: (street: String, complement: String) -> Unit,
    onClearAddress: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenPlatformArchitecture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showAddressDialog by remember { mutableStateOf(false) }
    var activeAuthDialog by remember { mutableStateOf<AuthDialogMode?>(null) }

    LaunchedEffect(sessionState, authFeedback.successMessageRes) {
        if (sessionState is UserSessionState.Authenticated || authFeedback.successMessageRes != null) {
            activeAuthDialog = null
        }
    }

    if (showAddressDialog) {
        AddressEditorDialog(
            initialAddress = deliveryAddress,
            onDismiss = { showAddressDialog = false },
            onSave = onSaveAddress,
            onClear = onClearAddress,
        )
    }

    activeAuthDialog?.let { mode ->
        AuthActionDialog(
            mode = mode,
            authFeedback = authFeedback,
            onDismiss = {
                onClearAuthFeedback()
                activeAuthDialog = null
            },
            onSwitchMode = { nextMode ->
                onClearAuthFeedback()
                activeAuthDialog = nextMode
            },
            onSubmitSignIn = onSignInWithEmail,
            onSubmitSignUp = onSignUpWithEmail,
            onSubmitReset = onSendPasswordReset,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TazziBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.profile_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TazziWhite,
                )
            }

            item(key = "access_card") {
                when (sessionState) {
                    is UserSessionState.Unauthenticated -> {
                        ProfileAccessCard(
                            isFirebaseIntegrationActive = isFirebaseIntegrationActive,
                            authFeedback = authFeedback,
                            onSignInClick = {
                                onClearAuthFeedback()
                                activeAuthDialog = AuthDialogMode.SIGN_IN
                            },
                            onCreateAccountClick = {
                                onClearAuthFeedback()
                                activeAuthDialog = AuthDialogMode.SIGN_UP
                            },
                            onGoogleSignInClick = { onGoogleSignInClick(context) },
                        )
                    }
                    is UserSessionState.Authenticated -> {
                        AuthenticatedProfileCard(
                            session = sessionState,
                            isFirebaseIntegrationActive = isFirebaseIntegrationActive,
                            onSignOutClick = onSignOutClick,
                        )
                    }
                }
            }

            item(key = "address_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = TazziSurfaceCard,
                    border = BorderStroke(1.dp, TazziBorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = TazziAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.profile_address_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TazziWhite,
                                )
                                Text(
                                    text = if (deliveryAddress.isConfigured) {
                                        deliveryAddress.formatted()
                                    } else {
                                        stringResource(R.string.address_placeholder)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TazziTextSecondary,
                                )
                            }
                        }

                        TextButton(
                            onClick = { showAddressDialog = true },
                            modifier = Modifier.testTag("profile_edit_address_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_address_edit),
                                color = TazziAccent,
                            )
                        }
                    }
                }
            }

            item(key = "shortcuts_header") {
                Spacer(modifier = Modifier.height(4.dp))
                TazziSectionHeader(title = stringResource(R.string.profile_shortcuts_title))
            }

            item(key = "shortcut_orders") {
                ProfileShortcutRow(
                    icon = Icons.Outlined.ReceiptLong,
                    title = stringResource(R.string.profile_shortcut_orders),
                    onClick = onOpenOrders,
                    testTag = "profile_shortcut_orders",
                )
            }

            item(key = "shortcut_cart") {
                ProfileShortcutRow(
                    icon = Icons.Outlined.ShoppingBag,
                    title = stringResource(R.string.profile_shortcut_cart),
                    onClick = onOpenCart,
                    testTag = "profile_shortcut_cart",
                )
            }

            item(key = "shortcut_architecture") {
                ProfileShortcutRow(
                    icon = Icons.Outlined.Layers,
                    title = stringResource(R.string.profile_shortcut_architecture),
                    onClick = onOpenPlatformArchitecture,
                    testTag = "profile_shortcut_architecture",
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ProfileAccessCard(
    isFirebaseIntegrationActive: Boolean,
    authFeedback: AuthFeedbackState,
    onSignInClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TazziSurfaceElevated,
        border = BorderStroke(1.dp, TazziBorderHighlight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TazziNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = null,
                        tint = TazziAccent,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_access_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TazziWhite,
                    )
                    Text(
                        text = stringResource(R.string.profile_access_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TazziTextSecondary,
                    )
                }
            }

            val inlineError = authFeedback.errorMessageRes?.let { stringResource(it) }
                ?: authFeedback.errorDetail
            val inlineSuccess = authFeedback.successMessageRes?.let { stringResource(it) }

            when {
                !inlineError.isNullOrBlank() -> AuthStatusBanner(
                    message = inlineError,
                    isSuccess = false,
                )
                !inlineSuccess.isNullOrBlank() -> AuthStatusBanner(
                    message = inlineSuccess,
                    isSuccess = true,
                )
                !isFirebaseIntegrationActive -> AuthStatusBanner(
                    message = stringResource(R.string.profile_firebase_pending_notice),
                    isSuccess = false,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TazziAccent,
                        contentColor = TazziWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("profile_sign_in_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_btn_sign_in),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onCreateAccountClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TazziBorderHighlight),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TazziWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("profile_create_account_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_btn_create_account),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            OutlinedButton(
                onClick = onGoogleSignInClick,
                enabled = !authFeedback.isLoading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TazziBorderSubtle),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = TazziSurfaceCard,
                    contentColor = TazziWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_google_sign_in_button"),
            ) {
                if (authFeedback.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = TazziAccent,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = TazziAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.profile_btn_google_sign_in),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedProfileCard(
    session: UserSessionState.Authenticated,
    isFirebaseIntegrationActive: Boolean,
    onSignOutClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = TazziSurfaceElevated,
        border = BorderStroke(1.dp, TazziBorderHighlight),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(TazziNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = null,
                        tint = TazziAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = session.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TazziWhite,
                    )
                    Text(
                        text = session.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TazziTextSecondary,
                    )
                    if (session.isAdmin && session.adminLevel == "master" && session.adminRank == 0) {
                        Text(
                            text = "ADM MASTER • ACESSO ADMINISTRATIVO",
                            style = MaterialTheme.typography.labelMedium,
                            color = TazziAccent,
                        )
                    }
                }
            }

            if (isFirebaseIntegrationActive) {
                AuthStatusBanner(
                    message = stringResource(R.string.profile_firebase_ready_notice),
                    isSuccess = true,
                )
            }

            OutlinedButton(
                onClick = onSignOutClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, TazziBorderHighlight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TazziWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.profile_btn_sign_out),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun AuthStatusBanner(
    message: String,
    isSuccess: Boolean = false,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TazziNavy.copy(alpha = 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSuccess) TazziAccent else TazziAccent.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                contentDescription = null,
                tint = TazziAccent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TazziWhite,
            )
        }
    }
}

@Composable
private fun AuthActionDialog(
    mode: AuthDialogMode,
    authFeedback: AuthFeedbackState,
    onDismiss: () -> Unit,
    onSwitchMode: (AuthDialogMode) -> Unit,
    onSubmitSignIn: (email: String, password: String) -> Unit,
    onSubmitSignUp: (name: String, email: String, password: String) -> Unit,
    onSubmitReset: (email: String) -> Unit,
) {
    var name by remember(mode) { mutableStateOf("") }
    var email by remember(mode) { mutableStateOf("") }
    var password by remember(mode) { mutableStateOf("") }
    var showPassword by remember(mode) { mutableStateOf(false) }

    val titleRes = when (mode) {
        AuthDialogMode.SIGN_IN -> R.string.auth_dialog_sign_in_title
        AuthDialogMode.SIGN_UP -> R.string.auth_dialog_sign_up_title
        AuthDialogMode.PASSWORD_RESET -> R.string.auth_dialog_reset_title
    }

    AlertDialog(
        onDismissRequest = {
            if (!authFeedback.isLoading) {
                onDismiss()
            }
        },
        containerColor = TazziSurfaceElevated,
        titleContentColor = TazziWhite,
        textContentColor = TazziTextSecondary,
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val inlineError = authFeedback.errorMessageRes?.let { stringResource(it) }
                    ?: authFeedback.errorDetail
                if (!inlineError.isNullOrBlank()) {
                    AuthStatusBanner(message = inlineError, isSuccess = false)
                }

                if (mode == AuthDialogMode.SIGN_UP) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        enabled = !authFeedback.isLoading,
                        label = { Text(stringResource(R.string.auth_field_name)) },
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    singleLine = true,
                    enabled = !authFeedback.isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    label = { Text(stringResource(R.string.auth_field_email)) },
                    colors = authFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (mode != AuthDialogMode.PASSWORD_RESET) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        singleLine = true,
                        enabled = !authFeedback.isLoading,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        label = { Text(stringResource(R.string.auth_field_password)) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.auth_field_password),
                                    tint = TazziTextSecondary,
                                )
                            }
                        },
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (mode == AuthDialogMode.SIGN_IN) {
                    TextButton(
                        onClick = { onSwitchMode(AuthDialogMode.PASSWORD_RESET) },
                        enabled = !authFeedback.isLoading,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(
                            text = stringResource(R.string.auth_forgot_password),
                            color = TazziAccent,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (mode) {
                        AuthDialogMode.SIGN_IN -> onSubmitSignIn(email, password)
                        AuthDialogMode.SIGN_UP -> onSubmitSignUp(name, email, password)
                        AuthDialogMode.PASSWORD_RESET -> onSubmitReset(email)
                    }
                },
                enabled = !authFeedback.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TazziAccent,
                    contentColor = TazziWhite,
                ),
            ) {
                if (authFeedback.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = TazziWhite,
                        strokeWidth = 2.dp,
                    )
                } else {
                    val actionRes = when (mode) {
                        AuthDialogMode.SIGN_IN -> R.string.profile_btn_sign_in
                        AuthDialogMode.SIGN_UP -> R.string.profile_btn_create_account
                        AuthDialogMode.PASSWORD_RESET -> R.string.auth_send_reset
                    }
                    Text(stringResource(actionRes))
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !authFeedback.isLoading,
            ) {
                Text(
                    text = stringResource(R.string.auth_cancel),
                    color = TazziTextSecondary,
                )
            }
        },
    )
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = TazziSurfaceInteractive,
    unfocusedContainerColor = TazziSurfaceCard,
    focusedBorderColor = TazziAccent,
    unfocusedBorderColor = TazziBorderSubtle,
    focusedTextColor = TazziWhite,
    unfocusedTextColor = TazziWhite,
    focusedLabelColor = TazziAccent,
    unfocusedLabelColor = TazziTextSecondary,
)

@Composable
private fun ProfileShortcutRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = TazziSurfaceCard,
        border = BorderStroke(1.dp, TazziBorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TazziAccent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TazziWhite,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TazziTextSecondary,
            )
        }
    }
}
