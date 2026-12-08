/*
 * VN Launcher Mobile (GNU GPLv3)
 */
package vn.launcher.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import vn.launcher.mobile.ui.model.ServerItem
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import vn.launcher.mobile.ui.theme.VnColors

@Composable
fun ServersScreen(
    state: VnUiState,
    actions: VnUiActions,
    modifier: Modifier = Modifier
) {
    val isVi = state.language == VnLanguage.VI

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
            border = BorderStroke(1.dp, VnColors.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Thêm máy chủ" else "Add Server",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(onClick = actions.onRefreshServers) {
                        Text(if (isVi) "Làm mới / Ping" else "Refresh / Ping")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.newServerName,
                        onValueChange = actions.onNewServerNameChange,
                        label = { Text(if (isVi) "Tên gợi nhớ" else "Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.newServerIp,
                        onValueChange = actions.onNewServerIpChange,
                        label = { Text(if (isVi) "Địa chỉ IP" else "Server IP") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Button(
                    onClick = actions.onAddUserServer,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isVi) "Lưu máy chủ" else "Save Server")
                }

                Text(
                    text = if (isVi) {
                        "Danh sách máy chủ ghim & đối tác tự động đồng bộ từ VN Launcher."
                    } else {
                        "Featured & partner servers sync automatically with VN Launcher."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VnColors.TextSecondary
                )

                if (state.isLoadingServers) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = VnColors.Primary
                    )
                }
            }
        }

        state.servers.forEach { srv ->
            ServerCard(
                server = srv,
                isVi = isVi,
                onJoin = { actions.onJoinServer(srv) },
                onDelete = { actions.onDeleteUserServer(srv.ip) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ServerCard(
    server: ServerItem,
    isVi: Boolean,
    onJoin: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = VnColors.Surface),
        border = BorderStroke(1.dp, VnColors.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = server.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!server.badge.isNullOrBlank()) {
                        Surface(
                            color = VnColors.PrimaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = server.badge,
                                color = VnColors.PrimaryDark,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (server.pingMs != null) {
                        Surface(
                            color = VnColors.PrimaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${server.pingMs} ms",
                                color = VnColors.PrimaryDark,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    text = server.ip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VnColors.PrimaryDark
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!server.isFeatured) {
                    OutlinedButton(onClick = onDelete) {
                        Text(if (isVi) "Xoá" else "Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = onJoin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VnColors.Primary,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isVi) "Vào game" else "Play")
                }
            }
        }
    }
}
