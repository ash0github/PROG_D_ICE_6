package com.example.tictactoe

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import com.example.xando.GameActivity
import com.example.xando.OnlineActivity
import com.example.xando.R

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnLocal).setOnClickListener {
            startGame("LOCAL")
        }
        findViewById<Button>(R.id.btnSolo).setOnClickListener {
            startGame("SOLO")
        }
        findViewById<Button>(R.id.btnOnline).setOnClickListener {
            startActivity(Intent(this, OnlineActivity::class.java))
        }
    }

    private fun startGame(mode: String) {
        val i = Intent(this, GameActivity::class.java)
        i.putExtra("MODE", mode)
        startActivity(i)
    }
}
