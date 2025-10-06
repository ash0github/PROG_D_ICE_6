package com.example.tictactoe

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.example.xando.R

class OnlineActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseReference
    private lateinit var uid: String

    private lateinit var tvOnlineStatus: TextView
    private lateinit var etRoomId: EditText
    private lateinit var tvRoomInfo: TextView
    private lateinit var gridButtons: Array<Button>

    private var currentRoomId: String? = null
    private var localSymbol = "" // "X" or "O"
    private var gameRef: DatabaseReference? = null
    private var roomListener: ValueEventListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_online)

        tvOnlineStatus = findViewById(R.id.tvOnlineStatus)
        etRoomId = findViewById(R.id.etRoomId)
        tvRoomInfo = findViewById(R.id.tvRoomInfo)
        gridButtons = arrayOf(
            findViewById(R.id.obtn0), findViewById(R.id.obtn1), findViewById(R.id.obtn2),
            findViewById(R.id.obtn3), findViewById(R.id.obtn4), findViewById(R.id.obtn5),
            findViewById(R.id.obtn6), findViewById(R.id.obtn7), findViewById(R.id.obtn8)
        )

        auth = FirebaseAuth.getInstance()
        db = FirebaseDatabase.getInstance().reference.child("games")

        // Button hookups
        findViewById<Button>(R.id.btnCreateRoom).setOnClickListener { createRoom() }
        findViewById<Button>(R.id.btnJoinRoom).setOnClickListener { joinRoom(etRoomId.text.toString().trim()) }
        findViewById<Button>(R.id.btnOnlineReset).setOnClickListener { resetRoom() }

        gridButtons.forEachIndexed { idx, btn -> btn.setOnClickListener { onOnlineCellClick(idx) } }

        signIn()
    }

    override fun onDestroy() {
        super.onDestroy()
        removeRoomListener()
    }

    private fun signIn() {
        auth.signInAnonymously().addOnCompleteListener {
            if (it.isSuccessful) {
                uid = auth.currentUser!!.uid
                tvOnlineStatus.text = "Signed in (uid: ${uid.take(8)})"
            } else {
                tvOnlineStatus.text = "Auth failed"
            }
        }
    }

    private fun createRoom() {
        val roomId = (100000..999999).random().toString()
        val initial = GameState()
        initial.playerX = auth.currentUser?.uid ?: ""
        initial.playerO = ""
        db.child(roomId).setValue(initial).addOnSuccessListener {
            tvRoomInfo.text = "Room created: $roomId — waiting for opponent..."
            currentRoomId = roomId
            localSymbol = "X"
            attachRoomListener(roomId)
        }.addOnFailureListener {
            Toast.makeText(this, "Failed to create room", Toast.LENGTH_SHORT).show()
        }
    }

    private fun joinRoom(roomId: String) {
        if (roomId.isEmpty()) { Toast.makeText(this, "Enter room id", Toast.LENGTH_SHORT).show(); return }
        db.child(roomId).get().addOnSuccessListener getOnSuccessListener@{ snap ->
            if (!snap.exists()) {
                Toast.makeText(this, "Room not found", Toast.LENGTH_SHORT).show()
                return@getOnSuccessListener
            }
            val gs = snap.getValue(GameState::class.java) ?: GameState()
            if (gs.playerO.isNotEmpty()) {
                Toast.makeText(this, "Room full", Toast.LENGTH_SHORT).show()
                return@getOnSuccessListener
            }
            // claim player O
            gs.playerO = auth.currentUser?.uid ?: ""
            db.child(roomId).setValue(gs).addOnSuccessListener {
                currentRoomId = roomId
                localSymbol = "O"
                tvRoomInfo.text = "Joined room $roomId. You are O"
                attachRoomListener(roomId)
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Failed to join", Toast.LENGTH_SHORT).show()
        }
    }

    private fun attachRoomListener(roomId: String) {
        removeRoomListener()
        gameRef = db.child(roomId)
        roomListener = object: ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val gs = snapshot.getValue(GameState::class.java) ?: return
                updateOnlineBoard(gs)
                if (gs.playerO.isNotEmpty() && gs.playerX.isNotEmpty()) {
                    tvRoomInfo.text = "Room: $roomId | X:${gs.playerX.take(6)} O:${gs.playerO.take(6)}\nTurn: ${gs.turn}"
                } else {
                    tvRoomInfo.text = "Room: $roomId | waiting for opponent..."
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        gameRef?.addValueEventListener(roomListener as ValueEventListener)
    }

    private fun removeRoomListener() {
        roomListener?.let { gameRef?.removeEventListener(it) }
        roomListener = null
    }

    private fun onOnlineCellClick(i: Int) {
        val room = currentRoomId ?: return
        gameRef?.get()?.addOnSuccessListener { snap ->
            val gs = snap.getValue(GameState::class.java) ?: return@addOnSuccessListener
            val myUid = auth.currentUser?.uid ?: return@addOnSuccessListener
            val mySymbol = if (myUid == gs.playerX) "X" else if (myUid == gs.playerO) "O" else ""
            if (mySymbol == "") {
                Toast.makeText(this, "Not a player in this room", Toast.LENGTH_SHORT).show()
                return@addOnSuccessListener
            }
            if (gs.turn != mySymbol) {
                Toast.makeText(this, "Not your turn", Toast.LENGTH_SHORT).show()
                return@addOnSuccessListener
            }
            if (gs.board[i].isNotEmpty()) {
                Toast.makeText(this, "Cell already taken", Toast.LENGTH_SHORT).show()
                return@addOnSuccessListener
            }
            val newBoard = gs.board.toMutableList()
            newBoard[i] = mySymbol
            val winner = checkWinnerForBoard(newBoard.toTypedArray())
            val nextTurn = if (winner != null) gs.turn else if (gs.turn == "X") "O" else "X"
            val newState = GameState(board = newBoard, turn = nextTurn, playerX = gs.playerX, playerO = gs.playerO, result = winner ?: "")
            gameRef?.setValue(newState)
        }
    }

    private fun updateOnlineBoard(gs: GameState) {
        // update UI
        for (i in 0..8) {
            gridButtons[i].text = gs.board[i]
        }
        if (gs.result.isNotEmpty()) {
            Toast.makeText(this, when (gs.result) {
                "DRAW" -> "Draw!"
                else -> "${gs.result} wins!"
            }, Toast.LENGTH_SHORT).show()
        }
    }

    private fun resetRoom() {
        val room = currentRoomId ?: return
        gameRef?.get()?.addOnSuccessListener { snap ->
            val gs = snap.getValue(GameState::class.java) ?: GameState()
            gs.board = List(9) { "" }
            gs.turn = "X"
            gs.result = ""
            gameRef?.setValue(gs)
        }
    }

    // re-used winner checker
    private fun checkWinnerForBoard(b: Array<String>): String? {
        val lines = arrayOf(
            intArrayOf(0,1,2), intArrayOf(3,4,5), intArrayOf(6,7,8),
            intArrayOf(0,3,6), intArrayOf(1,4,7), intArrayOf(2,5,8),
            intArrayOf(0,4,8), intArrayOf(2,4,6)
        )
        for (line in lines) {
            val a = b[line[0]]; val c = b[line[1]]; val d = b[line[2]]
            if (a.isNotEmpty() && a == c && a == d) return a
        }
        if (b.all { it.isNotEmpty() }) return "DRAW"
        return null
    }
}
