package com.example.zalogovnik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import com.example.zalogovnik.ui.CameraPreviewScreen
import com.example.zalogovnik.ui.theme.ZalogovnikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZalogovnikTheme {
                ZalogovnikApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun ZalogovnikApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.SCAN) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            painterResource(it.icon),
                            contentDescription = it.label,
                            modifier = Modifier.width(24.dp)
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentDestination) {
                    AppDestinations.SCAN -> {
                        CameraPreviewScreen(isBatchMode = false)
                    }
                    AppDestinations.BATCH_SCAN -> {
                        CameraPreviewScreen(isBatchMode = true)
                    }
                    AppDestinations.SEARCH -> {
                        Text(
                            text = "Search Screen",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    AppDestinations.DELETE -> {
                        Text(
                            text = "Delete Screen",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    SCAN("Scan", R.drawable.scan),
    SEARCH("Search", R.drawable.search),
    BATCH_SCAN("Batch Scan", R.drawable.update),
    DELETE("Delete", R.drawable.delete),
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ZalogovnikTheme {
        Greeting("Android")
    }
}