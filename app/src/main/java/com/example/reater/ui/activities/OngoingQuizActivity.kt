package com.example.reater.ui.activities

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.navArgs
import com.example.reater.models.Quiz
import com.example.reater.ui.compose.screens.ProctoredQuizScreen
import com.example.reater.ui.compose.theme.BackgroundLight
import com.example.reater.ui.compose.theme.ReaterTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OngoingQuizActivity : AppCompatActivity() {

    private lateinit var quiz: Quiz
    private val args: OngoingQuizActivityArgs by navArgs()

    private val currentQuestionIndex = mutableIntStateOf(0)
    private val quizStarted = mutableStateOf(false)
    private val userAnswers = mutableStateMapOf<Int, String>()
    private val remainingMillis = mutableLongStateOf(0L)
    private var totalMillis = 0L
    private var deadline = 0L
    private var timerJob: Job? = null

    private var isSubmitting = false
    private var isQuizStarted = false
    private var isInternalDialogShowing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // PROCTORING: Prevent screenshots and screen recording
        window.setFlags(
            android.view.WindowManager.LayoutParams.FLAG_SECURE,
            android.view.WindowManager.LayoutParams.FLAG_SECURE
        )

        val extraQuiz = intent.getParcelableExtra<Quiz>("quiz")
        quiz = extraQuiz ?: try {
            args.quiz
        } catch (e: Exception) {
            Quiz()
        }

        val questions = quiz.quizList.orEmpty()
        val durationMins = (quiz.quizDuration?.toLongOrNull() ?: 15L).coerceAtLeast(1L)
        totalMillis = durationMins * 60_000L
        remainingMillis.longValue = totalMillis

        val firstQuestion = questions.firstOrNull()
        val subjectLine = firstQuestion?.subjectName?.takeIf { it.isNotBlank() } ?: quiz.subjectId.orEmpty()
        val quizName = quiz.quizname?.takeIf { it.isNotBlank() } ?: "Quiz"

        setContent {
            ReaterTheme {
                if (!quizStarted.value) {
                    Box(modifier = Modifier.fillMaxSize().background(BackgroundLight))
                    return@ReaterTheme
                }
                ProctoredQuizScreen(
                    quizName = quizName,
                    subjectLine = subjectLine,
                    questions = questions,
                    currentIndex = currentQuestionIndex.intValue,
                    answers = userAnswers,
                    remainingMillis = remainingMillis.longValue,
                    totalMillis = totalMillis,
                    onSelectOption = { key -> userAnswers[currentQuestionIndex.intValue] = key },
                    onPrevious = {
                        if (currentQuestionIndex.intValue > 0) currentQuestionIndex.intValue--
                    },
                    onNext = {
                        if (currentQuestionIndex.intValue >= questions.lastIndex) {
                            showSubmitConfirmDialog()
                        } else {
                            currentQuestionIndex.intValue++
                        }
                    },
                    onJumpTo = { index -> currentQuestionIndex.intValue = index }
                )
            }
        }

        if (questions.isEmpty()) {
            Toast.makeText(this, "This quiz has no questions yet.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        showProctoringStartDialog()
    }

    private fun showProctoringStartDialog() {
        isInternalDialogShowing = true
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Proctoring Rules")
        builder.setMessage("This quiz is strictly proctored.\n\n• Do NOT minimize the app.\n• Do NOT switch windows or open notifications.\n• Screenshots are disabled.\n\nAny violation will forcefully submit your quiz. Click below when you are ready.")
        builder.setPositiveButton("Start Test") { _, _ ->
            isInternalDialogShowing = false
            isQuizStarted = true
            quizStarted.value = true
            startTimer()
        }
        builder.setCancelable(false)
        builder.create().show()
    }

    private fun startTimer() {
        deadline = SystemClock.elapsedRealtime() + totalMillis
        timerJob = lifecycleScope.launch {
            while (true) {
                val left = deadline - SystemClock.elapsedRealtime()
                remainingMillis.longValue = left.coerceAtLeast(0L)
                if (left <= 0L) break
                delay(250L)
            }
            if (!isSubmitting) {
                Toast.makeText(this@OngoingQuizActivity, "Time's up!", Toast.LENGTH_SHORT).show()
                submitQuiz()
            }
        }
    }

    private fun showSubmitConfirmDialog() {
        val total = quiz.quizList.orEmpty().size
        val unanswered = total - userAnswers.size
        val message = if (unanswered > 0) {
            "You have answered ${userAnswers.size} of $total questions. $unanswered unanswered will get no marks.\n\nSubmit the test?"
        } else {
            "You have answered all $total questions.\n\nSubmit the test?"
        }
        isInternalDialogShowing = true
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Submit Test?")
        builder.setMessage(message)
        builder.setPositiveButton("Submit") { _, _ ->
            isInternalDialogShowing = false
            submitQuiz()
        }
        builder.setNegativeButton("Keep answering") { dialog, _ ->
            isInternalDialogShowing = false
            dialog.dismiss()
        }
        builder.setOnCancelListener { isInternalDialogShowing = false }
        builder.create().show()
    }

    private fun submitQuiz() {
        if (isSubmitting) return
        isSubmitting = true
        timerJob?.cancel()

        var score = 0
        val questions = quiz.quizList.orEmpty()
        questions.forEachIndexed { index, question ->
            val userAns = userAnswers[index]
            if (userAns?.trim().equals(question.CorrectAnswer.trim(), ignoreCase = true)) {
                score++
            }
        }

        Toast.makeText(this, "Quiz has been submitted.", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, QuizResultActivity::class.java)
        intent.putExtra("FINAL_SCORE", score)
        intent.putExtra("TOTAL_QUESTIONS", questions.size)
        startActivity(intent)
        finish()
    }

    private fun showLeaveDialog() {
        isInternalDialogShowing = true
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Submit Quiz?")
        builder.setMessage("Are you sure you want to leave? This action will forcefully submit your active quiz. The timer keeps running.")
        builder.setPositiveButton("Submit") { _, _ ->
            isInternalDialogShowing = false
            submitQuiz()
        }
        builder.setNegativeButton("Cancel") { dialog, _ ->
            isInternalDialogShowing = false
            dialog.dismiss()
        }
        builder.setCancelable(false)
        builder.create().show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!isQuizStarted || isSubmitting) {
            super.onBackPressed()
            return
        }
        showLeaveDialog()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isQuizStarted && !isSubmitting) {
            Toast.makeText(this, "Quiz forcefully submitted due to app switching/minimizing!", Toast.LENGTH_LONG).show()
            submitQuiz()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && isQuizStarted && !isSubmitting && !isInternalDialogShowing) {
            Toast.makeText(this, "Proctoring Warning: Please do not change windows or pull down notifications!", Toast.LENGTH_SHORT).show()
            submitQuiz()
        }
    }
}
