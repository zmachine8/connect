package ee.ut.connect.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import ee.ut.connect.data.repository.ConnectGroup
import ee.ut.connect.data.repository.GroupRepository

@Composable
internal fun GroupMembersDialog(groupId: String, onClose: () -> Unit) {
    val repository = remember { GroupRepository() }
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    var group by remember(groupId) { mutableStateOf<ConnectGroup?>(null) }
    var loadFailed by remember(groupId) { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var removal by remember { mutableStateOf<String?>(null) }
    val memberIds = group?.memberIds.orEmpty()
    var names by remember(memberIds) { mutableStateOf(emptyMap<String, String>()) }
    DisposableEffect(groupId) {
        val listener = repository.observeGroup(groupId) { result ->
            group = result.getOrNull()
            loadFailed = result.isFailure
        }
        onDispose { listener.remove() }
    }
    DisposableEffect(memberIds) {
        val listener = memberIds.takeIf { it.isNotEmpty() }?.let {
            repository.observeMemberProfiles(it) { profiles -> names = profiles }
        }
        onDispose { listener?.remove() }
    }
    val owner = group?.createdBy
    val isOwner = uid != null && uid == owner
    fun finish(result: Result<Unit>) {
        busy = false
        actionError = result.exceptionOrNull()?.let {
            if (it is IllegalArgumentException) it.message else "Could not update members. Check your connection and group permissions."
        }
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Group members") },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    loadFailed -> Text("Could not load this group.")
                    group == null -> CircularProgressIndicator()
                    else -> memberIds.forEach { id ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val label = names[id] ?: if (id == uid) "You" else "Member"
                            Text(if (id == owner) "$label · Owner" else label, Modifier.weight(1f))
                            if (isOwner && id != owner) {
                                TextButton(onClick = { removal = id }, enabled = !busy) { Text("Remove") }
                            }
                        }
                    }
                }
                if (isOwner && memberIds.size < 10) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; actionError = null },
                        label = { Text("Username") },
                        singleLine = true,
                        enabled = !busy,
                    )
                    TextButton(
                        enabled = !busy && username.isNotBlank(),
                        onClick = {
                            busy = true
                            actionError = null
                            repository.addMemberByUsername(groupId, username) {
                                if (it.isSuccess) username = ""
                                finish(it)
                            }
                        },
                    ) { Text("Add member") }
                } else if (isOwner) {
                    Text("This group has reached its 10-member limit.")
                }
                if (busy) CircularProgressIndicator()
                actionError?.let { Text(it) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
    )

    removal?.let { id ->
        AlertDialog(
            onDismissRequest = { removal = null },
            title = { Text("Remove ${names[id] ?: "this member"}?") },
            confirmButton = {
                TextButton(onClick = {
                    removal = null
                    busy = true
                    actionError = null
                    repository.removeMember(groupId, id, ::finish)
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancel") } },
        )
    }
}
