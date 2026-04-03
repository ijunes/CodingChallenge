package com.example.codingchallenge.details.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.codingchallenge.api.model.Character
import com.example.codingchallenge.ui.sharedCharacterImage
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CharacterDetail(character: Character, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        AsyncImage(
            model = character.image,
            contentDescription = character.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .sharedCharacterImage(character.id)
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LabeledText(label = "Species", value = character.species)
            LabeledText(label = "Status", value = character.status)
            LabeledText(label = "Origin", value = character.origin.name)
            if (character.type.isNotEmpty()) {
                LabeledText(label = "Type", value = character.type)
            }
            LabeledText(label = "Created", value = formatCreatedDate(character.created))
        }
    }
}

private val createdDateFormatter = DateTimeFormatter
    .ofPattern("MMMM d, yyyy", Locale.getDefault())
    .withZone(ZoneOffset.UTC)

private fun formatCreatedDate(created: String): String {
    return try {
        createdDateFormatter.format(Instant.parse(created))
    } catch (e: Exception) {
        created
    }
}
