package com.example.individualassignment;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DataHelper extends SQLiteOpenHelper {

    public DataHelper(Context context) {
        super(context, "electricity_bills.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE bills (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "month TEXT NOT NULL, " +
                "units INTEGER NOT NULL, " +
                "rebate_percent INTEGER NOT NULL, " +
                "total_charges TEXT NOT NULL, " +
                "final_cost TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Add migration steps here if the database structure changes later.
    }

    public long insertBill(String month, int units, int rebatePercent,
                           String totalCharges, String finalCost) {
        ContentValues values = new ContentValues();
        values.put("month", month);
        values.put("units", units);
        values.put("rebate_percent", rebatePercent);
        values.put("total_charges", totalCharges);
        values.put("final_cost", finalCost);

        SQLiteDatabase db = getWritableDatabase();
        return db.insert("bills", null, values);
    }
    public int updateBill(long billId, String month, int units, int rebatePercent,
                          String totalCharges, String finalCost) {
        ContentValues values = new ContentValues();
        values.put("month", month);
        values.put("units", units);
        values.put("rebate_percent", rebatePercent);
        values.put("total_charges", totalCharges);
        values.put("final_cost", finalCost);

        return getWritableDatabase().update(
                "bills", values, "id = ?", new String[]{String.valueOf(billId)}
        );
    }

    public int deleteBill(long billId) {
        return getWritableDatabase().delete(
                "bills", "id = ?", new String[]{String.valueOf(billId)}
        );
    }
}