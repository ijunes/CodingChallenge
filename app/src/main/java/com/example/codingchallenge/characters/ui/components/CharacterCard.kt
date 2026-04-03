package com.example.codingchallenge.characters.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.size.Scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.codingchallenge.api.model.Character
import com.example.codingchallenge.ui.sharedCharacterImage
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val IMAGE_BASE_RETRY_DELAY_MS = 2000L
private const val IMAGE_MAX_RETRY_DELAY_MS = 30000L
private val NameGradientColors = listOf(Color.Transparent, Color.Black)
private val NameGradient = Brush.verticalGradient(NameGradientColors)

@Composable
fun CharacterCard(character: Character, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var retryCount by remember(character.image) { mutableIntStateOf(0) }
    var isError by remember(character.image) { mutableStateOf(false) }

    LaunchedEffect(isError) {
        if (isError) {
            val base = IMAGE_BASE_RETRY_DELAY_MS * (1L shl retryCount)
            val jitter = Random.nextLong(0, base / 2)
            delay(minOf(base + jitter, IMAGE_MAX_RETRY_DELAY_MS))
            isError = false
            retryCount++
        }
    }

    val imageRequest = remember(character.image, retryCount) {
        ImageRequest.Builder(context)
            .data(character.image)
            .crossfade(true)
            .scale(Scale.FILL)
            .memoryCacheKey("${character.image}_$retryCount")
            .build()
    }

    val onImageError: (AsyncImagePainter.State.Error) -> Unit = remember(character.image) { { isError = true } }
    val painter = rememberAsyncImagePainter(
        model = imageRequest,
        contentScale = ContentScale.Crop,
        onError = onImageError,
    )

    Card(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = character.name }
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .sharedCharacterImage(character.id)
                    .fillMaxSize()
            )
            if (isError) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(NameGradient)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    minLines = 1,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
        }
    }
}
