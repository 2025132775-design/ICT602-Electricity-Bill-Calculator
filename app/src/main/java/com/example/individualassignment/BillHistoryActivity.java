package com.example.individualassignment;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;

public class BillHistoryActivity extends AppCompatActivity {

    private ListView listBills;
    private final ArrayList<Long> billIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_bill_history);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),
                (view, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });

        listBills = findViewById(R.id.listBills);
        listBills.setEmptyView(findViewById(R.id.textEmptyHistory));

        listBills.setOnItemClickListener((parent, view, position, id) -> {
            long selectedBillId = billIds.get(position);

            Intent intent = new Intent(this, BillDetailActivity.class);
            intent.putExtra(BillDetailActivity.EXTRA_BILL_ID, selectedBillId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    private void loadBills() {
        ArrayList<String> rows = new ArrayList<>();
        billIds.clear();

        String query = "SELECT id, month, final_cost FROM bills ORDER BY id DESC";

        try (DataHelper helper = new DataHelper(this);
             Cursor cursor = helper.getReadableDatabase().rawQuery(query, null)) {

            while (cursor.moveToNext()) {
                long billId = cursor.getLong(0);
                String month = cursor.getString(1);
                BigDecimal finalCost = new BigDecimal(cursor.getString(2));

                String amount = finalCost.setScale(2, RoundingMode.HALF_UP)
                        .toPlainString();

                billIds.add(billId);
                rows.add(month + "   RM " + amount);
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, rows
        );
        listBills.setAdapter(adapter);
    }
}