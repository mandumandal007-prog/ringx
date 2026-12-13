package com.instinct.ringx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Skeleton() }
    }
}

@Composable
private fun Skeleton() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF080B14)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("RINGX", color = Color(0xFF00D9FF), fontSize = 40.sp, fontWeight = FontWeight.Bold)
            Text("build pipeline check", color = Color(0xFF8B93A7), fontSize = 14.sp)
        }
    }
}
