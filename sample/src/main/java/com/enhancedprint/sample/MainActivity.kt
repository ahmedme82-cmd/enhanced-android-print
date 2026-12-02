package com.enhancedprint.sample

import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.enhancedprint.print.EnhancedPrintHelper

/** Tap the button, pick a PDF, choose options, print. */
class MainActivity : ComponentActivity() {

    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) EnhancedPrintHelper.showOptionsAndPrint(this, uri, "Sample print")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val button = Button(this).apply {
            text = "Pick a PDF and print"
            setOnClickListener { pick.launch(arrayOf("application/pdf")) }
        }
        setContentView(FrameLayout(this).apply { addView(button) })
    }
}
