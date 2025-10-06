package com.example.tictactoe

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import com.example.xando.R
import kotlin.math.max
import kotlin.math.min

class GameActivity : AppCompatActivity() {

    private lateinit var buttons: Array<Button>
    private lateinit var tvStatus: TextView
    private var board = Array(9) { "" } // "", "X", "O"
    private var currentPlayer = "X"
    private var gameOver = false
    private var mode = "LOCAL" // or "SOLO"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        mode = intent.getStringExtra("MODE") ?: "LOCAL"

        tvStatus = findViewById(R.id.tvStatus)
        buttons = arrayOf(
            findViewById(R.id.btn0), findViewById(R.id.btn1), findViewById(R.id.btn2),
            findViewById(R.id.btn3), findViewById(R.id.btn4), findViewById(R.id.btn5),
            findViewById(R.id.btn6), findViewById(R.id.btn7), findViewById(R.id.btn8)
        )

        buttons.forEachIndexed { idx, btn ->
            btn.setOnClickListener { onCellClick(idx) }
        }

        findViewById<Button>(R.id.btnReset).setOnClickListener { resetGame() }
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        tvStatus.text = if (mode == "SOLO") "Solo vs AI — you are X" else "Player X's turn"
        resetGame()
    }

    private fun onCellClick(i: Int) {
        if (gameOver) return
        if (board[i].isNotEmpty()) return

        // Human plays X always. For LOCAL both players are human
        if (mode == "SOLO") {
            // human is X
            board[i] = "X"
            buttons[i].text = "X"
            checkPostMove()
            if (!gameOver) {
                aiMove()
            }
        } else { // LOCAL
            board[i] = currentPlayer
            buttons[i].text = currentPlayer
            checkPostMove()
            if (!gameOver) {
                currentPlayer = if (currentPlayer == "X") "O" else "X"
                tvStatus.text = "Player $currentPlayer's turn"
            }
        }
    }

    private fun checkPostMove() {
        val winner = getWinner(board)
        when (winner) {
            "X" -> {
                gameOver = true
                tvStatus.text = "X wins!"
                Toast.makeText(this, "X wins!", Toast.LENGTH_SHORT).show()
            }
            "O" -> {
                gameOver = true
                tvStatus.text = "O wins!"
                Toast.makeText(this, "O wins!", Toast.LENGTH_SHORT).show()
            }
            "DRAW" -> {
                gameOver = true
                tvStatus.text = "Draw!"
                Toast.makeText(this, "Draw!", Toast.LENGTH_SHORT).show()
            }
            else -> {} // continue
        }
    }

    private fun aiMove() {
        val best = findBestMove(board)
        if (best != -1) {
            board[best] = "O"
            buttons[best].text = "O"
            checkPostMove()
            if (!gameOver) tvStatus.text = "Your turn (X)"
        }
    }

    private fun resetGame() {
        board = Array(9) { "" }
        for (b in buttons) b.text = ""
        currentPlayer = "X"
        gameOver = false
        tvStatus.text = if (mode == "SOLO") "Your turn (X)" else "Player X's turn"
    }

    // ---------- Minimax ----------
    private fun findBestMove(b: Array<String>): Int {
        var bestVal = Int.MIN_VALUE
        var bestMove = -1
        for (i in b.indices) {
            if (b[i].isEmpty()) {
                b[i] = "O"
                val moveVal = minimax(b, 0, false)
                b[i] = ""
                if (moveVal > bestVal) {
                    bestMove = i
                    bestVal = moveVal
                }
            }
        }
        return bestMove
    }

    private fun minimax(b: Array<String>, depth: Int, isMax: Boolean): Int {
        when (getWinner(b)) {
            "O" -> return 10 - depth
            "X" -> return depth - 10
            "DRAW" -> return 0
        }
        if (isMax) {
            var best = Int.MIN_VALUE
            for (i in b.indices) {
                if (b[i].isEmpty()) {
                    b[i] = "O"
                    best = max(best, minimax(b, depth + 1, false))
                    b[i] = ""
                }
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (i in b.indices) {
                if (b[i].isEmpty()) {
                    b[i] = "X"
                    best = min(best, minimax(b, depth + 1, true))
                    b[i] = ""
                }
            }
            return best
        }
    }

    private fun getWinner(b: Array<String>): String? {
        val lines = arrayOf(
            intArrayOf(0,1,2), intArrayOf(3,4,5), intArrayOf(6,7,8), // rows
            intArrayOf(0,3,6), intArrayOf(1,4,7), intArrayOf(2,5,8), // cols
            intArrayOf(0,4,8), intArrayOf(2,4,6) // diags
        )
        for (line in lines) {
            val a = b[line[0]]; val c = b[line[1]]; val d = b[line[2]]
            if (a.isNotEmpty() && a == c && a == d) return a
        }
        if (b.all { it.isNotEmpty() }) return "DRAW"
        return null
    }
}
