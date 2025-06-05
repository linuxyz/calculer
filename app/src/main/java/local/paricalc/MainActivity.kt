package local.paricalc

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var display: TextView
    private var currentInput = ""
    private var firstOperand = 0.0
    private var operator = ""
    private var isOperationPressed = false

    // Load the native library
    companion object {
        init {
            System.loadLibrary("native-lib")
        }
    }

    // Declare the native methods
    external fun stringFromJNI(): String
    external fun addNumbers(a: Double, b: Double): Double

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        display = findViewById(R.id.display)
        display.setText(R.string.calculator_display)

        // Set click listeners for all buttons
        val buttonIds = intArrayOf(
            R.id.btn_zero, R.id.btn_one, R.id.btn_two, R.id.btn_three,
            R.id.btn_four, R.id.btn_five, R.id.btn_six, R.id.btn_seven,
            R.id.btn_eight, R.id.btn_nine, R.id.btn_dot,
            R.id.btn_add, R.id.btn_subtract, R.id.btn_multiply, R.id.btn_divide,
            R.id.btn_equals, R.id.btn_clear
        )

        for (id in buttonIds) {
            findViewById<View>(id).setOnClickListener(buttonClickListener)
        }
    }

    private val buttonClickListener = View.OnClickListener { view ->
        val button = view as Button
        val buttonText = button.text.toString()

        if (buttonText.matches(Regex("[0-9.]+")) || buttonText == "C" || buttonText == ".") {
            when {
                buttonText == "C" -> clearCalculator()
                buttonText == "=" -> calculateResult()
                else -> handleNumberInput(buttonText)
            }
        } else if (buttonText.matches(Regex("[+\\-×÷]"))) {
            handleOperatorInput(buttonText)
        } else if (buttonText == "=") {
            calculateResult()
        }
    }

    private fun handleNumberInput(number: String) {
        if (isOperationPressed) {
            display.text = ""
            isOperationPressed = false
        }

        if (number == "." && display.text.toString().contains(".")) {
            return // Prevent entering multiple decimal points
        }

        display.text = display.text.toString() + number
    }

    private fun handleOperatorInput(op: String) {
        firstOperand = display.text.toString().toDouble()
        operator = op
        isOperationPressed = true
    }

    private fun calculateResult() {
        val secondOperand = display.text.toString().toDouble()
        var result = 0.0

        when (operator) {
            "+" -> result = addNumbers(firstOperand, secondOperand) // Using native implementation for addition
            "-" -> result = firstOperand - secondOperand
            "×" -> result = firstOperand * secondOperand
            "÷" -> {
                if (secondOperand != 0.0) {
                    result = firstOperand / secondOperand
                } else {
                    display.text = "Error: Division by zero"
                    return
                }
            }
        }

        // Format the result to remove trailing .0 if it's a whole number
        display.text = if (result == result.toLong().toDouble()) {
            result.toLong().toString()
        } else {
            result.toString()
        }

        currentInput = ""
        operator = ""
    }

    private fun clearCalculator() {
        display.setText(R.string.calculator_display)
        currentInput = ""
        firstOperand = 0.0
        operator = ""
    }
}