package com.example

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.RatiblyAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.RatiblyViewModel
import java.io.PrintWriter
import java.io.StringWriter

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    val sharedPrefs = getSharedPreferences("ratibly_prefs", Context.MODE_PRIVATE)

    // Uncaught exception reporter
    val originalHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      val writer = StringWriter()
      throwable.printStackTrace(PrintWriter(writer))
      val stackTrace = writer.toString()
      Log.e("RatiblyCrash", "CRASH in thread ${thread.name}: $stackTrace")
      sharedPrefs.edit().putString("last_crash", stackTrace).commit()
      
      originalHandler?.uncaughtException(thread, throwable) ?: System.exit(1)
    }

    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: RatiblyViewModel = viewModel()
      val state by viewModel.uiState.collectAsState()

      MyApplicationTheme(
        darkThemeMode = state.darkThemeMode,
        accentColorKey = state.accentColorKey
      ) {
        var lastCrash by remember { mutableStateOf(sharedPrefs.getString("last_crash", null)) }

        if (lastCrash != null) {
          // Crash Diagnostics Screen
          Scaffold(
            containerColor = Color(0xFF121212)
          ) { innerPadding ->
            Box(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
              ) {
                Text(
                  text = "⚠️ واجه تطبيق رتبلي خطأً تقنياً",
                  color = Color(0xFFF2B8B5),
                  fontSize = 20.sp,
                  fontWeight = FontWeight.Bold,
                  textAlign = TextAlign.Center
                )

                Text(
                  text = "تفاصيل المشكلة والتعليمات الفنية للمزامنة:",
                  color = Color.White.copy(alpha = 0.8f),
                  fontSize = 13.sp,
                  textAlign = TextAlign.Center
                )

                SelectionContainer {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .weight(1f)
                      .background(Color(0xFF1D1B20), RoundedCornerShape(16.dp))
                      .border(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                      .padding(16.dp)
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                    ) {
                      Text(
                        text = lastCrash ?: "No stack trace available",
                        color = Color(0xFFE6E1E5),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Button(
                    onClick = {
                      sharedPrefs.edit().remove("last_crash").commit()
                      lastCrash = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                    modifier = Modifier.weight(1f)
                  ) {
                    Text("مسح الخطأ وإعادة التشغيل", color = Color.White, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        } else {
          RatiblyAppScreen(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
          )
        }
      }
    }
  }
}

