package io.ferventio.shared.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import io.ferventio.shared.generated.resources.Res
import io.ferventio.shared.generated.resources.ferventio
import org.jetbrains.compose.resources.painterResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FerventioStartupScreen(
    message: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FerventioBrandMark()
            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator()
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
fun FerventioBrandMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(Res.drawable.ferventio),
        contentDescription = null,
        modifier = modifier.size(76.dp).clip(MaterialTheme.shapes.large),
    )
}
