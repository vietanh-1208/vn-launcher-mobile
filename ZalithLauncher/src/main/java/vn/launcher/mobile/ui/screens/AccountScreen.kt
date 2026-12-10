package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.launcher.mobile.ui.model.AccountItem
import vn.launcher.mobile.ui.model.AccountType
import vn.launcher.mobile.ui.model.MicrosoftAuthSessionUi
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.LocalVnStrings
import vn.launcher.mobile.ui.theme.VnColors

private val OFFLINE_USERNAME_REGEX = Regex("^[A-Za-z0-9_]{3,16}$")

@Composable
fun AccountScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val strings = LocalVnStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.accountsTitle,
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (state.accounts.isNotEmpty()) {
            items(state.accounts, key = { it.id }) { account ->
                val isSelected = account.id == state.activeAccountId || account.isActive
                AccountListItemCard(
                    account = account,
                    isActive = isSelected,
                    onSelect = { actions.onSelectAccount(account.id) },
                    onDelete = { actions.onDeleteAccount(account.id) }
                )
            }
        }

        item {
            OfflineAccountCreatorCard(
                onCreateOfflineAccount = actions.onCreateOfflineAccount
            )
        }

        item {
            MicrosoftDeviceCodeCard(
                auth = state.microsoftAuth,
                onStartLogin = actions.onStartMicrosoftLogin,
                onOpenUrl = actions.onOpenMicrosoftVerificationUrl,
                onCancelLogin = actions.onCancelMicrosoftLogin
            )
        }

        item {
            ElyByLoginCard(
                isLoggingIn = state.isElyByLoggingIn,
                errorMessage = state.elyByError,
                onLoginElyBy = actions.onLoginElyBy
            )
        }
    }
}

@Composable
private fun ElyByLoginCard(
    isLoggingIn: Boolean,
    errorMessage: String?,
    onLoginElyBy: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val canSubmit = email.trim().isNotEmpty() && password.isNotEmpty() && !isLoggingIn

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Đăng nhập Ely.by",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email hoặc Tên tài khoản Ely.by") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu Ely.by") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VnColors.Error
                )
            }
            Button(
                onClick = { onLoginElyBy(email.trim(), password) },
                enabled = canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VnColors.Primary,
                    contentColor = VnColors.OnPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isLoggingIn) "Đang đăng nhập Ely.by..." else "Đăng nhập Ely.by",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OfflineAccountCreatorCard(
    onCreateOfflineAccount: (String) -> Unit
) {
    val strings = LocalVnStrings.current
    var username by remember { mutableStateOf("") }
    val trimmed = username.trim()
    val isValid = OFFLINE_USERNAME_REGEX.matches(trimmed)

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.addOfflineTitle,
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = username,
                onValueChange = { if (it.length <= 16) username = it },
                label = { Text(strings.offlineUsernameLabel) },
                supportingText = {
                    Text(
                        text = if (username.isNotEmpty() && !isValid) {
                            strings.offlineUsernameRuleError
                        } else {
                            strings.offlineUsernameHint
                        },
                        color = if (username.isNotEmpty() && !isValid) VnColors.Error else VnColors.TextSecondary
                    )
                },
                isError = username.isNotEmpty() && !isValid,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (isValid) {
                        onCreateOfflineAccount(trimmed)
                        username = ""
                    }
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VnColors.Primary,
                    contentColor = VnColors.OnPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.createOfflineBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MicrosoftDeviceCodeCard(
    auth: MicrosoftAuthSessionUi,
    onStartLogin: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCancelLogin: () -> Unit
) {
    val strings = LocalVnStrings.current
    val clipboard = LocalClipboardManager.current

    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = strings.microsoftAuthTitle,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = strings.microsoftAuthDesc,
                style = MaterialTheme.typography.bodyMedium
            )

            if (!auth.isInProgress && auth.userCode.isNullOrBlank()) {
                Button(
                    onClick = onStartLogin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.MicrosoftBlue,
                        contentColor = VnColors.OnPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.startMicrosoftLoginBtn, fontWeight = FontWeight.Bold)
                }
            } else {
                auth.userCode?.let { code ->
                    Surface(
                        color = VnColors.MicrosoftContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.deviceCodeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = VnColors.MicrosoftBlue
                            )
                            Text(
                                text = code,
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = FontFamily.Monospace,
                                color = VnColors.TextPrimary
                            )
                            Text(
                                text = auth.verificationUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = VnColors.MicrosoftBlue
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(code)) }
                        ) {
                            Text(strings.copyCodeBtn)
                        }
                        Button(
                            onClick = { onOpenUrl(auth.verificationUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VnColors.MicrosoftBlue,
                                contentColor = VnColors.OnPrimary
                            )
                        ) {
                            Text(strings.openBrowserBtn)
                        }
                        OutlinedButton(onClick = onCancelLogin) {
                            Text(strings.cancelBtn)
                        }
                    }
                }
            }

            auth.statusMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodyMedium)
            }
            auth.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VnColors.Error
                )
            }
        }
    }
}

@Composable
private fun AccountListItemCard(
    account: AccountItem,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalVnStrings.current
    val isMs = account.type == AccountType.MICROSOFT
    val isEly = account.type == AccountType.ELY_BY

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) VnColors.PrimaryContainer else VnColors.Surface
        ),
        border = BorderStroke(1.dp, if (isActive) VnColors.Primary else VnColors.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = when {
                    isMs -> VnColors.MicrosoftBlue
                    isEly -> VnColors.Primary
                    else -> VnColors.PrimaryDark
                }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = account.username,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActive) {
                        Surface(
                            color = VnColors.Primary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = strings.activeBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = VnColors.OnPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = when {
                        isMs -> strings.microsoftLabel
                        isEly -> "Ely.by"
                        else -> strings.offlineLabel
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isMs -> VnColors.MicrosoftBlue
                        isEly -> VnColors.Primary
                        else -> VnColors.OfflineGray
                    }
                )
                Text(
                    text = "UUID: ${account.uuid}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.deleteAccountBtn,
                    tint = VnColors.Error
                )
            }
        }
    }
}
