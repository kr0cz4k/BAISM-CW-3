package com.example.rickandmortyapp

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

private val BackgroundColor = Color(0xFFF3F7F6)
private val PrimaryColor = Color(0xFF039BE5)
private val DarkColor = Color(0xFF07405D)
private val AccentColor = Color(0xFF8FBED5)
private val CardColor = Color.White
private val TextColor = Color(0xFF2B3948)

data class Character(
    val id: Int,
    val name: String,
    val status: String,
    val species: String,
    val image: String
)

class MainActivity : ComponentActivity() {

    private val client = OkHttpClient.Builder()
        .certificatePinner(
            CertificatePinner.Builder()
                .add(
                    "rickandmortyapi.com",
                    "sha256/4HQtdsbE14lqcEw5YHG4JVx5rHWfpCmS09cZ0yfVd4U="
                )
                .build()
        )
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            RickAndMortyScreen()
        }
    }
    fun loadCharacters(onResult: (List<Character>) -> Unit) {
        Thread {
            try {
                val request = Request.Builder()
                    .url("https://rickandmortyapi.com/api/character")
                    .get()
                    .build()

                val responseText = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }

                    response.body?.string() ?: throw IOException("Pusta odpowiedź")
                }

                val json = JSONObject(responseText)
                val results = json.getJSONArray("results")
                val characters = mutableListOf<Character>()

                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)

                    characters.add(
                        Character(
                            id = item.getInt("id"),
                            name = item.getString("name"),
                            status = item.getString("status"),
                            species = item.getString("species"),
                            image = item.getString("image")
                        )
                    )
                }

                runOnUiThread {
                    onResult(characters)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    onResult(emptyList())
                }
            }
        }.start()
    }

    fun loadCharacterById(
        id: Int,
        onResult: (Character?) -> Unit
    ) {
        Thread {
            try {
                val request = Request.Builder()
                    .url("https://rickandmortyapi.com/api/character/$id")
                    .get()
                    .build()

                val responseText = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }

                    response.body?.string() ?: throw IOException("Pusta odpowiedź")
                }

                val item = JSONObject(responseText)

                val character = Character(
                    id = item.getInt("id"),
                    name = item.getString("name"),
                    status = item.getString("status"),
                    species = item.getString("species"),
                    image = item.getString("image")
                )

                runOnUiThread {
                    onResult(character)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    onResult(null)
                }
            }
        }.start()
    }
}

@SuppressLint("ContextCastToActivity")
@Composable
fun RickAndMortyScreen() {

    var characters by remember { mutableStateOf<List<Character>>(emptyList()) }
    var selectedCharacter by remember { mutableStateOf<Character?>(null) }
    var characterId by remember { mutableStateOf("1") }
    var message by remember { mutableStateOf("Wybierz operację.") }

    val activity = androidx.compose.ui.platform.LocalContext.current as MainActivity

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {

        Text(
            text = "RICK AND MORTY",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = DarkColor
        )

        Text(
            text = "Character Explorer • API",
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryColor
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = {
                message = "Pobieranie listy postaci..."

                activity.loadCharacters { result ->
                    characters = result
                    selectedCharacter = null
                    message = if (result.isEmpty()) {
                        "Nie udało się pobrać postaci."
                    } else {
                        "Pobrano ${result.size} postaci (pierwsza strona API)."
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryColor
            )
        ) {
            Text(
                text = "Pobierz listę postaci",
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "WYSZUKAJ POSTAĆ",
            style = MaterialTheme.typography.labelLarge,
            color = DarkColor,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = characterId,
            onValueChange = { characterId = it },
            label = { Text("ID postaci") },
            placeholder = { Text("Np. 1") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryColor,
                focusedLabelColor = PrimaryColor,
                cursorColor = PrimaryColor
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                val id = characterId.toIntOrNull()

                if (id == null || id < 1) {
                    message = "Podaj prawidłowe ID."
                } else {
                    message = "Pobieranie postaci..."

                    activity.loadCharacterById(id) { result ->
                        selectedCharacter = result
                        characters = emptyList()

                        message = if (result == null) {
                            "Nie udało się pobrać postaci."
                        } else {
                            "Pobrano postać."
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DarkColor
            )
        ) {
            Text(
                text = "Pobierz postać o podanym ID",
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryColor,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(8.dp))

        selectedCharacter?.let { character ->
            CharacterItem(character)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(characters) { character ->
                CharacterItem(character)
            }
        }
    }
}

@Composable
fun CharacterItem(character: Character) {

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        AccentColor,
                        RoundedCornerShape(50)
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "${character.id}. ${character.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkColor
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = character.status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrimaryColor
                )

                Text(
                    text = "Gatunek: ${character.species}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextColor
                )
            }
        }
    }
}
