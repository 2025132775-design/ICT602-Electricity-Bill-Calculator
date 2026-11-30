package com.example.individualassignment;

import android.content.Intent;
import android.database.SQLException;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import android.database.Cursor;
import android.view.View;
import android.widget.Button;
public class MainActivity extends AppCompatActivity {

    private Spinner spinnerMonth;
    private EditText editUnits;
    private RadioGroup radioGroupRebate;
    private TextView textTotalCharges;
    private TextView textFinalCost;
    private long editingBillId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),
                (view, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });

        spinnerMonth = findViewById(R.id.spinnerMonth);
        editUnits = findViewById(R.id.editUnits);
        radioGroupRebate = findViewById(R.id.radioGroupRebate);
        View.OnClickListener hideKeyboard = view -> {
            android.view.inputmethod.InputMethodManager keyboard =
                    (android.view.inputmethod.InputMethodManager)
                            getSystemService(INPUT_METHOD_SERVICE);

            keyboard.hideSoftInputFromWindow(editUnits.getWindowToken(), 0);
            editUnits.clearFocus();
        };

        for (int i = 0; i < radioGroupRebate.getChildCount(); i++) {
            radioGroupRebate.getChildAt(i).setOnClickListener(hideKeyboard);
        }
        textTotalCharges = findViewById(R.id.textTotalCharges);
        textFinalCost = findViewById(R.id.textFinalCost);

        editingBillId = getIntent().getLongExtra(BillDetailActivity.EXTRA_BILL_ID, -1);
        Button aboutButton = findViewById(R.id.buttonAbout);
        aboutButton.setVisibility(editingBillId == -1 ? View.VISIBLE : View.GONE);

        aboutButton.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, AboutActivity.class);
            startActivity(intent);
        });
        if (editingBillId != -1) {
            Button calculateButton = findViewById(R.id.buttonCalculate);
            calculateButton.setText("Save Changes");
            findViewById(R.id.buttonHistory).setVisibility(View.GONE);

            if (savedInstanceState == null) {
                loadBillForEditing();
            }
        }

        findViewById(R.id.buttonCalculate).setOnClickListener(view -> calculateBill());

        findViewById(R.id.buttonHistory).setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, BillHistoryActivity.class);
            startActivity(intent);
        });
    }
    private void loadBillForEditing() {
        String query = "SELECT month, units, rebate_percent, total_charges, final_cost "
                + "FROM bills WHERE id = ?";
        String[] args = {String.valueOf(editingBillId)};

        try (DataHelper helper = new DataHelper(this);
             Cursor cursor = helper.getReadableDatabase().rawQuery(query, args)) {

            if (!cursor.moveToFirst()) {
                Toast.makeText(this, "Bill could not be found.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            String savedMonth = cursor.getString(0);
            for (int i = 0; i < spinnerMonth.getCount(); i++) {
                if (savedMonth.equals(spinnerMonth.getItemAtPosition(i).toString())) {
                    spinnerMonth.setSelection(i);
                    break;
                }
            }

            editUnits.setText(String.valueOf(cursor.getInt(1)));

            int[] rebateButtons = {
                    R.id.radioRebate0, R.id.radioRebate1, R.id.radioRebate2,
                    R.id.radioRebate3, R.id.radioRebate4, R.id.radioRebate5
            };
            radioGroupRebate.check(rebateButtons[cursor.getInt(2)]);

            textTotalCharges.setText("Total charges: "
                    + formatRM(new BigDecimal(cursor.getString(3))));
            textFinalCost.setText("Final cost after rebate: "
                    + formatRM(new BigDecimal(cursor.getString(4))));

        } catch (SQLException e) {
            Toast.makeText(this, "Could not open the bill.", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
    private void calculateBill() {
        textTotalCharges.setText("Total charges: RM —");
        textFinalCost.setText("Final cost after rebate: RM —");

        String input = editUnits.getText().toString().trim();

        if (input.isEmpty()) {
            editUnits.setError("Enter your electricity usage.");
            editUnits.requestFocus();
            return;
        }

        int units;
        try {
            units = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            editUnits.setError("Enter a whole number from 1 to 1000.");
            editUnits.requestFocus();
            return;
        }

        if (units < 1 || units > 1000) {
            editUnits.setError("Usage must be between 1 and 1000 kWh.");
            editUnits.requestFocus();
            return;
        }

        int rebatePercent = getSelectedRebate();
        if (rebatePercent < 0) {
            Toast.makeText(this, "Select a rebate percentage.", Toast.LENGTH_SHORT).show();
            return;
        }

        String month = spinnerMonth.getSelectedItem().toString();
        BigDecimal totalCharges = calculateTotalCharges(units);
        BigDecimal finalCost = totalCharges
                .multiply(BigDecimal.valueOf(100 - rebatePercent))
                .movePointLeft(2);

        textTotalCharges.setText("Total charges: " + formatRM(totalCharges));
        textFinalCost.setText("Final cost after rebate: " + formatRM(finalCost));

        saveBill(month, units, rebatePercent, totalCharges, finalCost);
    }

    private int getSelectedRebate() {
        int selectedId = radioGroupRebate.getCheckedRadioButtonId();

        if (selectedId == R.id.radioRebate0) return 0;
        if (selectedId == R.id.radioRebate1) return 1;
        if (selectedId == R.id.radioRebate2) return 2;
        if (selectedId == R.id.radioRebate3) return 3;
        if (selectedId == R.id.radioRebate4) return 4;
        if (selectedId == R.id.radioRebate5) return 5;

        return -1;
    }

    private BigDecimal calculateTotalCharges(int units) {
        // Divide usage across the four tariff blocks.
        int firstBlock = Math.min(units, 200);
        int secondBlock = Math.min(Math.max(units - 200, 0), 100);
        int thirdBlock = Math.min(Math.max(units - 300, 0), 300);
        int fourthBlock = Math.max(units - 600, 0);

        // Each rate is in thousandths of RM per kWh. For example, 218 = RM0.218.
        int totalThousandths = firstBlock * 218
                + secondBlock * 334
                + thirdBlock * 516
                + fourthBlock * 546;

        return BigDecimal.valueOf(totalThousandths, 3);
    }

    private String formatRM(BigDecimal amount) {
        return "RM " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void saveBill(String month, int units, int rebatePercent,
                          BigDecimal totalCharges, BigDecimal finalCost) {
        String total = totalCharges.toPlainString();
        String cost = finalCost.toPlainString();

        try (DataHelper helper = new DataHelper(this)) {
            if (editingBillId != -1) {
                int updatedRows = helper.updateBill(
                        editingBillId, month, units, rebatePercent, total, cost
                );

                String message = updatedRows == 1
                        ? "Bill updated."
                        : "This bill no longer exists.";

                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            long newBillId = helper.insertBill(month, units, rebatePercent, total, cost);

            String message = newBillId == -1
                    ? "Bill could not be saved."
                    : "Bill saved for " + month + ".";

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        } catch (SQLException e) {
            Log.e("MainActivity", "Could not save bill", e);
            Toast.makeText(this, "Bill could not be saved.", Toast.LENGTH_SHORT).show();
        }
    }
}