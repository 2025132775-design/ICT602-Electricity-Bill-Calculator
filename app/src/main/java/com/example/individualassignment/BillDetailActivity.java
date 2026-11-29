package com.example.individualassignment;

import android.database.Cursor;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import android.content.Intent;
import android.database.SQLException;
import androidx.appcompat.app.AlertDialog;

public class BillDetailActivity extends AppCompatActivity {

    public static final String EXTRA_BILL_ID = "bill_id";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bill_detail);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),
                (view, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });

        long billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);

        findViewById(R.id.buttonEditBill).setOnClickListener(view -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(EXTRA_BILL_ID, billId);
            startActivity(intent);
        });

        findViewById(R.id.buttonDeleteBill).setOnClickListener(view ->
                new AlertDialog.Builder(this)
                        .setTitle("Delete this bill?")
                        .setMessage("This saved bill will be permanently deleted.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (dialog, which) -> deleteBill(billId))
                        .show()
        );
    }

    private void showBillDetails(long billId) {
        TextView textBillDetails = findViewById(R.id.textBillDetails);

        String query = "SELECT month, units, total_charges, rebate_percent, final_cost "
                + "FROM bills WHERE id = ?";

        try (DataHelper helper = new DataHelper(this);
             Cursor cursor = helper.getReadableDatabase().rawQuery(
                     query, new String[]{String.valueOf(billId)})) {

            if (!cursor.moveToFirst()) {
                Toast.makeText(this, "Bill could not be found.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            String month = cursor.getString(0);
            int units = cursor.getInt(1);
            String totalCharges = formatRM(cursor.getString(2));
            int rebate = cursor.getInt(3);
            String finalCost = formatRM(cursor.getString(4));

            String details = "Month: " + month
                    + "\nElectricity usage: " + units + " kWh"
                    + "\nTotal charges: " + totalCharges
                    + "\nRebate: " + rebate + "%"
                    + "\nFinal cost: " + finalCost;

            textBillDetails.setText(details);
        }
    }

    private String formatRM(String value) {
        BigDecimal amount = new BigDecimal(value);
        return "RM " + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
    @Override
    protected void onResume() {
        super.onResume();
        long billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);
        showBillDetails(billId);
    }

    private void deleteBill(long billId) {
        try (DataHelper helper = new DataHelper(this)) {
            int deletedRows = helper.deleteBill(billId);

            String message = deletedRows == 1
                    ? "Bill deleted."
                    : "This bill no longer exists.";

            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            finish();
        } catch (SQLException e) {
            Toast.makeText(this, "Could not delete the bill.", Toast.LENGTH_SHORT).show();
        }
    }
}