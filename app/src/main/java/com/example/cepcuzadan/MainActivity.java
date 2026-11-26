package com.example.cepcuzadan;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private TextView tvBalance;
    private FloatingActionButton fabAdd;
    private MaterialButton btnStats; // Grafik butonu
    private AppDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Tasarım elemanlarını bağla
        recyclerView = findViewById(R.id.recyclerViewTransactions);
        tvBalance = findViewById(R.id.tvBalance);
        fabAdd = findViewById(R.id.fabAdd);
        btnStats = findViewById(R.id.btnStats);

        // RecyclerView Ayarları
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter();
        recyclerView.setAdapter(adapter);

        // Veritabanını başlat
        db = AppDatabase.getInstance(this);

        // --- GRAFİKLERİ GÖR BUTONUNA TIKLAMA OLAYI ---
        btnStats.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, StatisticsActivity.class);
            startActivity(intent);
        });

        // Listeden bir elemana tıklandığında düzenleme ekranını aç
        adapter.setOnItemClickListener(transaction -> {
            Intent intent = new Intent(MainActivity.this, AddTransactionActivity.class);
            intent.putExtra("EDIT_TRANSACTION", transaction);
            startActivity(intent);
        });

        // "+" Butonuna tıklandığında Yeni İşlem Ekranına git
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddTransactionActivity.class);
            startActivity(intent);
        });

        // --- KAYDIRARAK SİLME ÖZELLİĞİ (SWIPE TO DELETE) ---
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Transaction deletedTransaction = adapter.getTransactionAt(position);

                ExecutorService executor = Executors.newSingleThreadExecutor();
                executor.execute(() -> {
                    db.transactionDao().delete(deletedTransaction);
                    runOnUiThread(() -> {
                        loadData();
                        android.widget.Toast.makeText(MainActivity.this, "İşlem silindi", android.widget.Toast.LENGTH_SHORT).show();
                    });
                });
            }
        }).attachToRecyclerView(recyclerView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData(); // Ekran her açıldığında verileri yenile
    }

    private void loadData() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<Transaction> transactions = db.transactionDao().getAllTransactions();

            double totalBalance = 0;
            for (Transaction t : transactions) {
                if ("GELIR".equals(t.getType())) {
                    totalBalance += t.getAmount();
                } else {
                    totalBalance -= t.getAmount();
                }
            }

            double finalBalance = totalBalance;

            runOnUiThread(() -> {
                adapter.setTransactions(transactions);
                tvBalance.setText(String.format(Locale.getDefault(), "%.2f ₺", finalBalance));

                if (finalBalance < 0) {
                    tvBalance.setTextColor(0xFFC62828); // Kırmızı
                } else {
                    tvBalance.setTextColor(0xFF2E7D32); // Yeşil
                }
            });
        });
    }
}